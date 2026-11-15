package com.xuanchen.system.sysnotice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xuanchen.common.exception.BusinessException;
import com.xuanchen.common.richcontent.RichContentService;
import com.xuanchen.common.richcontent.RichContentVO;
import com.xuanchen.common.richcontent.RichSchema;
import com.xuanchen.common.server.WebSocketServer;
import com.xuanchen.common.utils.JsonUtils;
import com.xuanchen.common.utils.StringUtil;
import com.xuanchen.system.sysnotice.constant.NoticeConst;
import com.xuanchen.system.sysnotice.dto.NoticeIssueDTO;
import com.xuanchen.system.sysnotice.entity.SysNotice;
import com.xuanchen.system.sysnotice.entity.SysNoticeStatus;
import com.xuanchen.system.sysnotice.entity.SysNoticeTarget;
import com.xuanchen.system.sysnotice.mapper.SysNoticeMapper;
import com.xuanchen.system.sysnotice.mapper.SysNoticeTargetMapper;
import com.xuanchen.system.sysnotice.service.ISysNoticePublishService;
import com.xuanchen.system.sysnotice.service.ISysNoticeService;
import com.xuanchen.system.sysnotice.service.ISysNoticeStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * ServiceImpl --> 通知发布（立即 / 定时 / 定向范围）。
 *
 * <p>关键约束：</p>
 * <ul>
 *   <li>定时发布只写主表 + 范围表，不预先生成 sys_notice_status；到点才按「当时的
 *       部门/角色成员」解析接收人，组织变动能自然生效。</li>
 *   <li>待发布通知 status=0，用户侧列表与未读数查询都只认 status=1，天然不会提前可见。</li>
 *   <li>主表、范围表、接收人状态行在同一事务；WebSocket 未读数推送放到 afterCommit，
 *       避免回滚后给用户推送不存在的通知。</li>
 *   <li>到点发布用 SELECT ... FOR UPDATE 行锁，防止多实例 / 多轮扫描重复生成状态行。</li>
 * </ul>
 *
 * @author XuanChen
 * @date 2026-11-10
 */
@Slf4j
@Service
public class SysNoticePublishServiceImpl implements ISysNoticePublishService {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern(NoticeConst.TIME_PATTERN);

    @Autowired
    private ISysNoticeService noticeService;
    @Autowired
    private ISysNoticeStatusService noticeStatusService;
    @Autowired
    private SysNoticeMapper noticeMapper;
    @Autowired
    private SysNoticeTargetMapper targetMapper;
    @Autowired
    private RichContentService richContentService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String issue(NoticeIssueDTO dto) {
        if (dto == null || StringUtil.isEmpty(dto.getTitle()) || dto.getTitle().isBlank()) {
            throw new BusinessException(400, "通知标题不能为空！");
        }
        boolean scheduled = dto.getPublishType() != null
                && dto.getPublishType() == NoticeConst.PUBLISH_TYPE_SCHEDULED;
        LocalDateTime publishAt = scheduled ? parsePublishTime(dto.getPublishTime()) : null;

        List<SysNoticeTarget> targets = buildTargets(dto);
        if (targets.isEmpty()) {
            throw new BusinessException(400, "请选择接收范围（全部人员 / 部门 / 角色 / 人员至少一项）！");
        }
        // 试算一次接收人：立即发布必须有有效接收人；定时发布到点会重新解析，这里只用于提示
        List<String> previewUsers = resolveUserNames(targets);
        if (!scheduled && previewUsers.isEmpty()) {
            throw new BusinessException(400, "接收范围内没有有效用户，请调整接收范围！");
        }

        // 统一富文本：前端只提交 Tiptap JSON，四列由服务端在同一事务内一次派生写入
        RichContentVO rich = richContentService.derive(dto.getContentJson());
        SysNotice notice = new SysNotice();
        notice.setTitle(dto.getTitle().trim());
        notice.setContent(rich.getHtml());
        notice.setContentText(rich.getText());
        notice.setContentFormat(RichSchema.FORMAT_TIPTAP_JSON);
        notice.setContentJson(richContentService.normalizeJson(dto.getContentJson()));
        notice.setPublishType(scheduled ? NoticeConst.PUBLISH_TYPE_SCHEDULED : NoticeConst.PUBLISH_TYPE_IMMEDIATE);
        notice.setPublishTime(publishAt);
        notice.setStatus(scheduled ? NoticeConst.STATUS_PENDING : NoticeConst.STATUS_PUBLISHED);
        noticeService.save(notice);

        for (SysNoticeTarget target : targets) {
            target.setNoticeId(notice.getId());
            targetMapper.insert(target);
        }

        if (scheduled) {
            String tip = "定时发布已创建，将于 " + publishAt.format(TIME_FORMATTER) + " 自动发布";
            if (previewUsers.isEmpty()) {
                tip += "（当前范围内暂无有效用户，发布时会重新解析）";
            }
            return tip;
        }
        saveStatusRows(notice.getId(), previewUsers);
        return "发布成功，共 " + previewUsers.size() + " 位接收人！";
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishDue(String noticeId) {
        doPublish(noticeId, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishNow(String noticeId) {
        if (!doPublish(noticeId, true)) {
            throw new BusinessException(400, "通知不存在或不是待发布状态！");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelSchedule(String noticeId) {
        if (StringUtil.isEmpty(noticeId)) {
            throw new BusinessException(400, "通知ID不能为空！");
        }
        boolean updated = noticeService.update(new UpdateWrapper<SysNotice>()
                .eq("id", noticeId)
                .eq("status", NoticeConst.STATUS_PENDING)
                .set("status", NoticeConst.STATUS_CANCELED));
        if (!updated) {
            throw new BusinessException(400, "通知不存在或不是待发布状态！");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revoke(String noticeId) {
        switchStatus(noticeId, NoticeConst.STATUS_PUBLISHED, NoticeConst.STATUS_REVOKED,
                "通知不存在或不是已发布状态！");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(String noticeId) {
        switchStatus(noticeId, NoticeConst.STATUS_REVOKED, NoticeConst.STATUS_PUBLISHED,
                "通知不存在或不是已撤销状态！");
    }

    @Override
    public String targetSummary(String noticeId) {
        List<String> names = targetMapper.listTargetNames(noticeId);
        return names == null || names.isEmpty() ? "" : String.join("、", names);
    }

    /** 到点 / 手动立即发布共用：行锁 + 范围解析 + 状态行 + 置为已发布 */
    private boolean doPublish(String noticeId, boolean forceNow) {
        if (StringUtil.isEmpty(noticeId)) {
            return false;
        }
        // 事务内加行锁，多实例或相邻两轮扫描不会重复生成 sys_notice_status 行
        SysNotice notice = noticeMapper.selectForUpdate(noticeId);
        if (notice == null || notice.getStatus() == null
                || notice.getStatus() != NoticeConst.STATUS_PENDING) {
            return false;
        }
        if (!forceNow) {
            if (notice.getPublishType() == null
                    || notice.getPublishType() != NoticeConst.PUBLISH_TYPE_SCHEDULED
                    || notice.getPublishTime() == null
                    || notice.getPublishTime().isAfter(LocalDateTime.now())) {
                return false;
            }
        }

        List<String> users = resolveUserNames(noticeId);
        if (users.isEmpty()) {
            // 到点仍解析不到有效接收人：标记取消，避免每轮重复扫描；日志留痕便于排查组织数据
            log.warn("定时通知到点但接收范围内无有效用户，已标记取消 noticeId={}", noticeId);
            changeStatus(noticeId, NoticeConst.STATUS_CANCELED);
            return true;
        }
        saveStatusRows(noticeId, users);
        changeStatus(noticeId, NoticeConst.STATUS_PUBLISHED);
        return true;
    }

    /** 构建范围明细，同时把显示名做成发布时快照（不依赖前端传名称，防止伪造） */
    private List<SysNoticeTarget> buildTargets(NoticeIssueDTO dto) {
        List<SysNoticeTarget> targets = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (Boolean.TRUE.equals(dto.getScopeAll())) {
            addTarget(targets, seen, NoticeConst.TARGET_ALL, null, "全部人员");
        }

        List<String> deptCodes = clean(dto.getDeptCodes());
        Map<String, String> deptNames = toNameMap(deptCodes.isEmpty()
                ? List.of() : targetMapper.mapDeptNames(deptCodes));
        for (String code : deptCodes) {
            addTarget(targets, seen, NoticeConst.TARGET_DEPT, code,
                    deptNames.getOrDefault(code, code));
        }

        List<String> roleIds = clean(dto.getRoleIds());
        Map<String, String> roleNames = toNameMap(roleIds.isEmpty()
                ? List.of() : targetMapper.mapRoleNames(roleIds));
        for (String roleId : roleIds) {
            addTarget(targets, seen, NoticeConst.TARGET_ROLE, roleId,
                    roleNames.getOrDefault(roleId, roleId));
        }

        List<String> userNames = clean(dto.getListUser());
        Map<String, String> userLabels = toNameMap(userNames.isEmpty()
                ? List.of() : targetMapper.mapUserNames(userNames));
        for (String userName : userNames) {
            addTarget(targets, seen, NoticeConst.TARGET_USER, userName,
                    userLabels.getOrDefault(userName, userName));
        }
        return targets;
    }

    /** 把范围明细展开成有效登录名集合：四类范围取并集并去重 */
    private List<String> resolveUserNames(List<SysNoticeTarget> targets) {
        LinkedHashSet<String> users = new LinkedHashSet<>();
        boolean all = false;
        List<String> depts = new ArrayList<>();
        List<String> roles = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (SysNoticeTarget target : targets) {
            if (target.getTargetType() == null) {
                continue;
            }
            switch (target.getTargetType()) {
                case NoticeConst.TARGET_ALL -> all = true;
                case NoticeConst.TARGET_DEPT -> collectId(depts, target.getTargetId());
                case NoticeConst.TARGET_ROLE -> collectId(roles, target.getTargetId());
                case NoticeConst.TARGET_USER -> collectId(names, target.getTargetId());
                default -> log.warn("未知的通知接收范围类型 type={}", target.getTargetType());
            }
        }
        if (all) {
            users.addAll(safe(targetMapper.listAllEnabledUserNames()));
        }
        if (!depts.isEmpty()) {
            users.addAll(safe(targetMapper.listUserNamesByDeptCodes(depts)));
        }
        if (!roles.isEmpty()) {
            users.addAll(safe(targetMapper.listUserNamesByRoleIds(roles)));
        }
        if (!names.isEmpty()) {
            // 回查一遍账号表：过滤前端伪造、已冻结、已删除的登录名
            users.addAll(safe(targetMapper.listEnabledUserNames(names)));
        }
        return new ArrayList<>(users);
    }

    /** 从库里读出某条通知的范围明细再展开（定时发布到点时使用） */
    private List<String> resolveUserNames(String noticeId) {
        List<SysNoticeTarget> targets = targetMapper.selectList(
                new QueryWrapper<SysNoticeTarget>().eq("notice_id", noticeId));
        return resolveUserNames(targets == null ? List.of() : targets);
    }

    /** 批量写接收人状态行，并在事务提交后逐人定向推送未读数 */
    private void saveStatusRows(String noticeId, List<String> userNames) {
        List<SysNoticeStatus> rows = new ArrayList<>();
        for (String userName : userNames) {
            SysNoticeStatus row = new SysNoticeStatus();
            row.setNoticeId(noticeId);
            row.setUserId(userName);
            rows.add(row);
        }
        noticeStatusService.saveBatch(rows);
        List<String> distinct = new ArrayList<>(new LinkedHashSet<>(userNames));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String userName : distinct) {
                    pushNoticeCount(userName);
                }
            }
        });
    }

    /** 撤销 / 恢复：带原状态条件更新，成功后刷新全体接收人的未读数 */
    private void switchStatus(String id, int from, int to, String errorMsg) {
        if (StringUtil.isEmpty(id)) {
            throw new BusinessException(400, errorMsg);
        }
        boolean updated = noticeService.update(new UpdateWrapper<SysNotice>()
                .eq("id", id).eq("status", from).set("status", to));
        if (!updated) {
            throw new BusinessException(400, errorMsg);
        }
        List<String> receivers = noticeStatusService
                .list(new QueryWrapper<SysNoticeStatus>().eq("notice_id", id))
                .stream().map(SysNoticeStatus::getUserId).filter(Objects::nonNull).distinct().toList();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String userName : receivers) {
                    pushNoticeCount(userName);
                }
            }
        });
    }

    private void changeStatus(String id, int status) {
        SysNotice patch = new SysNotice();
        patch.setId(id);
        patch.setStatus(status);
        noticeService.updateById(patch);
    }

    /** 仅向指定用户的在线连接推送其未读数（单元素数组，与前端 forEach 解析约定一致） */
    private void pushNoticeCount(String userName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userName", userName);
        payload.put("count", noticeStatusService.getNoticeCountByUserName(userName));
        WebSocketServer.sendMessage(userName, JsonUtils.toJson(List.of(payload)));
    }

    private LocalDateTime parsePublishTime(String text) {
        if (StringUtil.isEmpty(text) || text.isBlank()) {
            throw new BusinessException(400, "请选择定时发布时间！");
        }
        LocalDateTime publishAt;
        try {
            publishAt = LocalDateTime.parse(text.trim(), TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "定时发布时间格式不正确，应为 " + NoticeConst.TIME_PATTERN + "！");
        }
        if (!publishAt.isAfter(LocalDateTime.now())) {
            throw new BusinessException(400, "定时发布时间必须晚于当前时间！");
        }
        return publishAt;
    }

    private void addTarget(List<SysNoticeTarget> list, Set<String> seen,
                           int type, String id, String name) {
        if (!seen.add(type + ":" + (id == null ? "" : id))) {
            return;
        }
        SysNoticeTarget target = new SysNoticeTarget();
        target.setTargetType(type);
        target.setTargetId(id);
        target.setTargetName(name);
        list.add(target);
    }

    private void collectId(List<String> bucket, String id) {
        if (!StringUtil.isEmpty(id) && !id.isBlank()) {
            bucket.add(id.trim());
        }
    }

    private List<String> clean(List<String> source) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String item : source) {
            if (item == null) {
                continue;
            }
            String value = item.trim();
            // StringUtil.isEmpty 只识别 null/""/"null"，纯空白与大小写 "NULL" 需自行处理
            if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) {
                set.add(value);
            }
        }
        return new ArrayList<>(set);
    }

    /** MySQL 返回的 Map key 大小写可能因驱动而异，按忽略大小写取值更稳 */
    private Map<String, String> toNameMap(List<Map<String, Object>> rows) {
        Map<String, String> map = new HashMap<>();
        if (rows == null) {
            return map;
        }
        for (Map<String, Object> row : rows) {
            Object key = pick(row, "k");
            Object value = pick(row, "v");
            if (key != null && value != null) {
                map.put(String.valueOf(key), String.valueOf(value));
            }
        }
        return map;
    }

    private Object pick(Map<String, Object> row, String column) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(column)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private List<String> safe(List<String> source) {
        return source == null ? List.of() : source;
    }
}
