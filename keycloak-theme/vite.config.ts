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
            // gera um único .jar para Keycloak 26+
            keycloakVersionTargets: {
                "22-to-25": false,
                "all-other-versions": "meu-tema.jar"
            }
        })
    ]
});
