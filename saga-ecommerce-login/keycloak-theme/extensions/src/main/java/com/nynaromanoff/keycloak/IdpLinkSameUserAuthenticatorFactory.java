package com.nynaromanoff.keycloak;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public class IdpLinkSameUserAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID = "saga-idp-link-same-user";
    private static final IdpLinkSameUserAuthenticator SINGLETON = new IdpLinkSameUserAuthenticator();

    @Override public String getId() { return PROVIDER_ID; }
    @Override public String getDisplayType() { return "Garantir vínculo com o usuário do e-mail"; }
    @Override public String getHelpText() {
        return "Após a confirmação de senha no 1º login social, exige que o usuário autenticado "
                + "seja o mesmo encontrado pelo e-mail da conta social.";
    }
    @Override public String getReferenceCategory() { return null; }
    @Override public boolean isConfigurable() { return false; }
    @Override public boolean isUserSetupAllowed() { return false; }
    @Override public Requirement[] getRequirementChoices() { return new Requirement[]{Requirement.REQUIRED}; }
    @Override public List<ProviderConfigProperty> getConfigProperties() { return List.of(); }
    @Override public Authenticator create(KeycloakSession session) { return SINGLETON; }
    @Override public void init(Config.Scope config) { }
    @Override public void postInit(KeycloakSessionFactory factory) { }
    @Override public void close() { }
}
