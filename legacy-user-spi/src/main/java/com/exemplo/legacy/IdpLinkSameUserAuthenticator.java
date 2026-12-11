package com.exemplo.legacy;

import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.authenticators.broker.AbstractIdpAuthenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

/**
 * Usado no 1º login social com confirmação de senha (fluxo "social-confirmar-senha").
 *
 * <p>O passo padrão "Username Password Form for identity provider reauthentication"
 * aceita qualquer usuário/senha válidos: alterando o formulário, seria possível vincular
 * a conta social a OUTRO usuário do legado. Este passo garante que o usuário que digitou
 * a senha é o mesmo encontrado pelo e-mail da conta social.</p>
 */
public class IdpLinkSameUserAuthenticator implements Authenticator {

    private static final Logger LOG = Logger.getLogger(IdpLinkSameUserAuthenticator.class);

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        UserModel expected = AbstractIdpAuthenticator.getExistingUser(
                context.getSession(), context.getRealm(), context.getAuthenticationSession());
        UserModel authenticated = context.getUser();

        if (expected != null && authenticated != null && expected.getId().equals(authenticated.getId())) {
            context.success();
            return;
        }

        LOG.warnf("Vínculo social recusado: esperado %s, autenticado %s",
                expected == null ? null : expected.getUsername(),
                authenticated == null ? null : authenticated.getUsername());
        context.getEvent().user(authenticated).error("idp_link_user_mismatch");
        Response page = context.form()
                .setError("linkWrongUserMessage")
                .createErrorPage(Response.Status.BAD_REQUEST);
        context.failureChallenge(AuthenticationFlowError.INVALID_USER, page);
    }

    @Override public void action(AuthenticationFlowContext context) { authenticate(context); }
    @Override public boolean requiresUser() { return false; }
    @Override public boolean configuredFor(KeycloakSession s, RealmModel r, UserModel u) { return true; }
    @Override public void setRequiredActions(KeycloakSession s, RealmModel r, UserModel u) { }
    @Override public void close() { }
}
