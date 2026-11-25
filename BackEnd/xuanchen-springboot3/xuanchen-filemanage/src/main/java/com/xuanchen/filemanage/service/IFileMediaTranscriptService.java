package com.xuanchen.filemanage.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.filemanage.entity.FileMediaTranscript;

import java.util.List;

/**
 * 音视频转写时间轴服务
 *
 * @author XuanChen
 * @date 2026-11-23
 */
public interface IFileMediaTranscriptService extends IService<FileMediaTranscript> {

    /** 整组替换（重跑识别时先删旧句再写新句） */
    void replace(String fileId, List<FileMediaTranscript> segments);

    /** 按时间顺序读取某文件的全部句子 */
    List<FileMediaTranscript> segmentsOf(String fileId);
}
