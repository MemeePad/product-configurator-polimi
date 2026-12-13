package it.polimi.tiw.configurator.web.controller.js;

import it.polimi.tiw.configurator.service.UserService;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/supplier/app")
public class JsSupplierAppServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        enrichUserNameAttributes(request);
        request.getRequestDispatcher("/WEB-INF/jsp/supplier/app.jsp").forward(request, response);
    }

    private void enrichUserNameAttributes(HttpServletRequest request) {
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

        Object idObj = session.getAttribute(SessionKeys.USER_ID);
        if (idObj instanceof Number number) {
            userService.findById(number.longValue()).ifPresent(user -> {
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
}

