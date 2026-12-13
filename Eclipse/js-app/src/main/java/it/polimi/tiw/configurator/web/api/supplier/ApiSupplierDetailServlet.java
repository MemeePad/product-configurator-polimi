package it.polimi.tiw.configurator.web.api.supplier;

import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.SupplierViewService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.StringJoiner;

public class ApiSupplierDetailServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final SupplierViewService supplierViewService = new SupplierViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String type = required(request, "type");
            String code = required(request, "code");

            SupplierViewService.ObjectDetail detail = supplierViewService.loadObjectDetail(type, code)
                    .orElseThrow(() -> new ValidationException("Oggetto non trovato"));

            if ("sku".equals(detail.kind()) && detail.skuDetail() != null) {
                Sku sku = detail.skuDetail().sku();
                StringJoiner links = new StringJoiner(",", "[", "]");
                for (String simpleCode : detail.skuDetail().linkedSimpleProductCodes()) {
                    links.add("\"" + JsonResponse.escape(simpleCode) + "\"");
                }
                JsonResponse.ok(response, "{" +
                        "\"kind\":\"sku\"," +
                        "\"sku\":{" +
                        "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                        "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                        "\"photo\":\"" + JsonResponse.escape(sku.getPhoto()) + "\"," +
                        "\"technicalDescription\":\"" + JsonResponse.escape(sku.getTechnicalDescription()) + "\"," +
                        "\"price\":" + sku.getPrice() +
                        "}," +
                        "\"linkedSimpleProductCodes\":" + links +
                        "}");
                return;
            }

            if ("product".equals(detail.kind()) && detail.productDetail() != null) {
                String nodeJson = renderProductNode(detail.productDetail().root());
                JsonResponse.ok(response, "{" +
                        "\"kind\":\"product\"," +
                        "\"product\":" + nodeJson +
                        "}");
                return;
            }

            JsonResponse.error(response, HttpServletResponse.SC_NOT_FOUND, "Dettaglio non disponibile");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    private String renderProductNode(SupplierViewService.ProductNode node) {
        StringJoiner childrenJson = new StringJoiner(",", "[", "]");
        for (SupplierViewService.ProductNode child : node.children()) {
            childrenJson.add(renderProductNode(child));
        }

        StringJoiner skusJson = new StringJoiner(",", "[", "]");
        for (Sku sku : node.skus()) {
            skusJson.add("{" +
                    "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                    "\"photo\":\"" + JsonResponse.escape(sku.getPhoto()) + "\"," +
                    "\"technicalDescription\":\"" + JsonResponse.escape(sku.getTechnicalDescription()) + "\"," +
                    "\"price\":" + sku.getPrice() +
                    "}");
        }

        return "{" +
                "\"code\":\"" + JsonResponse.escape(node.product().getCode()) + "\"," +
                "\"name\":\"" + JsonResponse.escape(node.product().getName()) + "\"," +
                "\"type\":\"" + node.product().getType().name() + "\"," +
                "\"description\":\"" + JsonResponse.escape(node.product().getDescription()) + "\"," +
                "\"minPrice\":" + node.product().getMinPrice() + "," +
                "\"maxPrice\":" + node.product().getMaxPrice() + "," +
                "\"children\":" + childrenJson + "," +
                "\"skus\":" + skusJson +
                "}";
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null || value.isBlank()) {
            throw new ValidationException(parameter + " is required");
        }
        return value.trim();
    }
}

