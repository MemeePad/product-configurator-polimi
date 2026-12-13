package it.polimi.tiw.configurator.web.filter;

import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebFilter(urlPatterns = {"/home", "/supplier/*", "/client/*", "/logout"})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        HttpSession session = httpRequest.getSession(false);
        Long userId = session == null ? null : (Long) session.getAttribute(SessionKeys.USER_ID);
        Role role = session == null ? null : (Role) session.getAttribute(SessionKeys.ROLE);

        String servletPath = httpRequest.getServletPath();
        if (userId == null || role == null) {
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
            return;
        }

        if (!isRoleAllowed(servletPath, role)) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden for role " + role.name());
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isRoleAllowed(String servletPath, Role role) {
        if (servletPath.startsWith("/supplier")) {
            return role == Role.SUPPLIER;
        }
        if (servletPath.startsWith("/client")) {
            return role == Role.CLIENT;
        }
        return true;
    }
}
