package com.xuanchen.auth.config;

import com.xuanchen.auth.security.JwtAccessDeniedHandler;
import com.xuanchen.auth.security.JwtAuthenticationEntryPoint;
import com.xuanchen.auth.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;

import java.util.Arrays;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * 安全配置类
 *
 * @author XuanChen
 * @date 2026-03-20
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 允许跨域访问的来源（精确 Origin，逗号分隔），由 application-dev/prod.yml 或环境变量
     * XUANCHEN_CORS_ALLOWED_ORIGINS 提供。allowCredentials=true 时禁止使用 "*"，
     * 未配置任何来源则跨域请求一律不返回 CORS 头（fail-closed，同源/curl 不受影响）。
     */
    @Value("${xuanchen.cors.allowed-origins:}")
    private String allowedOrigins;

    /**
     * 密码编码器已迁至 {@link PasswordConfig}：避免业务层 PasswordCodec 经
     * PasswordEncoder 回指持有过滤器的 SecurityConfig 而形成 Bean 构造循环
     */

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // 启用 CORS
                //禁用 Spring Security 默认的 logout
                .logout((logout -> logout.disable()))
                // 配置权限规则
                .authorizeHttpRequests(authorize -> authorize
                        //ASYNC/ERROR 分发不再重复鉴权：SSE 流式接口（POST /ai/chat）在初始 REQUEST
                        //分发时已完成认证并开始推流，流结束时 Tomcat 以 ASYNC 类型二次分发，此时
                        //SecurityContext 已随初始请求清理，若再鉴权会 Access Denied，且响应已提交
                        //无法转发错误页，导致级联报错刷屏（SecurityContext 丢失≠未认证请求，无安全洞）
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        //公开接口
                        .requestMatchers("/login").permitAll()
                        //自助注册（接口内部做滑块验证+IP限流+邮箱/用户名查重）
                        .requestMatchers("/register").permitAll()
                        //找回密码三步公开接口：发送邮箱验证码/校验验证码换令牌/凭令牌重置
                        //（发信强制滑块+IP频控，重置凭一次性令牌，均不暴露账号是否存在）
                        .requestMatchers("/password/**").permitAll()
                        //刷新令牌：凭 httpOnly Cookie 中的刷新令牌签发新访问令牌，无需认证
                        .requestMatchers("/auth/refresh").permitAll()
                        //验证码接口
                        .requestMatchers("/captcha/**").permitAll()
                        //系统配置（登录页按key读取公开配置项）
                        .requestMatchers("/system/config/getConfigKeyValue").permitAll()
                        //头像/图片静态资源：浏览器 <img src> 无法携带自定义鉴权头，仅放行 GET 预览/下载；
                        //上传(POST)仍需认证。路径穿越已由 FileSecurityUtil 规范化 containment 校验拦截，
                        //新文件名为服务端随机 UUID，不能通过猜测枚举
                        .requestMatchers(HttpMethod.GET, "/filemanage/static/**").permitAll()
                        //文件共享公开访问：shareNo 为 32 位随机 UUID 不可枚举，可选提取码，
                        //撤销/过期/源文件删除即时失效，下载为现签预签名 URL（详见 FileShareServiceImpl）
                        .requestMatchers("/share/**").permitAll()
                        //数据接口服务公开分发器：/open/api/{code}，接口级鉴权由
                        //api.api_key（X-Api-Key 头/apiKey 参数）自行控制，未配置密钥即内部免鉴权
                        .requestMatchers("/open/api/**").permitAll()
                        //边缘网关上报：/open/ingest/{taskId}，任务级密钥由 X-Ingest-Key 常时比较校验
                        .requestMatchers("/open/ingest/**").permitAll()
                        //ONLYOFFICE 协同编辑：文档下发（短时效签名令牌）与保存回调（回调体验签）
                        .requestMatchers("/office/download").permitAll()
                        .requestMatchers("/office/callback").permitAll()
                        //AI 健康探针：仅返回组件可达状态，不涉及业务数据，供运维监控/前端状态点
                        .requestMatchers("/ai/health").permitAll()
                        //WebSocket
                        .requestMatchers("/ws").permitAll()
                        //API 文档：页面/皮肤/配置是纯静态资源与 UI 元信息，必须匿名可访问。
                        //否则浏览器直接打开 /api-docs-ui 时无法携带 XC-ACCESS-TOKEN 自定义头，
                        //连页面都打不开，更无法在 Authorize 里填 token；真正的接口定义
                        ///v3/api-docs 仍在下方限管理员，Authorize 后请求才会带上 token
                        .requestMatchers(
                                "/api-docs-ui",
                                "/api-docs-ui/**",
                                "/swagger-ui/**",
                                "/api-doc-skin/**",
                                "/v3/api-docs/swagger-config",
                                // 接口定义也匿名放行：否则文档加载失败时 UI 不会渲染 Authorize 按钮，
                                // 用户没有地方填 token，形成死锁。生产请设 SWAGGER_ENABLED=false 关闭文档
                                "/v3/api-docs/**"
                        ).permitAll()
                        //管理类URL前缀：仅管理员角色可访问（方法级 @PreAuthorize 之外的第二道防线）
                        .requestMatchers(
                                "/monitor/**",
                                "/auth/log/login/**",   //登录日志（迁入 auth）
                                "/auth/onlineUser/**",  //在线用户（迁入 auth）
                                // AI 管理接口（前缀从 /monitor/ai 迁入 /ai）；/ai/quota/mine、
                                // /ai/prompt/options 及用户侧 /ai/session/** 是普通用户接口，只列管理侧路径
                                // （管理端会话接口已迁至 /ai/session/admin/**）
                                "/ai/audit/**",
                                "/ai/websearch-audit/**",  //联网搜索审计（admin 只读）
                                "/ai/config/**",
                                "/ai/feedback/**",
                                "/ai/metric/**",
                                "/ai/session/admin/**",
                                "/ai/quota/list",
                                "/ai/quota/stats",
                                "/ai/quota/config",
                                "/ai/quota/rule/**",
                                "/ai/prompt/list",
                                "/ai/prompt/save",
                                "/ai/prompt/delete",
                                "/ai/prompt/changeStatus",
                                "/ai/prompt/setDefault",
                                "/api/log/**",         //接口调用日志（api 模块）
                                "/generator/record/**",   //代码生成记录（generator 模块）
                                //代码生成器（数据源/表管理/代码生成）：与三个 Controller 类级
                                // @PreAuthorize("hasRole('admin')") 形成双层鉴权
                                "/tool/**",
                                "/codeGenerator/**",
                                "/system/role/**",
                                "/masterdata/dept/**",
                                "/masterdata/post/**",
                                "/system/accountrole/**",
                                "/masterdata/persondept/**",
                                "/masterdata/personpost/**",
                                "/system/rolemenu/**",
                                "/system/job/**"
                        ).hasRole("admin")
                        //其他请求需要认证
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler)
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                );

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        //仅允许显式配置的精确来源（开发/生产各自配置，禁止 "*" + credentials 组合）
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        if (!origins.isEmpty()) {
            config.setAllowedOrigins(origins);
        }

        // 允许所有请求头
        config.addAllowedHeader("*");

        // 允许所有请求方法
        config.addAllowedMethod("*");

        // 允许携带凭证（XC-ACCESS-TOKEN 走自定义头，保留以兼容未来 Cookie 场景）
        config.setAllowCredentials(true);

        // 预检请求缓存时间（秒）
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return source;
    }
}
