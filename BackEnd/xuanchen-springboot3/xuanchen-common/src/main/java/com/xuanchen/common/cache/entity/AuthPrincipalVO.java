package com.xuanchen.common.cache.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 最小鉴权主体缓存 DTO。
 *
 * <p><b>绝不包含 password / salt</b>：本对象只用于过滤器构造 SecurityContext 或 Shiro
 * 授权信息，登录时的密码校验始终直查数据库。把凭证哈希写进 Redis 会扩大泄露面。
 *
 * @author XuanChen
 */
@Data
public class AuthPrincipalVO implements Serializable {
    private String id;
    private String userName;
    /** 1 正常 / 2 冻结 */
    private Integer status;
    /** 1 要求下次登录改密 / 0 否 */
    private Integer pwdResetRequired;
    /** 角色编码（不含 ROLE_ 前缀） */
    private List<String> roleCodes = new ArrayList<>();
    /** 菜单权限标识，如 system:user:list */
    private List<String> perms = new ArrayList<>();

    public boolean isEnabled() {
        return status != null && status == 1;
    }

    public boolean isPwdResetRequired() {
        return Integer.valueOf(1).equals(pwdResetRequired);
    }
}
