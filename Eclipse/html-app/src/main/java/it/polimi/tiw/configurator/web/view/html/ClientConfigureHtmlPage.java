package it.polimi.tiw.configurator.web.view.html;

import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.ClientViewService;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;

public final class ClientConfigureHtmlPage {
    private ClientConfigureHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        ClientViewService.ConfigurationDraftData draft =
                (ClientViewService.ConfigurationDraftData) request.getAttribute("draft");

        if (draft == null) {
            return "";
        }

        String contextPath = request.getContextPath();
        String mode = (String) request.getAttribute("mode");
        if (mode == null) {
            mode = "create";
        }
        boolean editMode = "edit".equals(mode);
        String formAction = editMode ? "/client/configurations/update" : "/client/configurations/create";
        String configurationName = (String) request.getAttribute("configurationName");
        if (configurationName == null || configurationName.isBlank()) {
            configurationName = editMode ? "" : "Configurazione " + draft.rootProduct().getName();
        }

        @SuppressWarnings("unchecked")
        Map<String, String> selectedSkuBySimpleCode =
                (Map<String, String>) request.getAttribute("selectedSkuBySimpleCode");
        if (selectedSkuBySimpleCode == null) {
            selectedSkuBySimpleCode = Map.of();
        }

        Long configurationId = (Long) request.getAttribute("configurationId");
        String flashError = (String) request.getAttribute("flashError");

        StringBuilder body = new StringBuilder();
        body.append("<div class='dashboard-header'>")
                .append("<h1>Scelta SKU</h1>")
                .append("<form method='post' action='").append(h(contextPath)).append("/logout' class='inline-form'>")
                .append("<button type='submit'>LOGOUT</button></form></div>")
                .append("<nav class='top-links'>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/dashboard'>HOME</a>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/client/configurations'>LE MIE CONFIGURAZIONI</a>")
                .append("</nav>");

        if (flashError != null && !flashError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(flashError)).append("</p>");
        }

        body.append("<section class='card'>")
                .append("<p>Prodotto selezionato: <strong>")
                .append(h(draft.rootProduct().getCode())).append(" - ").append(h(draft.rootProduct().getName()))
                .append("</strong></p>")
                .append("<form method='post' action='").append(h(contextPath)).append(formAction).append("'>");

        if (editMode && configurationId != null) {
            body.append("<input type='hidden' name='configurationId' value='").append(configurationId).append("'>");
        }

        body.append("<input type='hidden' name='rootProductCode' value='")
                .append(h(draft.rootProduct().getCode())).append("'>")
                .append("<label>Nome configurazione")
                .append("<input type='text' name='configurationName' maxlength='120' required value='")
                .append(h(configurationName)).append("'></label>")
                .append("<h2>Schema prodotto e scelta SKU</h2>")
                .append("<ul class='tree-list'>");

        renderTreeNode(body, draft.rootNode(), selectedSkuBySimpleCode, 1);

        body.append("</ul>")
                .append("<button type='submit'>")
                .append(editMode ? "Salva modifiche" : "Salva configurazione")
                .append("</button></form></section>");

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/client-configure.html", Map.of(
                "CONTEXT_PATH", h(contextPath),
                "BODY", body.toString()
        ));
    }

    private static void renderTreeNode(
            StringBuilder body,
            ClientViewService.ProductTreeNode node,
            Map<String, String> selectedSkuBySimpleCode,
            int depth
    ) {
        String label = h(node.product().getCode()) + " - " + h(node.product().getName());
        body.append("<li>");

        if (node.product().getType() == ProductType.SIMPLE) {
            body.append("<div class='tree-node-header'><strong>").append(label).append("</strong></div>");
            String simpleCode = node.product().getCode();
            String selectedCode = selectedSkuBySimpleCode.get(simpleCode);
            body.append("<input type='hidden' name='simpleProductCode' value='")
                    .append(h(simpleCode)).append("'>")
                    .append("<label>SKU")
                    .append("<select name='sku_").append(h(simpleCode)).append("'>")
                    .append("<option value='' ");
            if (selectedCode == null || selectedCode.isBlank()) {
                body.append("selected");
            }
            body.append(">-- Seleziona SKU --</option>");

            List<Sku> skus = node.availableSkus();
            for (Sku sku : skus) {
                body.append("<option value='").append(h(sku.getCode())).append("' ");
                if (sku.getCode().equals(selectedCode)) {
                    body.append("selected");
                }
                body.append(">")
                        .append(h(sku.getCode())).append(" - ").append(h(sku.getName()))
                        .append(" (").append(h(String.valueOf(sku.getPrice()))).append(")</option>");
            }

            body.append("</select></label>");
        }

        if (node.product().getType() == ProductType.COMPOSITE) {
            boolean open = depth == 1;
            body.append("<details class='tree-branch' ").append(open ? "open" : "").append(">")
                    .append("<summary class='tree-node-header'><strong>").append(label).append("</strong></summary>");
            if (node.children() != null && !node.children().isEmpty()) {
                body.append("<ul class='tree-list'>");
                for (ClientViewService.ProductTreeNode child : node.children()) {
                    renderTreeNode(body, child, selectedSkuBySimpleCode, depth + 1);
                }
                body.append("</ul>");
            } else {
                body.append("<p class='small-note'>Nessun sottoprodotto.</p>");
            }
            body.append("</details>");
        }

        body.append("</li>");
    }

    private static String h(String value) {
        return HtmlEscaper.escape(value);
    }
}

