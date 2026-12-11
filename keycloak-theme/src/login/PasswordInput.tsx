import { useState, type InputHTMLAttributes } from "react";
import type { I18n } from "./i18n";

/** Campo de senha com botão de mostrar/ocultar. */
export function PasswordInput(props: InputHTMLAttributes<HTMLInputElement> & { i18n: I18n }) {
    const { i18n, ...inputProps } = props;
    const [isRevealed, setIsRevealed] = useState(false);

    return (
        <div className="input-group" dir="ltr">
            <input {...inputProps} type={isRevealed ? "text" : "password"} className="form-input" />
            <button
                type="button"
                className="password-toggle"
                aria-label={i18n.msgStr(isRevealed ? "hidePassword" : "showPassword")}
                aria-controls={inputProps.id}
                onClick={() => setIsRevealed(r => !r)}
            >
                <i className={isRevealed ? "icon-eye-off" : "icon-eye"} aria-hidden="true" />
            </button>
        </div>
    );
}
