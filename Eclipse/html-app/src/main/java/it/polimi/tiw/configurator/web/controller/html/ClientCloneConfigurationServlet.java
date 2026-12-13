package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.ConfigurationService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/client/configurations/clone")
public class ClientCloneConfigurationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ConfigurationService configurationService = new ConfigurationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
            long sourceConfigurationId = Long.parseLong(required(request, "sourceConfigurationId"));
            String clonedConfigurationName = required(request, "clonedConfigurationName");
            long clonedId = configurationService.cloneConfiguration(sourceConfigurationId, clientUserId, clonedConfigurationName);
            FlashMessage.success(request, "Configurazione clonata con id " + clonedId);
            response.sendRedirect(request.getContextPath() + "/client/configurations");
        } catch (ValidationException | NumberFormatException ex) {
            FlashMessage.error(request, ex.getMessage());
            response.sendRedirect(request.getContextPath() + "/client/configurations");
        }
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

