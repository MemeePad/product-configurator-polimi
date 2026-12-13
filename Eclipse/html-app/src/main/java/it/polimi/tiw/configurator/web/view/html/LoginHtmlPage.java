package it.polimi.tiw.configurator.web.view.html;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public final class LoginHtmlPage {
    private LoginHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String error = (String) request.getAttribute("error");
        boolean registered = "1".equals(request.getParameter("registered"));
        String username = trimToEmpty(request.getParameter("username"));

        StringBuilder body = new StringBuilder();
        body.append("<h1>Product Configurator</h1>");
        body.append("<h2>Login</h2>");
        body.append("<p>Inserisci le credenziali per accedere alla tua area.</p>");
        if (error != null && !error.isBlank()) {
            body.append("<p class='message message--error'>")
                    .append(HtmlEscaper.escape(error))
                    .append("</p>");
        }
        if (registered) {
            body.append("<p class='message message--success'>Registrazione completata. Ora puoi effettuare il login.</p>");
        }

        body.append("<section class='card login-card'>")
                .append("<form method='post' action='").append(HtmlEscaper.escape(contextPath)).append("/login' class='compact-form'>")
                .append("<label for='username'>Username:</label>")
                .append("<input id='username' name='username' type='text' required value='")
                .append(HtmlEscaper.escape(username))
                .append("'>")
                .append("<label for='password'>Password:</label>")
                .append("<input id='password' name='password' type='password' required>")
                .append("<button type='submit'>Accedi</button>")
                .append("</form>")
                .append("<p class='auth-switch'>Non hai ancora un account? <a href='")
                .append(HtmlEscaper.escape(contextPath))
                .append("/register'>Registrati</a></p>")
                .append("</section>");

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/login.html", Map.of(
                "CONTEXT_PATH", HtmlEscaper.escape(contextPath),
                "BODY", body.toString()
        ));
    }

    private static String trimToEmpty(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}

