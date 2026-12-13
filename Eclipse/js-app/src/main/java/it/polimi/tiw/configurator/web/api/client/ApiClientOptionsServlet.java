package it.polimi.tiw.configurator.web.api.client;

import it.polimi.tiw.configurator.model.Configuration;
import it.polimi.tiw.configurator.model.ConfigurationItem;
import it.polimi.tiw.configurator.web.api.common.JsonResponse;
import it.polimi.tiw.configurator.web.api.common.ApiSession;
import it.polimi.tiw.configurator.model.Sku;
import it.polimi.tiw.configurator.service.ClientViewService;
import it.polimi.tiw.configurator.service.ConfigurationService;
import it.polimi.tiw.configurator.service.ValidationException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.StringJoiner;

@WebServlet("/api/client/options")
public class ApiClientOptionsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final ClientViewService clientViewService = new ClientViewService();
    private final ConfigurationService configurationService = new ConfigurationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            String rootProductCode = trimToNull(request.getParameter("rootProductCode"));
            String configurationIdRaw = trimToNull(request.getParameter("configurationId"));
            String configurationName = "";
            String selectedSkusJson = "{}";

            if (configurationIdRaw != null) {
                long configurationId = Long.parseLong(configurationIdRaw);
                long userId = ApiSession.userId(request);
                Configuration configuration = configurationService.getClientConfigurationDetails(configurationId, userId);
                rootProductCode = configuration.getRootProductCode();
                configurationName = configuration.getName();

                StringJoiner selectedJoiner = new StringJoiner(",", "{", "}");
                for (ConfigurationItem item : configuration.getItems()) {
                    selectedJoiner.add("\"" + JsonResponse.escape(item.getSimpleProductCode()) + "\":\"" +
                            JsonResponse.escape(item.getSelectedSkuCode()) + "\"");
                }
                selectedSkusJson = selectedJoiner.toString();
            }

            ClientViewService.ConfigurationDraftData draft = clientViewService.loadConfigurationDraft(rootProductCode);

            StringJoiner simpleJson = new StringJoiner(",", "[", "]");
            for (ClientViewService.SelectableSimpleProduct selectable : draft.selectableSimpleProducts()) {
                StringJoiner skuJson = new StringJoiner(",", "[", "]");
                for (Sku sku : selectable.skus()) {
                    skuJson.add("{" +
                            "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                            "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                            "\"price\":" + sku.getPrice() +
                            "}");
                }

                simpleJson.add("{" +
                        "\"code\":\"" + JsonResponse.escape(selectable.simpleProduct().getCode()) + "\"," +
                        "\"name\":\"" + JsonResponse.escape(selectable.simpleProduct().getName()) + "\"," +
                        "\"skus\":" + skuJson +
                        "}");
            }

            String treeJson = toTreeJson(draft.rootNode());

            JsonResponse.ok(response, "{" +
                    "\"rootProductCode\":\"" + JsonResponse.escape(draft.rootProduct().getCode()) + "\"," +
                    "\"rootProductName\":\"" + JsonResponse.escape(draft.rootProduct().getName()) + "\"," +
                    "\"configurationName\":\"" + JsonResponse.escape(configurationName) + "\"," +
                    "\"selectedSkus\":" + selectedSkusJson + "," +
                    "\"tree\":" + treeJson + "," +
                    "\"simpleProducts\":" + simpleJson +
                    "}");
        } catch (ValidationException | NumberFormatException ex) {
            JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String toTreeJson(ClientViewService.ProductTreeNode node) {
        StringJoiner skusJson = new StringJoiner(",", "[", "]");
        for (Sku sku : node.availableSkus()) {
            skusJson.add("{" +
                    "\"code\":\"" + JsonResponse.escape(sku.getCode()) + "\"," +
                    "\"name\":\"" + JsonResponse.escape(sku.getName()) + "\"," +
                    "\"price\":" + sku.getPrice() + "," +
                    "\"technicalDescription\":\"" + JsonResponse.escape(sku.getTechnicalDescription()) + "\"" +
                    "}");
        }

        StringJoiner childrenJson = new StringJoiner(",", "[", "]");
        for (ClientViewService.ProductTreeNode child : node.children()) {
            childrenJson.add(toTreeJson(child));
        }

        return "{" +
                "\"code\":\"" + JsonResponse.escape(node.product().getCode()) + "\"," +
                "\"name\":\"" + JsonResponse.escape(node.product().getName()) + "\"," +
                "\"type\":\"" + node.product().getType().name() + "\"," +
                "\"children\":" + childrenJson + "," +
                "\"skus\":" + skusJson +
                "}";
    }
}





