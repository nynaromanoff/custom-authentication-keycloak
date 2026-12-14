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
            brandTagline: "Seus pedidos, entregas e pagamentos em um só lugar.",
            brandFooter: "Ambiente seguro · Seus dados protegidos",
            loginAccountTitle: "Bem-vindo de volta",
            loginSubtitle: "Entre com seu e-mail e senha.",
            usernamePlaceholder: "voce@email.com",
            doLogIn: "Entrar",
            doForgotPassword: "Esqueci minha senha",
            rememberMe: "Manter conectado",
            invalidUserMessage: "Usuário ou senha incorretos.",
            accountDisabledMessage: "Sua conta está desativada. Fale com o nosso atendimento.",
            emailForgotTitle: "Recuperar senha",
            emailInstruction: "Informe seu usuário ou e-mail. Enviaremos um link para você criar uma nova senha.",
            updatePasswordTitle: "Crie uma nova senha",
            restartLoginTooltip: "Trocar usuário",
            socialDivider: "ou",
            socialContinueWith: "Continuar com {0}",
            federatedIdentityUnavailableMessage:
                "Não encontramos uma conta com este e-mail. Entre com e-mail e senha ou crie sua conta.",
            federatedIdentityConfirmReauthenticateMessage:
                "Primeiro acesso com esta conta: confirme sua senha da loja para vincular. Nas próximas vezes não será preciso.",
            linkAccountTitle: "Vincular sua conta",
            noAccount: "Ainda não tem conta?",
            doRegister: "Criar conta",
            doLinkAccount: "Confirmar e vincular",
            linkWrongUserMessage:
                "Não foi possível vincular: a senha precisa ser do usuário dono deste e-mail. Volte ao aplicativo e tente novamente."
        },
        en: {
            brandTagline: "Your orders, deliveries and payments in one place.",
            brandFooter: "Secure area · Your data is protected",
            loginAccountTitle: "Welcome back",
            loginSubtitle: "Sign in with your e-mail and password.",
            usernamePlaceholder: "you@email.com",
            doLogIn: "Sign In",
            doForgotPassword: "Forgot password?",
            rememberMe: "Keep me signed in",
            invalidUserMessage: "Invalid username or password.",
            accountDisabledMessage: "Your account is disabled. Please contact our support.",
            emailForgotTitle: "Forgot Your Password?",
            emailInstruction: "Enter your username or email address and we will send you instructions on how to create a new password.",
            updatePasswordTitle: "Update password",
            restartLoginTooltip: "Switch user",
            socialDivider: "or",
            socialContinueWith: "Continue with {0}",
            federatedIdentityUnavailableMessage:
                "We could not find an account with this e-mail. Sign in with e-mail and password or create an account.",
            federatedIdentityConfirmReauthenticateMessage:
                "First sign-in with this account: confirm your store password to link them. You won't need to do this again.",
            linkAccountTitle: "Link your account",
            noAccount: "New here?",
            doRegister: "Create account",
            doLinkAccount: "Confirm and link",
            linkWrongUserMessage:
                "Could not link: the password must belong to the owner of this e-mail. Go back to the application and try again."
        }
    })
    .build();

type I18n = typeof ofTypeI18n;

export { useI18n, type I18n };
