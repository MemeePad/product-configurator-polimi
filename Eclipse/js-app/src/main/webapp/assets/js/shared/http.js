const contextPath = window.APP_CONTEXT_PATH || "";

function buildUrl(path, query) {
    const url = new URL(contextPath + path, window.location.origin);
    if (query) {
        for (const [key, value] of Object.entries(query)) {
            if (value !== undefined && value !== null && value !== "") {
                url.searchParams.set(key, String(value));
            }
        }
    }
    return url.toString();
}

async function parseResponse(response) {
    const text = await response.text();
    let payload = {};
    if (text) {
        try {
            payload = JSON.parse(text);
        } catch {
            payload = { error: text };
        }
    }

    if (!response.ok) {
        if (response.status === 401 || response.status === 403) {
            window.location.href = `${contextPath}/login`;
        }
        throw new Error(payload.error || `HTTP ${response.status}`);
    }
    return payload;
}

export async function apiGet(path, query) {
    const response = await fetch(buildUrl(path, query), {
        method: "GET",
        credentials: "same-origin"
    });
    return parseResponse(response);
}

export async function apiPostForm(path, data) {
    const body = new URLSearchParams();
    for (const [key, value] of Object.entries(data || {})) {
        if (Array.isArray(value)) {
            value.forEach(v => body.append(key, String(v)));
        } else if (value !== undefined && value !== null) {
            body.append(key, String(value));
        }
    }

    const response = await fetch(buildUrl(path), {
        method: "POST",
        credentials: "same-origin",
        headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
        body
    });
    return parseResponse(response);
}

export async function apiDelete(path, query) {
    const response = await fetch(buildUrl(path, query), {
        method: "DELETE",
        credentials: "same-origin"
    });
    return parseResponse(response);
}
