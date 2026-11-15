package com.xuanchen.masterdata.cache;

import com.xuanchen.common.cache.CacheDomains;
import com.xuanchen.common.cache.CacheSupport;
import com.xuanchen.common.cache.entity.SelectOptionVO;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.masterdata.mddept.entity.MdDeptTreeVO;
import com.xuanchen.masterdata.mdperson.entity.MdPerson;
import com.xuanchen.masterdata.mdpost.entity.MdPost;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * 主数据下拉与部门树缓存。
 *
 * <p>部门树（getDeptTree）、岗位下拉（/masterdata/post/select）、人员下拉
 * （/masterdata/person/select）都是前端高频只读接口，原实现每次全表扫描。
 * 业务实体含 LocalDateTime 与审计字段，直接序列化在 sb3(Jackson2) / sb4(Jackson3)
 * 会有差异，因此下拉统一裁剪成 SelectOptionVO 再缓存，读取时还原成原实体返回，
 * 前端契约与返回类型均不变。
 *
 * <p>失效由 CacheInvalidationAspect 在 md* 写端点提交后递增 MD 域版本。
 * 注意：审批人规则解析（BpmAssigneeResolver.listAllDepts）是正确性敏感路径，
 * 仍直查库，不接入本缓存。
 *
 * @author XuanChen
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MdCacheService {

    private final CacheSupport cacheSupport;

    @Value("${xuanchen.cache.md-ttl-seconds:3600}")
    private long ttlSeconds = 3600;

    public List<MdDeptTreeVO> deptTree(Supplier<List<MdDeptTreeVO>> loader) {
        if (!cacheSupport.isEnabled()) {
            return loader.get();
        }
        String raw = cacheSupport.read(CacheDomains.MD, "dept:tree");
        if (raw != null) {
            try {
                MdDeptTreeVO[] array = JsonUtils.fromJson(raw, MdDeptTreeVO[].class);
                return array == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(array));
            } catch (Exception e) {
                log.warn("[CACHE] 部门树反序列化失败，降级回源", e);
            }
        }
        List<MdDeptTreeVO> tree = nullSafe(loader.get());
        cacheSupport.write(CacheDomains.MD, "dept:tree",
                JsonUtils.toJson(tree.toArray(new MdDeptTreeVO[0])), ttlSeconds);
        return tree;
    }

    public List<MdPost> postSelect(Supplier<List<MdPost>> loader) {
        return options("post:select", () -> {
            List<SelectOptionVO> options = new ArrayList<>();
            for (MdPost post : nullSafe(loader.get())) {
                options.add(new SelectOptionVO(post.getId(), post.getPostCode(),
                        post.getPostName(), post.getOrderNo(), post.getStatus()));
            }
            return options;
        }, option -> {
            MdPost post = new MdPost();
            post.setId(option.getId());
            post.setPostCode(option.getCode());
            post.setPostName(option.getName());
            post.setOrderNo(option.getOrderNo());
            post.setStatus(option.getStatus());
            return post;
        });
    }

    public List<MdPerson> personSelect(Supplier<List<MdPerson>> loader) {
        return options("person:select", () -> {
            List<SelectOptionVO> options = new ArrayList<>();
            for (MdPerson person : nullSafe(loader.get())) {
                options.add(new SelectOptionVO(person.getId(), person.getPersonCode(),
                        person.getRealName(), person.getOrderNo(), person.getStatus()));
            }
            return options;
        }, option -> {
            MdPerson person = new MdPerson();
            person.setId(option.getId());
            person.setPersonCode(option.getCode());
            person.setRealName(option.getName());
            person.setOrderNo(option.getOrderNo());
            person.setStatus(option.getStatus());
            return person;
        });
    }

    private <T> List<T> options(String key, Supplier<List<SelectOptionVO>> loader,
                                java.util.function.Function<SelectOptionVO, T> mapper) {
        if (!cacheSupport.isEnabled()) {
            List<SelectOptionVO> rows = loader.get();
            List<T> result = new ArrayList<>();
            for (SelectOptionVO row : nullSafe(rows)) {
                result.add(mapper.apply(row));
            }
            return result;
        }
        List<SelectOptionVO> options = null;
        String raw = cacheSupport.read(CacheDomains.MD, key);
        if (raw != null) {
            try {
                SelectOptionVO[] array = JsonUtils.fromJson(raw, SelectOptionVO[].class);
                options = array == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(array));
            } catch (Exception e) {
                log.warn("[CACHE] 主数据下拉反序列化失败 key={}，降级回源", key, e);
            }
        }
        if (options == null) {
            options = nullSafe(loader.get());
            cacheSupport.write(CacheDomains.MD, key,
                    JsonUtils.toJson(options.toArray(new SelectOptionVO[0])), ttlSeconds);
        }
        List<T> result = new ArrayList<>();
        for (SelectOptionVO option : options) {
            if (option != null) {
                result.add(mapper.apply(option));
            }
        }
        return result;
    }

    private <T> List<T> nullSafe(List<T> source) {
        return source == null ? new ArrayList<>() : source;
    }
}
