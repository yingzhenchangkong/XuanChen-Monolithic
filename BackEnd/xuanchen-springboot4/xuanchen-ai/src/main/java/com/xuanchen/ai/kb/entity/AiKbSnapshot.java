package com.xuanchen.ai.kb.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->AI知识库快照（配置参数 + 文档清单，不含向量本体；回滚按快照重新解析重建向量）
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Data
@TableName("ai_kb_snapshot")
public class AiKbSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private String id;

    /** 所属知识库 id */
    private String kbId;

    /** 快照名称 */
    private String snapshotName;

    /**
     * 知识库配置快照（JSON）：kbName/kbDesc/embedModel/chunkSize/chunkOverlap/status/visibility
     */
    private String configJson;

    /**
     * 文档清单快照（JSON 数组）：id/fileId/fileName/fileType/md5（保留 file_id 引用，不复制 MinIO 文件）
     */
    private String docJson;

    /** 快照时文档数量 */
    private Integer docCount;

    /** 备注 */
    private String remark;

    /** 创建者 */
    private String createBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
