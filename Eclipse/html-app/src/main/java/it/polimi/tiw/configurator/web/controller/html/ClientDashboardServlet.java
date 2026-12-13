package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.UserService;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import it.polimi.tiw.configurator.web.view.html.ClientDashboardHtmlPage;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/client/dashboard")
public class ClientDashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        FlashMessage.consumeIntoRequest(request);

        Long clientUserId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        int page = parsePositiveIntOrDefault(request.getParameter("page"), 1);
        request.setAttribute("username", request.getSession(false).getAttribute(SessionKeys.USERNAME));
        request.setAttribute("role", request.getSession(false).getAttribute(SessionKeys.ROLE));
        enrichUserNameAttributes(request, clientUserId);
        request.setAttribute("dashboard", clientViewService.loadDashboardData(clientUserId, page, 10));

        HtmlResponse.write(response, ClientDashboardHtmlPage.render(request));
    }

    private void enrichUserNameAttributes(HttpServletRequest request, Long clientUserId) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }

        Object sessionFirstName = session.getAttribute(SessionKeys.FIRST_NAME);
        Object sessionLastName = session.getAttribute(SessionKeys.LAST_NAME);
        String firstName = sessionFirstName instanceof String s ? trimToNull(s) : null;
        String lastName = sessionLastName instanceof String s ? trimToNull(s) : null;
        if (firstName != null || lastName != null) {
            request.setAttribute("firstName", firstName);
            request.setAttribute("lastName", lastName);
            return;
        }

        if (clientUserId != null) {
            userService.findById(clientUserId).ifPresent(user -> {
                request.setAttribute("firstName", user.getFirstName());
                request.setAttribute("lastName", user.getLastName());
            });
            if (request.getAttribute("firstName") != null || request.getAttribute("lastName") != null) {
                return;
            }
        }

        Object usernameObj = session.getAttribute(SessionKeys.USERNAME);
        if (!(usernameObj instanceof String username)) {
            return;
        }
        userService.findByUsername(username).ifPresent(user -> {
            request.setAttribute("firstName", user.getFirstName());
            request.setAttribute("lastName", user.getLastName());
        });
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private int parsePositiveIntOrDefault(String value, int fallback) {
        String raw = trimToNull(value);
        if (raw == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(raw);
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}

