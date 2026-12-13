package it.polimi.tiw.configurator.web.view.html;

import it.polimi.tiw.configurator.service.ClientViewService;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public final class ClientConfigurationDetailHtmlPage {
    private ClientConfigurationDetailHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String flashSuccess = (String) request.getAttribute("flashSuccess");
        String flashError = (String) request.getAttribute("flashError");

        ClientViewService.ConfigurationDetailData detail =
                (ClientViewService.ConfigurationDetailData) request.getAttribute("detail");

        StringBuilder body = new StringBuilder();
        body.append("<div class='dashboard-header'>")
                .append("<h1>Dettaglio Configurazione</h1>")
                .append("<form method='post' action='").append(h(contextPath)).append("/logout' class='inline-form'>")
                .append("<button type='submit'>LOGOUT</button></form></div>")
                .append("<nav class='top-links'>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/dashboard'>HOME</a>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/configurations'>LE MIE CONFIGURAZIONI</a>")
                .append("</nav>");

        if (flashSuccess != null && !flashSuccess.isBlank()) {
            body.append("<p class='message message--success'>").append(h(flashSuccess)).append("</p>");
        }
        if (flashError != null && !flashError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(flashError)).append("</p>");
        }

        if (detail == null) {
            body.append("<p class='message message--error'>Dettaglio non disponibile.</p>");
        } else {
            body.append("<section class='card'>")
                    .append("<p><strong>ID:</strong> ").append(detail.configuration().getId()).append("</p>")
                    .append("<p><strong>Nome:</strong> ").append(h(detail.configuration().getName())).append("</p>")
                    .append("<p><strong>Prodotto root:</strong> ").append(h(detail.configuration().getRootProductCode())).append("</p>")
                    .append("<p><strong>Creata il:</strong> ").append(h(String.valueOf(detail.configuration().getCreatedAt()))).append("</p>")
                    .append("<p><strong>Ultima modifica:</strong> ").append(h(String.valueOf(detail.configuration().getUpdatedAt()))).append("</p>")
                    .append("<p><strong>Prezzo totale:</strong> ").append(h(String.valueOf(detail.totalPrice()))).append("</p>")
                    .append("</section>")
                    .append("<h2>SKU selezionate</h2>")
                    .append("<table><thead><tr><th>Prodotto semplice</th><th>SKU</th><th>Descrizione tecnica</th><th>Prezzo</th></tr></thead><tbody>");

            for (ClientViewService.SelectedItemDetail item : detail.selectedItems()) {
                body.append("<tr><td>")
                        .append(h(item.simpleProduct().getCode())).append(" - ").append(h(item.simpleProduct().getName()))
                        .append("</td><td>")
                        .append(h(item.selectedSku().getCode())).append(" - ").append(h(item.selectedSku().getName()))
                        .append("</td><td>")
                        .append(h(item.selectedSku().getTechnicalDescription() == null ? "-" : item.selectedSku().getTechnicalDescription()))
                        .append("</td><td>")
                        .append(h(String.valueOf(item.selectedPrice())))
                        .append("</td></tr>");
            }

            body.append("</tbody></table>");
        }

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/client-detail.html", Map.of(
                "CONTEXT_PATH", h(contextPath),
                "BODY", body.toString()
        ));
    }

    private static String h(String value) {
        return HtmlEscaper.escape(value);
    }
}

