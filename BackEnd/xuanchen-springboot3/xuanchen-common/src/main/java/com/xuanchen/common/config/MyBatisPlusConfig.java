package com.xuanchen.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.xuanchen.common.db.DbVendorProvider;
import org.apache.ibatis.mapping.DatabaseIdProvider;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Mybatis Plus 配置类
 * <p>
 * 多数据库适配：分页方言默认不写死 DbType，由 MP 按实际 JDBC URL 自动识别
 * （3.5.17 支持 mysql / postgresql / dm / kingbase 等）；需要强制指定时把
 * xuanchen.db.auto-detect-pagination 设为 false，由 DbVendorProvider 提供 DbType。
 * DatabaseIdProvider 返回统一厂商标识，供 Mapper XML 的 _databaseId 分支使用。
 *
 * @author XuanChen
 * @date 2025-03-05
 */
@MapperScan("com.xuanchen.**.mapper")
@Configuration
public class MyBatisPlusConfig {
    /**
     * 添加分页插件
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(DbVendorProvider dbVendorProvider) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        DbType dbType = dbVendorProvider.mpDbType();
        PaginationInnerInterceptor paginationInnerInterceptor = dbType == null
                ? new PaginationInnerInterceptor()
                : new PaginationInnerInterceptor(dbType);
        //单页条数硬上限：防止前端传入超大 pageSize 把整表拖出（超过 100 自动截断为 100）
        paginationInnerInterceptor.setMaxLimit(100L);
        interceptor.addInnerInterceptor(paginationInnerInterceptor);//如果配置多个插件,切记分页最后添加
        return interceptor;
    }

    /**
     * 直接用主库方言上下文，避免依赖各驱动 getDatabaseProductName() 的字符串差异
     */
    @Bean
    public DatabaseIdProvider databaseIdProvider(DbVendorProvider dbVendorProvider) {
        return (DataSource dataSource) -> dbVendorProvider.vendor().key();
    }
}
