package it.polimi.tiw.configurator.web.view.html;

import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.service.ClientViewService;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

public final class ClientDashboardHtmlPage {
    private ClientDashboardHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String flashSuccess = (String) request.getAttribute("flashSuccess");
        String flashError = (String) request.getAttribute("flashError");
        String firstName = (String) request.getAttribute("firstName");
        String lastName = (String) request.getAttribute("lastName");

        ClientViewService.ClientDashboardData dashboard =
                (ClientViewService.ClientDashboardData) request.getAttribute("dashboard");
        if (dashboard == null) {
            dashboard = new ClientViewService.ClientDashboardData(List.of(), List.of(), 1, 10, 0, false, false);
        }

        StringBuilder body = new StringBuilder();
        body.append("<div class='dashboard-header'>")
                .append("<h1>Client Home</h1>")
                .append("<form method='post' action='").append(h(contextPath)).append("/logout' class='inline-form'>")
                .append("<button type='submit'>LOGOUT</button>")
                .append("</form></div>");

        body.append("<nav class='top-links'>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/dashboard'>HOME</a>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/configurations'>LE MIE CONFIGURAZIONI</a>")
                .append("</nav>");

        body.append("<p class='small-note'>Ciao <strong>")
                .append(h(firstName)).append(" ").append(h(lastName))
                .append("</strong>. Benvenuto nella tua area cliente.</p>");

        if (flashSuccess != null && !flashSuccess.isBlank()) {
            body.append("<p class='message message--success'>").append(h(flashSuccess)).append("</p>");
        }
        if (flashError != null && !flashError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(flashError)).append("</p>");
        }

        body.append("<h2>Prodotti composti di primo livello</h2>")
                .append("<div class='table-summary-line'>")
                .append("<p class='small-note'>Visualizzati ")
                .append(dashboard.rootProducts().size())
                .append(" su ").append(dashboard.totalRootProducts())
                .append(" prodotti composti di primo livello (pagina ").append(dashboard.page()).append(").</p>")
                .append("<div class='pager-inline'>");
        if (dashboard.hasPreviousPage()) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/client/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='page' value='").append(dashboard.page() - 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>PRECEDENTI</button></form>");
        }
        if (dashboard.hasNextPage()) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/client/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='page' value='").append(dashboard.page() + 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>SUCCESSIVI</button></form>");
        }
        body.append("</div></div>");

        body.append("<table><thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Min price</th><th>Max price</th><th>Action</th></tr></thead><tbody>");
        for (Product root : dashboard.rootProducts()) {
            body.append("<tr><td>").append(h(root.getCode())).append("</td>")
                    .append("<td>").append(h(root.getName())).append("</td>")
                    .append("<td>").append(h(root.getType().name())).append("</td>")
                    .append("<td>").append(h(String.valueOf(root.getMinPrice()))).append("</td>")
                    .append("<td>").append(h(String.valueOf(root.getMaxPrice()))).append("</td>")
                    .append("<td><form method='get' action='").append(h(contextPath)).append("/client/configure'>")
                    .append("<input type='hidden' name='rootProductCode' value='").append(h(root.getCode())).append("'>")
                    .append("<button type='submit'>Configura</button></form></td></tr>");
        }
        body.append("</tbody></table>");

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/client-dashboard.html", Map.of(
                "CONTEXT_PATH", h(contextPath),
                "BODY", body.toString()
        ));
    }

    private static String h(String value) {
        return HtmlEscaper.escape(value);
    }

}

