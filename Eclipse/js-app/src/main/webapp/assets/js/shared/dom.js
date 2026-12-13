export function escapeHtml(value) {
    const safe = value === null || value === undefined ? "" : String(value);
    return safe
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

export function mountMessage(target, message, isError = false) {
    if (!target) {
        return;
    }
    if (!message) {
        target.innerHTML = "";
        return;
    }
    const cssClass = isError ? "message message--error" : "message message--success";
    target.innerHTML = `<p class="${cssClass}">${escapeHtml(message)}</p>`;
}

export function formatPrice(value) {
    if (value === null || value === undefined || value === "") {
        return "-";
    }
    const normalized = typeof value === "string" ? value.replace(",", ".") : value;
    const numeric = Number(normalized);
    if (!Number.isFinite(numeric)) {
        return String(value);
    }
    return numeric.toFixed(2);
}
