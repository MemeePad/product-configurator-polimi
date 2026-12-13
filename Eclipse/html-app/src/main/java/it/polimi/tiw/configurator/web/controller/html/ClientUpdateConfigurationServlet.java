package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.ConfigurationService;
import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import it.polimi.tiw.configurator.web.view.html.ClientConfigureHtmlPage;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@WebServlet("/client/configurations/update")
public class ClientUpdateConfigurationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ConfigurationService configurationService = new ConfigurationService();
    private final ClientViewService clientViewService = new ClientViewService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        String configurationIdRaw = trimToNull(request.getParameter("configurationId"));
        String configurationName = trimToNull(request.getParameter("configurationName"));
        String rootProductCode = trimToNull(request.getParameter("rootProductCode"));
        Map<String, String> selection = parseSelection(request);
        try {
            Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
            long configurationId = Long.parseLong(requiredValue(configurationIdRaw, "configurationId"));
            configurationName = requiredValue(configurationName, "configurationName");
            rootProductCode = requiredValue(rootProductCode, "rootProductCode");
            ensureSelectionNotEmpty(selection);

            configurationService.updateConfiguration(
                    configurationId,
                    clientUserId,
                    configurationName,
                    rootProductCode,
                    selection
            );
            FlashMessage.success(request, "Configurazione aggiornata con successo");
            response.sendRedirect(request.getContextPath() + "/client/configurations/detail?configurationId=" + configurationId);
        } catch (ValidationException | NumberFormatException ex) {
            forwardBackToConfigure(request, response, configurationIdRaw, rootProductCode, configurationName, selection, ex.getMessage());
        }
    }

    private String requiredValue(String value, String parameter) {
        if (value == null) {
            throw new ValidationException(parameter + " is required");
        }
        return value;
    }

    private Map<String, String> parseSelection(HttpServletRequest request) {
        Map<String, String> selection = new HashMap<>();
        String[] simpleCodes = request.getParameterValues("simpleProductCode");
        if (simpleCodes == null) {
            return selection;
        }
        for (String simpleCode : simpleCodes) {
            String simple = trimToNull(simpleCode);
            if (simple == null) {
                continue;
            }
            String skuCode = trimToNull(request.getParameter("sku_" + simple));
            if (skuCode != null) {
                selection.put(simple, skuCode);
            }
        }
        return selection;
    }

    private void ensureSelectionNotEmpty(Map<String, String> selection) {
        if (selection.isEmpty()) {
            throw new ValidationException("No simple products found in request");
        }
    }

    private void forwardBackToConfigure(
            HttpServletRequest request,
            HttpServletResponse response,
            String configurationIdRaw,
            String rootProductCode,
            String configurationName,
            Map<String, String> selection,
            String error
    ) throws IOException, ServletException {
        if (rootProductCode == null || configurationIdRaw == null) {
            FlashMessage.error(request, error);
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
            return;
        }

        long configurationId;
        try {
            configurationId = Long.parseLong(configurationIdRaw);
        } catch (NumberFormatException ex) {
            FlashMessage.error(request, error);
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
            return;
        }

        try {
            request.setAttribute("mode", "edit");
            request.setAttribute("configurationId", configurationId);
            request.setAttribute("configurationName", configurationName == null ? "" : configurationName);
            request.setAttribute("selectedSkuBySimpleCode", selection);
            request.setAttribute("draft", clientViewService.loadConfigurationDraft(rootProductCode));
            request.setAttribute("flashError", error);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            HtmlResponse.write(response, ClientConfigureHtmlPage.render(request));
        } catch (ValidationException ex) {
            FlashMessage.error(request, ex.getMessage());
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

