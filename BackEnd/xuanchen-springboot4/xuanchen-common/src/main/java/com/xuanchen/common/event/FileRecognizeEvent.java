package com.xuanchen.common.event;

import org.springframework.context.ApplicationEvent;

/**
 * 文件识别事件：文件中心上传成功后发布，由 ai 模块监听做 OCR 与可选的知识库入库。
 *
 * <p>依赖方向：filemanage 发事件 → common 承载事件 → ai 监听。filemanage 不依赖 ai，
 * 避免反向依赖；ai 未启用时事件无人监听，文件照常上传，仅无识别文本。</p>
 *
 * @author XuanChen
 * @date 2026-11-23
 */
public class FileRecognizeEvent extends ApplicationEvent {

    /** 识别模式：file=仅文件中心；fileAndKb=同时入知识库 */
    private final String mode;

    /** 目标知识库 id（仅 fileAndKb 模式必填） */
    private final String kbId;

    /** 上传人登录名 */
    private final String username;

    /** 文件名（冗余给监听器，免一次查询） */
    private final String fileName;

    /** 发布时（HTTP 线程）算好的 admin 标志：异步线程无 SecurityContext/Shiro 上下文，必须随事件传递 */
    private final boolean admin;

    public FileRecognizeEvent(Object source, String fileId, String mode, String kbId,
                              String username, String fileName, boolean admin) {
        super(fileId);
        this.mode = mode;
        this.kbId = kbId;
        this.username = username;
        this.fileName = fileName;
        this.admin = admin;
    }

    /** 事件源即 file_info.id */
    public String getFileId() {
        return (String) getSource();
    }

    public String getMode() {
        return mode;
    }

    public String getKbId() {
        return kbId;
    }

    public String getUsername() {
        return username;
    }

    public String getFileName() {
        return fileName;
    }

    public boolean isAdmin() {
        return admin;
    }
}
