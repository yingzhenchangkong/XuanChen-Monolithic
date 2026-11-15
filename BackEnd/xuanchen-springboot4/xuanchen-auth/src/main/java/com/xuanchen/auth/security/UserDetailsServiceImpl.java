package com.xuanchen.auth.security;

import com.xuanchen.auth.auth.entity.Auth;
import com.xuanchen.auth.auth.service.IAuthService;
import com.xuanchen.common.cache.entity.AuthPrincipalVO;
import com.xuanchen.common.cache.service.AuthPrincipalCacheService;
import com.xuanchen.common.utils.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户详情服务实现类
 * 从数据库加载用户真实角色（ROLE_角色编码）与菜单权限标识（perms），并体现账号冻结状态。
 *
 * <p>JwtAuthenticationFilter 对每个带有效 token 的请求都会调用本方法，原先每次串行查库
 * 三次（账号 + 角色 + perms 多表联查）。现改为走 AuthPrincipalCacheService：
 * 缓存命中时零 SQL，未命中回源后写入最小鉴权 DTO（不含密码哈希）。
 * 账号/角色/菜单写操作会递增缓存域版本，撤权与冻结在下一次请求即生效。
 *
 * @author XuanChen
 * @date 2026-03-20
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {
    private final IAuthService authService;
    private final AuthPrincipalCacheService authPrincipalCacheService;

    /**
     * 占位凭证：本 UserDetails 只用于过滤器构造 SecurityContext，登录密码校验始终直查库，
     * 因此绝不把真实密码哈希放进缓存。Spring Security User 构造器要求 password 非 null。
     */
    private static final String CACHED_PRINCIPAL_PASSWORD = "";

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AuthPrincipalVO principal = authPrincipalCacheService.get(username, () -> loadPrincipal(username));
        if (principal == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        for (String roleCode : nullSafe(principal.getRoleCodes())) {
            if (StringUtil.isNotEmpty(roleCode)) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + roleCode.trim()));
            }
        }
        for (String perm : nullSafe(principal.getPerms())) {
            if (StringUtil.isNotEmpty(perm)) {
                authorities.add(new SimpleGrantedAuthority(perm.trim()));
            }
        }

        return new LoginUser(principal.getId(), principal.getUserName(), CACHED_PRINCIPAL_PASSWORD,
                principal.isEnabled(), principal.isPwdResetRequired(), authorities);
    }

    private AuthPrincipalVO loadPrincipal(String username) {
        Auth auth = authService.getByUserName(username);
        if (auth == null) {
            return null;
        }
        AuthPrincipalVO vo = new AuthPrincipalVO();
        vo.setId(auth.getId());
        vo.setUserName(auth.getUserName());
        vo.setStatus(auth.getStatus());
        vo.setPwdResetRequired(auth.getPwdResetRequired());
        vo.setRoleCodes(new ArrayList<>(nullSafe(authService.listRoleCodesByUserName(username))));
        vo.setPerms(new ArrayList<>(nullSafe(authService.listPermsByUserName(username))));
        return vo;
    }

    private List<String> nullSafe(List<String> source) {
        return source == null ? List.of() : source;
    }
}
