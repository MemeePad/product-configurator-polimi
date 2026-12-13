package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.service.ConfigurationService;
import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.ValidationException;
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

@WebServlet("/client/configure")
public class ClientConfigureServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();
    private final ConfigurationService configurationService = new ConfigurationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String rootProductCode = trimToNull(request.getParameter("rootProductCode"));
        String configurationIdRaw = trimToNull(request.getParameter("configurationId"));
        Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);

        if (configurationIdRaw != null) {
            try {
                long configurationId = Long.parseLong(configurationIdRaw);
                Configuration configuration = configurationService.getClientConfigurationDetails(configurationId, clientUserId);
                rootProductCode = configuration.getRootProductCode();

                Map<String, String> selectedSkuBySimpleCode = new HashMap<>();
                for (ConfigurationItem item : configuration.getItems()) {
                    selectedSkuBySimpleCode.put(item.getSimpleProductCode(), item.getSelectedSkuCode());
                }

                request.setAttribute("mode", "edit");
                request.setAttribute("configurationId", configuration.getId());
                request.setAttribute("configurationName", configuration.getName());
                request.setAttribute("selectedSkuBySimpleCode", selectedSkuBySimpleCode);
            } catch (NumberFormatException ex) {
                FlashMessage.error(request, "configurationId non valido");
                response.sendRedirect(request.getContextPath() + "/client/dashboard");
                return;
            } catch (ValidationException ex) {
                FlashMessage.error(request, ex.getMessage());
                response.sendRedirect(request.getContextPath() + "/client/dashboard");
                return;
            }
        } else {
            request.setAttribute("mode", "create");
        }

        if (rootProductCode == null) {
            FlashMessage.error(request, "rootProductCode is required");
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
            return;
        }

        try {
            request.setAttribute("draft", clientViewService.loadConfigurationDraft(rootProductCode));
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

