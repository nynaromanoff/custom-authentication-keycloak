package com.exemplo.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.authority.mapping.GrantedAuthoritiesMapper;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.oidc.user.OidcUserAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Inicia o login direto no Keycloak (sem a página de login padrão do Spring). */
    public static final String LOGIN_URL = "/oauth2/authorization/keycloak";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            OAuth2AuthorizationRequestResolver pkceResolver,
                                            KeycloakLogoutSuccessHandler logoutSuccessHandler,
                                            GrantedAuthoritiesMapper keycloakRolesMapper) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/css/**", "/favicon.ico", "/error",
                                "/acesso-negado", "/actuator/health").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth
                        .loginPage(LOGIN_URL)
                        .authorizationEndpoint(a -> a.authorizationRequestResolver(pkceResolver))
                        .userInfoEndpoint(u -> u.userAuthoritiesMapper(keycloakRolesMapper))
                        .defaultSuccessUrl("/perfil"))
                .logout(logout -> logout
                        .logoutUrl("/logout")                         // POST /logout (com CSRF)
                        .logoutSuccessHandler(logoutSuccessHandler))  // encerra a sessão no Keycloak também
                .exceptionHandling(ex -> ex.accessDeniedPage("/acesso-negado"))
                .build();
    }

    /** PKCE (S256) também para client confidencial: o realm exige isso. */
    @Bean
    OAuth2AuthorizationRequestResolver pkceResolver(ClientRegistrationRepository repo) {
        var resolver = new DefaultOAuth2AuthorizationRequestResolver(repo, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return resolver;
    }

    /**
     * Valida o ID token: assinatura (JWKS), audiência, expiração e o emissor ("iss"),
     * que precisa ser a URL pública do realm.
     */
    @Bean
    JwtDecoderFactory<ClientRegistration> idTokenDecoderFactory(KeycloakProperties keycloak) {
        var factory = new OidcIdTokenDecoderFactory();
        factory.setJwtValidatorFactory(registration -> new DelegatingOAuth2TokenValidator<>(
                new OidcIdTokenValidator(registration),
                new JwtIssuerValidator(keycloak.issuer())));
        return factory;
    }

    /**
     * Converte o claim "roles" do ID token (perfis do banco legado, via realm roles)
     * em authorities do Spring: ADMIN -> ROLE_ADMIN.
     */
    @Bean
    GrantedAuthoritiesMapper keycloakRolesMapper() {
        return authorities -> {
            Set<GrantedAuthority> mapped = new HashSet<>(authorities);
            for (GrantedAuthority authority : authorities) {
                if (authority instanceof OidcUserAuthority oidc) {
                    Object roles = oidc.getIdToken().getClaims().get("roles");
                    if (roles instanceof Collection<?> list) {
                        list.forEach(r -> mapped.add(new SimpleGrantedAuthority("ROLE_" + r)));
                    }
                }
            }
            return List.copyOf(mapped);
        };
    }
}
