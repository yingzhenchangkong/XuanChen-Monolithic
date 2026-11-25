package com.xuanchen.filemanage.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实体类-->文件 OCR 识别文本（图片/扫描版 PDF 上传后自动识别，与 file_info 一对一）
 *
 * <p>独立成表而非给 file_info 加列：主 dump 的 file_info INSERT 为位置式，加列需逐行补值（易错）。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Data
@TableName("file_ocr_text")
public class FileOcrText implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（= file_info.id） */
    private String id;

    /** 文件名冗余（列表展示，不随 file_info 改名同步） */
    private String fileName;

    /** 上传人登录名（权限校验用） */
    private String username;

    /** 识别状态：processing/done/failed */
    private String status;

    /** 识别出的完整文本（done 时有值） */
    private String ocrText;

    /** 失败原因（截断 2000 字符） */
    private String errorMsg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
