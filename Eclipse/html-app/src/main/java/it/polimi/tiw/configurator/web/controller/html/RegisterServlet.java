package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.UserService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import it.polimi.tiw.configurator.web.view.html.RegisterHtmlPage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        HtmlResponse.write(response, RegisterHtmlPage.render(request));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }

        try {
            userService.registerClient(
                    request.getParameter("firstName"),
                    request.getParameter("lastName"),
                    request.getParameter("username"),
                    request.getParameter("password"),
                    request.getParameter("city"),
                    request.getParameter("address"),
                    parseBirthDate(request.getParameter("birthDate"))
            );
            response.sendRedirect(request.getContextPath() + "/login?registered=1");
        } catch (ValidationException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", ex.getMessage());
            HtmlResponse.write(response, RegisterHtmlPage.render(request));
        }
    }

    private LocalDate parseBirthDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Data di nascita non valida");
        }
    }

    private boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(SessionKeys.USER_ID) != null;
    }
}

