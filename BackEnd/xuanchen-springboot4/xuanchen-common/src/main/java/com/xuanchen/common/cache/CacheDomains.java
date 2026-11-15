package com.xuanchen.common.cache;

/**
 * 业务元数据缓存的「域」常量。
 *
 * <p>每个域拥有一个独立版本号键 {@code sys:cache:version:<domain>}；数据键为
 * {@code sys:cache:<domain>:<version>:<业务key>}。写操作提交后只需递增域版本号，
 * 旧版本键自然失效并由 TTL 回收，无需按用户/编码精确删除，也不存在「删键后旧值回填」窗口。
 *
 * <p>字典（DICT 域）与数据源（DATASOURCE 域）版本广播已并入本机制：数据键仍由各自的
 * 缓存服务拼装，但版本号统一走 {@code sys:cache:version:<domain>}，定时全量对齐一并对齐。
 *
 * @author XuanChen
 */
public final class CacheDomains {

    /** 系统参数 sys_config：本地快照 + 版本号广播 */
    public static final String CONFIG = "config";
    /** 账号 / 角色 / perms 鉴权主体 */
    public static final String AUTH = "auth";
    /** 用户菜单树 */
    public static final String MENU = "menu";
    /** 主数据部门树 / 岗位 / 人员下拉 */
    public static final String MD = "md";
    /** 流程定义聚合快照 */
    public static final String BPM = "bpm";
    /** 通知未读数 */
    public static final String NOTICE = "notice";
    /** 待办计数 */
    public static final String TODO = "todo";
    /** 在线文档协作者权限四态 */
    public static final String COLLAB = "collab";
    /** 大屏定义 */
    public static final String SCREEN = "screen";
    /** 报表定义 */
    public static final String REPORT = "report";
    /** 数据字典 sys_dict / sys_dict_item（DictCacheService） */
    public static final String DICT = "dict";
    /** 数据源快照版本广播（SysDatasourceProvider） */
    public static final String DATASOURCE = "datasource";
    /** 甘特计划（gantt_project / gantt_task / gantt_link）：写操作提交后递增版本 */
    public static final String GANTT = "gantt";

    /** 定时全量对齐时递增的全部域 */
    public static final String[] ALL =
            {CONFIG, AUTH, MENU, MD, BPM, NOTICE, TODO, COLLAB, SCREEN, REPORT, DICT, DATASOURCE, GANTT};

    private CacheDomains() {
    }
}
