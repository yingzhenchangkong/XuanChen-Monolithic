package com.xuanchen.filemanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xuanchen.filemanage.entity.FileFolder;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Mapper-->文件中心文件夹
 *
 * <p>自定义 SQL 统一放在同包 {@code mapper/xml/FileFolderMapper.xml}。</p>
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Repository
public interface FileFolderMapper extends BaseMapper<FileFolder> {

    /**
     * 递归收集某文件夹的全部后代id（含自身；仅沿 del_flag=0 的有效节点向下递归）。
     */
    List<String> listDescendantIds(@Param("id") String id, @Param("username") String username);
}
