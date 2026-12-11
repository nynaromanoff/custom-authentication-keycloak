<#--
  Layout de TODAS as páginas de login do tema (login, esqueci a senha, nova senha,
  erro, info, sessão expirada...). Cada página preenche as seções:
  "header", "form", "info", "socialProviders" e "show-username".
-->
<#import "footer.ftl" as loginFooter>
<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
<!DOCTYPE html>
<html lang="${lang}">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="noindex, nofollow">
    <title>${msg("loginTitle", (realm.displayName!realm.name))}</title>
    <link rel="icon" href="${url.resourcesPath}/img/logo.svg" type="image/svg+xml">
    <#if properties.styles?has_content>
        <#list properties.styles?split(' ') as style>
            <link href="${url.resourcesPath}/${style}" rel="stylesheet">
        </#list>
    </#if>
    <script type="importmap">
        { "imports": { "rfc4648": "${url.resourcesCommonPath}/vendor/rfc4648/rfc4648.js" } }
    </script>
    <script src="${url.resourcesPath}/js/menu-button-links.js" type="module"></script>
    <#if scripts??>
        <#list scripts as script>
            <script src="${script}" type="text/javascript"></script>
        </#list>
    </#if>
    <#-- Detecta login feito em outra aba e recarrega (funcionalidade padrão do Keycloak) -->
    <script type="module">
        <#outputformat "JavaScript">
        import { startSessionPolling } from ${(url.resourcesPath + "/js/authChecker.js")?c};
        startSessionPolling(${url.ssoLoginInOtherTabsUrl?c});
        </#outputformat>
    </script>
    <#if authenticationSession??>
        <script type="module">
            <#outputformat "JavaScript">
            import { checkAuthSession } from ${(url.resourcesPath + "/js/authChecker.js")?c};
            checkAuthSession(${authenticationSession.authSessionIdHash?c});
            </#outputformat>
        </script>
    </#if>
</head>

<body class="page ${bodyClass}" data-page-id="login-${pageId}">

<aside class="brand">
    <div class="brand-content">
        <img class="brand-logo" src="${url.resourcesPath}/img/logo.svg" alt="">
        <h2 class="brand-name">${realm.displayName!realm.name}</h2>
        <p class="brand-tagline">${msg("brandTagline")}</p>
    </div>
    <p class="brand-footer">${msg("brandFooter")}</p>
</aside>

<main class="content">
    <div class="card">

        <#if realm.internationalizationEnabled && locale.supported?size gt 1>
            <div id="kc-locale" class="locale">
                <div id="kc-locale-dropdown" class="menu-button-links">
                    <button id="kc-current-locale-link" class="locale-button" aria-label="${msg("languages")}"
                            aria-haspopup="true" aria-expanded="false" aria-controls="language-switch1">${locale.current}</button>
                    <ul role="menu" tabindex="-1" aria-labelledby="kc-current-locale-link" id="language-switch1" class="locale-menu">
                        <#assign i = 1>
                        <#list locale.supported as l>
                            <li role="none"><a role="menuitem" id="language-${i}" class="locale-item" href="${l.url}">${l.label}</a></li>
                            <#assign i++>
                        </#list>
                    </ul>
                </div>
            </div>
        </#if>

        <header class="card-header">
            <img class="card-logo" src="${url.resourcesPath}/img/logo.svg" alt="${realm.displayName!realm.name}">
            <#if !(auth?has_content && auth.showUsername() && !auth.showResetCredentials())>
                <h1 id="kc-page-title"><#nested "header"></h1>
            <#else>
                <#nested "show-username">
                <div id="kc-username" class="attempted-user">
                    <span id="kc-attempted-username">${auth.attemptedUsername}</span>
                    <a id="reset-login" href="${url.loginRestartFlowUrl}">${msg("restartLoginTooltip")}</a>
                </div>
            </#if>
            <#if displayRequiredFields>
                <p class="required-hint"><span class="required">*</span> ${msg("requiredFields")}</p>
            </#if>
        </header>

        <#-- Ações iniciadas pela aplicação não mostram avisos de "precisa completar a ação" -->
        <#if displayMessage && message?has_content && (message.type != 'warning' || !isAppInitiatedAction??)>
            <div class="alert alert-${message.type}" role="alert">
                <span class="alert-text">${kcSanitize(message.summary)?no_esc}</span>
            </div>
        </#if>

        <#nested "form">

        <#if auth?has_content && auth.showTryAnotherWayLink()>
            <form id="kc-select-try-another-way-form" action="${url.loginAction}" method="post">
                <input type="hidden" name="tryAnotherWay" value="on"/>
                <a href="#" class="link" id="try-another-way"
                   onclick="document.forms['kc-select-try-another-way-form'].requestSubmit();return false;">${msg("doTryAnotherWay")}</a>
            </form>
        </#if>

        <#nested "socialProviders">

        <#if displayInfo>
            <div id="kc-info" class="info-area">
                <#nested "info">
            </div>
        </#if>

        <@loginFooter.content/>
    </div>
</main>
</body>
</html>
</#macro>
