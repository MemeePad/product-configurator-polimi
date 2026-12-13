package it.polimi.tiw.configurator.web.api.supplier;

import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.service.ProductService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@WebServlet("/api/supplier/products")
public class ApiSupplierProductsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ProductService productService = new ProductService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String operation = trimToNull(request.getParameter("operation"));
            if ("update".equalsIgnoreCase(operation)) {
                productService.updateProductAttributes(
                        requiredIntegerCode(request, "productCode"),
                        required(request, "productName"),
                        trimToNull(request.getParameter("productDescription"))
                );
                JsonResponse.ok(response, "{\"status\":\"updated\"}");
                return;
            }

            ProductType productType = parseType(required(request, "productType"));
            Product product = new Product();
            product.setCode(requiredIntegerCode(request, "productCode"));
            product.setName(required(request, "productName"));
            product.setDescription(trimToNull(request.getParameter("productDescription")));
            product.setType(productType);

            if (productType == ProductType.SIMPLE) {
                List<String> skuCodes = listParameter(request, "initialSkuCodes");
                productService.createSimpleProduct(product, skuCodes);
            } else {
                List<String> childCodes = listParameter(request, "childProductCodes");
                productService.createCompositeProduct(product, childCodes);
            }

            JsonResponse.ok(response, "{\"status\":\"created\"}");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String productCode = requiredIntegerCode(request, "productCode");
            productService.deleteProduct(productCode);
            JsonResponse.ok(response, "{\"status\":\"deleted\"}");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    private ProductType parseType(String value) {
        if ("SIMPLE".equalsIgnoreCase(value)) {
            return ProductType.SIMPLE;
        }
        if ("COMPOSITE".equalsIgnoreCase(value)) {
            return ProductType.COMPOSITE;
        }
        throw new ValidationException("productType must be SIMPLE or COMPOSITE");
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = trimToNull(request.getParameter(parameter));
        if (value == null) {
            throw new ValidationException(parameter + " is required");
        }
        return value;
    }

    private String requiredIntegerCode(HttpServletRequest request, String parameter) {
        String value = required(request, parameter);
        if (!value.matches("\\d+")) {
            throw new ValidationException(parameter + " must be an integer code");
        }
        return value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<String> listParameter(HttpServletRequest request, String name) {
        String[] values = request.getParameterValues(name);
        if (values != null && values.length > 0) {
            List<String> list = Arrays.stream(values)
                    .map(this::trimToNull)
                    .filter(v -> v != null && !v.isEmpty())
                    .collect(Collectors.toList());
            if (!list.isEmpty()) {
                return list;
            }
        }

        String fallback = trimToNull(request.getParameter(name));
        if (fallback == null) {
            return List.of();
        }
        return Arrays.stream(fallback.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}

