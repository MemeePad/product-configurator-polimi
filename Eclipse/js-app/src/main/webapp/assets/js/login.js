import { apiPostForm } from "./shared/http.js";
import { mountMessage } from "./shared/dom.js";

const form = document.getElementById("loginForm");
const message = document.getElementById("message");

if (form) {
    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        const fd = new FormData(form);

        const payload = {
            username: fd.get("username"),
            password: fd.get("password")
        };

        try {
            const user = await apiPostForm("/api/auth/login", payload);
            mountMessage(message, "Login effettuato");
            if (user.role === "SUPPLIER") {
                window.location.href = `${window.APP_CONTEXT_PATH || ""}/supplier/app`;
                return;
            }
            if (user.role === "CLIENT") {
                window.location.href = `${window.APP_CONTEXT_PATH || ""}/client/app`;
                return;
            }
            window.location.href = `${window.APP_CONTEXT_PATH || ""}/login`;
        } catch (error) {
            mountMessage(message, error.message, true);
        }
    });
}
