package it.polimi.tiw.configurator.web.api.client;

import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import it.polimi.tiw.configurator.web.api.common.ApiSession;
import it.polimi.tiw.configurator.service.ConfigurationService;
import it.polimi.tiw.configurator.service.ValidationException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ApiClientConfigurationsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ConfigurationService configurationService = new ConfigurationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            long userId = ApiSession.userId(request);
            String servletPath = request.getServletPath();
            if (servletPath != null && servletPath.endsWith("/clone")) {
                cloneConfiguration(request, response, userId);
            } else if (servletPath != null && servletPath.endsWith("/update")) {
                updateConfiguration(request, response, userId);
            } else {
                createConfiguration(request, response, userId);
            }
        } catch (ValidationException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            long userId = ApiSession.userId(request);
            long configurationId = Long.parseLong(required(request, "configurationId"));
            configurationService.deleteConfiguration(configurationId, userId);
            JsonResponse.ok(response, "{\"status\":\"deleted\"}");
        } catch (ValidationException | NumberFormatException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }

    private void createConfiguration(HttpServletRequest request, HttpServletResponse response, long userId) throws IOException {
        String configurationName = required(request, "configurationName");
        String rootProductCode = required(request, "rootProductCode");
        Map<String, String> selection = parseSelection(request);
        long configurationId = configurationService.createConfiguration(userId, configurationName, rootProductCode, selection);
        JsonResponse.created(response, "{\"status\":\"created\",\"configurationId\":" + configurationId + "}");
    }

    private void updateConfiguration(HttpServletRequest request, HttpServletResponse response, long userId) throws IOException {
        long configurationId = Long.parseLong(required(request, "configurationId"));
        String configurationName = required(request, "configurationName");
        String rootProductCode = required(request, "rootProductCode");
        Map<String, String> selection = parseSelection(request);

        configurationService.updateConfiguration(configurationId, userId, configurationName, rootProductCode, selection);
        JsonResponse.ok(response, "{\"status\":\"updated\",\"configurationId\":" + configurationId + "}");
    }

    private void cloneConfiguration(HttpServletRequest request, HttpServletResponse response, long userId) throws IOException {
        long sourceConfigurationId = Long.parseLong(required(request, "sourceConfigurationId"));
        String clonedConfigurationName = required(request, "clonedConfigurationName");
        long clonedId = configurationService.cloneConfiguration(sourceConfigurationId, userId, clonedConfigurationName);
        JsonResponse.created(response, "{\"status\":\"cloned\",\"configurationId\":" + clonedId + "}");
    }

    private Map<String, String> parseSelection(HttpServletRequest request) {
        String[] simpleCodes = request.getParameterValues("simpleProductCode");
        if (simpleCodes == null || simpleCodes.length == 0) {
            throw new ValidationException("No simple products in request");
        }

        Map<String, String> selection = new HashMap<>();
        for (String simpleCode : simpleCodes) {
            String sku = required(request, "sku_" + simpleCode);
            selection.put(simpleCode, sku);
        }
        return selection;
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null || value.isBlank()) {
            throw new ValidationException(parameter + " is required");
        }
        return value.trim();
    }
}





