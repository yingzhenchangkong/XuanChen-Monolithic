package com.xuanchen.filemanage.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xuanchen.filemanage.entity.FileOcrText;
import com.xuanchen.filemanage.mapper.FileOcrTextMapper;
import com.xuanchen.filemanage.service.IFileOcrTextService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service接口实现类-->文件 OCR 识别文本
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Slf4j
@Service
public class FileOcrTextServiceImpl extends ServiceImpl<FileOcrTextMapper, FileOcrText> implements IFileOcrTextService {

    private static String abbreviate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    @Override
    public boolean start(String fileId, String fileName, String username) {
        // 幂等：已 processing/done 的不重复建（failed 允许重试重新进入 processing）
        FileOcrText exists = getById(fileId);
        if (exists != null && !"failed".equals(exists.getStatus())) {
            return false;
        }
        FileOcrText record = new FileOcrText();
        record.setId(fileId);
        record.setFileName(fileName);
        record.setUsername(username);
        record.setStatus("processing");
        record.setOcrText(null);
        record.setErrorMsg(null);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        if (exists != null) {
            updateById(record);
        } else {
            save(record);
        }
        return true;
    }

    @Override
    public boolean restart(String fileId, String fileName, String username) {
        // 强制重跑：done/processing/failed 一律重置为 processing，旧文本先清空，避免识别中看到旧结果
        FileOcrText exists = getById(fileId);
        if (exists == null) {
            return start(fileId, fileName, username);
        }
        return update(new LambdaUpdateWrapper<FileOcrText>()
                .eq(FileOcrText::getId, fileId)
                .set(FileOcrText::getFileName, fileName)
                .set(FileOcrText::getUsername, username)
                .set(FileOcrText::getStatus, "processing")
                .set(FileOcrText::getOcrText, null)
                .set(FileOcrText::getErrorMsg, null)
                .set(FileOcrText::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    public void success(String fileId, String ocrText) {
        // processing 与 failed 均可回写：failed 是历史失败，拿到新成功结果应纠正；
        // done 保持不动，防止旧识别任务迟到覆盖新结果
        boolean ok = update(new LambdaUpdateWrapper<FileOcrText>()
                .eq(FileOcrText::getId, fileId)
                .in(FileOcrText::getStatus, "processing", "failed")
                .set(FileOcrText::getStatus, "done")
                .set(FileOcrText::getOcrText, ocrText)
                .set(FileOcrText::getErrorMsg, null)
                .set(FileOcrText::getUpdateTime, LocalDateTime.now()));
        if (!ok) {
            log.info("[OCR] 文本回写跳过（已是 done 状态）fileId={}", fileId);
        }
    }

    @Override
    public void fail(String fileId, String errorMsg) {
        boolean ok = update(new LambdaUpdateWrapper<FileOcrText>()
                .eq(FileOcrText::getId, fileId)
                .eq(FileOcrText::getStatus, "processing")
                .set(FileOcrText::getStatus, "failed")
                .set(FileOcrText::getErrorMsg, abbreviate(errorMsg, 2000))
                .set(FileOcrText::getUpdateTime, LocalDateTime.now()));
        if (!ok) {
            log.warn("[OCR] 失败状态回写跳过（非 processing 状态）fileId={}", fileId);
        }
    }

    @Override
    public String textOf(String fileId) {
        FileOcrText record = getById(fileId);
        return record != null && "done".equals(record.getStatus()) ? record.getOcrText() : null;
    }
}
