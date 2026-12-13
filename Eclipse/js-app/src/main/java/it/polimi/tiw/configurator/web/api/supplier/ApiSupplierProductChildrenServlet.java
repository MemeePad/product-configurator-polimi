package it.polimi.tiw.configurator.web.api.supplier;

import it.polimi.tiw.configurator.service.ProductService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/supplier/product-children")
public class ApiSupplierProductChildrenServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ProductService productService = new ProductService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            productService.addChildToCompositeProduct(required(request, "parentProductCode"), required(request, "childProductCode"));
            JsonResponse.ok(response, "{\"status\":\"linked\"}");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            productService.removeChildFromCompositeProduct(required(request, "childProductCode"));
            JsonResponse.ok(response, "{\"status\":\"unlinked\"}");
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null || value.isBlank()) {
            throw new ValidationException(parameter + " is required");
        }
        return value.trim();
    }
}

