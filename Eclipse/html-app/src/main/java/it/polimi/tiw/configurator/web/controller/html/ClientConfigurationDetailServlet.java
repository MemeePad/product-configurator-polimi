package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import it.polimi.tiw.configurator.web.view.html.ClientConfigurationDetailHtmlPage;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/client/configurations/detail")
public class ClientConfigurationDetailServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        FlashMessage.consumeIntoRequest(request);

        Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        String idRaw = request.getParameter("configurationId");
        if (idRaw == null || idRaw.isBlank()) {
            FlashMessage.error(request, "configurationId is required");
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
            return;
        }

        try {
            long configurationId = Long.parseLong(idRaw.trim());
            request.setAttribute("detail", clientViewService.loadConfigurationDetailForClient(configurationId, clientUserId));
            HtmlResponse.write(response, ClientConfigurationDetailHtmlPage.render(request));
        } catch (NumberFormatException | ValidationException ex) {
            FlashMessage.error(request, ex.getMessage());
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
        }
    }
}

