package com.xuanchen.ai.ocr;

/**
 * OCR 引擎抽象：知识库图片/扫描件文本识别。
 * <p>当前实现 {@link RapidOcrEngine}（RapidOcr-Java，PaddleOCR PP-OCRv4 模型
 * ONNX 化 + onnxruntime 进程内 JNI 推理）。未来若叠加多模态大模型复核，
 * 可新增实现类按置信度路由，调用方无感。</p>
 *
 * @author XuanChen
 * @date 2026-11-22
 */
public interface XcOcrEngine {

    /**
     * 识别图片中的文本。
     *
     * @param imageBytes 图片字节流（png/jpg/bmp 等常见格式）
     * @param fileName   原始文件名（用于推断扩展名，供引擎落临时文件）
     * @return 识别出的全部文本（按阅读顺序行拼接）；未识别出任何文本返回空串
     * @throws Exception 引擎初始化或推理失败
     */
    String recognize(byte[] imageBytes, String fileName) throws Exception;
}
