package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.model.ProductType;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.ProductService;
import it.polimi.tiw.configurator.service.SkuService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/supplier/action")
public class SupplierActionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    public static final String SESSION_CREATED_TYPE = "SUPPLIER_CREATED_TYPE";
    public static final String SESSION_CREATED_CODE = "SUPPLIER_CREATED_CODE";
    public static final String SESSION_FORM_STATE = "SUPPLIER_FORM_STATE";

    private final ProductService productService = new ProductService();
    private final SkuService skuService = new SkuService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String action = trimToNull(request.getParameter("action"));

        try {
            if (action == null) {
                throw new ValidationException("Action is required");
            }

            switch (action) {
                case "create-sku" -> markCreated(request, "sku", createSku(request));
                case "delete-sku" -> deleteSku(request);
                case "create-simple-product" -> markCreated(request, "product", createSimpleProduct(request));
                case "create-composite-product" -> markCreated(request, "product", createCompositeProduct(request));
                case "delete-product" -> deleteProduct(request);
                case "add-sku-link" -> addSkuLink(request);
                case "remove-sku-link" -> removeSkuLink(request);
                case "add-child" -> addChild(request);
                case "remove-child" -> removeChild(request);
                default -> throw new ValidationException("Unsupported action: " + action);
            }

            FlashMessage.success(request, "Operazione completata: " + action);
            clearFormState(request);
        } catch (ValidationException ex) {
            storeFormState(request);
            FlashMessage.error(request, ex.getMessage());
        } catch (RuntimeException ex) {
            storeFormState(request);
            FlashMessage.error(request, "Errore inatteso: " + ex.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/supplier/dashboard");
    }

    private String createSku(HttpServletRequest request) {
        String code = requiredIntegerCode(request, "skuCode");
        String name = required(request, "skuName");
        String photo = trimToNull(request.getParameter("skuPhoto"));
        String techDescription = trimToNull(request.getParameter("skuTechnicalDescription"));
        BigDecimal price = decimal(request, "skuPrice");

        Sku sku = new Sku();
        sku.setCode(code);
        sku.setName(name);
        sku.setPhoto(photo);
        sku.setTechnicalDescription(techDescription);
        sku.setPrice(price);

        skuService.createSku(sku);
        return code;
    }

    private void deleteSku(HttpServletRequest request) {
        skuService.deleteSku(requiredIntegerCode(request, "skuCode"));
    }

    private String createSimpleProduct(HttpServletRequest request) {
        String code = requiredIntegerCode(request, "productCode");
        String name = required(request, "productName");
        String description = trimToNull(request.getParameter("productDescription"));

        String[] values = request.getParameterValues("initialSkuCodes");
        if (values == null || values.length == 0) {
            throw new ValidationException("Seleziona almeno una SKU");
        }
        List<String> skuCodes = Arrays.stream(values)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        Product product = new Product();
        product.setCode(code);
        product.setName(name);
        product.setType(ProductType.SIMPLE);
        product.setDescription(description);

        productService.createSimpleProduct(product, skuCodes);
        return code;
    }

    private String createCompositeProduct(HttpServletRequest request) {
        String code = requiredIntegerCode(request, "productCode");
        String name = required(request, "productName");
        String description = trimToNull(request.getParameter("productDescription"));
        String[] children = request.getParameterValues("childProductCodes");
        List<String> childCodes = children == null
                ? List.of()
                : Arrays.stream(children).map(String::trim).filter(s -> !s.isEmpty()).toList();

        Product product = new Product();
        product.setCode(code);
        product.setName(name);
        product.setType(ProductType.COMPOSITE);
        product.setDescription(description);

        productService.createCompositeProduct(product, childCodes);
        return code;
    }

    private void deleteProduct(HttpServletRequest request) {
        productService.deleteProduct(requiredIntegerCode(request, "productCode"));
    }

    private void addSkuLink(HttpServletRequest request) {
        String productCode = requiredIntegerCode(request, "productCode");
        String skuCode = requiredIntegerCode(request, "skuCode");
        productService.addSkuToSimpleProduct(productCode, skuCode);
    }

    private void removeSkuLink(HttpServletRequest request) {
        String productCode = requiredIntegerCode(request, "productCode");
        String skuCode = requiredIntegerCode(request, "skuCode");
        productService.removeSkuFromSimpleProduct(productCode, skuCode);
    }

    private void addChild(HttpServletRequest request) {
        String parentCode = requiredIntegerCode(request, "parentProductCode");
        String childCode = requiredIntegerCode(request, "childProductCode");
        productService.addChildToCompositeProduct(parentCode, childCode);
    }

    private void removeChild(HttpServletRequest request) {
        String childCode = requiredIntegerCode(request, "childProductCode");
        productService.removeChildFromCompositeProduct(childCode);
    }

    private BigDecimal decimal(HttpServletRequest request, String parameter) {
        String raw = required(request, parameter);
        try {
            BigDecimal value = new BigDecimal(raw);
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                throw new ValidationException(parameter + " must be >= 0");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new ValidationException(parameter + " must be a valid decimal number");
        }
    }

    private String requiredIntegerCode(HttpServletRequest request, String parameter) {
        String value = required(request, parameter);
        if (!value.matches("\\d+")) {
            throw new ValidationException(parameter + " must be an integer code");
        }
        return value;
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = trimToNull(request.getParameter(parameter));
        if (value == null) {
            throw new ValidationException(parameter + " is required");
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

    private void markCreated(HttpServletRequest request, String type, String code) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_CREATED_TYPE, type);
        session.setAttribute(SESSION_CREATED_CODE, code);
    }

    private void storeFormState(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Map<String, String[]> copy = new HashMap<>();
        for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
            copy.put(entry.getKey(), entry.getValue());
        }
        session.setAttribute(SESSION_FORM_STATE, copy);
    }

    private void clearFormState(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(SESSION_FORM_STATE);
        }
    }
}

