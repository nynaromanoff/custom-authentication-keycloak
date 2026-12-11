package com.exemplo.legacy;

import org.jboss.logging.Logger;
import org.keycloak.component.ComponentModel;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputUpdater;
import org.keycloak.credential.CredentialInputValidator;
import org.keycloak.models.GroupModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ModelException;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.credential.PasswordCredentialModel;
import org.keycloak.policy.PasswordPolicyManagerProvider;
import org.keycloak.policy.PolicyError;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;
import org.keycloak.storage.user.UserQueryProvider;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Faz o Keycloak enxergar os usuários da tabela {@code usuarios} do banco legado:
 * <ul>
 *   <li>busca por login / e-mail / id (login na tela do Keycloak);</li>
 *   <li>pesquisa (lista de usuários no Admin Console);</li>
 *   <li>valida a senha com BCrypt e faz rehash quando o custo aumenta;</li>
 *   <li>grava a nova senha no legado (reset de senha / "atualizar senha").</li>
 * </ul>
 */
public class LegacyUserStorageProvider implements UserStorageProvider,
        UserLookupProvider, UserQueryProvider,
        CredentialInputValidator, CredentialInputUpdater {

    private static final Logger LOG = Logger.getLogger(LegacyUserStorageProvider.class);

    private final KeycloakSession session;
    private final ComponentModel model;
    private final LegacyUserRepository repository;
    private final BcryptPasswordHasher hasher;

    public LegacyUserStorageProvider(KeycloakSession session, ComponentModel model,
                                     LegacyUserRepository repository, BcryptPasswordHasher hasher) {
        this.session = session;
        this.model = model;
        this.repository = repository;
        this.hasher = hasher;
    }

    // ------------------------------------------------------------------ lookup

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        return getUserByUsername(realm, StorageId.externalId(id));
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        return adapt(realm, repository.findByLogin(username));
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        return adapt(realm, repository.findByEmail(email));
    }

    private UserModel adapt(RealmModel realm, Optional<LegacyUser> user) {
        return user.map(u -> toModel(realm, u)).orElse(null);
    }

    private UserModel toModel(RealmModel realm, LegacyUser u) {
        return new LegacyUserAdapter(session, realm, model, u, () -> repository.findRoleNames(u.id()));
    }

    // ------------------------------------------------------------------ query

    @Override
    public Stream<UserModel> searchForUserStream(RealmModel realm, Map<String, String> params,
                                                 Integer firstResult, Integer maxResults) {
        String term = params.get(UserModel.SEARCH);
        if (term == null) term = params.get(UserModel.USERNAME);
        if (term == null) term = params.get(UserModel.EMAIL);
        if (term == null || term.equals("*")) term = "";
        term = term.replace("*", "").trim();

        int first = firstResult == null ? 0 : firstResult;
        int max = maxResults == null ? 100 : maxResults;
        return repository.search(term, first, max).stream().map(u -> toModel(realm, u));
    }

    @Override
    public int getUsersCount(RealmModel realm) {
        return repository.count();
    }

    @Override
    public Stream<UserModel> getGroupMembersStream(RealmModel realm, GroupModel group,
                                                   Integer firstResult, Integer maxResults) {
        return Stream.empty();   // grupos não existem no legado
    }

    @Override
    public Stream<UserModel> searchForUserByUserAttributeStream(RealmModel realm, String name, String value) {
        if (LegacyUserAdapter.ATTR_LEGACY_ID.equals(name)) {
            return Stream.empty();
        }
        if (UserModel.EMAIL.equals(name)) {
            return Stream.ofNullable(getUserByEmail(realm, value));
        }
        if (UserModel.USERNAME.equals(name)) {
            return Stream.ofNullable(getUserByUsername(realm, value));
        }
        return Stream.empty();
    }

    // ------------------------------------------------------------- credenciais

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return PasswordCredentialModel.TYPE.equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {
        return supportsCredentialType(credentialType)
                && repository.findPasswordHash(user.getUsername()).isPresent();
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {
        if (!supportsCredentialType(input.getType())) {
            return false;
        }
        Optional<String> stored = repository.findPasswordHash(user.getUsername());
        if (stored.isEmpty()) {
            return false;
        }
        String raw = input.getChallengeResponse();
        boolean ok = hasher.verify(raw, stored.get());

        if (ok && hasher.needsRehash(stored.get())) {
            LOG.infof("Atualizando hash BCrypt (custo antigo) do usuário %s", user.getUsername());
            repository.updatePasswordHash(user.getUsername(), hasher.hash(raw));
        }
        return ok;
    }

    @Override
    public boolean updateCredential(RealmModel realm, UserModel user, CredentialInput input) {
        if (!supportsCredentialType(input.getType())) {
            return false;
        }
        String raw = input.getChallengeResponse();

        // Mesma validação que o Keycloak faz para usuários locais (Realm settings > Policies)
        PolicyError error = session.getProvider(PasswordPolicyManagerProvider.class)
                .validate(realm, user, raw);
        if (error != null) {
            throw new ModelException(error.getMessage(), error.getParameters());
        }
        try {
            repository.updatePasswordHash(user.getUsername(), hasher.hash(raw));
        } catch (IllegalArgumentException e) {
            throw new ModelException("invalidPasswordMaxLengthMessage", 64);
        }
        LOG.infof("Senha do usuário %s atualizada no banco legado", user.getUsername());
        return true;
    }

    @Override
    public void disableCredentialType(RealmModel realm, UserModel user, String credentialType) {
        // não suportado: a senha do legado não é desabilitada pelo Keycloak
    }

    @Override
    public Stream<String> getDisableableCredentialTypesStream(RealmModel realm, UserModel user) {
        return Stream.empty();
    }

    @Override
    public void close() {
        // o pool de conexões é compartilhado (DataSourceRegistry), não fecha aqui
    }

}
