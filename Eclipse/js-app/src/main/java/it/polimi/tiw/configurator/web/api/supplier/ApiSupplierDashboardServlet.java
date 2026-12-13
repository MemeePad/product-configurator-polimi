package it.polimi.tiw.configurator.web.api.supplier;

import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.service.SupplierViewService;
import it.polimi.tiw.configurator.model.Sku;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.stream.Collectors;

@WebServlet("/api/supplier/dashboard")
public class ApiSupplierDashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final SupplierViewService supplierViewService = new SupplierViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String query = trimToNull(request.getParameter("q"));
        SupplierViewService.SupplierDashboardData dashboard = applySearch(supplierViewService.loadDashboardData(), query);
        SupplierViewService.SupplierCreateFormData createFormData = supplierViewService.loadCreateFormData();

        StringJoiner productsJson = new StringJoiner(",", "[", "]");
        for (SupplierViewService.ProductView pv : dashboard.products()) {
            StringJoiner childJson = new StringJoiner(",", "[", "]");
            for (String code : pv.childCodes()) {
                childJson.add("\"" + JsonResponse.escape(code) + "\"");
            }

            StringJoiner skuJson = new StringJoiner(",", "[", "]");
            for (String code : pv.skuCodes()) {
                skuJson.add("\"" + JsonResponse.escape(code) + "\"");
            }

            productsJson.add("{" +
                    "\"code\":\"" + JsonResponse.escape(pv.product().getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(pv.product().getName()) + "\"," +
                    "\"type\":\"" + pv.product().getType().name() + "\"," +
                    "\"description\":\"" + JsonResponse.escape(pv.product().getDescription()) + "\"," +
                    "\"parentCode\":" + (pv.parentCode() == null ? "null" : "\"" + JsonResponse.escape(pv.parentCode()) + "\"") + "," +
                    "\"childCodes\":" + childJson + "," +
                    "\"skuCodes\":" + skuJson + "," +
                    "\"minPrice\":" + pv.product().getMinPrice() + "," +
                    "\"maxPrice\":" + pv.product().getMaxPrice() +
                    "}");
        }

        StringJoiner skusJson = new StringJoiner(",", "[", "]");
        for (Sku sku : dashboard.skus()) {
            skusJson.add("{" +
                    "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                    "\"photo\":\"" + JsonResponse.escape(sku.getPhoto()) + "\"," +
                    "\"technicalDescription\":\"" + JsonResponse.escape(sku.getTechnicalDescription()) + "\"," +
                    "\"price\":" + sku.getPrice() +
                    "}");
        }

        StringJoiner simpleSkuChoices = new StringJoiner(",", "[", "]");
        for (Sku sku : createFormData.allSkusByCodeDesc()) {
            simpleSkuChoices.add("{" +
                    "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                    "\"price\":" + sku.getPrice() +
                    "}");
        }

        StringJoiner compositeChildChoices = new StringJoiner(",", "[", "]");
        for (Product product : createFormData.availableProductsForCompositeByNameDesc()) {
            compositeChildChoices.add("{" +
                    "\"code\":\"" + JsonResponse.escape(product.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(product.getName()) + "\"," +
                    "\"type\":\"" + product.getType().name() + "\"" +
                    "}");
        }

        JsonResponse.ok(response, "{" +
                "\"query\":\"" + JsonResponse.escape(query == null ? "" : query) + "\"," +
                "\"products\":" + productsJson + "," +
                "\"skus\":" + skusJson + "," +
                "\"simpleSkuChoices\":" + simpleSkuChoices + "," +
                "\"compositeChildChoices\":" + compositeChildChoices +
                "}");
    }

    private SupplierViewService.SupplierDashboardData applySearch(
            SupplierViewService.SupplierDashboardData dashboard,
            String query
    ) {
        if (query == null) {
            return dashboard;
        }

        List<SupplierViewService.ProductView> filteredProducts = dashboard.products().stream()
                .filter(pv -> matchesProductView(pv, query))
                .collect(Collectors.toList());

        List<Sku> filteredSkus = dashboard.skus().stream()
                .filter(sku -> containsIgnoreCase(sku.getCode(), query)
                        || containsIgnoreCase(sku.getName(), query)
                        || containsIgnoreCase(sku.getTechnicalDescription(), query))
                .collect(Collectors.toList());

        return new SupplierViewService.SupplierDashboardData(filteredProducts, filteredSkus);
    }

    private boolean matchesProductView(SupplierViewService.ProductView pv, String query) {
        return containsIgnoreCase(pv.product().getCode(), query)
                || containsIgnoreCase(pv.product().getName(), query)
                || containsIgnoreCase(pv.product().getDescription(), query)
                || containsIgnoreCase(pv.parentCode(), query)
                || pv.childCodes().stream().anyMatch(code -> containsIgnoreCase(code, query))
                || pv.skuCodes().stream().anyMatch(code -> containsIgnoreCase(code, query));
    }

    private boolean containsIgnoreCase(String haystack, String needle) {
        if (haystack == null || needle == null) {
            return false;
        }
        return haystack.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}





