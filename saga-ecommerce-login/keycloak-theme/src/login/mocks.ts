/**
 * Dados falsos para desenvolver a tela com `npm run dev` SEM subir o Keycloak.
 * Abra http://localhost:5173/?page=<pagina>&cenario=<cenario>
 *   page:    login.ftl (padrão), login-reset-password.ftl, login-update-password.ftl,
 *            error.ftl, info.ftl, login-page-expired.ftl ...
 *   cenario: (só para login.ftl) erro | vincular | inativo
 */
import { createGetKcContextMock } from "keycloakify/login/KcContext";
import type { KcContext, KcContextExtension, KcContextExtensionPerPage } from "./KcContext";
import { themeNames, kcEnvDefaults } from "../kc.gen";

const kcContextExtension: KcContextExtension = {
    themeName: themeNames[0],
    properties: { ...kcEnvDefaults, CADASTRO_URL: "http://localhost:5173/cadastro" }
};
const kcContextExtensionPerPage: KcContextExtensionPerPage = {};

export const { getKcContextMock } = createGetKcContextMock({
    kcContextExtension,
    kcContextExtensionPerPage,
    overrides: {
        realm: { displayName: "Saga E-commerce", internationalizationEnabled: true },
        locale: { currentLanguageTag: "pt-BR" }
    },
    overridesPerPage: {
        "login.ftl": {
            realm: { rememberMe: true, resetPasswordAllowed: true, registrationAllowed: false, registrationEmailAsUsername: true, password: true },
            social: {
                providers: [
                    { alias: "google", displayName: "Google", providerId: "google", loginUrl: "#google" },
                    { alias: "microsoft", displayName: "Microsoft (Outlook)", providerId: "microsoft", loginUrl: "#microsoft" }
                ]
            }
        }
    }
});

export function getMockFromUrl(): KcContext {
    const params = new URLSearchParams(window.location.search);
    const pageId = (params.get("page") ?? "login.ftl") as KcContext["pageId"];
    const cenario = params.get("cenario");

    if (pageId === "login.ftl") {
        switch (cenario) {
            case "erro":
                return getKcContextMock({
                    pageId,
                    overrides: {
                        login: { username: "maria" },
                        messagesPerField: {
                            existsError: (...fields: string[]) => fields.includes("username") || fields.includes("password"),
                            getFirstError: () => "Usuário ou senha incorretos."
                        }
                    }
                });
            case "vincular":
                return getKcContextMock({
                    pageId,
                    overrides: {
                        registrationDisabled: true,
                        login: { username: "joao" },
                        message: {
                            type: "info",
                            summary:
                                "Primeiro acesso com Microsoft (Outlook): confirme sua senha atual para vincular as contas. Nas próximas vezes não será preciso."
                        }
                    }
                });
            case "inativo":
                return getKcContextMock({
                    pageId,
                    overrides: { message: { type: "error", summary: "Sua conta está desativada. Procure o suporte de TI." } }
                });
        }
    }
    return getKcContextMock({ pageId: pageId as "login.ftl" });
}
