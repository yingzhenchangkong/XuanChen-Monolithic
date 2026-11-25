package com.xuanchen.ai.asr;

import com.xuanchen.ai.config.AiProperties;
import com.xuanchen.filemanage.entity.FileInfo;
import com.xuanchen.filemanage.entity.FileMediaTranscript;
import com.xuanchen.filemanage.service.IFileInfoService;
import com.xuanchen.filemanage.service.IFileMediaTranscriptService;
import com.xuanchen.filemanage.storage.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 音视频转写编排：MinIO 取流 → 临时文件 → 引擎识别 → 时间轴落库。
 * <p>关键点：绝不用 readAllBytes() 把 1GB 媒体读进堆；流式写临时文件后交给
 * JavaCV/Vosk 进程内处理，调用方在 finally 删除临时文件。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Slf4j
@Service
public class MediaTranscribeService {

    /** 可转写媒体扩展名（与 FileMagicUtil.MEDIA_EXTS / 前端白名单保持一致） */
    public static final Set<String> MEDIA_EXTS = Set.of(
            "mp4", "mov", "webm", "ogg", "mp3", "wav", "flac", "m4a");

    private final AiProperties aiProperties;
    private final IFileInfoService fileInfoService;
    private final StorageService storageService;
    private final XcMediaTranscribeEngine engine;
    private final IFileMediaTranscriptService transcriptService;

    public MediaTranscribeService(AiProperties aiProperties,
                                  IFileInfoService fileInfoService,
                                  StorageService storageService,
                                  XcMediaTranscribeEngine engine,
                                  IFileMediaTranscriptService transcriptService) {
        this.aiProperties = aiProperties;
        this.fileInfoService = fileInfoService;
        this.storageService = storageService;
        this.engine = engine;
        this.transcriptService = transcriptService;
    }

    /** 文件名是否为可转写媒体（大小写/全路径均兼容） */
    public static boolean isMedia(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return false;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return false;
        }
        return MEDIA_EXTS.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    /** 返回纯文本，供 AiIngestService.recognizeFile / FileRecognizeListener 复用 */
    public String recognize(String fileId) {
        return transcribe(fileId).getText();
    }

    /** 转写并落时间轴；异常统一包装，事件监听器负责回写 failed 状态 */
    public MediaTranscript transcribe(String fileId) {
        AiProperties.Asr asr = aiProperties.getAsr();
        if (asr == null || !Boolean.TRUE.equals(asr.getEnabled())) {
            throw new IllegalStateException("音视频转写已关闭（xuanchen.ai.asr.enabled=false）");
        }
        FileInfo info = fileInfoService.getById(fileId);
        if (info == null) {
            throw new IllegalStateException("文件中心记录不存在（fileId=" + fileId + "）");
        }
        String original = info.getOriginalName() == null ? "" : info.getOriginalName();
        if (!isMedia(original) && !isMedia(info.getExt())) {
            throw new IllegalStateException("该文件格式不支持音视频转写：" + info.getExt());
        }

        String suffix = info.getExt() == null ? ".bin" : "." + info.getExt().toLowerCase(Locale.ROOT);
        Path temp = null;
        try {
            temp = Files.createTempFile("xc-media-", suffix);
            try (InputStream in = storageService.get(info.getBucket(), info.getObjectKey())) {
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
            }
            MediaTranscript transcript = engine.recognize(temp, original);
            transcriptService.replace(fileId, toEntities(fileId, transcript.getSegments()));
            return transcript;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("音视频转写失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (Exception e) {
                    log.warn("[ASR] 临时文件清理失败 path={} msg={}", temp, e.getMessage());
                }
            }
        }
    }

    /**
     * 生成带 [mm:ss] 前缀的全文（P1）：优先用逐句时间轴；无时间轴时退回原文本。
     * <p>知识库 parse 命中缓存文本时同样调用本方法，保证 RAG 回答自带时间点。</p>
     */
    public String textWithTimestamps(String fileId, String fallback) {
        List<FileMediaTranscript> rows = transcriptService.segmentsOf(fileId);
        if (rows == null || rows.isEmpty()) {
            return fallback == null ? "" : fallback;
        }
        StringBuilder sb = new StringBuilder();
        for (FileMediaTranscript row : rows) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append('[').append(MediaTranscript.mmss(row.getStartMs())).append("] ")
                    .append(row.getContent() == null ? "" : row.getContent());
        }
        return sb.toString();
    }

    private static List<FileMediaTranscript> toEntities(String fileId, List<MediaTranscript.Segment> segments) {
        List<FileMediaTranscript> rows = new ArrayList<>();
        if (segments == null) {
            return rows;
        }
        for (int i = 0; i < segments.size(); i++) {
            MediaTranscript.Segment segment = segments.get(i);
            FileMediaTranscript row = new FileMediaTranscript();
            row.setId(fileId + "-" + (i + 1));
            row.setFileId(fileId);
            row.setSeq(i + 1);
            row.setStartMs(segment.getStartMs());
            row.setEndMs(segment.getEndMs());
            row.setContent(segment.getText());
            rows.add(row);
        }
        return rows;
    }
}
