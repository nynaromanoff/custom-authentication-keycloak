package com.exemplo.app.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Após o logout local, redireciona para o end_session do Keycloak (RP-initiated logout),
 * que encerra a sessão SSO e volta para a home do app.
 */
@Component
public class KeycloakLogoutSuccessHandler implements LogoutSuccessHandler {

    private final KeycloakProperties keycloak;

    public KeycloakLogoutSuccessHandler(KeycloakProperties keycloak) {
        this.keycloak = keycloak;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response,
                                Authentication authentication) throws IOException {
        String appHome = UriComponentsBuilder.fromHttpUrl(request.getRequestURL().toString())
                .replacePath(request.getContextPath() + "/").replaceQuery(null).build().toUriString();

        if (authentication != null && authentication.getPrincipal() instanceof OidcUser user) {
            String url = UriComponentsBuilder.fromHttpUrl(keycloak.endSessionEndpoint())
                    .queryParam("id_token_hint", user.getIdToken().getTokenValue())
                    .queryParam("post_logout_redirect_uri", appHome)
                    .encode().build().toUriString();
            response.sendRedirect(url);
        } else {
            response.sendRedirect(appHome);
        }
    }
}
