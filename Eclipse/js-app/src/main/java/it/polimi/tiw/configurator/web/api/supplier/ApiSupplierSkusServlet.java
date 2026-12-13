package it.polimi.tiw.configurator.web.api.supplier;

import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.SkuService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/api/supplier/skus")
public class ApiSupplierSkusServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final SkuService skuService = new SkuService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String operation = trimToNull(request.getParameter("operation"));
            if ("update".equalsIgnoreCase(operation)) {
                Sku sku = new Sku();
                sku.setCode(requiredIntegerCode(request, "skuCode"));
                sku.setName(required(request, "skuName"));
                sku.setPhoto(trimToNull(request.getParameter("skuPhoto")));
                sku.setTechnicalDescription(trimToNull(request.getParameter("skuTechnicalDescription")));
                sku.setPrice(decimal(request, "skuPrice"));
                skuService.updateSku(sku);
                JsonResponse.ok(response, "{\"status\":\"updated\"}");
                return;
            }

            Sku sku = new Sku();
            sku.setCode(requiredIntegerCode(request, "skuCode"));
            sku.setName(required(request, "skuName"));
            sku.setPhoto(trimToNull(request.getParameter("skuPhoto")));
            sku.setTechnicalDescription(trimToNull(request.getParameter("skuTechnicalDescription")));
            sku.setPrice(decimal(request, "skuPrice"));
            skuService.createSku(sku);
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
            String skuCode = requiredIntegerCode(request, "skuCode");
            skuService.deleteSku(skuCode);
            JsonResponse.ok(response, "{\"status\":\"deleted\"}");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    private BigDecimal decimal(HttpServletRequest request, String parameter) {
        try {
            BigDecimal value = new BigDecimal(required(request, parameter));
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
}

