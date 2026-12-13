import { apiDelete, apiGet, apiPostForm } from "../shared/http.js";

export function loadDashboard(page = 1) {
    return apiGet("/api/client/dashboard", { page });
}

export function loadOptions(rootProductCode) {
    return apiGet("/api/client/options", { rootProductCode });
}

export function loadOptionsForConfiguration(configurationId) {
    return apiGet("/api/client/options", { configurationId });
}

export function loadConfigurationDetail(configurationId) {
    return apiGet("/api/client/configurations/detail", { configurationId });
}

export function createConfiguration(payload) {
    return apiPostForm("/api/client/configurations", payload);
}

export function updateConfiguration(payload) {
    return apiPostForm("/api/client/configurations/update", payload);
}

export function cloneConfiguration(payload) {
    return apiPostForm("/api/client/configurations/clone", payload);
}

export function deleteConfiguration(configurationId) {
    return apiDelete("/api/client/configurations", { configurationId });
}
