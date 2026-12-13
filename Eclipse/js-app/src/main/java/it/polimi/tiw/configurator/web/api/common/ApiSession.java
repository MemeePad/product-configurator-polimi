package it.polimi.tiw.configurator.web.api.common;

import it.polimi.tiw.configurator.model.Role;
import it.polimi.tiw.configurator.web.SessionKeys;
import jakarta.servlet.http.HttpServletRequest;

public final class ApiSession {
    private ApiSession() {
    }

    public static long userId(HttpServletRequest request) {
        return (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
    }

    public static Role role(HttpServletRequest request) {
        return (Role) request.getSession(false).getAttribute(SessionKeys.ROLE);
    }

    public static String username(HttpServletRequest request) {
        return (String) request.getSession(false).getAttribute(SessionKeys.USERNAME);
    }
}



