package com.xuanchen.common.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 业务元数据缓存统一失效切面。
 *
 * <p>拦截所有 Controller 的「写」方法，在方法成功返回后（事务提交后）递增相关缓存域的
 * 版本号。这样 60+ 个写端点无需逐个埋点，也不会遗漏回收站、导入、批量操作等边缘入口；
 * 新增写端点只要落在已登记的 Controller 包下即自动生效。
 *
 * <p>只处理结果成功返回的情况：方法抛异常时不注册回调，事务回滚也不会 bump 版本。
 * 读端点（GET）与未登记的包（登录、字典、文件、审批运行态）直接放行，不产生额外 Redis 调用。
 *
 * <p>注意：字典 sys:dict:* 使用独立的写后重建机制，不在此登记。
 *
 * @author XuanChen
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class CacheInvalidationAspect {

    private final CacheSupport cacheSupport;

    @Pointcut("execution(* com.xuanchen..controller..*.*(..))")
    public void controllerMethods() {
    }

    @Around("controllerMethods()")
    public Object invalidateAfterWrite(ProceedingJoinPoint joinPoint) throws Throwable {
        Object result = joinPoint.proceed();
        try {
            if (!(joinPoint.getSignature() instanceof MethodSignature signature)) {
                return result;
            }
            Method method = signature.getMethod();
            Class<?> targetClass = joinPoint.getTarget() == null ? null : joinPoint.getTarget().getClass();
            if (targetClass != null) {
                method = AopUtils.getMostSpecificMethod(method, targetClass);
            }
            if (!isWrite(method)) {
                return result;
            }
            List<String> domains = domainsOf(signature.getDeclaringTypeName().toLowerCase(Locale.ROOT));
            if (domains.isEmpty()) {
                return result;
            }
            cacheSupport.afterCommit(() -> domains.forEach(cacheSupport::bump));
        } catch (Exception e) {
            log.warn("[CACHE] 失效切面处理失败，已忽略", e);
        }
        return result;
    }

    private boolean isWrite(Method method) {
        if (AnnotatedElementUtils.hasAnnotation(method, PostMapping.class)
                || AnnotatedElementUtils.hasAnnotation(method, PutMapping.class)
                || AnnotatedElementUtils.hasAnnotation(method, DeleteMapping.class)) {
            return true;
        }
        RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
        if (mapping == null) {
            return false;
        }
        RequestMethod[] methods = mapping.method();
        if (methods == null || methods.length == 0) {
            return false;
        }
        return Arrays.stream(methods).anyMatch(m -> m == RequestMethod.POST
                || m == RequestMethod.PUT || m == RequestMethod.DELETE || m == RequestMethod.PATCH);
    }

    /**
     * 类名关键字 -> 缓存域。用 contains 而非精确匹配，保证 SysAccountRoleController
     * 之类派生控制器也自动纳入。
     */
    private List<String> domainsOf(String type) {
        List<String> domains = new ArrayList<>();
        add(domains, type, "sysconfig", CacheDomains.CONFIG);
        if (containsAny(type, "sysaccount", "sysrole", "sysmenu")) {
            domains.add(CacheDomains.AUTH);
            domains.add(CacheDomains.MENU);
        }
        add(domains, type, "mddept|mdpost|mdperson", CacheDomains.MD);
        add(domains, type, "bpmdefinition", CacheDomains.BPM);
        add(domains, type, "sysnotice", CacheDomains.NOTICE);
        add(domains, type, "systodo", CacheDomains.TODO);
        add(domains, type, "onlinedoc", CacheDomains.COLLAB);
        add(domains, type, "visscreen|visdataset", CacheDomains.SCREEN);
        add(domains, type, "rptreport|rpttemplate|rptdataset", CacheDomains.REPORT);
        return domains;
    }

    private void add(List<String> domains, String type, String keywords, String domain) {
        if (Arrays.stream(keywords.split("\\|")).anyMatch(type::contains) && !domains.contains(domain)) {
            domains.add(domain);
        }
    }

    private boolean containsAny(String type, String... keywords) {
        return Arrays.stream(keywords).anyMatch(type::contains);
    }
}
