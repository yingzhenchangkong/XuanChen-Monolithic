package com.xuanchen.filemanage.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.filemanage.entity.FileMediaTranscript;
import com.xuanchen.filemanage.mapper.FileMediaTranscriptMapper;
import com.xuanchen.filemanage.service.IFileMediaTranscriptService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service接口实现类-->音视频转写时间轴
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Slf4j
@Service
public class FileMediaTranscriptServiceImpl extends ServiceImpl<FileMediaTranscriptMapper, FileMediaTranscript>
        implements IFileMediaTranscriptService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replace(String fileId, List<FileMediaTranscript> segments) {
        remove(new LambdaQueryWrapper<FileMediaTranscript>().eq(FileMediaTranscript::getFileId, fileId));
        if (segments == null || segments.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        for (FileMediaTranscript row : segments) {
            if (row.getCreateTime() == null) {
                row.setCreateTime(now);
            }
        }
        saveBatch(segments);
    }

    @Override
    public List<FileMediaTranscript> segmentsOf(String fileId) {
        return list(new LambdaQueryWrapper<FileMediaTranscript>()
                .eq(FileMediaTranscript::getFileId, fileId)
                .orderByAsc(FileMediaTranscript::getSeq));
    }
}
