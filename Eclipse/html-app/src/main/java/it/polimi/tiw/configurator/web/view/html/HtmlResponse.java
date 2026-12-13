package it.polimi.tiw.configurator.web.view.html;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public final class HtmlResponse {
    private HtmlResponse() {
    }

    public static void write(HttpServletResponse response, String html) throws IOException {
        response.setContentType("text/html");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(html);
    }
}

