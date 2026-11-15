package com.xuanchen.ai.kb.dto;

import lombok.Data;

import java.util.List;

/**
 * DTO-->AI知识库批量（重新）解析：换模型/调参后全量重建向量。
 *
 * @author XuanChen
 * @date 2026-11-02
 */
@Data
public class AiDocReparseDTO {

    /** 待重新解析的文档 id 列表 */
    private List<String> ids;
}
