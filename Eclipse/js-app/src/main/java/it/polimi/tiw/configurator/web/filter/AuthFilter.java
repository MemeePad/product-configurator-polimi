package it.polimi.tiw.configurator.web.filter;

import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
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

@WebFilter(urlPatterns = {"/supplier/*", "/client/*", "/api/*"})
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
        boolean apiRequest = servletPath.startsWith("/api/");
        boolean publicEndpoint = isPublicEndpoint(servletPath);

        if (publicEndpoint) {
            chain.doFilter(request, response);
            return;
        }

        if (userId == null || role == null) {
            if (apiRequest) {
                sendJsonError(httpResponse, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            } else {
                httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
            }
            return;
        }

        if (!isRoleAllowed(servletPath, role)) {
            if (apiRequest) {
                sendJsonError(httpResponse, HttpServletResponse.SC_FORBIDDEN, "Forbidden for role " + role.name());
            } else {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden for role " + role.name());
            }
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isPublicEndpoint(String servletPath) {
        return "/api/auth/login".equals(servletPath) || "/login".equals(servletPath);
    }

    private boolean isRoleAllowed(String servletPath, Role role) {
        if (servletPath.startsWith("/api/supplier") || servletPath.startsWith("/supplier")) {
            return role == Role.SUPPLIER;
        }
        if (servletPath.startsWith("/api/client") || servletPath.startsWith("/client")) {
            return role == Role.CLIENT;
        }
        return true;
    }

    private void sendJsonError(HttpServletResponse response, int status, String message) throws IOException {
        JsonResponse.error(response, status, message);
    }
}
