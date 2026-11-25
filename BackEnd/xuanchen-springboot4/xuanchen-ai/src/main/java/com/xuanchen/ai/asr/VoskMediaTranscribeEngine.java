package com.xuanchen.ai.asr;

import com.xuanchen.ai.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.vosk.Model;
import org.vosk.Recognizer;

/**
 * 默认 ASR 引擎：JavaCV(FFmpeg) 统一抽轨为 16kHz/单声道/S16 PCM → Vosk 进程内离线识别。
 * <p>约束：模型不随 jar 内置（中文 small 约 40MB），部署时放到 {@code xuanchen.ai.asr.model-path}
 * 指向的目录；模型缺失时抛明确异常，不影响上传主流程（事件发布方已 try-catch 吞异常）。</p>
 * <p>识别结果自带逐词时间戳，按标点/长停顿聚合为逐句时间轴；Vosk 与 RapidOcr 一样是
 * 线程内串行推理，本类用 synchronized 防止多线程同时喂同一模型。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
@Slf4j
@Component
public class VoskMediaTranscribeEngine implements XcMediaTranscribeEngine {

    /** Vosk JSON 中单词对象，如 {"word":"你好","start":0.30,"end":0.72,"conf":0.95} */
    private static final Pattern WORD_OBJECT = Pattern.compile("\\{([^{}]*)\\}");

    static {
        // JNA 把 native char* 转 Java String 时按 jna.encoding 解码（默认跟随平台编码，
        // Windows 中文环境为 GBK），而 Vosk 返回的是 UTF-8 JSON，不设置会导致中文乱码。
        // 必须在 JNA Native 类初始化（首次加载本地库）前生效，静态块先于任何识别调用执行。
        if (System.getProperty("jna.encoding") == null) {
            System.setProperty("jna.encoding", "UTF-8");
        }
    }

    /** 每次喂给 Recognizer 的 PCM 字节数（0.25 秒 @16kHz/S16） */
    private static final int FEED_BYTES = 8000;
    /** 句子聚合：相邻词间隔超过该值强制断句 */
    private static final long GAP_BREAK_MS = 1500L;

    private final AiProperties aiProperties;
    private volatile Model model;

    public VoskMediaTranscribeEngine(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    @Override
    public synchronized MediaTranscript recognize(Path mediaFile, String fileName) throws Exception {
        AiProperties.Asr asr = aiProperties.getAsr();
        if (asr == null || !Boolean.TRUE.equals(asr.getEnabled())) {
            throw new IllegalStateException("音视频转写已关闭（xuanchen.ai.asr.enabled=false）");
        }
        if (!Files.isRegularFile(mediaFile) || Files.size(mediaFile) == 0L) {
            throw new IllegalStateException("媒体临时文件不存在或为空");
        }
        Model voskModel = model();
        byte[] pcm = extractPcm16Mono(mediaFile);
        if (pcm.length == 0) {
            throw new IllegalStateException("媒体文件未抽出音频轨道（可能是不含音轨的视频）");
        }

        Recognizer recognizer = new Recognizer(voskModel, 16000.0f);
        // 必须开启逐词输出，否则 result JSON 里没有 start/end，时间轴为空
        recognizer.setWords(true);
        List<Word> words = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        byte[] chunk = new byte[FEED_BYTES];
        int offset = 0;
        while (offset < pcm.length) {
            int len = Math.min(FEED_BYTES, pcm.length - offset);
            if (offset > 0 || len < FEED_BYTES) {
                chunk = Arrays.copyOfRange(pcm, offset, offset + len);
            } else {
                System.arraycopy(pcm, offset, chunk, 0, len);
            }
            offset += len;
            if (recognizer.acceptWaveForm(chunk, len)) {
                collect(recognizer.getResult(), words, text);
            }
        }
        collect(recognizer.getFinalResult(), words, text);

        MediaTranscript result = new MediaTranscript();
        result.setSegments(buildSegments(words));
        String full = text.toString().trim();
        if (full.isEmpty()) {
            full = String.join("\n", result.getSegments().stream().map(MediaTranscript.Segment::getText).toList());
        }
        if (full.isBlank()) {
            throw new IllegalStateException("Vosk 未识别出任何文字");
        }
        result.setText(full);
        log.info("[ASR] 转写完成 file={} chars={} segments={}", fileName, full.length(), result.getSegments().size());
        return result;
    }

    /** 懒加载模型：缺模型时给出可操作的部署提示，而不是 ClassNotFound/NPE */
    private Model model() throws java.io.IOException {
        Model cached = model;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (model == null) {
                AiProperties.Asr asr = aiProperties.getAsr();
                String path = asr == null ? null : asr.getModelPath();
                if (path == null || path.isBlank()) {
                    throw new IllegalStateException("未配置音视频识别模型路径 xuanchen.ai.asr.model-path");
                }
                Path modelPath = Path.of(path);
                if (!Files.isDirectory(modelPath)) {
                    throw new IllegalStateException("Vosk 模型目录不存在：" + modelPath.toAbsolutePath()
                            + "（请放置 vosk-model-small-cn 后重启）");
                }
                log.info("[ASR] 加载 Vosk 模型 {}", modelPath.toAbsolutePath());
                model = new Model(modelPath.toAbsolutePath().toString());
            }
            return model;
        }
    }

    /** FFmpeg 抽轨：强制 16kHz / 单声道 / S16 小端，Vosk 唯一接受的 PCM 格式 */
    private static byte[] extractPcm16Mono(Path mediaFile) throws Exception {
        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(mediaFile.toFile());
        ByteArrayOutputStream pcm = new ByteArrayOutputStream();
        try {
            grabber.setSampleRate(16000);
            grabber.setAudioChannels(1);
            grabber.setSampleFormat(avutil.AV_SAMPLE_FMT_S16);
            grabber.start();
            Frame frame;
            while ((frame = grabber.grabSamples()) != null) {
                if (frame.samples == null || frame.samples.length == 0) {
                    continue;
                }
                Buffer buffer = frame.samples[0];
                ByteBuffer bytes;
                if (buffer instanceof ShortBuffer shorts) {
                    ShortBuffer src = shorts.slice();
                    bytes = ByteBuffer.allocate(src.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN);
                    while (src.hasRemaining()) {
                        bytes.putShort(src.get());
                    }
                } else if (buffer instanceof FloatBuffer floats) {
                    FloatBuffer src = floats.slice();
                    bytes = ByteBuffer.allocate(src.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN);
                    while (src.hasRemaining()) {
                        float value = Math.max(-1.0f, Math.min(1.0f, src.get()));
                        bytes.putShort((short) Math.round(value * 32767.0f));
                    }
                } else {
                    continue;
                }
                bytes.flip();
                pcm.write(bytes.array(), 0, bytes.remaining());
            }
        } finally {
            try {
                grabber.stop();
            } catch (Exception ignored) {
                // 未 start 成功时 stop 可能抛错，关闭资源更重要
            }
            grabber.close();
        }
        return pcm.toByteArray();
    }

    /** 解析 Vosk JSON：text 追加全文，result 中的逐词时间戳聚合用 */
    private static void collect(String json, List<Word> words, StringBuilder text) {
        if (json == null || json.isBlank()) {
            return;
        }
        String piece = stringField(json, "text");
        if (piece != null && !piece.isBlank()) {
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(piece.trim());
        }
        Matcher objects = WORD_OBJECT.matcher(json);
        while (objects.find()) {
            String body = objects.group(1);
            String word = stringField(body, "word");
            if (word == null || word.isBlank()) {
                continue;
            }
            double start = numberField(body, "start", 0.0d);
            double end = numberField(body, "end", start + 0.3d);
            words.add(new Word(word, Math.round(start * 1000.0d), Math.round(end * 1000.0d)));
        }
    }

    /** 按标点/长停顿把逐词结果聚合成句子，供前端跳转与 [mm:ss] 前缀使用 */
    private static List<MediaTranscript.Segment> buildSegments(List<Word> words) {
        List<MediaTranscript.Segment> segments = new ArrayList<>();
        if (words.isEmpty()) {
            return segments;
        }
        StringBuilder current = new StringBuilder();
        long start = words.get(0).start;
        long end = words.get(0).end;
        for (int i = 0; i < words.size(); i++) {
            Word word = words.get(i);
            if (current.length() == 0) {
                start = word.start;
            } else if (word.start - end > GAP_BREAK_MS) {
                flush(segments, current, start, end);
                start = word.start;
            }
            current.append(word.text);
            end = Math.max(end, word.end);
            boolean punctuation = isPunctuation(word.text);
            boolean last = i == words.size() - 1;
            if (punctuation || last) {
                flush(segments, current, start, end);
            }
        }
        return segments;
    }

    private static void flush(List<MediaTranscript.Segment> out, StringBuilder current, long start, long end) {
        String sentence = current.toString().trim();
        if (!sentence.isEmpty()) {
            out.add(new MediaTranscript.Segment(start, Math.max(end, start), sentence));
        }
        current.setLength(0);
    }

    private static boolean isPunctuation(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        char c = s.trim().charAt(s.trim().length() - 1);
        return "。！？!?；;.".indexOf(c) >= 0;
    }

    private static String stringField(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        return m.find() ? unescape(m.group(1)) : null;
    }

    private static double numberField(String json, String key, double fallback) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)",
                Pattern.DOTALL).matcher(json);
        if (!m.find()) {
            return fallback;
        }
        try {
            return Double.parseDouble(m.group(1));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Vosk JSON 字符串转义还原（含 Unicode 码点转义） */
    private static String unescape(String raw) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c != '\\' || i + 1 >= raw.length()) {
                sb.append(c);
                continue;
            }
            char next = raw.charAt(++i);
            switch (next) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> {
                    if (i + 4 < raw.length()) {
                        try {
                            sb.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                            i += 4;
                        } catch (NumberFormatException e) {
                            sb.append(next);
                        }
                    } else {
                        sb.append(next);
                    }
                }
                default -> sb.append(next);
            }
        }
        return sb.toString();
    }

    private static class Word {
        private final String text;
        private final long start;
        private final long end;

        private Word(String text, long start, long end) {
            this.text = text;
            this.start = start;
            this.end = end;
        }
    }
}
