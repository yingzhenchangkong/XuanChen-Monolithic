package com.xuanchen.common.task;

import lombok.Data;

/**
 * 导出任务进度（Redis JSON 存储，key：xc:task:export:{taskId}）
 *
 * <p>生命周期：RUNNING 期间 TTL 600 秒（每次进度更新续期，服务中断后自动清理）；
 * 终态（SUCCESS/FAILED）TTL 1800 秒，供前端轮询后下载，之后自然过期。</p>
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Data
public class ExportTaskProgress {

    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_FAILED = "FAILED";

    private String taskId;
    /** 任务名（即导出文件名，不含扩展名），如「操作日志导出」 */
    private String name;
    /** 状态：RUNNING / SUCCESS / FAILED */
    private String status;
    /** 已处理行数（导出过程中逐批累加） */
    private Long processed;
    /** 成功时的下载文件名（含扩展名） */
    private String fileName;
    /** 成功时的下载地址（MinIO 预签名 URL，有效期与进度 TTL 相当） */
    private String downloadUrl;
    /** 失败原因 */
    private String error;
}
