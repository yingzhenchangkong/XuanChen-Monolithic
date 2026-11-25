package com.xuanchen.ai.kb.controller;

import com.xuanchen.ai.kb.rag.AiSearchService;
import com.xuanchen.ai.kb.service.IAiKbService;
import com.xuanchen.common.entity.Result;
import com.xuanchen.common.service.IAuthServiceCommon;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 控制器-->AI向量检索测试（知识库调参用；P2 问答链路服务端复用 AiSearchService）
 *
 * @author XuanChen
 * @date 2026-10-29
 */
@RestController
@RequestMapping("/ai/kb")
public class AiSearchController {

    @Autowired
    private AiSearchService searchService;
    @Autowired
    private IAiKbService kbService;
    @Autowired
    private IAuthServiceCommon authServiceCommon;

    /**
     * 检索测试：返回 topK 命中块与相似度分数
     * <p>越权防护：客户端传入的 kbIds 必须过可见性过滤，私有库不可被检索测试页指定命中。</p>
     */
    @PostMapping("/search")
    public Result<List<Map<String, Object>>> search(@RequestBody SearchDTO dto, HttpServletRequest request) {
        if (dto.getQuery() == null || dto.getQuery().isBlank()) {
            return Result.badRequest("检索内容不能为空！");
        }
        boolean explicit = dto.getKbIds() != null && !dto.getKbIds().isEmpty();
        // 与 chat 链路同口径：指定的 kbIds 先过滤越权；全被过滤时返回空集，不退回全库。
        // 未指定范围时也不做物理全库检索——退化为「当前用户可见知识库」全量（防私有库越权命中）
        String userName = authServiceCommon.getUserNameByToken(request.getHeader("XC-ACCESS-TOKEN"));
        List<String> scope = kbService.resolveAccessibleKbIds(dto.getKbIds(), userName, isAdmin());
        if (scope.isEmpty() && !explicit) {
            scope = kbService.listAccessibleKbIds(userName, isAdmin());
        }
        boolean restrict = true;
        return Result.success(searchService.search(dto.getQuery(), scope, restrict));
    }

    /**
     * 检索测试入参
     */
    public static class SearchDTO {
        private String query;
        private List<String> kbIds;

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }

        public List<String> getKbIds() {
            return kbIds;
        }

        public void setKbIds(List<String> kbIds) {
            this.kbIds = kbIds;
        }
    }

    // sb4 鉴权走 Spring Security：与 sb3 Shiro hasRole("admin") 同构
    private static boolean isAdmin() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_admin".equals(a.getAuthority()));
    }
}
