package it.polimi.tiw.configurator.web.view;

import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.SupplierViewService;

public final class SupplierDetailHtmlRenderer {
    private SupplierDetailHtmlRenderer() {
    }

    public static String render(SupplierViewService.ObjectDetail detail, String contextPath) {
        if (detail == null) {
            return "<p>Nessun dettaglio da mostrare.</p>";
        }

        if ("sku".equals(detail.kind()) && detail.skuDetail() != null) {
            return renderSkuDetail(detail.skuDetail(), contextPath);
        }

        if ("product".equals(detail.kind()) && detail.productDetail() != null) {
            StringBuilder html = new StringBuilder();
            html.append("<div class='detail-card'><ul class='tree-list'>");
            renderProductNode(html, detail.productDetail().root(), contextPath, null);
            html.append("</ul></div>");
            return html.toString();
        }

        return "<p>Nessun dettaglio da mostrare.</p>";
    }

    private static String renderSkuDetail(SupplierViewService.SkuDetail skuDetail, String contextPath) {
        Sku sku = skuDetail.sku();
        StringBuilder html = new StringBuilder();
        html.append("<div class='detail-card'>");
        html.append("<p><strong>SKU:</strong> ").append(h(sku.getCode())).append(" - ").append(h(sku.getName())).append("</p>");
        html.append("<p><strong>Prezzo:</strong> ").append(h(String.valueOf(sku.getPrice()))).append("</p>");
        html.append("<p><strong>Foto:</strong> ").append(sku.getPhoto() == null ? "-" : h(sku.getPhoto())).append("</p>");
        html.append("<p><strong>Descrizione tecnica:</strong> ")
                .append(sku.getTechnicalDescription() == null ? "-" : h(sku.getTechnicalDescription()))
                .append("</p>");
        html.append("<p><strong>Prodotti semplici associati:</strong> ");
        if (skuDetail.linkedSimpleProductCodes().isEmpty()) {
            html.append("-");
        } else {
            html.append(h(String.join(", ", skuDetail.linkedSimpleProductCodes())));
        }
        html.append("</p>");
        html.append("<div class='tree-node-actions'>");
        appendDeleteSkuForm(html, contextPath, sku.getCode());
        html.append("</div></div>");
        return html.toString();
    }

    private static void renderProductNode(
            StringBuilder html,
            SupplierViewService.ProductNode node,
            String contextPath,
            String parentCode
    ) {
        String productCode = node.product().getCode();
        html.append("<li>");
        html.append("<div class='tree-node-header'>");
        html.append("<strong>").append(h(productCode)).append(" - ").append(h(node.product().getName())).append("</strong> ");
        html.append("<span>(").append(h(String.valueOf(node.product().getType()))).append(")</span>");
        if (node.product().getDescription() != null && !node.product().getDescription().isBlank()) {
            html.append(" <span>- ").append(h(node.product().getDescription())).append("</span>");
        }
        html.append(" <span>[min: ").append(h(String.valueOf(node.product().getMinPrice())))
                .append(", max: ").append(h(String.valueOf(node.product().getMaxPrice()))).append("]</span>");
        html.append("</div>");

        html.append("<div class='tree-node-actions'>");
        if (parentCode != null) {
            html.append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='inline-form'>");
            html.append("<input type='hidden' name='action' value='remove-child'>");
            html.append("<input type='hidden' name='childProductCode' value='").append(h(productCode)).append("'>");
            html.append("<button type='submit'>RIMUOVI dal padre</button>");
            html.append("</form>");
        }
        appendDeleteProductForm(html, contextPath, productCode);
        html.append("</div>");

        if (node.product().getType() == ProductType.SIMPLE) {
            html.append("<ul>");
            for (Sku sku : node.skus()) {
                html.append("<li>");
                html.append(h(sku.getCode())).append(" - ").append(h(sku.getName()))
                        .append(" (").append(h(String.valueOf(sku.getPrice()))).append(")");
                html.append(" <form method='post' action='").append(h(contextPath)).append("/supplier/action' class='inline-form'>");
                html.append("<input type='hidden' name='action' value='remove-sku-link'>");
                html.append("<input type='hidden' name='productCode' value='").append(h(productCode)).append("'>");
                html.append("<input type='hidden' name='skuCode' value='").append(h(sku.getCode())).append("'>");
                html.append("<button type='submit'>RIMUOVI</button>");
                html.append("</form>");
                appendDeleteSkuForm(html, contextPath, sku.getCode());
                html.append("</li>");
            }
            html.append("</ul>");
        } else if (!node.children().isEmpty()) {
            html.append("<ul>");
            for (SupplierViewService.ProductNode child : node.children()) {
                renderProductNode(html, child, contextPath, productCode);
            }
            html.append("</ul>");
        }

        html.append("</li>");
    }

    private static void appendDeleteProductForm(StringBuilder html, String contextPath, String productCode) {
        html.append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='inline-form inline-danger'>");
        html.append("<input type='hidden' name='action' value='delete-product'>");
        html.append("<input type='hidden' name='productCode' value='").append(h(productCode)).append("'>");
        html.append("<button type='submit'>ELIMINA prodotto</button>");
        html.append("</form>");
    }

    private static void appendDeleteSkuForm(StringBuilder html, String contextPath, String skuCode) {
        html.append("<form method='post' action='").append(h(contextPath)).append("/supplier/action' class='inline-form inline-danger'>");
        html.append("<input type='hidden' name='action' value='delete-sku'>");
        html.append("<input type='hidden' name='skuCode' value='").append(h(skuCode)).append("'>");
        html.append("<button type='submit'>ELIMINA SKU</button>");
        html.append("</form>");
    }

    private static String h(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
