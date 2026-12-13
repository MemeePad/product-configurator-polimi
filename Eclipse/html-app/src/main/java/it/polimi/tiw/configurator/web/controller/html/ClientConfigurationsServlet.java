package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import it.polimi.tiw.configurator.web.view.html.ClientConfigurationsHtmlPage;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/client/configurations")
public class ClientConfigurationsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        FlashMessage.consumeIntoRequest(request);

        Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        request.setAttribute("dashboard", clientViewService.loadDashboardData(clientUserId, 1, 10));

        HtmlResponse.write(response, ClientConfigurationsHtmlPage.render(request));
    }
}

