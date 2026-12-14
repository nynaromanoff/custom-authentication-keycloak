import { createRoot } from "react-dom/client";
import { StrictMode } from "react";
import { KcPage } from "./kc.gen";

async function bootstrap() {
    // Em `npm run dev` não existe Keycloak: usa dados falsos (ver src/login/mocks.ts).
    if (import.meta.env.DEV && !window.kcContext) {
        const { getMockFromUrl } = await import("./login/mocks");
        window.kcContext = getMockFromUrl();
    }

    createRoot(document.getElementById("root")!).render(
        <StrictMode>
            {!window.kcContext ? <h1>No Keycloak Context</h1> : <KcPage kcContext={window.kcContext} />}
        </StrictMode>
    );
}

bootstrap();
