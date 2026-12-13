package it.polimi.tiw.configurator.web.view.html;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public final class RegisterHtmlPage {
    private RegisterHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String error = (String) request.getAttribute("error");

        StringBuilder body = new StringBuilder();
        body.append("<h1>Product Configurator</h1>");
        body.append("<h2>Registrazione</h2>");
        body.append("<p>Compila i dati per creare un account cliente.</p>");
        if (error != null && !error.isBlank()) {
            body.append("<p class='message message--error'>")
                    .append(HtmlEscaper.escape(error))
                    .append("</p>");
        }

        body.append("<section class='card login-card'>")
                .append("<form method='post' action='").append(HtmlEscaper.escape(contextPath)).append("/register' class='compact-form registration-form'>")
                .append(input("firstName", "Nome:", "text", true, request))
                .append(input("lastName", "Cognome:", "text", true, request))
                .append(input("username", "Username:", "text", true, request))
                .append("<div class='form-field'>")
                .append("<label for='password'>Password:</label>")
                .append("<input id='password' name='password' type='password' required>")
                .append("</div>")
                .append(input("city", "Citta:", "text", true, request))
                .append(input("address", "Indirizzo:", "text", true, request))
                .append(input("birthDate", "Data di nascita:", "date", true, request))
                .append("<button type='submit'>Registrati</button>")
                .append("</form>")
                .append("<p class='auth-switch'>Hai gia un account? <a href='")
                .append(HtmlEscaper.escape(contextPath))
                .append("/login'>Torna al login</a></p>")
                .append("</section>");

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/register.html", Map.of(
                "CONTEXT_PATH", HtmlEscaper.escape(contextPath),
                "BODY", body.toString()
        ));
    }

    private static String input(String name, String label, String type, boolean required, HttpServletRequest request) {
        String safeName = HtmlEscaper.escape(name);
        StringBuilder html = new StringBuilder();
        html.append("<div class='form-field'>")
                .append("<label for='").append(safeName).append("'>").append(HtmlEscaper.escape(label)).append("</label>")
                .append("<input id='").append(safeName).append("' name='").append(safeName).append("' type='")
                .append(HtmlEscaper.escape(type)).append("'");
        if (required) {
            html.append(" required");
        }
        html.append(" value='").append(HtmlEscaper.escape(trimToEmpty(request.getParameter(name)))).append("'>")
                .append("</div>");
        return html.toString();
    }

    private static String trimToEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
