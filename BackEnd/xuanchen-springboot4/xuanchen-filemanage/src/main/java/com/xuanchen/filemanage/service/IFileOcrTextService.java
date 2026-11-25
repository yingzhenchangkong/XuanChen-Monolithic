package com.xuanchen.filemanage.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xuanchen.filemanage.entity.FileOcrText;

/**
 * Service接口-->文件 OCR 识别文本
 *
 * @author XuanChen
 * @date 2026-11-23
 */
public interface IFileOcrTextService extends IService<FileOcrText> {

    /** 标记识别中（幂等：已 done 的不再回退，返回是否接受本次识别） */
    boolean start(String fileId, String fileName, String username);

    /** 强制重新识别：无论当前状态都重置为 processing（用于「重新识别」按钮） */
    boolean restart(String fileId, String fileName, String username);

    /** 识别成功回写（仅 status=processing 时写入，防并发旧结果覆盖） */
    void success(String fileId, String ocrText);

    /** 识别失败回写（仅 status=processing 时写入） */
    void fail(String fileId, String errorMsg);

    /** 内部读取：供 ai 模块复用已识别文本，无记录/未完成返回 null */
    String textOf(String fileId);
}
