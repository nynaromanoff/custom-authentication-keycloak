import { useState } from "react";
import { kcSanitize } from "keycloakify/lib/kcSanitize";
import type { PageProps } from "keycloakify/login/pages/PageProps";
import type { KcContext } from "../KcContext";
import type { I18n } from "../i18n";
import { PasswordInput } from "../PasswordInput";

/**
 * Tela de login (usuário + senha + botões Google/Microsoft).
 *
 * Também é usada no 1º login com Microsoft (fluxo "social-confirmar-senha"): o Keycloak
 * já sabe quem é o usuário do legado e só pede a senha para vincular as contas.
 *
 * Obrigatório manter: action={url.loginAction}, method="post" e os campos
 * name="username", name="password" e name="credentialId".
 */
export default function Login(props: PageProps<Extract<KcContext, { pageId: "login.ftl" }>, I18n>) {
    const { kcContext, i18n, doUseDefaultCss, Template, classes } = props;
    const { social, realm, url, usernameHidden, login, auth, registrationDisabled, messagesPerField } = kcContext;
    const { msg, msgStr } = i18n;

    const [isSubmitting, setIsSubmitting] = useState(false);

    const linkingAccount = registrationDisabled === true && !!login.username;

    // O cadastro é feito pelo customer-service (CPF, endereço...), não pelo Keycloak.
    // Com CADASTRO_URL definido, "Criar conta" leva para a página de cadastro do front.
    const cadastroUrl = kcContext.properties.CADASTRO_URL?.trim() ?? "";
    const registrationHref = cadastroUrl !== "" ? cadastroUrl : url.registrationUrl;
    const showRegistration =
        !linkingAccount && realm.password && (cadastroUrl !== "" || (realm.registrationAllowed && !registrationDisabled));
    const hasCredentialError = messagesPerField.existsError("username", "password");

    const usernameLabel = !realm.loginWithEmailAllowed
        ? msg("username")
        : !realm.registrationEmailAsUsername
          ? msg("usernameOrEmail")
          : msg("email");

    return (
        <Template
            kcContext={kcContext}
            i18n={i18n}
            doUseDefaultCss={doUseDefaultCss}
            classes={classes}
            displayMessage={!hasCredentialError}
            headerNode={
                linkingAccount ? (
                    msg("linkAccountTitle")
                ) : (
                    <>
                        {msg("loginAccountTitle")}
                        <p className="subtitle">{msg("loginSubtitle")}</p>
                    </>
                )
            }
            displayInfo={showRegistration}
            infoNode={
                <>
                    {msg("noAccount")}{" "}
                    <a className="link" href={registrationHref}>
                        {msg("doRegister")}
                    </a>
                </>
            }
            socialProvidersNode={
                realm.password &&
                !linkingAccount &&
                social?.providers !== undefined &&
                social.providers.length > 0 && (
                    <div className="social">
                        <div className="divider">
                            <span>{msg("socialDivider")}</span>
                        </div>
                        {social.providers.map(p => (
                            <a key={p.alias} id={`social-${p.alias}`} className="btn btn-social btn-block" href={p.loginUrl}>
                                <span className={`social-icon social-icon-${p.providerId}`} aria-hidden="true" />
                                <span>{msgStr("socialContinueWith", p.displayName || p.alias)}</span>
                            </a>
                        ))}
                    </div>
                )
            }
        >
            {realm.password && (
                <form
                    id="kc-form-login"
                    className="kc-form"
                    action={url.loginAction}
                    method="post"
                    noValidate
                    onSubmit={() => {
                        setIsSubmitting(true);
                        return true;
                    }}
                >
                    {!usernameHidden && (
                        <div className="form-group">
                            <label htmlFor="username" className="form-label">
                                {usernameLabel}
                            </label>
                            <input
                                id="username"
                                name="username"
                                type="text"
                                className="form-input"
                                defaultValue={login.username ?? ""}
                                readOnly={linkingAccount}
                                autoFocus={!linkingAccount}
                                autoComplete="username"
                                dir="ltr"
                                placeholder={msgStr("usernamePlaceholder")}
                                aria-invalid={hasCredentialError}
                            />
                        </div>
                    )}

                    <div className="form-group">
                        <label htmlFor="password" className="form-label">
                            {msg("password")}
                        </label>
                        <PasswordInput
                            i18n={i18n}
                            id="password"
                            name="password"
                            autoFocus={linkingAccount}
                            autoComplete="current-password"
                            placeholder="••••••••"
                            aria-invalid={hasCredentialError}
                        />
                        {hasCredentialError && (
                            <span
                                id="input-error"
                                className="field-error"
                                aria-live="polite"
                                dangerouslySetInnerHTML={{
                                    __html: kcSanitize(messagesPerField.getFirstError("username", "password"))
                                }}
                            />
                        )}
                    </div>

                    <div className="form-row">
                        {realm.rememberMe && !usernameHidden && !linkingAccount ? (
                            <label className="checkbox">
                                <input id="rememberMe" name="rememberMe" type="checkbox" defaultChecked={!!login.rememberMe} />
                                {msg("rememberMe")}
                            </label>
                        ) : (
                            <span />
                        )}
                        {realm.resetPasswordAllowed && (
                            <a className="link" href={url.loginResetCredentialsUrl}>
                                {msg("doForgotPassword")}
                            </a>
                        )}
                    </div>

                    <input type="hidden" id="id-hidden-input" name="credentialId" value={auth.selectedCredential} />
                    <button className="btn btn-primary btn-block" name="login" id="kc-login" type="submit" disabled={isSubmitting}>
                        {msgStr(linkingAccount ? "doLinkAccount" : "doLogIn")}
                    </button>
                </form>
            )}
        </Template>
    );
}
