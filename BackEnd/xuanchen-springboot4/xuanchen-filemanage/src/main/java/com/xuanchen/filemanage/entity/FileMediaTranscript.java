package com.xuanchen.filemanage.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->音视频转写逐句时间轴（与 file_info 一对多）。
 * <p>独立扩展表，与 file_ocr_text 同一范式：不给位置式 INSERT 的主表加列。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Data
@TableName("file_media_transcript")
public class FileMediaTranscript implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键：fileId + "-" + seq，重跑时整组替换 */
    private String id;

    /** 文件 ID（= file_info.id） */
    private String fileId;

    /** 第几句（从 1 开始） */
    private Integer seq;

    /** 开始时间（毫秒） */
    private Long startMs;

    /** 结束时间（毫秒） */
    private Long endMs;

    /** 该句转写文本 */
    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
