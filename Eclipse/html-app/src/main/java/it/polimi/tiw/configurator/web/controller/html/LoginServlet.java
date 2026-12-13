package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.model.User;
import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.service.AuthenticationService;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import it.polimi.tiw.configurator.web.view.html.LoginHtmlPage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuthenticationService authenticationService = new AuthenticationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (isLoggedIn(request)) {
            redirectToRoleDashboard(request, response, (Role) request.getSession(false).getAttribute(SessionKeys.ROLE));
            return;
        }
        HtmlResponse.write(response, LoginHtmlPage.render(request));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String username = trimToNull(request.getParameter("username"));
        String password = trimToNull(request.getParameter("password"));

        if (username == null || password == null) {
            request.setAttribute("error", "Username e password sono obbligatori");
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            HtmlResponse.write(response, LoginHtmlPage.render(request));
            return;
        }

        Optional<User> userOpt = authenticationService.authenticate(username, password);
        if (userOpt.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            request.setAttribute("error", "Credenziali non valide");
            HtmlResponse.write(response, LoginHtmlPage.render(request));
            return;
        }

        User user = userOpt.get();
        HttpSession existing = request.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }

        HttpSession session = request.getSession(true);
        session.setAttribute(SessionKeys.USER_ID, user.getId());
        session.setAttribute(SessionKeys.USERNAME, user.getUsername());
        session.setAttribute(SessionKeys.FIRST_NAME, user.getFirstName());
        session.setAttribute(SessionKeys.LAST_NAME, user.getLastName());
        session.setAttribute(SessionKeys.ROLE, user.getRole());
        session.setMaxInactiveInterval(30 * 60);

        redirectToRoleDashboard(request, response, user.getRole());
    }

    private boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(SessionKeys.USER_ID) != null;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void redirectToRoleDashboard(HttpServletRequest request, HttpServletResponse response, Role role) throws IOException {
        if (role == Role.SUPPLIER) {
            response.sendRedirect(request.getContextPath() + "/supplier/dashboard");
            return;
        }
        if (role == Role.CLIENT) {
            response.sendRedirect(request.getContextPath() + "/client/dashboard");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/login");
    }
}

