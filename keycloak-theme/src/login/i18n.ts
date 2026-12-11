import { i18nBuilder } from "keycloakify/login";
import type { ThemeName } from "../kc.gen";

/**
 * Textos do tema. Estas chaves também vão para os messages_*.properties do .jar,
 * então valem para mensagens geradas pelo servidor (ex.: erro de senha, vínculo social).
 * @see https://docs.keycloakify.dev/features/i18n
 */
const { useI18n, ofTypeI18n } = i18nBuilder
    .withThemeName<ThemeName>()
    .withCustomTranslations({
        "pt-BR": {
            brandTagline: "Acesse todos os sistemas da empresa com um único login.",
            brandFooter: "© Minha Empresa · Uso restrito a colaboradores",
            loginAccountTitle: "Bem-vindo de volta",
            loginSubtitle: "Entre com seu usuário ou e-mail corporativo.",
            usernamePlaceholder: "seu.usuario ou nome@empresa.com",
            doLogIn: "Entrar",
            doForgotPassword: "Esqueci minha senha",
            rememberMe: "Manter conectado",
            invalidUserMessage: "Usuário ou senha incorretos.",
            accountDisabledMessage: "Sua conta está desativada. Procure o suporte de TI.",
            emailForgotTitle: "Recuperar senha",
            emailInstruction: "Informe seu usuário ou e-mail. Enviaremos um link para você criar uma nova senha.",
            updatePasswordTitle: "Crie uma nova senha",
            restartLoginTooltip: "Trocar usuário",
            socialDivider: "ou",
            socialContinueWith: "Continuar com {0}",
            federatedIdentityUnavailableMessage:
                "Não encontramos um usuário cadastrado com o e-mail desta conta. Entre com usuário e senha ou peça acesso ao suporte de TI.",
            federatedIdentityConfirmReauthenticateMessage:
                "Primeiro acesso com {0}: confirme sua senha atual para vincular as contas. Nas próximas vezes não será preciso.",
            linkAccountTitle: "Vincular sua conta",
            doLinkAccount: "Confirmar e vincular",
            linkWrongUserMessage:
                "Não foi possível vincular: a senha precisa ser do usuário dono deste e-mail. Volte ao aplicativo e tente novamente."
        },
        en: {
            brandTagline: "Access every company system with a single sign-on.",
            brandFooter: "© My Company · Employees only",
            loginAccountTitle: "Welcome back",
            loginSubtitle: "Sign in with your username or corporate e-mail.",
            usernamePlaceholder: "your.username or name@company.com",
            doLogIn: "Sign In",
            doForgotPassword: "Forgot password?",
            rememberMe: "Keep me signed in",
            invalidUserMessage: "Invalid username or password.",
            accountDisabledMessage: "Account is disabled, contact your administrator.",
            emailForgotTitle: "Forgot Your Password?",
            emailInstruction: "Enter your username or email address and we will send you instructions on how to create a new password.",
            updatePasswordTitle: "Update password",
            restartLoginTooltip: "Switch user",
            socialDivider: "or",
            socialContinueWith: "Continue with {0}",
            federatedIdentityUnavailableMessage:
                "We could not find a user registered with the e-mail of this account. Sign in with username and password or ask IT support for access.",
            federatedIdentityConfirmReauthenticateMessage:
                "First sign-in with {0}: confirm your current password to link the accounts. You won't need to do this again.",
            linkAccountTitle: "Link your account",
            doLinkAccount: "Confirm and link",
            linkWrongUserMessage:
                "Could not link: the password must belong to the owner of this e-mail. Go back to the application and try again."
        }
    })
    .build();

type I18n = typeof ofTypeI18n;

export { useI18n, type I18n };
