package it.polimi.tiw.configurator.web.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public final class FlashMessage {
    private static final String FLASH_SUCCESS = "FLASH_SUCCESS";
    private static final String FLASH_ERROR = "FLASH_ERROR";

    private FlashMessage() {
    }

    public static void success(HttpServletRequest request, String message) {
        HttpSession session = request.getSession(true);
        session.setAttribute(FLASH_SUCCESS, message);
        session.removeAttribute(FLASH_ERROR);
    }

    public static void error(HttpServletRequest request, String message) {
        HttpSession session = request.getSession(true);
        session.setAttribute(FLASH_ERROR, message);
        session.removeAttribute(FLASH_SUCCESS);
    }

    public static void consumeIntoRequest(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }

        Object success = session.getAttribute(FLASH_SUCCESS);
        Object error = session.getAttribute(FLASH_ERROR);

        if (success != null) {
            request.setAttribute("flashSuccess", success.toString());
            session.removeAttribute(FLASH_SUCCESS);
        }
        if (error != null) {
            request.setAttribute("flashError", error.toString());
            session.removeAttribute(FLASH_ERROR);
        }
    }
}
