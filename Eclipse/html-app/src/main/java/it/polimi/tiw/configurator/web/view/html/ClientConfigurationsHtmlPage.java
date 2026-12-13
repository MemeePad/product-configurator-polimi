package it.polimi.tiw.configurator.web.view.html;

import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.service.ClientViewService;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

public final class ClientConfigurationsHtmlPage {
    private ClientConfigurationsHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String flashSuccess = (String) request.getAttribute("flashSuccess");
        String flashError = (String) request.getAttribute("flashError");

        ClientViewService.ClientDashboardData dashboard =
                (ClientViewService.ClientDashboardData) request.getAttribute("dashboard");
        if (dashboard == null) {
            dashboard = new ClientViewService.ClientDashboardData(List.of(), List.of(), 1, 10, 0, false, false);
        }

        int page = parsePositiveIntOrDefault(request.getParameter("page"), 1);
        int pageSize = 10;
        int total = dashboard.configurations().size();
        int maxPage = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        int safePage = Math.min(Math.max(1, page), maxPage);
        int from = Math.min((safePage - 1) * pageSize, total);
        int to = Math.min(from + pageSize, total);
        List<ClientViewService.ConfigurationView> pagedConfigurations = dashboard.configurations().subList(from, to);
        boolean hasPreviousPage = safePage > 1;
        boolean hasNextPage = to < total;

        StringBuilder body = new StringBuilder();
        body.append("<div class='dashboard-header'>")
                .append("<h1>Le mie configurazioni</h1>")
                .append("<form method='post' action='").append(h(contextPath)).append("/logout' class='inline-form'>")
                .append("<button type='submit'>LOGOUT</button>")
                .append("</form></div>");

        body.append("<nav class='top-links'>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/dashboard'>HOME</a>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/configurations'>LE MIE CONFIGURAZIONI</a>")
                .append("</nav>");

        if (flashSuccess != null && !flashSuccess.isBlank()) {
            body.append("<p class='message message--success'>").append(h(flashSuccess)).append("</p>");
        }
        if (flashError != null && !flashError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(flashError)).append("</p>");
        }

        body.append("<div class='table-summary-line'>")
                .append("<p class='small-note'>Visualizzate ")
                .append(pagedConfigurations.size())
                .append(" su ").append(total)
                .append(" configurazioni (pagina ").append(safePage).append(").</p>")
                .append("<div class='pager-inline'>");
        if (hasPreviousPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/client/configurations' class='inline-form'>")
                    .append("<input type='hidden' name='page' value='").append(safePage - 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>PRECEDENTI</button></form>");
        }
        if (hasNextPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/client/configurations' class='inline-form'>")
                    .append("<input type='hidden' name='page' value='").append(safePage + 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>SUCCESSIVI</button></form>");
        }
        body.append("</div></div>");

        if (pagedConfigurations.isEmpty()) {
            body.append("<p>Nessuna configurazione salvata.</p>");
        } else {
            body.append("<table class='config-table'><thead><tr>")
                    .append("<th>ID</th><th>Name</th><th>Root</th><th>Created at</th><th>Updated at</th><th>Items</th><th>Total</th><th>Action</th>")
                    .append("</tr></thead><tbody>");

            for (ClientViewService.ConfigurationView view : pagedConfigurations) {
                body.append("<tr><td>").append(view.configuration().getId()).append("</td>")
                        .append("<td>").append(h(view.configuration().getName())).append("</td>")
                        .append("<td>").append(h(view.configuration().getRootProductCode())).append("</td>")
                        .append("<td>").append(h(String.valueOf(view.configuration().getCreatedAt()))).append("</td>")
                        .append("<td>").append(h(String.valueOf(view.configuration().getUpdatedAt()))).append("</td>")
                        .append("<td>");
                for (ConfigurationItem item : view.items()) {
                    body.append("<div>").append(h(item.getSimpleProductCode())).append(" -> ")
                            .append(h(item.getSelectedSkuCode())).append(" (")
                            .append(h(String.valueOf(item.getSelectedPrice()))).append(")</div>");
                }
                body.append("</td><td>").append(h(String.valueOf(view.totalPrice()))).append("</td>")
                        .append("<td class='table-actions'>")
                        .append("<form method='get' action='").append(h(contextPath)).append("/client/configurations/detail'>")
                        .append("<input type='hidden' name='configurationId' value='").append(view.configuration().getId()).append("'>")
                        .append("<button type='submit'>Dettaglio</button></form>")
                        .append("<form method='get' action='").append(h(contextPath)).append("/client/configure'>")
                        .append("<input type='hidden' name='configurationId' value='").append(view.configuration().getId()).append("'>")
                        .append("<button type='submit'>Modifica</button></form>")
                        .append("<form method='post' action='").append(h(contextPath)).append("/client/configurations/clone' class='clone-inline-form'>")
                        .append("<input type='hidden' name='sourceConfigurationId' value='").append(view.configuration().getId()).append("'>")
                        .append("<input type='text' name='clonedConfigurationName' maxlength='120' value='")
                        .append(h("Copia " + view.configuration().getName())).append("' required>")
                        .append("<button type='submit'>Clona</button></form>")
                        .append("<form method='post' action='").append(h(contextPath)).append("/client/configurations/delete'>")
                        .append("<input type='hidden' name='configurationId' value='").append(view.configuration().getId()).append("'>")
                        .append("<button type='submit'>Elimina</button></form>")
                        .append("</td></tr>");
            }

            body.append("</tbody></table>");
        }

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/client-configurations.html", Map.of(
                "CONTEXT_PATH", h(contextPath),
                "BODY", body.toString()
        ));
    }

    private static String h(String value) {
        return HtmlEscaper.escape(value);
    }

    private static int parsePositiveIntOrDefault(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
