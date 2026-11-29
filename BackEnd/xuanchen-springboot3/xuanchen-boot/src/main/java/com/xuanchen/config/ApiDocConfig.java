package com.xuanchen.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.webmvc.ui.SwaggerIndexTransformer;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.util.StreamUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;

/**
 * API 文档（原生 Swagger UI + 自定义皮肤）配置。
 *
 * <p>皮肤注入：springdoc 自带的 indexPageTransformer 生成标准入口页（含 OAuth/文档 URL 等），
 * 该 Bean 上有 {@code @ConditionalOnMissingBean}，所以不能用同类型的 {@code @Primary} Bean
 * 去委托它（会让默认 Bean 不注册，反而注入不到，直接启动失败）。这里用 BeanPostProcessor
 * 在默认 Bean 初始化后包装，仅对 index.html 追加皮肤 CSS/JS 与中文汉化脚本引用：
 * 既保留 springdoc 默认转换，又无需改 webjar 静态资源；关闭 swagger 时该 Bean 不存在，
 * 也不影响启动。</p>
 *
 * <p>中文界面：Swagger UI 5.x 移除内置 i18n，static/api-doc-skin/i18n.js 用
 * MutationObserver 对渲染出的英文文案做精确替换（跳过示例数据），双端共用一份。</p>
 *
 * <p>鉴权调试：定义 XC-ACCESS-TOKEN 请求头安全方案（项目实际使用的自定义头，非 Bearer），
 * 前端登录 token 存在 sessionStorage.token，皮肤脚本 ui.js 会自动填入 Authorize。</p>
 */
@Configuration
public class ApiDocConfig {

    private static final String SKIN_CSS = "/api-doc-skin/ui.css";
    private static final String SKIN_JS = "/api-doc-skin/ui.js";
    private static final String I18N_JS = "/api-doc-skin/i18n.js";
    private static final String SECURITY_SCHEME = "xcAccessToken";
    private static final String TOKEN_HEADER = "XC-ACCESS-TOKEN";

    /**
     * 包装 springdoc 默认入口页转换器，追加皮肤资源引用（两版 Bean 名均为 indexPageTransformer）。
     */
    @Bean
    public BeanPostProcessor apiDocSkinPostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if (!"indexPageTransformer".equals(beanName)
                        || !(bean instanceof SwaggerIndexTransformer delegate)) {
                    return bean;
                }
                return (SwaggerIndexTransformer) (request, resource, chain) -> {
                    Resource transformed = delegate.transform(request, resource, chain);
                    if (transformed == null || !"index.html".equals(resource.getFilename())) {
                        return transformed;
                    }
                    String html;
                    try (var in = transformed.getInputStream()) {
                        html = StreamUtils.copyToString(in, StandardCharsets.UTF_8);
                    }
                    if (html.contains(SKIN_CSS)) {
                        return transformed; // 幂等：已注入过则直接返回
                    }
                    html = html.replace("</head>",
                            "<link rel=\"stylesheet\" type=\"text/css\" href=\"" + SKIN_CSS + "\" /></head>");
                    html = html.replace("</body>",
                            "<script src=\"" + I18N_JS + "\"></script>"
                                    + "<script src=\"" + SKIN_JS + "\"></script></body>");
                    byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
                    return new ByteArrayResource(bytes) {
                        @Override
                        public String getFilename() {
                            return "index.html";
                        }
                    };
                };
            }
        };
    }

    /**
     * 皮肤静态资源映射：项目全局关闭了 spring.web.resources.add-mappings（纯 API 服务，
     * 未命中请求走统一 404 JSON），classpath:/static/ 默认不映射，皮肤 CSS/JS 会 404。
     * 这里仅为 /api-doc-skin/** 单独注册资源处理器，不影响其余路径的 404 行为。
     */
    @Bean
    public WebMvcConfigurer apiDocSkinResourceHandler() {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/api-doc-skin/**")
                        .addResourceLocations("classpath:/static/api-doc-skin/");
            }
        };
    }

    /**
     * OpenAPI 元信息 + 鉴权方案：apiKey 类型的 XC-ACCESS-TOKEN 请求头，与项目 JWT 过滤器一致。
     */
    @Bean
    public OpenAPI xuanchenOpenAPI() {
        SecurityScheme scheme = new SecurityScheme()
                .name(TOKEN_HEADER)
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .description("登录令牌：浏览器 sessionStorage.token（与前端请求头一致）");
        return new OpenAPI()
                .info(new Info().title("萱晨管理系统 API").version("v1"))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME, scheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }
}
