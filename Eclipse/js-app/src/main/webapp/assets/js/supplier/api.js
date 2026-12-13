import { apiDelete, apiGet, apiPostForm } from "../shared/http.js";

export function loadDashboard(query = "") {
    return apiGet("/api/supplier/dashboard", { q: query });
}

export function createSku(payload) {
    return apiPostForm("/api/supplier/skus", payload);
}

export function updateSku(payload) {
    return apiPostForm("/api/supplier/skus", {
        ...payload,
        operation: "update"
    });
}

export function createCompositeProduct(payload) {
    return apiPostForm("/api/supplier/products", {
        ...payload,
        productType: "COMPOSITE"
    });
}

export function updateProduct(payload) {
    return apiPostForm("/api/supplier/products", {
        ...payload,
        operation: "update"
    });
}

export function createSimpleProduct(payload) {
    return apiPostForm("/api/supplier/products", {
        ...payload,
        productType: "SIMPLE"
    });
}

export function loadDetail(type, code) {
    return apiGet("/api/supplier/detail", { type, code });
}

export function addChild(payload) {
    return apiPostForm("/api/supplier/product-children", payload);
}

export function removeChild(payload) {
    return apiDelete("/api/supplier/product-children", payload);
}

export function addSkuLink(payload) {
    return apiPostForm("/api/supplier/product-skus", payload);
}

export function removeSkuLink(payload) {
    return apiDelete("/api/supplier/product-skus", payload);
}

export function deleteSku(skuCode) {
    return apiDelete("/api/supplier/skus", { skuCode });
}

export function deleteProduct(productCode) {
    return apiDelete("/api/supplier/products", { productCode });
}
