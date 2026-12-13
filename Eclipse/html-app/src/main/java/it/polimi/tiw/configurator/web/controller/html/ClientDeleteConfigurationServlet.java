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

@WebServlet("/client/configurations/delete")
public class ClientDeleteConfigurationServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ConfigurationService configurationService = new ConfigurationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
            long configurationId = Long.parseLong(required(request, "configurationId"));

            configurationService.deleteConfiguration(configurationId, clientUserId);
            FlashMessage.success(request, "Configurazione eliminata");
        } catch (ValidationException | NumberFormatException ex) {
            FlashMessage.error(request, ex.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/client/configurations");
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null || value.isBlank()) {
            throw new ValidationException(parameter + " is required");
        }
        return value;
    }
}

