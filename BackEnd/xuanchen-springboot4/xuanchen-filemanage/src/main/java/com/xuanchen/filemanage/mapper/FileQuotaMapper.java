package com.xuanchen.filemanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.filemanage.entity.FileQuota;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * Mapper-->文件中心用户配额
 *
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/FileQuotaMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Repository
public interface FileQuotaMapper extends BaseMapper<FileQuota> {

    /**
     * 配额用量总览：出现在 file_info 或 file_quota 中的用户，
     * quotaBytes=-1 表示未单独设置（使用系统默认配额）。仅 admin 配额管理页使用。
     */
    List<Map<String, Object>> listQuotaUsage();
}
