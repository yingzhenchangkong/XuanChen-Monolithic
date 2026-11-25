package com.xuanchen.ai.kb.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.ai.kb.entity.AiKbSnapshot;

import java.util.List;

/**
 * Service接口-->AI知识库快照（配置 + 文档清单；回滚走重新解析重建向量）
 *
 * @author XuanChen
 * @date 2026-11-22
 */
public interface IAiKbSnapshotService extends IService<AiKbSnapshot> {

    /** 分页列出某知识库的快照（按创建时间倒序） */
    IPage<AiKbSnapshot> listByKb(Page<AiKbSnapshot> page, String kbId);

    /** 创建一个快照：抓取当前 KB 配置 + 文档清单 */
    AiKbSnapshot create(String kbId, String snapshotName, String remark, String userName);

    /**
     * 回滚到指定快照：恢复 KB 配置参数，清掉该库现有全部向量，
     * 并按快照文档清单（file_id 引用）重建文档行与向量（异步解析）。
     *
     * @return 触发重新解析的文档数
     */
    int rollback(String snapshotId, String userName);

    /** 删除快照（仅删除快照元数据，不影响知识库） */
    void removeSnapshot(String snapshotId);

    /** 某知识库的快照数量 */
    long countByKb(String kbId);
}
