import { Suspense, lazy } from "react";
import type { ClassKey } from "keycloakify/login";
import DefaultPage from "keycloakify/login/DefaultPage";
import type { KcContext } from "./KcContext";
import { useI18n } from "./i18n";
import Template from "./Template";

const UserProfileFormFields = lazy(() => import("keycloakify/login/UserProfileFormFields"));
const Login = lazy(() => import("./pages/Login"));

/**
 * Escolhe o componente de cada página do Keycloak.
 * - login.ftl: página própria (pages/Login.tsx).
 * - demais (esqueci a senha, nova senha, erro, info...): páginas padrão do Keycloakify
 *   dentro do NOSSO Template e com o NOSSO CSS (doUseDefaultCss = false + classes abaixo).
 */
export default function KcPage(props: { kcContext: KcContext }) {
    const { kcContext } = props;
    const { i18n } = useI18n({ kcContext });

    return (
        <Suspense>
            {(() => {
                switch (kcContext.pageId) {
                    case "login.ftl":
                        return <Login kcContext={kcContext} i18n={i18n} classes={classes} Template={Template} doUseDefaultCss={false} />;
                    default:
                        return (
                            <DefaultPage
                                kcContext={kcContext}
                                i18n={i18n}
                                classes={classes}
                                Template={Template}
                                doUseDefaultCss={false}
                                UserProfileFormFields={UserProfileFormFields}
                                doMakeUserConfirmPassword={true}
                            />
                        );
                }
            })()}
        </Suspense>
    );
}

/** Classes CSS usadas pelas páginas padrão, mapeadas para o nosso login.css. */
const classes = {
    kcFormClass: "kc-form",
    kcFormGroupClass: "form-group",
    kcLabelWrapperClass: "",
    kcLabelClass: "form-label",
    kcInputWrapperClass: "",
    kcInputClass: "form-input",
    kcInputGroup: "input-group",
    kcInputErrorMessageClass: "field-error",
    kcInputHelperTextBeforeClass: "field-help",
    kcInputHelperTextAfterClass: "field-help",
    kcFormSettingClass: "form-settings",
    kcFormOptionsClass: "form-options",
    kcFormOptionsWrapperClass: "form-options",
    kcFormButtonsClass: "form-buttons",
    kcButtonClass: "btn",
    kcButtonPrimaryClass: "btn-primary",
    kcButtonDefaultClass: "btn-secondary",
    kcButtonBlockClass: "btn-block",
    kcButtonLargeClass: "",
    kcCheckboxInputClass: "checkbox-input",
    kcFormPasswordVisibilityButtonClass: "password-toggle",
    kcFormPasswordVisibilityIconShow: "icon-eye",
    kcFormPasswordVisibilityIconHide: "icon-eye-off"
} satisfies { [key in ClassKey]?: string };
