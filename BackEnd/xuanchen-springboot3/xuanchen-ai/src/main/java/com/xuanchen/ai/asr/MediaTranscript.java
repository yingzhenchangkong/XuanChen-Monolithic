package com.xuanchen.ai.asr;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 音视频转写结果：整篇文本 + 逐句时间轴（毫秒）。
 * <p>文本直接喂 {@code Document.from(text)} 复用现有分块/向量化链路；
 * 时间轴落 file_media_transcript，供前端点文稿跳转与 RAG 回答带 [mm:ss] 时间点。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Data
public class MediaTranscript {

    /** 全文（逐句以换行拼接） */
    private String text = "";

    /** 逐句时间轴，按开始时间升序 */
    private List<Segment> segments = new ArrayList<>();

    @Data
    public static class Segment {
        private long startMs;
        private long endMs;
        private String text;

        public Segment() {
        }

        public Segment(long startMs, long endMs, String text) {
            this.startMs = startMs;
            this.endMs = endMs;
            this.text = text;
        }
    }

    /** 毫秒 → [mm:ss]，超过 1 小时用 [hh:mm:ss] */
    public static String mmss(long ms) {
        long total = Math.max(0L, ms) / 1000L;
        long hours = total / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;
        return hours > 0
                ? String.format("%02d:%02d:%02d", hours, minutes, seconds)
                : String.format("%02d:%02d", minutes, seconds);
    }
}
