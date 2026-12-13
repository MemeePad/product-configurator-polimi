package it.polimi.tiw.configurator.web.controller.js;

import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/login")
public class JsLoginPageServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ID) != null) {
            Role role = (Role) session.getAttribute(SessionKeys.ROLE);
            if (role == Role.SUPPLIER) {
                response.sendRedirect(request.getContextPath() + "/supplier/app");
            } else if (role == Role.CLIENT) {
                response.sendRedirect(request.getContextPath() + "/client/app");
            } else {
                response.sendRedirect(request.getContextPath() + "/login");
            }
            return;
        }

        request.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(request, response);
    }
}

