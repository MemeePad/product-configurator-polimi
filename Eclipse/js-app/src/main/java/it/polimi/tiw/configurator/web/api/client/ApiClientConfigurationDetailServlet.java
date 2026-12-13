package it.polimi.tiw.configurator.web.api.client;

import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.ValidationException;
import it.polimi.tiw.configurator.web.api.common.ApiSession;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.StringJoiner;

@WebServlet("/api/client/configurations/detail")
public class ApiClientConfigurationDetailServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            long clientUserId = ApiSession.userId(request);
            long configurationId = Long.parseLong(required(request, "configurationId"));
            ClientViewService.ConfigurationDetailData detail =
                    clientViewService.loadConfigurationDetailForClient(configurationId, clientUserId);

            StringJoiner itemsJson = new StringJoiner(",", "[", "]");
            for (ClientViewService.SelectedItemDetail item : detail.selectedItems()) {
                itemsJson.add("{" +
                        "\"simpleProductCode\":\"" + JsonResponse.escape(item.simpleProduct().getCode()) + "\"," +
                        "\"simpleProductName\":\"" + JsonResponse.escape(item.simpleProduct().getName()) + "\"," +
                        "\"skuCode\":\"" + JsonResponse.escape(item.selectedSku().getCode()) + "\"," +
                        "\"skuName\":\"" + JsonResponse.escape(item.selectedSku().getName()) + "\"," +
                        "\"technicalDescription\":\"" + JsonResponse.escape(item.selectedSku().getTechnicalDescription()) + "\"," +
                        "\"price\":" + item.selectedPrice() +
                        "}");
            }

            JsonResponse.ok(response, "{" +
                    "\"id\":" + detail.configuration().getId() + "," +
                    "\"name\":\"" + JsonResponse.escape(detail.configuration().getName()) + "\"," +
                    "\"rootProductCode\":\"" + JsonResponse.escape(detail.configuration().getRootProductCode()) + "\"," +
                    "\"createdAt\":\"" + JsonResponse.escape(String.valueOf(detail.configuration().getCreatedAt())) + "\"," +
                    "\"updatedAt\":\"" + JsonResponse.escape(String.valueOf(detail.configuration().getUpdatedAt())) + "\"," +
                    "\"totalPrice\":" + detail.totalPrice() + "," +
                    "\"items\":" + itemsJson +
                    "}");
        } catch (ValidationException | NumberFormatException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }

    private String required(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null || value.isBlank()) {
            throw new ValidationException(parameter + " is required");
        }
        return value.trim();
    }
}


