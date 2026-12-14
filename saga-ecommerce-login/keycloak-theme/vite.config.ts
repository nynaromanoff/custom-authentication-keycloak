import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import { keycloakify } from "keycloakify/vite-plugin";

export default defineConfig({
    plugins: [
        react(),
        keycloakify({
            // mesmo nome do tema anterior: o realm (loginTheme: "meu-tema") não muda
            themeName: "meu-tema",
            accountThemeImplementation: "none",
            // Lidas do ambiente do Keycloak em tempo de execução (docker-compose: environment).
            // CADASTRO_URL: página de cadastro do front React. Vazio = esconde o "Criar conta".
            environmentVariables: [{ name: "CADASTRO_URL", default: "" }],
            // gera um único .jar para Keycloak 26+ (inclui 26.0.x)
            keycloakVersionTargets: {
                "22-to-25": false,
                "all-other-versions": "meu-tema.jar"
            }
        })
    ]
});
