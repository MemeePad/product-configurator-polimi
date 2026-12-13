package it.polimi.tiw.configurator.web.view.html;

import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.SupplierViewService;
import it.polimi.tiw.configurator.web.view.SupplierDetailHtmlRenderer;
import jakarta.servlet.http.HttpServletRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class SupplierDashboardHtmlPage {
    private SupplierDashboardHtmlPage() {
    }

    public static String render(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String flashSuccess = (String) request.getAttribute("flashSuccess");
        String flashError = (String) request.getAttribute("flashError");
        String firstName = (String) request.getAttribute("firstName");
        String lastName = (String) request.getAttribute("lastName");

        SupplierViewService.SupplierDashboardData dashboard = (SupplierViewService.SupplierDashboardData) request.getAttribute("dashboard");
        if (dashboard == null) {
            dashboard = new SupplierViewService.SupplierDashboardData(List.of(), List.of());
        }

        SupplierViewService.SupplierCreateFormData createFormData =
                (SupplierViewService.SupplierCreateFormData) request.getAttribute("createFormData");
        if (createFormData == null) {
            createFormData = new SupplierViewService.SupplierCreateFormData(List.of(), List.of());
        }

        SupplierViewService.ObjectDetail createdDetail = (SupplierViewService.ObjectDetail) request.getAttribute("createdDetail");
        SupplierViewService.ObjectDetail selectedDetail = (SupplierViewService.ObjectDetail) request.getAttribute("selectedDetail");

        @SuppressWarnings("unchecked")
        Map<String, String[]> formState = (Map<String, String[]>) request.getAttribute("formState");

        boolean searchView = Boolean.TRUE.equals(request.getAttribute("searchView"));
        String q = (String) request.getAttribute("q");
        if (q == null) {
            q = "";
        }
        int productPage = parsePositiveIntOrDefault(request.getParameter("productPage"), 1);
        int skuPage = parsePositiveIntOrDefault(request.getParameter("skuPage"), 1);
        String searchError = (String) request.getAttribute("searchError");

        @SuppressWarnings("unchecked")
        List<SupplierViewService.SearchResultItem> searchResults =
                (List<SupplierViewService.SearchResultItem>) request.getAttribute("searchResults");
        if (searchResults == null) {
            searchResults = List.of();
        }

        StringBuilder body = new StringBuilder();
        body.append("<div class='dashboard-header'>")
                .append("<h1>Supplier Home</h1>")
                .append("<form method='post' action='").append(h(contextPath)).append("/logout' class='inline-form'>")
                .append("<button type='submit'>LOGOUT</button>")
                .append("</form>")
                .append("</div>");

        body.append("<nav class='top-links'>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/supplier/dashboard'>HOME</a>")
                .append("<a class='button-link' href='").append(h(contextPath)).append("/supplier/dashboard?view=search'>RICERCA PRODOTTI</a>")
                .append("</nav>");

        appendFlash(body, flashSuccess, flashError);

        body.append("<p class='small-note'>Ciao <strong>")
                .append(h(firstName)).append(" ").append(h(lastName))
                .append("</strong>. Sei nel sito dedicato ai fornitori.</p>");

        if (searchView) {
            appendSearchSection(body, contextPath, q, searchError, searchResults, selectedDetail);
        } else {
            appendDefaultSection(body, contextPath, dashboard, createFormData, createdDetail, formState, productPage, skuPage);
        }

        return HtmlTemplateEngine.render(request.getServletContext(), "/WEB-INF/html/supplier-dashboard.html", Map.of(
                "CONTEXT_PATH", h(contextPath),
                "BODY", body.toString()
        ));
    }

    private static void appendSearchSection(
            StringBuilder body,
            String contextPath,
            String q,
            String searchError,
            List<SupplierViewService.SearchResultItem> searchResults,
            SupplierViewService.ObjectDetail selectedDetail
    ) {
        body.append("<div class='html-page-layout supplier-layout'>");
        body.append("<div class='layout-main'>");

        body.append("<section class='card search-card panel-card'>")
                .append("<form method='get' action='").append(h(contextPath)).append("/supplier/dashboard' class='compact-form search-form'>")
                .append("<input type='hidden' name='view' value='search'>")
                .append("<label for='q'>Ricerca (nome/descrizione prodotti, nome/descrizione tecnica SKU)</label>")
                .append("<div class='form-inline'>")
                .append("<input id='q' type='text' name='q' value='").append(h(q)).append("' required>")
                .append("<button type='submit'>RICERCA</button>")
                .append("</div></form>")
                .append("</section>");

        body.append("<section class='card panel-card'><h2>Risultati</h2>");
        if (searchError != null && !searchError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(searchError)).append("</p>");
        }

        if (searchResults.isEmpty()) {
            body.append("<p>Nessun risultato.</p>");
        } else {
            body.append("<div class='table-scroll'><ul class='result-list'>");
            String encodedQ = URLEncoder.encode(q, StandardCharsets.UTF_8);
            for (SupplierViewService.SearchResultItem item : searchResults) {
                String encodedCode = URLEncoder.encode(item.code(), StandardCharsets.UTF_8);
                String detailType = item.type() == SupplierViewService.SearchResultType.SKU ? "sku" : "product";
                body.append("<li><a href='")
                        .append(h(contextPath)).append("/supplier/dashboard?view=search&q=").append(encodedQ)
                        .append("&type=").append(detailType)
                        .append("&code=").append(encodedCode)
                        .append("'>[").append(h(item.type().name())).append("] ")
                        .append(h(item.code())).append(" - ").append(h(item.name()))
                        .append("</a></li>");
            }
            body.append("</ul></div>");
        }
        body.append("</section>");

        body.append("</div>");
        body.append("<aside class='layout-side sticky-stack'>");
        body.append("<section class='card panel-card'><h2>Dettaglio selezionato</h2>");
        if (selectedDetail != null) {
            body.append(SupplierDetailHtmlRenderer.render(selectedDetail, contextPath));
        } else {
            body.append("<p>Seleziona un risultato per visualizzare il dettaglio.</p>");
        }
        body.append("</section>");
        body.append("</aside>");
        body.append("</div>");
    }

    private static void appendDefaultSection(
            StringBuilder body,
            String contextPath,
            SupplierViewService.SupplierDashboardData dashboard,
            SupplierViewService.SupplierCreateFormData createFormData,
            SupplierViewService.ObjectDetail createdDetail,
            Map<String, String[]> formState,
            int productPage,
            int skuPage
    ) {
        int pageSize = 10;
        int productTotal = dashboard.products().size();
        int productMaxPage = Math.max(1, (int) Math.ceil(productTotal / (double) pageSize));
        int safeProductPage = Math.min(Math.max(1, productPage), productMaxPage);
        int productFrom = Math.min((safeProductPage - 1) * pageSize, productTotal);
        int productTo = Math.min(productFrom + pageSize, productTotal);
        List<SupplierViewService.ProductView> pagedProducts = dashboard.products().subList(productFrom, productTo);
        boolean productHasPreviousPage = safeProductPage > 1;
        boolean productHasNextPage = productTo < productTotal;

        int skuTotal = dashboard.skus().size();
        int skuMaxPage = Math.max(1, (int) Math.ceil(skuTotal / (double) pageSize));
        int safeSkuPage = Math.min(Math.max(1, skuPage), skuMaxPage);
        int skuFrom = Math.min((safeSkuPage - 1) * pageSize, skuTotal);
        int skuTo = Math.min(skuFrom + pageSize, skuTotal);
        List<Sku> pagedSkus = dashboard.skus().subList(skuFrom, skuTo);
        boolean skuHasPreviousPage = safeSkuPage > 1;
        boolean skuHasNextPage = skuTo < skuTotal;

        body.append("<div class='html-page-layout supplier-layout'>");
        body.append("<div class='layout-main'>");

        body.append("<section class='card panel-card'><h2>Risultati prodotti</h2>")
                .append("<div class='table-summary-line'>")
                .append("<p class='small-note'>Visualizzati ").append(pagedProducts.size()).append(" su ").append(productTotal)
                .append(" prodotti (pagina ").append(safeProductPage).append(").</p>")
                .append("<div class='pager-inline'>");
        if (productHasPreviousPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/supplier/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='productPage' value='").append(safeProductPage - 1).append("'>")
                    .append("<input type='hidden' name='skuPage' value='").append(safeSkuPage).append("'>")
                    .append("<button type='submit' class='pager-btn'>PRECEDENTI</button></form>");
        }
        if (productHasNextPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/supplier/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='productPage' value='").append(safeProductPage + 1).append("'>")
                    .append("<input type='hidden' name='skuPage' value='").append(safeSkuPage).append("'>")
                    .append("<button type='submit' class='pager-btn'>SUCCESSIVI</button></form>");
        }
        body.append("</div></div>")
                .append("<div class='table-scroll'>")
                .append("<table><thead><tr><th>Code</th><th>Name</th><th>Type</th><th>Parent</th><th>Children</th><th>SKU links</th><th>Min price</th><th>Max price</th></tr></thead><tbody>");
        for (SupplierViewService.ProductView pv : pagedProducts) {
            body.append("<tr><td>").append(h(pv.product().getCode())).append("</td>")
                    .append("<td>").append(h(pv.product().getName())).append("</td>")
                    .append("<td>").append(h(pv.product().getType().name())).append("</td>")
                    .append("<td>").append(h(pv.parentCode() == null ? "-" : pv.parentCode())).append("</td>")
                    .append("<td>").append(h(pv.childCodes().isEmpty() ? "-" : String.join(", ", pv.childCodes()))).append("</td>")
                    .append("<td>").append(h(pv.skuCodes().isEmpty() ? "-" : String.join(", ", pv.skuCodes()))).append("</td>")
                    .append("<td>").append(h(String.valueOf(pv.product().getMinPrice()))).append("</td>")
                    .append("<td>").append(h(String.valueOf(pv.product().getMaxPrice()))).append("</td></tr>");
        }
        body.append("</tbody></table></div></section>");

        body.append("<section class='card panel-card'><h2>Risultati SKU</h2>")
                .append("<div class='table-summary-line'>")
                .append("<p class='small-note'>Visualizzate ").append(pagedSkus.size()).append(" su ").append(skuTotal)
                .append(" SKU (pagina ").append(safeSkuPage).append(").</p>")
                .append("<div class='pager-inline'>");
        if (skuHasPreviousPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/supplier/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='productPage' value='").append(safeProductPage).append("'>")
                    .append("<input type='hidden' name='skuPage' value='").append(safeSkuPage - 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>PRECEDENTI</button></form>");
        }
        if (skuHasNextPage) {
            body.append("<form method='get' action='").append(h(contextPath)).append("/supplier/dashboard' class='inline-form'>")
                    .append("<input type='hidden' name='productPage' value='").append(safeProductPage).append("'>")
                    .append("<input type='hidden' name='skuPage' value='").append(safeSkuPage + 1).append("'>")
                    .append("<button type='submit' class='pager-btn'>SUCCESSIVI</button></form>");
        }
        body.append("</div></div>")
                .append("<div class='table-scroll'>")
                .append("<table><thead><tr><th>Code</th><th>Name</th><th>Price</th><th>Photo</th></tr></thead><tbody>");
        for (Sku sku : pagedSkus) {
            body.append("<tr><td>").append(h(sku.getCode())).append("</td>")
                    .append("<td>").append(h(sku.getName())).append("</td>")
                    .append("<td>").append(h(String.valueOf(sku.getPrice()))).append("</td>")
                    .append("<td>").append(h(sku.getPhoto() == null ? "-" : sku.getPhoto())).append("</td></tr>");
        }
        body.append("</tbody></table></div></section>");

        body.append("</div>");
        body.append("<aside class='layout-side sticky-stack'>");

        body.append("<section class='card panel-card'><h2>Dettaglio selezionato</h2>");
        if (createdDetail != null) {
            body.append(SupplierDetailHtmlRenderer.render(createdDetail, contextPath));
        } else {
            body.append("<p>Salva o cerca un oggetto per visualizzare il dettaglio.</p>");
        }
        body.append("</section>");

        body.append("<section class='card panel-card'><h2>Azioni Supplier</h2>")
                .append("<div class='action-grid supplier-actions-stack'>");

        body.append("<section class='card action-card'><h3>Crea SKU</h3>")
                .append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='compact-form action-form'>")
                .append("<input type='hidden' name='action' value='create-sku'>")
                .append("<label>Code <input type='text' name='skuCode' pattern='[0-9]+' title='Inserisci un codice intero' required value='").append(h(val(formState, "skuCode"))).append("'></label>")
                .append("<label>Name <input type='text' name='skuName' required value='").append(h(val(formState, "skuName"))).append("'></label>")
                .append("<label>Price <input type='number' name='skuPrice' min='0' step='0.01' required value='").append(h(val(formState, "skuPrice"))).append("'></label>")
                .append("<label>Photo URL <input type='text' name='skuPhoto' value='").append(h(val(formState, "skuPhoto"))).append("'></label>")
                .append("<label>Technical description<textarea name='skuTechnicalDescription' rows='3'>")
                .append(h(val(formState, "skuTechnicalDescription")))
                .append("</textarea></label>")
                .append("<button type='submit'>Salva SKU</button>")
                .append("</form></section>");

        body.append("<section class='card action-card'><h3>Crea prodotto semplice</h3>")
                .append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='compact-form action-form'>")
                .append("<input type='hidden' name='action' value='create-simple-product'>")
                .append("<label>Code <input type='text' name='productCode' pattern='[0-9]+' title='Inserisci un codice intero' required value='").append(h(val(formState, "productCode"))).append("'></label>")
                .append("<label>Name <input type='text' name='productName' required value='").append(h(val(formState, "productName"))).append("'></label>")
                .append("<label>Description<textarea name='productDescription' rows='3'>").append(h(val(formState, "productDescription"))).append("</textarea></label>")
                .append("<fieldset><legend>Seleziona una o piu SKU (ordine codice decrescente)</legend>");
        for (Sku sku : createFormData.allSkusByCodeDesc()) {
            boolean checked = hasValue(formState, "initialSkuCodes", sku.getCode());
            body.append("<label class='checkbox-row'><input type='checkbox' name='initialSkuCodes' value='")
                    .append(h(sku.getCode())).append("' ")
                    .append(checked ? "checked" : "")
                    .append("><span>")
                    .append(h(sku.getCode())).append(" - ").append(h(sku.getName())).append(" (").append(h(String.valueOf(sku.getPrice()))).append(")")
                    .append("</span></label>");
        }
        body.append("</fieldset><button type='submit'>Salva prodotto semplice</button></form></section>");

        body.append("<section class='card action-card'><h3>Crea prodotto composto</h3>")
                .append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='compact-form action-form'>")
                .append("<input type='hidden' name='action' value='create-composite-product'>")
                .append("<label>Code <input type='text' name='productCode' pattern='[0-9]+' title='Inserisci un codice intero' required value='").append(h(val(formState, "productCode"))).append("'></label>")
                .append("<label>Name <input type='text' name='productName' required value='").append(h(val(formState, "productName"))).append("'></label>")
                .append("<label>Description<textarea name='productDescription' rows='3'>").append(h(val(formState, "productDescription"))).append("</textarea></label>")
                .append("<fieldset><legend>Sottoprodotti disponibili (nome decrescente case-sensitive)</legend>");
        for (Product product : createFormData.availableProductsForCompositeByNameDesc()) {
            boolean checked = hasValue(formState, "childProductCodes", product.getCode());
            body.append("<label class='checkbox-row'><input type='checkbox' name='childProductCodes' value='")
                    .append(h(product.getCode())).append("' ").append(checked ? "checked" : "")
                    .append("><span>").append(h(product.getName())).append(" [").append(h(product.getCode())).append("] - ").append(h(product.getType().name()))
                    .append("</span></label>");
        }
        body.append("</fieldset><p class='small-note'>Profondita massima: 3 livelli sotto il prodotto di primo livello.</p>")
                .append("<button type='submit'>Salva prodotto composto</button></form></section>");

        body.append("</div></section>");
        body.append("</aside>");
        body.append("</div>");
    }

    private static void appendFlash(StringBuilder body, String flashSuccess, String flashError) {
        if (flashSuccess != null && !flashSuccess.isBlank()) {
            body.append("<p class='message message--success'>").append(h(flashSuccess)).append("</p>");
        }
        if (flashError != null && !flashError.isBlank()) {
            body.append("<p class='message message--error'>").append(h(flashError)).append("</p>");
        }
    }

    private static String val(Map<String, String[]> formState, String key) {
        if (formState == null) {
            return "";
        }
        String[] values = formState.get(key);
        if (values == null || values.length == 0 || values[0] == null) {
            return "";
        }
        return values[0];
    }

    private static boolean hasValue(Map<String, String[]> formState, String key, String value) {
        if (formState == null || value == null) {
            return false;
        }
        String[] values = formState.get(key);
        if (values == null) {
            return false;
        }
        for (String current : values) {
            if (value.equals(current)) {
                return true;
            }
        }
        return false;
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

