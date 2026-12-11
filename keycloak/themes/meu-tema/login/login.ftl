<#--
  Tela de login (usuário + senha). É o HTML que o usuário vê primeiro.
  Obrigatório manter: action="${url.loginAction}", method="post",
  campos name="username", name="password" e name="credentialId".
-->
<#import "template.ftl" as layout>
<#import "passkeys.ftl" as passkeys>
<#-- 1º login com Microsoft (fluxo social-confirmar-senha): o Keycloak já sabe quem é o
     usuário do legado e só pede a senha para vincular as contas. -->
<#assign linkingAccount = registrationDisabled?? && (login.username!'')?has_content>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('username','password')
                            displayInfo=realm.password && realm.registrationAllowed && !registrationDisabled??; section>
    <#if section = "header">
        <#if linkingAccount>
            ${msg("linkAccountTitle")}
        <#else>
            ${msg("loginAccountTitle")}
            <p class="subtitle">${msg("loginSubtitle")}</p>
        </#if>

    <#elseif section = "form">
        <#if realm.password>
            <form id="kc-form-login" class="kc-form" onsubmit="login.disabled = true; return true;"
                  action="${url.loginAction}" method="post" novalidate>

                <#if !usernameHidden??>
                    <div class="form-group">
                        <label for="username" class="form-label">
                            <#if !realm.loginWithEmailAllowed>${msg("username")}<#elseif !realm.registrationEmailAsUsername>${msg("usernameOrEmail")}<#else>${msg("email")}</#if>
                        </label>
                        <input id="username" name="username" type="text" class="form-input"
                               value="${(login.username!'')}" <#if linkingAccount>readonly<#else>autofocus</#if> autocomplete="username" dir="ltr"
                               placeholder="${msg("usernamePlaceholder")}"
                               aria-invalid="<#if messagesPerField.existsError('username','password')>true</#if>">
                    </div>
                </#if>

                <div class="form-group">
                    <label for="password" class="form-label">${msg("password")}</label>
                    <div class="input-group" dir="ltr">
                        <input id="password" name="password" type="password" class="form-input"
                               <#if linkingAccount>autofocus</#if> autocomplete="current-password" placeholder="••••••••"
                               aria-invalid="<#if messagesPerField.existsError('username','password')>true</#if>">
                        <button class="password-toggle" type="button" aria-label="${msg("showPassword")}"
                                aria-controls="password" data-password-toggle
                                data-icon-show="icon-eye" data-icon-hide="icon-eye-off"
                                data-label-show="${msg('showPassword')}" data-label-hide="${msg('hidePassword')}">
                            <i class="icon-eye" aria-hidden="true"></i>
                        </button>
                    </div>
                    <#if messagesPerField.existsError('username','password')>
                        <span id="input-error" class="field-error" aria-live="polite">
                            ${kcSanitize(messagesPerField.getFirstError('username','password'))?no_esc}
                        </span>
                    </#if>
                </div>

                <div class="form-row">
                    <#if realm.rememberMe && !usernameHidden?? && !linkingAccount>
                        <label class="checkbox">
                            <input id="rememberMe" name="rememberMe" type="checkbox" <#if login.rememberMe??>checked</#if>>
                            ${msg("rememberMe")}
                        </label>
                    <#else>
                        <span></span>
                    </#if>
                    <#if realm.resetPasswordAllowed>
                        <a class="link" href="${url.loginResetCredentialsUrl}">${msg("doForgotPassword")}</a>
                    </#if>
                </div>

                <input type="hidden" id="id-hidden-input" name="credentialId"
                       <#if auth.selectedCredential?has_content>value="${auth.selectedCredential}"</#if>>
                <button class="btn btn-primary btn-block" name="login" id="kc-login" type="submit">${msg(linkingAccount?then("doLinkAccount", "doLogIn"))}</button>
            </form>
        </#if>
        <@passkeys.conditionalUIData />
        <script type="module" src="${url.resourcesPath}/js/passwordVisibility.js"></script>

    <#elseif section = "info">
        <#if realm.password && realm.registrationAllowed && !registrationDisabled??>
            ${msg("noAccount")} <a class="link" href="${url.registrationUrl}">${msg("doRegister")}</a>
        </#if>

    <#elseif section = "socialProviders">
        <#if realm.password && social?? && social.providers?has_content && !linkingAccount>
            <div class="social">
                <div class="divider"><span>${msg("socialDivider")}</span></div>
                <#list social.providers as p>
                    <a id="social-${p.alias}" class="btn btn-social btn-block" href="${p.loginUrl}" data-once-link>
                        <span class="social-icon social-icon-${p.providerId}" aria-hidden="true"></span>
                        <span>${msg("socialContinueWith", p.displayName!p.alias)}</span>
                    </a>
                </#list>
            </div>
        </#if>
    </#if>
</@layout.registrationLayout>
