package com.exemplo.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Test
    void homeEhPublica() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Entrar com a conta da empresa")));
    }

    @Test
    void paginaProtegidaRedirecionaParaKeycloak() throws Exception {
        mvc.perform(get("/perfil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/oauth2/authorization/keycloak"));
    }

    @Test
    void inicioDoLoginUsaPkce() throws Exception {
        mvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString(
                        "http://localhost:8080/realms/meu-realm/protocol/openid-connect/auth")))
                .andExpect(header().string("Location", containsString("code_challenge_method=S256")));
    }

    @Test
    void usuarioComumNaoAcessaAdmin() throws Exception {
        mvc.perform(get("/admin").with(oidcLogin()
                        .authorities(new SimpleGrantedAuthority("ROLE_USUARIO"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAcessaAdmin() throws Exception {
        mvc.perform(get("/admin").with(oidcLogin()
                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void perfilMostraUsuario() throws Exception {
        mvc.perform(get("/perfil").with(oidcLogin()
                        .idToken(t -> t.claim("preferred_username", "maria").claim("legacy_id", "1"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("maria")));
    }

    @Autowired
    GrantedAuthoritiesMapper mapper;

    @Test
    void mapeiaClaimRolesParaAuthorities() {
        var idToken = OidcIdToken.withTokenValue("t")
                .subject("maria").claim("roles", List.of("ADMIN", "USUARIO")).build();
        var names = mapper.mapAuthorities(List.of(new OidcUserAuthority(idToken))).stream()
                .map(GrantedAuthority::getAuthority).toList();
        assertTrue(names.contains("ROLE_ADMIN"));
        assertTrue(names.contains("ROLE_USUARIO"));
    }

    @Test
    void logoutRedirecionaParaEndSessionDoKeycloak() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(oidcLogin()))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString(
                        "http://localhost:8080/realms/meu-realm/protocol/openid-connect/logout?id_token_hint=")));
    }
}
