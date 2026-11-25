package com.xuanchen.ai.ocr;

import com.benjaminwan.ocrlibrary.OcrResult;
import io.github.mymonstercat.Model;
import io.github.mymonstercat.ocr.InferenceEngine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * OCR 引擎实现：RapidOcr-Java（纯 Java）。
 * <p>PaddleOCR PP-OCRv4 模型 ONNX 化 + RapidOcr JNI 库（内嵌 onnxruntime）进程内推理，
 * 替代原 Tesseract 外部进程方案——不再依赖系统安装 Tesseract / Docker 包装脚本，
 * Windows / Linux x86_64 native 库随 jar 双平台捆绑（见 xuanchen-ai/pom.xml 注释）。</p>
 * <p>
 * 引擎懒加载：首次 recognize 时才解压 JNI 库并加载 ~27MB 模型包（数秒），后续复用；
 * JNI 引擎非线程安全，recognize 串行化（知识库解析异步线程池并发调用时排队执行，
 * 单页 CPU 推理约 200~500ms，串行不构成瓶颈）。
 *
 * @author XuanChen
 * @date 2026-11-22
 */
@Slf4j
@Component
public class RapidOcrEngine implements XcOcrEngine {

    /**
     * 引擎单例（懒加载 + 双重检查锁；模型/字典经 rapidocr-onnx-models 从 classpath 解压到临时目录）
     */
    private volatile InferenceEngine engine;

    @Override
    public synchronized String recognize(byte[] imageBytes, String fileName) throws Exception {
        InferenceEngine eng = getEngine();
        String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.')) : ".png";
        Path tmp = null;
        try {
            // 引擎 API 只收图片路径（runOcr(String)），复用原 Tesseract 方案的临时文件模式
            tmp = Files.createTempFile("xc-ocr-", ext);
            Files.write(tmp, imageBytes);
            OcrResult result = eng.runOcr(tmp.toAbsolutePath().toString());
            String text = result == null ? "" : result.getStrRes().trim();
            log.debug("OCR 完成 file={} blocks={} textLen={}", fileName,
                    result == null ? 0 : result.getTextBlocks().size(), text.length());
            return text;
        } finally {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (Exception ignored) {
                    // 临时文件清理失败不影响识别结果
                }
            }
        }
    }

    /**
     * 双重检查锁懒加载引擎（v4 为 RapidOcr-Java 官方推荐首选，识别精度优于 v3）。
     * 注意：JNI 库与模型的实际加载在 runOcr() 内部的 loadFileIfNeeded 完成，
     * getInstance 仅构造实例——此处不可调用任何 native 方法（如 getVersion）。
     */
    private InferenceEngine getEngine() {
        InferenceEngine eng = engine;
        if (eng == null) {
            synchronized (this) {
                if (engine == null) {
                    log.info("[OCR] 懒加载 RapidOcr PP-OCRv4 ONNX 引擎（JNI 库与模型在首次识别时解压加载）");
                    engine = InferenceEngine.getInstance(Model.ONNX_PPOCR_V4);
                }
                eng = engine;
            }
        }
        return eng;
    }
}
