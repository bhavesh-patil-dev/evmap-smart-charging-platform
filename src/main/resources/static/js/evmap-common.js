/**
 * EVMap shared frontend utilities (CSRF-safe fetch, HTML escaping, status formatting).
 */
window.EVMap = (function () {
    function getCookie(name) {
        const prefix = name + "=";
        const cookies = document.cookie ? document.cookie.split(";") : [];
        for (let i = 0; i < cookies.length; i++) {
            const c = cookies[i].trim();
            if (c.startsWith(prefix)) {
                return decodeURIComponent(c.substring(prefix.length));
            }
        }
        return null;
    }

    function getCsrfToken() {
        const cookieToken = getCookie("XSRF-TOKEN");
        if (cookieToken) return cookieToken;
        const meta = document.querySelector('meta[name="_csrf"]');
        return meta ? meta.getAttribute("content") : null;
    }

    async function apiFetch(url, options = {}) {
        const method = (options.method || "GET").toUpperCase();
        const headers = new Headers(options.headers || {});
        if (!headers.has("Accept")) {
            headers.set("Accept", "application/json");
        }
        if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }
        if (method !== "GET" && method !== "HEAD" && method !== "OPTIONS") {
            let csrf = getCsrfToken();
            if (!csrf) {
                await fetch("/api/auth/csrf", { credentials: "same-origin" });
                csrf = getCsrfToken();
            }
            if (csrf) {
                headers.set("X-XSRF-TOKEN", csrf);
            }
        }

        const response = await fetch(url, {
            ...options,
            headers,
            credentials: "same-origin"
        });

        let payload = null;
        const contentType = response.headers.get("content-type") || "";
        if (contentType.includes("application/json")) {
            payload = await response.json();
        }
        if (!response.ok) {
            const msg = (payload && payload.message) ? payload.message : `Request failed (${response.status})`;
            const err = new Error(msg);
            err.status = response.status;
            err.payload = payload;
            throw err;
        }
        return payload;
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) return "";
        return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    return {
        apiFetch,
        escapeHtml,
        getCsrfToken
    };
})();
