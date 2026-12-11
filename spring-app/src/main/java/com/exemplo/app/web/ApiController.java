package com.exemplo.app.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class ApiController {

    /** Dados do usuário logado em JSON. */
    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal OidcUser user, Authentication auth) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("login", user.getPreferredUsername());
        body.put("nome", user.getFullName());
        body.put("email", user.getEmail());
        body.put("legacyId", user.getClaimAsString("legacy_id"));
        body.put("authorities", auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).sorted().toList());
        return body;
    }
}
