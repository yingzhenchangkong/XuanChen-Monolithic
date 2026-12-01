package com.xuanchen.api.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.api.entity.Api;
import com.xuanchen.api.entity.ApiConsumer;
import com.xuanchen.api.entity.ApiGrant;
import com.xuanchen.api.mapper.ApiConsumerMapper;
import com.xuanchen.api.mapper.ApiGrantMapper;
import com.xuanchen.api.mapper.ApiMapper;
import com.xuanchen.api.mapper.LogApiMapper;
import com.xuanchen.api.service.IApiConsumerService;
import com.xuanchen.common.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 服务实现-->数据接口服务-开放接入方
 *
 * @author XuanChen
 * @date 2026-11-14
 */
@Service
public class ApiConsumerServiceImpl extends ServiceImpl<ApiConsumerMapper, ApiConsumer> implements IApiConsumerService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private ApiGrantMapper grantMapper;
    @Autowired
    private ApiMapper apiMapper;
    @Autowired
    private LogApiMapper logApiMapper;

    @Override
    public Page<ApiConsumer> pageList(long pageNo, long pageSize, String appName, String appKey, Integer status) {
        QueryWrapper<ApiConsumer> qw = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(appName)) {
            qw.like("app_name", appName);
        }
        if (StringUtil.isNotEmpty(appKey)) {
            qw.like("app_key", appKey);
        }
        if (status != null) {
            qw.eq("status", status);
        }
        qw.orderByDesc("update_time", "create_time");
        return this.page(new Page<>(pageNo, pageSize), qw);
    }

    @Override
    public ApiConsumer saveConsumer(String id, String appName, Integer rateLimit, String remark, String username) {
        if (StringUtil.isEmpty(appName)) {
            throw new IllegalArgumentException("应用名称不能为空！");
        }
        if (appName.length() > 100) {
            throw new IllegalArgumentException("应用名称过长（最长100字符）！");
        }
        int limit = rateLimit == null ? 60 : rateLimit;
        if (limit < 0) {
            throw new IllegalArgumentException("每分钟调用次数不能为负数！");
        }
        LocalDateTime now = LocalDateTime.now();
        if (StringUtil.isNotEmpty(id)) {
            ApiConsumer row = this.getById(id);
            if (row == null) {
                throw new IllegalArgumentException("接入方不存在或已被删除！");
            }
            row.setAppName(appName);
            row.setRateLimit(limit);
            row.setRemark(remark);
            row.setUpdateBy(username);
            row.setUpdateTime(now);
            this.updateById(row);
            //编辑不回显密钥（轮换走 resetSecret）
            row.setAppSecret(null);
            return row;
        }
        ApiConsumer row = new ApiConsumer();
        row.setAppKey(generateAppKey());
        row.setAppSecret(generateSecret());
        row.setAppName(appName);
        row.setStatus(1);
        row.setRateLimit(limit);
        row.setRemark(remark);
        row.setCreateBy(username);
        row.setCreateTime(now);
        row.setUpdateBy(username);
        row.setUpdateTime(now);
        this.save(row);
        return row;
    }

    @Override
    public void deleteConsumer(String id, String username) {
        ApiConsumer row = this.getById(id);
        if (row == null) {
            throw new IllegalArgumentException("接入方不存在或已被删除！");
        }
        this.removeById(id);
        grantMapper.delete(new QueryWrapper<ApiGrant>().eq("app_key", row.getAppKey()));
    }

    @Override
    public String resetSecret(String id, String username) {
        ApiConsumer row = this.getById(id);
        if (row == null) {
            throw new IllegalArgumentException("接入方不存在或已被删除！");
        }
        String secret = generateSecret();
        ApiConsumer update = new ApiConsumer();
        update.setId(id);
        update.setAppSecret(secret);
        update.setUpdateBy(username);
        update.setUpdateTime(LocalDateTime.now());
        this.updateById(update);
        return secret;
    }

    @Override
    public void changeStatus(String id, int status, String username) {
        if (status != 0 && status != 1) {
            throw new IllegalArgumentException("状态取值非法（0停用，1启用）！");
        }
        ApiConsumer row = this.getById(id);
        if (row == null) {
            throw new IllegalArgumentException("接入方不存在或已被删除！");
        }
        ApiConsumer update = new ApiConsumer();
        update.setId(id);
        update.setStatus(status);
        update.setUpdateBy(username);
        update.setUpdateTime(LocalDateTime.now());
        this.updateById(update);
    }

    @Override
    public Page<ApiGrant> grantPage(long pageNo, long pageSize, String appKey) {
        QueryWrapper<ApiGrant> qw = new QueryWrapper<>();
        if (StringUtil.isNotEmpty(appKey)) {
            qw.eq("app_key", appKey);
        }
        qw.orderByDesc("create_time");
        return grantMapper.selectPage(new Page<>(pageNo, pageSize), qw);
    }

    @Override
    public ApiGrant grantSave(String id, String appKey, String apiCode, String expireTime, String username) {
        if (StringUtil.isEmpty(appKey) || StringUtil.isEmpty(apiCode)) {
            throw new IllegalArgumentException("应用Key与接口编码不能为空！");
        }
        ApiConsumer consumer = this.getOne(new QueryWrapper<ApiConsumer>().eq("app_key", appKey));
        if (consumer == null) {
            throw new IllegalArgumentException("接入方不存在：" + appKey);
        }
        Api api = apiMapper.selectOne(new QueryWrapper<Api>().eq("api_code", apiCode));
        if (api == null) {
            throw new IllegalArgumentException("接口不存在：" + apiCode);
        }
        LocalDateTime expire = parseExpire(expireTime);
        LocalDateTime now = LocalDateTime.now();
        ApiGrant grant;
        if (StringUtil.isNotEmpty(id)) {
            grant = grantMapper.selectById(id);
            if (grant == null) {
                throw new IllegalArgumentException("授权记录不存在或已被删除！");
            }
            grant.setExpireTime(expire);
            grantMapper.updateById(grant);
            return grant;
        }
        Long dup = grantMapper.selectCount(new QueryWrapper<ApiGrant>()
                .eq("app_key", appKey).eq("api_code", apiCode));
        if (dup != null && dup > 0) {
            throw new IllegalArgumentException("该应用已授权此接口，请直接编辑原授权！");
        }
        grant = new ApiGrant();
        grant.setAppKey(appKey);
        grant.setApiCode(apiCode);
        grant.setExpireTime(expire);
        grant.setCreateBy(username);
        grant.setCreateTime(now);
        grantMapper.insert(grant);
        return grant;
    }

    @Override
    public void grantDelete(String id, String username) {
        if (grantMapper.selectById(id) == null) {
            throw new IllegalArgumentException("授权记录不存在或已被删除！");
        }
        grantMapper.deleteById(id);
    }

    @Override
    public List<Api> docsList() {
        return apiMapper.selectList(new QueryWrapper<Api>()
                .eq("status", 1).orderByAsc("api_code"));
    }

    @Override
    public ApiConsumer getByAppKey(String appKey) {
        if (StringUtil.isEmpty(appKey)) {
            return null;
        }
        return this.getOne(new QueryWrapper<ApiConsumer>().eq("app_key", appKey));
    }

    @Override
    public boolean grantValid(String appKey, String apiCode) {
        ApiGrant grant = grantMapper.selectOne(new QueryWrapper<ApiGrant>()
                .eq("app_key", appKey).eq("api_code", apiCode));
        if (grant == null) {
            return false;
        }
        return grant.getExpireTime() == null || grant.getExpireTime().isAfter(LocalDateTime.now());
    }

    // ---------------- 私有工具 ----------------

    /**
     * 生成应用Key（xc + 16 位随机小写十六进制）
     */
    private String generateAppKey() {
        byte[] buf = new byte[8];
        RANDOM.nextBytes(buf);
        return "xc" + HexFormat.of().formatHex(buf);
    }

    /**
     * 生成应用密钥（64 位随机小写十六进制）
     */
    private String generateSecret() {
        byte[] buf = new byte[32];
        RANDOM.nextBytes(buf);
        return HexFormat.of().formatHex(buf);
    }

    /**
     * 过期时间解析：yyyy-MM-dd（当天 23:59:59）或 yyyy-MM-dd HH:mm:ss，空=永久
     */
    private LocalDateTime parseExpire(String expireTime) {
        if (StringUtil.isEmpty(expireTime)) {
            return null;
        }
        String t = expireTime.trim().replace('T', ' ');
        try {
            if (t.length() == 10) {
                return LocalDate.parse(t).atTime(23, 59, 59);
            }
            return LocalDateTime.parse(t, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("过期时间格式不合法（yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）！");
        }
    }

    @Override
    public Map<String, Object> stats(int days) {
        int window = Math.max(1, Math.min(days, 90));
        String begin = LocalDate.now().minusDays(window - 1L).atStartOfDay().toString();
        List<Map<String, Object>> summary = logApiMapper.appSummarySince(begin);
        List<Map<String, Object>> detail = logApiMapper.appApiDetailSince(begin);
        //appKey -> appName 回填
        Map<String, String> nameMap = new HashMap<>();
        for (ApiConsumer c : this.list()) {
            nameMap.put(c.getAppKey(), c.getAppName());
        }
        for (Map<String, Object> row : summary) {
            row.put("appName", nameMap.getOrDefault(String.valueOf(row.get("app_key")), ""));
        }
        for (Map<String, Object> row : detail) {
            row.put("appName", nameMap.getOrDefault(String.valueOf(row.get("app_key")), ""));
        }
        Map<String, Object> out = new HashMap<>();
        out.put("summary", summary);
        out.put("detail", detail);
        return out;
    }
}
