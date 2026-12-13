package it.polimi.tiw.configurator.web.api.common;

import it.polimi.tiw.configurator.model.Role;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/session")
public class ApiSessionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long userId = ApiSession.userId(request);
        String username = ApiSession.username(request);
        Role role = ApiSession.role(request);

        String json = "{" +
                "\"userId\":" + userId + "," +
                "\"username\":\"" + JsonResponse.escape(username) + "\"," +
                "\"role\":\"" + role.name() + "\"" +
                "}";
        JsonResponse.ok(response, json);
    }
}




