package it.polimi.tiw.configurator.web.api.common;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public final class JsonResponse {
    private JsonResponse() {
    }

    public static void ok(HttpServletResponse response, String jsonObjectBody) throws IOException {
        write(response, HttpServletResponse.SC_OK, jsonObjectBody);
    }

    public static void created(HttpServletResponse response, String jsonObjectBody) throws IOException {
        write(response, HttpServletResponse.SC_CREATED, jsonObjectBody);
    }

    public static void error(HttpServletResponse response, int status, String message) throws IOException {
        write(response, status, "{\"error\":\"" + escape(message) + "\"}");
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static void write(HttpServletResponse response, int status, String body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        response.getWriter().write(body);
    }
}



