package com.xuanchen.ai.kb.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.ai.kb.entity.AiKbCollaborator;
import org.apache.ibatis.annotations.Mapper;

/**
 * Mapper接口-->AI知识库协作成员（纯 BaseMapper，无自定义 SQL）
 *
 * @author XuanChen
 * @date 2026-11-21
 */
@Mapper
public interface AiKbCollaboratorMapper extends BaseMapper<AiKbCollaborator> {
}
