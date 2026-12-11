import { useEffect, useRef, useState } from "react";
import { kcSanitize } from "keycloakify/lib/kcSanitize";
import type { TemplateProps } from "keycloakify/login/TemplateProps";
import { useSetClassName } from "keycloakify/tools/useSetClassName";
import { useInitialize } from "keycloakify/login/Template.useInitialize";
import type { I18n } from "./i18n";
import type { KcContext } from "./KcContext";
import logoUrl from "../assets/logo.svg";
import "./login.css";

/**
 * Layout de TODAS as páginas de login (login, esqueci a senha, nova senha, erro, info...):
 * painel da marca à esquerda + card do formulário à direita.
 */
export default function Template(props: TemplateProps<KcContext, I18n>) {
    const {
        displayInfo = false,
        displayMessage = true,
        displayRequiredFields = false,
        headerNode,
        socialProvidersNode = null,
        infoNode = null,
        documentTitle,
        bodyClassName,
        kcContext,
        i18n,
        doUseDefaultCss,
        children
    } = props;

    const { msg, msgStr } = i18n;
    const { realm, auth, url, message, isAppInitiatedAction } = kcContext;
    const realmName = realm.displayName || realm.name;

    useEffect(() => {
        document.title = documentTitle ?? msgStr("loginTitle", realmName);
    }, []);

    useSetClassName({ qualifiedName: "html", className: undefined });
    useSetClassName({ qualifiedName: "body", className: bodyClassName ?? "kc-body" });

    // Scripts padrão do Keycloak (ex.: detectar login feito em outra aba)
    const { isReadyToRender } = useInitialize({ kcContext, doUseDefaultCss });

    if (!isReadyToRender) {
        return null;
    }

    const showAttemptedUsername = auth !== undefined && auth.showUsername && !auth.showResetCredentials;

    return (
        <div className="page">
            <aside className="brand">
                <div className="brand-content">
                    <img className="brand-logo" src={logoUrl} alt="" />
                    <h2 className="brand-name">{realmName}</h2>
                    <p className="brand-tagline">{msg("brandTagline")}</p>
                </div>
                <p className="brand-footer">{msg("brandFooter")}</p>
            </aside>

            <main className="content">
                <div className="card">
                    <LocaleSwitcher i18n={i18n} />

                    <header className="card-header">
                        <img className="card-logo" src={logoUrl} alt={realmName} />
                        {!showAttemptedUsername ? (
                            <h1 id="kc-page-title">{headerNode}</h1>
                        ) : (
                            <div id="kc-username" className="attempted-user">
                                <span id="kc-attempted-username">{auth.attemptedUsername}</span>
                                <a id="reset-login" href={url.loginRestartFlowUrl}>
                                    {msg("restartLoginTooltip")}
                                </a>
                            </div>
                        )}
                        {displayRequiredFields && (
                            <p className="required-hint">
                                <span className="required">*</span> {msg("requiredFields")}
                            </p>
                        )}
                    </header>

                    {/* Ações iniciadas pela aplicação não mostram avisos de "precisa completar a ação" */}
                    {displayMessage && message !== undefined && (message.type !== "warning" || !isAppInitiatedAction) && (
                        <div className={`alert alert-${message.type}`} role="alert">
                            <span className="alert-text" dangerouslySetInnerHTML={{ __html: kcSanitize(message.summary) }} />
                        </div>
                    )}

                    {children}

                    {auth !== undefined && auth.showTryAnotherWayLink && (
                        <form id="kc-select-try-another-way-form" action={url.loginAction} method="post">
                            <input type="hidden" name="tryAnotherWay" value="on" />
                            <a
                                href="#"
                                className="link"
                                id="try-another-way"
                                onClick={event => {
                                    event.preventDefault();
                                    document.forms["kc-select-try-another-way-form" as never].requestSubmit();
                                }}
                            >
                                {msg("doTryAnotherWay")}
                            </a>
                        </form>
                    )}

                    {socialProvidersNode}

                    {displayInfo && (
                        <div id="kc-info" className="info-area">
                            {infoNode}
                        </div>
                    )}
                </div>
            </main>
        </div>
    );
}

/** Nomes exibidos no seletor de idioma (os padrões do Keycloakify são abreviados, ex.: "Brasil"). */
const LANGUAGE_LABELS: Record<string, string> = {
    "pt-BR": "Português (Brasil)",
    en: "English",
    es: "Español"
};

function LocaleSwitcher(props: { i18n: I18n }) {
    const { currentLanguage, enabledLanguages, msgStr } = props.i18n;
    const [isOpen, setIsOpen] = useState(false);
    const ref = useRef<HTMLDivElement>(null);

    useEffect(() => {
        const close = (e: MouseEvent) => {
            if (ref.current && !ref.current.contains(e.target as Node)) setIsOpen(false);
        };
        document.addEventListener("click", close);
        return () => document.removeEventListener("click", close);
    }, []);

    if (enabledLanguages.length <= 1) {
        return null;
    }

    return (
        <div id="kc-locale" className="locale" ref={ref}>
            <button
                type="button"
                id="kc-current-locale-link"
                className="locale-button"
                aria-label={msgStr("languages")}
                aria-haspopup="true"
                aria-expanded={isOpen}
                aria-controls="language-switch1"
                onClick={() => setIsOpen(o => !o)}
            >
                {LANGUAGE_LABELS[currentLanguage.languageTag] ?? currentLanguage.label}
            </button>
            <ul role="menu" id="language-switch1" className="locale-menu" aria-labelledby="kc-current-locale-link">
                {enabledLanguages.map(({ languageTag, label, href }) => (
                    <li key={languageTag} role="none">
                        <a role="menuitem" className="locale-item" href={href}>
                            {LANGUAGE_LABELS[languageTag] ?? label}
                        </a>
                    </li>
                ))}
            </ul>
        </div>
    );
}
