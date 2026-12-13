package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/home")
public class HomeServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.USER_ID) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        Role role = (Role) session.getAttribute(SessionKeys.ROLE);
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

