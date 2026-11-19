package com.xuanchen.filemanage.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xuanchen.filemanage.entity.FileInfo;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Mapper-->文件元数据
 *
 * <p>注意：FileInfo.delFlag 带 @TableLogic，MP 自动追加 del_flag=0 过滤；
 * 回收站/引用计数等必须看到已删行的场景一律走同包 mapper/xml/FileInfoMapper.xml 中的自定义 SQL。</p>
 *
 * @author XuanChen
 * @date 2026-10-25
 */
@Repository
public interface FileInfoMapper extends BaseMapper<FileInfo> {

    /** 按主键查询（不过滤逻辑删除，供回收站恢复/彻底删除使用） */
    FileInfo selectByIdIgnoreDeleted(@Param("id") String id);

    /** 回收站分页（仅逻辑删记录，按删除时间倒序；username 为空时查全部——admin 视角） */
    IPage<FileInfo> pageRecycle(Page<FileInfo> page, @Param("username") String username,
                                @Param("keyword") String keyword);

    /** 回收站超期记录（定时清理批次，每批最多 200 条） */
    List<FileInfo> listRecycleExpired(@Param("deadline") LocalDateTime deadline);

    /** 物理删除（彻底删除，不受逻辑删影响） */
    int deleteByIdPhysical(@Param("id") String id);

    /**
     * 回收站恢复（必须自定义 SQL：lambdaUpdate 会被 @TableLogic 追加 del_flag=0
     * 条件而永远匹配不到回收站中的行）。folderId 传 null 表示回落根目录。
     */
    int restoreById(@Param("id") String id, @Param("folderId") String folderId);

    /**
     * 同一存储对象的其余引用数（含回收站中的记录，任何 del_flag）。
     * 秒传去重后多个元数据可能指向同一 objectKey，仅当引用数为 0 才允许删存储对象。
     */
    long countReferrer(@Param("bucket") String bucket, @Param("objectKey") String objectKey,
                       @Param("excludeId") String excludeId);

    /** 用户有效文件总字节数（配额校验/用量统计） */
    long sumUsedBytes(@Param("username") String username);
}
