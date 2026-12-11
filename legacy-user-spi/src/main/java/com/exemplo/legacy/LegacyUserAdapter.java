package com.exemplo.legacy;

import org.keycloak.component.ComponentModel;
import org.keycloak.credential.UserCredentialManager;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.SubjectCredentialManager;
import org.keycloak.models.UserModel;
import org.keycloak.storage.ReadOnlyException;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Representa um usuário do banco legado dentro do Keycloak.
 *
 * <ul>
 *   <li><b>Vêm do legado (somente leitura):</b> login, e-mail, nome, sobrenome, ativo, perfis.</li>
 *   <li><b>Senha:</b> validada/gravada no legado pelo {@link LegacyUserStorageProvider}.</li>
 *   <li><b>Ficam no banco do Keycloak</b> ("federated storage"): required actions
 *       (ex.: atualizar senha), idioma escolhido, grupos, roles extras e atributos
 *       que não existem no legado.</li>
 * </ul>
 *
 * <p>O id no Keycloak fica {@code f:<id-do-componente>:<login>}.</p>
 */
public class LegacyUserAdapter extends AbstractUserAdapterFederatedStorage {

    public static final String ATTR_LEGACY_ID = "legacyId";

    private final LegacyUser user;
    private final Supplier<List<String>> legacyRoleNames;

    public LegacyUserAdapter(KeycloakSession session, RealmModel realm, ComponentModel model,
                             LegacyUser user, Supplier<List<String>> legacyRoleNames) {
        super(session, realm, model);
        this.user = user;
        this.legacyRoleNames = legacyRoleNames;
    }

    // ------------------------------------------------ campos vindos do legado

    @Override public String getUsername()      { return user.login(); }
    @Override public String getEmail()         { return user.email(); }
    @Override public String getFirstName()     { return user.nome(); }
    @Override public String getLastName()      { return user.sobrenome(); }
    @Override public boolean isEnabled()       { return user.ativo(); }
    @Override public boolean isEmailVerified() { return true; }

    private Map<String, String> legacyAttributes() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(UserModel.USERNAME, user.login());
        m.put(UserModel.EMAIL, user.email());
        m.put(UserModel.FIRST_NAME, user.nome());
        m.put(UserModel.LAST_NAME, user.sobrenome());
        m.put(ATTR_LEGACY_ID, String.valueOf(user.id()));
        return m;
    }

    /** Atributos do federated storage + campos do legado (o legado prevalece). */
    @Override
    public Map<String, List<String>> getAttributes() {
        Map<String, List<String>> attrs = new LinkedHashMap<>(super.getAttributes());
        legacyAttributes().forEach((k, v) -> {
            if (v != null) attrs.put(k, List.of(v));
            else attrs.remove(k);
        });
        return attrs;
    }

    @Override
    public Stream<String> getAttributeStream(String name) {
        Map<String, String> legacy = legacyAttributes();
        if (legacy.containsKey(name)) {
            return Stream.ofNullable(legacy.get(name));
        }
        return super.getAttributeStream(name);
    }

    @Override
    public String getFirstAttribute(String name) {
        Map<String, String> legacy = legacyAttributes();
        return legacy.containsKey(name) ? legacy.get(name) : super.getFirstAttribute(name);
    }

    // ------------------------- campos do legado não podem ser alterados aqui

    @Override public void setUsername(String v)       { readOnly(UserModel.USERNAME, user.login(), v); }
    @Override public void setEmail(String v)          { readOnly(UserModel.EMAIL, user.email(), v); }
    @Override public void setFirstName(String v)      { readOnly(UserModel.FIRST_NAME, user.nome(), v); }
    @Override public void setLastName(String v)       { readOnly(UserModel.LAST_NAME, user.sobrenome(), v); }
    @Override public void setEnabled(boolean v)       { readOnly("enabled", user.ativo(), v); }
    @Override public void setEmailVerified(boolean v) { /* sempre verificado: ignora */ }

    @Override
    public void setSingleAttribute(String name, String value) {
        if (legacyAttributes().containsKey(name)) {
            readOnly(name, legacyAttributes().get(name), value);
        } else {
            super.setSingleAttribute(name, value);
        }
    }

    @Override
    public void setAttribute(String name, List<String> values) {
        if (legacyAttributes().containsKey(name)) {
            String v = values == null || values.isEmpty() ? null : values.get(0);
            readOnly(name, legacyAttributes().get(name), v);
        } else {
            super.setAttribute(name, values);
        }
    }

    @Override
    public void removeAttribute(String name) {
        if (!legacyAttributes().containsKey(name)) {
            super.removeAttribute(name);
        }
    }

    /** Ignora "alterações" sem mudança (o Admin Console reenvia tudo); bloqueia as reais. */
    private static void readOnly(String field, Object current, Object requested) {
        if (!Objects.equals(current, requested)) {
            throw new ReadOnlyException("O campo '" + field + "' vem do banco legado e não pode ser alterado no Keycloak");
        }
    }

    // ----------------------------------------------------------------- roles

    /** Perfis da tabela usuario_perfis viram realm roles de mesmo nome. */
    @Override
    protected Set<RoleModel> getRoleMappingsInternal() {
        return legacyRoleNames.get().stream()
                .map(realm::getRole)        // ignora perfis sem role correspondente no realm
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @Override
    public SubjectCredentialManager credentialManager() {
        return new UserCredentialManager(session, realm, this);
    }
}
