package it.polimi.tiw.configurator.web.api.client;

import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import it.polimi.tiw.configurator.web.api.common.ApiSession;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.model.Product;
import it.polimi.tiw.configurator.service.ClientViewService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.StringJoiner;

@WebServlet("/api/client/dashboard")
public class ApiClientDashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        long clientUserId = ApiSession.userId(request);
        int page = parsePositiveIntOrDefault(request.getParameter("page"), 1);
        ClientViewService.ClientDashboardData dashboard = clientViewService.loadDashboardData(clientUserId, page, 10);

        StringJoiner rootsJson = new StringJoiner(",", "[", "]");
        for (Product root : dashboard.rootProducts()) {
            rootsJson.add("{" +
                    "\"code\":\"" + JsonResponse.escape(root.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(root.getName()) + "\"," +
                    "\"type\":\"" + root.getType().name() + "\"," +
                    "\"minPrice\":" + root.getMinPrice() + "," +
                    "\"maxPrice\":" + root.getMaxPrice() +
                    "}");
        }

        StringJoiner configurationsJson = new StringJoiner(",", "[", "]");
        for (ClientViewService.ConfigurationView view : dashboard.configurations()) {
            StringJoiner itemsJson = new StringJoiner(",", "[", "]");
            for (ConfigurationItem item : view.items()) {
                itemsJson.add("{" +
                        "\"simpleProductCode\":\"" + JsonResponse.escape(item.getSimpleProductCode()) + "\"," +
                        "\"selectedSkuCode\":\"" + JsonResponse.escape(item.getSelectedSkuCode()) + "\"," +
                        "\"selectedPrice\":" + item.getSelectedPrice() +
                        "}");
            }

            configurationsJson.add("{" +
                    "\"id\":" + view.configuration().getId() + "," +
                    "\"name\":\"" + JsonResponse.escape(view.configuration().getName()) + "\"," +
                    "\"rootProductCode\":\"" + JsonResponse.escape(view.configuration().getRootProductCode()) + "\"," +
                    "\"createdAt\":\"" + JsonResponse.escape(String.valueOf(view.configuration().getCreatedAt())) + "\"," +
                    "\"updatedAt\":\"" + JsonResponse.escape(String.valueOf(view.configuration().getUpdatedAt())) + "\"," +
                    "\"totalPrice\":" + view.totalPrice() + "," +
                    "\"items\":" + itemsJson +
                    "}");
        }

        JsonResponse.ok(response, "{" +
                "\"rootProducts\":" + rootsJson + "," +
                "\"configurations\":" + configurationsJson + "," +
                "\"page\":" + dashboard.page() + "," +
                "\"pageSize\":" + dashboard.pageSize() + "," +
                "\"totalRootProducts\":" + dashboard.totalRootProducts() + "," +
                "\"hasPreviousPage\":" + dashboard.hasPreviousPage() + "," +
                "\"hasNextPage\":" + dashboard.hasNextPage() +
                "}");
    }

    private int parsePositiveIntOrDefault(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}





