package it.polimi.tiw.configurator.web.api.auth;

import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import it.polimi.tiw.configurator.model.User;
import it.polimi.tiw.configurator.service.AuthenticationService;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

@WebServlet("/api/auth/login")
public class ApiAuthLoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final AuthenticationService authenticationService = new AuthenticationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String username = trimToNull(request.getParameter("username"));
        String password = trimToNull(request.getParameter("password"));

        if (username == null || password == null) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, "username and password are required");
            return;
        }

        Optional<User> userOpt = authenticationService.authenticate(username, password);
        if (userOpt.isEmpty()) {
            JsonResponse.error(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid credentials");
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

        String payload = "{" +
                "\"userId\":" + user.getId() + "," +
                "\"username\":\"" + JsonResponse.escape(user.getUsername()) + "\"," +
                "\"firstName\":\"" + JsonResponse.escape(user.getFirstName()) + "\"," +
                "\"lastName\":\"" + JsonResponse.escape(user.getLastName()) + "\"," +
                "\"role\":\"" + user.getRole().name() + "\"" +
                "}";
        JsonResponse.ok(response, payload);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}





