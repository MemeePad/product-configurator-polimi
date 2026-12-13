package it.polimi.tiw.configurator.web.controller.html;

import it.polimi.tiw.configurator.service.SupplierViewService;
import it.polimi.tiw.configurator.service.UserService;
import it.polimi.tiw.configurator.web.SessionKeys;
import it.polimi.tiw.configurator.web.util.FlashMessage;
import it.polimi.tiw.configurator.web.view.html.HtmlResponse;
import it.polimi.tiw.configurator.web.view.html.SupplierDashboardHtmlPage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/supplier/dashboard")
public class SupplierDashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final SupplierViewService supplierViewService = new SupplierViewService();
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        FlashMessage.consumeIntoRequest(request);
        request.setAttribute("username", request.getSession(false).getAttribute(SessionKeys.USERNAME));
        request.setAttribute("role", request.getSession(false).getAttribute(SessionKeys.ROLE));
        enrichUserNameAttributes(request);

        SupplierViewService.SupplierDashboardData fullDashboard = supplierViewService.loadDashboardData();
        request.setAttribute("dashboard", fullDashboard);
        request.setAttribute("createFormData", supplierViewService.loadCreateFormData());
        consumeLastCreatedDetail(request);
        consumeFormState(request);
        handleSearchView(request);

        HtmlResponse.write(response, SupplierDashboardHtmlPage.render(request));
    }

    private void consumeLastCreatedDetail(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object createdType = session.getAttribute(SupplierActionServlet.SESSION_CREATED_TYPE);
        Object createdCode = session.getAttribute(SupplierActionServlet.SESSION_CREATED_CODE);
        session.removeAttribute(SupplierActionServlet.SESSION_CREATED_TYPE);
        session.removeAttribute(SupplierActionServlet.SESSION_CREATED_CODE);

        if (!(createdType instanceof String type) || !(createdCode instanceof String code)) {
            return;
        }

        supplierViewService.loadObjectDetail(type, code)
                .ifPresent(detail -> request.setAttribute("createdDetail", detail));
    }

    private void consumeFormState(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object state = session.getAttribute(SupplierActionServlet.SESSION_FORM_STATE);
        if (state != null) {
            request.setAttribute("formState", state);
            session.removeAttribute(SupplierActionServlet.SESSION_FORM_STATE);
        }
    }

    private void enrichUserNameAttributes(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }

        Object sessionFirstName = session.getAttribute(SessionKeys.FIRST_NAME);
        Object sessionLastName = session.getAttribute(SessionKeys.LAST_NAME);
        String firstName = sessionFirstName instanceof String s ? trimToNull(s) : null;
        String lastName = sessionLastName instanceof String s ? trimToNull(s) : null;
        if (firstName != null || lastName != null) {
            request.setAttribute("firstName", firstName);
            request.setAttribute("lastName", lastName);
            return;
        }

        Object idObj = session.getAttribute(SessionKeys.USER_ID);
        if (idObj instanceof Number number) {
            userService.findById(number.longValue()).ifPresent(user -> {
                request.setAttribute("firstName", user.getFirstName());
                request.setAttribute("lastName", user.getLastName());
            });
            if (request.getAttribute("firstName") != null || request.getAttribute("lastName") != null) {
                return;
            }
        }

        Object usernameObj = session.getAttribute(SessionKeys.USERNAME);
        if (!(usernameObj instanceof String username)) {
            return;
        }
        userService.findByUsername(username).ifPresent(user -> {
            request.setAttribute("firstName", user.getFirstName());
            request.setAttribute("lastName", user.getLastName());
        });
    }

    private void handleSearchView(HttpServletRequest request) {
        String view = trimToNull(request.getParameter("view"));
        if (!"search".equalsIgnoreCase(view)) {
            request.setAttribute("searchView", Boolean.FALSE);
            return;
        }

        request.setAttribute("searchView", Boolean.TRUE);
        String query = trimToNull(request.getParameter("q"));
        String selectedType = trimToNull(request.getParameter("type"));
        String selectedCode = trimToNull(request.getParameter("code"));
        boolean attemptedSearch = request.getParameter("q") != null;

        request.setAttribute("q", query == null ? "" : query);
        if (attemptedSearch && query == null) {
            request.setAttribute("searchError", "Il campo ricerca non puÃ² essere vuoto.");
            request.setAttribute("searchResults", List.of());
        } else {
            request.setAttribute("searchResults", query == null ? List.of() : supplierViewService.searchProductsAndSkus(query));
        }

        if (selectedType != null && selectedCode != null) {
            supplierViewService.loadObjectDetail(selectedType, selectedCode)
                    .ifPresent(detail -> request.setAttribute("selectedDetail", detail));
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}


