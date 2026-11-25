package com.xuanchen.ai.asr;

import java.nio.file.Path;

/**
 * 音视频转写引擎抽象（仿 {@code XcOcrEngine}）。
 * <p>默认实现为进程内 Vosk + JavaCV(FFmpeg 抽轨)；后续换 whisper.cpp 只需新增实现，
 * 业务代码（MediaTranscribeService / AiIngestService）不动。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
public interface XcMediaTranscribeEngine {

    /**
     * 把本地临时媒体文件转写为文本 + 时间轴。
     *
     * @param mediaFile 已落盘的临时文件（调用方负责删除）
     * @param fileName  原始文件名（仅用于日志/格式判断）
     */
    MediaTranscript recognize(Path mediaFile, String fileName) throws Exception;
}
