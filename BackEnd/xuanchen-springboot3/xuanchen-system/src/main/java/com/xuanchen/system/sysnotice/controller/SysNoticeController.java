package com.xuanchen.system.sysnotice.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.guard.Idempotent;
import com.xuanchen.common.richcontent.RichContentService;
import com.xuanchen.common.richcontent.RichContentVO;
import com.xuanchen.common.richcontent.RichSchema;
import com.xuanchen.common.server.WebSocketServer;
import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.cache.CountCacheService;
import com.xuanchen.system.sysnotice.constant.NoticeConst;
import com.xuanchen.system.sysnotice.dto.NoticeDetailVO;
import com.xuanchen.system.sysnotice.dto.NoticeIssueDTO;
import com.xuanchen.system.sysnotice.dto.NoticePreviewDTO;
import com.xuanchen.system.sysnotice.dto.NoticeReadBatchDTO;
import com.xuanchen.system.sysnotice.dto.NoticeReadDTO;
import com.xuanchen.system.sysnotice.entity.SysNotice;
import com.xuanchen.system.sysnotice.entity.SysNoticeStatus;
import com.xuanchen.system.sysnotice.service.ISysNoticePublishService;
import com.xuanchen.system.sysnotice.service.ISysNoticeService;
import com.xuanchen.system.sysnotice.service.ISysNoticeStatusService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 控制器-->通知
 *
 * @author XuanChen
 * @date 2025-10-21
 */
@RestController
@RequestMapping("/system/notice")
public class SysNoticeController {
    @Autowired
    private ISysNoticeService sysNoticeService;
    @Autowired
    private ISysNoticeStatusService sysNoticeStatusService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;
    @Autowired
    private RichContentService richContentService;
    @Autowired
    private ISysNoticePublishService publishService;
    @Autowired
    private CountCacheService countCacheService;

    @GetMapping("/listUser")
    public Result<IPage<SysNotice>> listUser(SysNotice sysNotice,
                           @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                           @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                           HttpServletRequest req) {
        String userName = authServiceCommon.getUserNameByToken(req.getHeader("XC-ACCESS-TOKEN"));
        sysNotice.setUserName(userName);
        Page<SysNotice> page = new Page<>(pageNo, pageSize);
        IPage<SysNotice> pageList = sysNoticeService.listUser(page, sysNotice);
        return Result.success(pageList);
    }

    /**
     * 获取通知列表（管理）
     *
     * @param sysNotice
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @GetMapping(value = "/listManage")
    @RequiresRoles("admin")
    public Result<IPage<SysNotice>> listManage(SysNotice sysNotice,
                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                             HttpServletRequest req) {
        Page<SysNotice> page = new Page<>(pageNo, pageSize);
        IPage<SysNotice> pageList = sysNoticeService.listManage(page, sysNotice);
        return Result.success(pageList);
    }

    /**
     * 获取通知列表（管理）明细
     *
     * @param sysNoticeStatus
     * @param pageNo
     * @param pageSize
     * @param req
     * @return
     */
    @GetMapping("/listManageStatus")
    @RequiresRoles("admin")
    public Result<IPage<SysNoticeStatus>> listManageStatus(SysNoticeStatus sysNoticeStatus,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        Page<SysNoticeStatus> page = new Page<>(pageNo, pageSize);
        IPage<SysNoticeStatus> pageList = sysNoticeStatusService.list(page, sysNoticeStatus);
        return Result.success(pageList);
    }

    /**
     * 获取当前用户未读通知数量
     *
     * @param request
     * @return
     */
    @GetMapping(value = "/getNoticeCount")
    public Result<Map<String, Object>> getNoticeCount(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        Map<String, Object> map = getNoticeCountByUserName(userName);
        return Result.success(map);
    }

    private Map<String, Object> getNoticeCountByUserName(String userName) {
        Integer count = countCacheService.noticeCount(userName,
                () -> sysNoticeStatusService.getNoticeCountByUserName(userName));
        Map<String, Object> map = new HashMap<>();
        map.put("userName", userName);
        map.put("count", count);
        return map;
    }

    /**
     * 仅向指定用户的在线连接推送其未读数（单元素数组，与前端 forEach 解析约定一致）。
     * 未认证连接在握手阶段即被拒绝、从不入连接池，定向推送也保证其他用户
     * （含在线管理员）收不到不属于自己的通知接收人与未读数。
     */
    private void pushNoticeCount(String userName) {
        WebSocketServer.sendMessage(userName,
                JsonUtils.toJson(List.of(getNoticeCountByUserName(userName))));
    }

    /**
     * 发布通知：立即发布 / 定时发布，接收范围可为全部人员、指定部门、指定角色、指定人员的任意组合。
     * 事务、范围展开、状态行生成与 WebSocket 推送统一收敛在 ISysNoticePublishService。
     *
     * @param dto 发布入参
     * @return 结果文案（含定时发布时间 / 接收人数）
     */
    @PostMapping(value = "/issue")
    @RequiresRoles("admin")
    @Idempotent(windowSeconds = 10)
    public Result<String> issue(@RequestBody NoticeIssueDTO dto) {
        return Result.success(publishService.issue(dto));
    }

    /**
     * 立即发布一条待发布的定时通知（忽略原定时间）。
     *
     * @param sysNotice 仅用 id
     * @return
     */
    @PostMapping(value = "/publishNow")
    @RequiresRoles("admin")
    @Idempotent
    public Result<String> publishNow(@RequestBody SysNotice sysNotice) {
        publishService.publishNow(sysNotice == null ? null : sysNotice.getId());
        return Result.success("发布成功！");
    }

    /**
     * 取消定时发布（待发布 -> 已取消定时，不生成接收人状态行）。
     *
     * @param sysNotice 仅用 id
     * @return
     */
    @PostMapping(value = "/cancelSchedule")
    @RequiresRoles("admin")
    @Idempotent
    public Result<String> cancelSchedule(@RequestBody SysNotice sysNotice) {
        publishService.cancelSchedule(sysNotice == null ? null : sysNotice.getId());
        return Result.success("已取消定时发布！");
    }

    /**
     * 通知详情（用户侧）：先按 sys_notice_status 校验归属，正文三种产物由服务端派生。
     * 列表接口不再回传 HTML 全文，因此详情接口是用户读取正文的唯一入口。
     */
    @GetMapping("/detail")
    public Result<NoticeDetailVO> detail(@RequestParam("id") String id, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        if (StringUtil.isEmpty(id)) {
            return Result.badRequest("通知ID不能为空！");
        }
        QueryWrapper<SysNoticeStatus> ownerQuery = new QueryWrapper<>();
        ownerQuery.eq("notice_id", id).eq("user_id", userName).last("LIMIT 1");
        if (sysNoticeStatusService.getOne(ownerQuery) == null) {
            return Result.badRequest("通知不存在或无权查看！");
        }
        SysNotice notice = sysNoticeService.getById(id);
        if (notice == null || notice.getStatus() == null
                || notice.getStatus() != NoticeConst.STATUS_PUBLISHED) {
            return Result.badRequest("通知不存在或已撤销！");
        }
        return Result.success("操作成功", buildDetail(notice));
    }

    /**
     * 通知详情（管理侧）：管理员可查看全部通知，包括待发布 / 已撤销记录
     */
    @GetMapping("/detailManage")
    @RequiresRoles("admin")
    public Result<NoticeDetailVO> detailManage(@RequestParam("id") String id) {
        if (StringUtil.isEmpty(id)) {
            return Result.badRequest("通知ID不能为空！");
        }
        SysNotice notice = sysNoticeService.getById(id);
        if (notice == null) {
            return Result.notFound("通知不存在！");
        }
        NoticeDetailVO vo = buildDetail(notice);
        vo.setTargetSummary(publishService.targetSummary(id));
        return Result.success("操作成功", vo);
    }

    /**
     * 发布前预览：只渲染不落库、不生成接收人状态行、不推送 WebSocket。
     * PC 可用返回的 nodes 切到手机尺寸预览 APP 端实际排版。
     */
    @PostMapping("/preview")
    @RequiresRoles("admin")
    public Result<RichContentVO> preview(@RequestBody NoticePreviewDTO dto) {
        return Result.success("操作成功", richContentService.derive(dto == null ? null : dto.getContentJson()));
    }

    /** format=2 从权威 JSON 重新派生；format=1 读时用白名单清洗存量 Quill HTML，不做批量迁移 */
    private NoticeDetailVO buildDetail(SysNotice notice) {
        RichContentVO rich;
        if (notice.getContentFormat() != null
                && notice.getContentFormat() == RichSchema.FORMAT_TIPTAP_JSON
                && !StringUtil.isEmpty(notice.getContentJson())) {
            try {
                rich = richContentService.derive(notice.getContentJson());
            } catch (Exception e) {
                rich = richContentService.legacy(notice.getContent());
            }
        } else {
            rich = richContentService.legacy(notice.getContent());
        }
        NoticeDetailVO vo = new NoticeDetailVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setCreateBy(notice.getCreateBy());
        vo.setCreateName(notice.getCreateBy());
        vo.setCreateTime(notice.getCreateTime());
        vo.setHtml(rich.getHtml());
        vo.setText(rich.getText());
        vo.setNodes(rich.getNodes());
        vo.setFormat(rich.getFormat());
        vo.setStatus(notice.getStatus());
        vo.setStatusName(statusName(notice.getStatus()));
        vo.setPublishType(notice.getPublishType());
        vo.setPublishTime(notice.getPublishTime());
        return vo;
    }

    private String statusName(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case NoticeConst.STATUS_PENDING -> "待发布";
            case NoticeConst.STATUS_PUBLISHED -> "已发布";
            case NoticeConst.STATUS_REVOKED -> "已撤销";
            case NoticeConst.STATUS_CANCELED -> "已取消定时";
            default -> "未知";
        };
    }

    /**
     * 撤销（仅已发布 -> 已撤销）
     *
     * @param sysNotice 仅用 id
     * @return
     */
    @PostMapping(value = "/cancel")
    @RequiresRoles("admin")
    public Result<String> cancel(@RequestBody SysNotice sysNotice) {
        publishService.revoke(sysNotice == null ? null : sysNotice.getId());
        return Result.success("撤销成功！");
    }

    /**
     * 恢复（仅已撤销 -> 已发布）
     *
     * @param sysNotice 仅用 id
     * @return
     */
    @PostMapping(value = "/recover")
    @RequiresRoles("admin")
    public Result<String> recover(@RequestBody SysNotice sysNotice) {
        publishService.restore(sysNotice == null ? null : sysNotice.getId());
        return Result.success("恢复成功！");
    }

    /**
     * 标记已读
     * 防越权（IDOR）：更新条件强制带 user_id=当前登录用户，通知状态 id 即使被枚举或篡改，
     * 也只能标记属于本人的通知；影响行数为 0 时直接拒绝。
     *
     * @param dto 仅含通知状态行 id，独立 DTO 接参，不复用 SysNotice 实体
     * @return
     */
    @PostMapping(value = "/setRead")
    public Result<String> setRead(@RequestBody NoticeReadDTO dto, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        String noticeStatusId = dto == null ? null : dto.getNoticeStatusId();
        if (StringUtil.isEmpty(noticeStatusId)) {
            return Result.badRequest("通知状态ID不能为空！");
        }
        UpdateWrapper<SysNoticeStatus> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("read_status", 1)
                .set("read_time", LocalDateTime.now())
                .eq("id", noticeStatusId)
                .eq("user_id", userName);
        boolean updated = sysNoticeStatusService.update(updateWrapper);
        if (!updated) {
            return Result.badRequest("通知不存在或无权操作他人通知！");
        }

        pushNoticeCount(userName);
        return Result.success("设置成功！");
    }

    /**
     * 批量标记已读
     * 防越权（IDOR）：id 列表与当前登录用户做归属约束，只能批量标记本人的通知。
     * ids 为空/null 时幂等返回（不拼 in()，避免非法 SQL）；空白元素先过滤。
     *
     * @param dto 待标记的状态行 id 集合
     * @return
     */
    @PostMapping(value = "/setReadBatch")
    public Result<String> setReadBatch(@RequestBody NoticeReadBatchDTO dto, HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        if (StringUtil.isEmpty(userName)) {
            return Result.unauthorized("未登录或登录已过期，请重新登录！");
        }
        List<String> listIds = dto == null ? null : dto.getIds();
        if (listIds == null || listIds.isEmpty()) {
            return Result.success("设置成功！");
        }
        //去除空白元素，避免无意义条件；过滤后为空同样幂等返回
        List<String> validIds = listIds.stream()
                .filter(id -> id != null && !id.isBlank())
                .toList();
        if (validIds.isEmpty()) {
            return Result.success("设置成功！");
        }
        UpdateWrapper<SysNoticeStatus> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("read_status", 1)
                .set("read_time", LocalDateTime.now())
                .in("id", validIds)
                .eq("user_id", userName);
        sysNoticeStatusService.update(updateWrapper);

        pushNoticeCount(userName);
        return Result.success("设置成功！");
    }

    /**
     * 标记全部已读
     *
     * @return
     */
    @PostMapping(value = "/setReadAll")
    public Result<String> setReadAll(HttpServletRequest request) {
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        UpdateWrapper<SysNoticeStatus> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("user_id", userName).eq("read_status", 0);
        updateWrapper.set("read_status", 1);
        updateWrapper.set("read_time", LocalDateTime.now());
        sysNoticeStatusService.update(updateWrapper);

        pushNoticeCount(userName);
        return Result.success("设置成功！");
    }
}
