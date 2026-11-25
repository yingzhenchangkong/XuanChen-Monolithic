package com.xuanchen.common.guard;

import com.xuanchen.common.service.IAuthServiceCommon;
import com.xuanchen.common.utils.IPUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 防护类注解（幂等/限流）的身份解析器。
 *
 * <p>用户名解析与 MybatisInterceptor 同款：ObjectProvider 延迟获取 IAuthServiceCommon，
 * 避免容器早期形成启动环；用户名不可得时回退到来源 IP，避免匿名请求共用同一身份。
 * sb3 经 ObjectProvider 延迟获取 IAuthServiceCommon.getCurrentUserName()（Shiro 栈），
 * sb4 直接读 SecurityContextHolder（Spring Security 栈）；两端仅用户名来源不同，
 * resolve()/currentIp() 逻辑一致，本类据此屏蔽鉴权栈差异。
 *
 * @author XuanChen
 * @date 2026-11-12
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuardIdentityResolver {

    private final ObjectProvider<IAuthServiceCommon> authServiceCommonProvider;

    /**
     * 按维度解析身份标识：USER=用户名（空则回退 IP）；IP=来源 IP（无请求上下文返回 "unknown"）
     */
    public String resolve(GuardScope scope) {
        if (scope == GuardScope.IP) {
            return currentIp();
        }
        String username = currentUserName();
        if (username != null && !username.isBlank()) {
            return username;
        }
        // 未登录 / 登录态解析失败：回退 IP，保证幂等键仍能区分来源
        return currentIp();
    }

    public String currentUserName() {
        try {
            IAuthServiceCommon service = authServiceCommonProvider.getIfAvailable();
            if (service == null) {
                return "";
            }
            return service.getCurrentUserName();
        } catch (Exception e) {
            log.debug("防护注解获取登录用户失败", e);
            return "";
        }
    }

    public String currentIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return "unknown";
            }
            HttpServletRequest request = attrs.getRequest();
            return IPUtil.getClientIpAddress(request);
        } catch (Exception e) {
            log.debug("防护注解获取来源IP失败", e);
            return "unknown";
        }
    }
}
