export class ApiError extends Error {
    constructor(status, body) {
        super(body?.message ?? `Request failed (HTTP ${status})`);
        this.status = status;
        this.code = body?.code ?? "UNKNOWN";
        this.errors = body?.errors?.length ? body.errors : [this.message];
    }
}

let csrfToken = null;

async function request(method, path, { json, file } = {}) {
    const headers = { Accept: "application/json" };
    let body;
    if (json !== undefined) {
        headers["Content-Type"] = "application/json";
        body = JSON.stringify(json);
    } else if (file !== undefined) {
        headers["Content-Type"] = file.type || "application/octet-stream";
        body = file;
    }
    if (method !== "GET" && csrfToken) headers["X-CSRF-Token"] = csrfToken;

    const response = await fetch(path, { method, headers, body, credentials: "same-origin" });
    if (response.status === 204) return null;

    const data = await response.json().catch(() => null);
    if (!response.ok) throw new ApiError(response.status, data);
    return data;
}

function withQuery(path, params) {
    const query = new URLSearchParams(Object.entries(params).filter(([, value]) => value !== "" && value != null));
    return query.size ? `${path}?${query}` : path;
}

const user = (id) => `api/users/${encodeURIComponent(id)}`;

export const api = {

    async login(email, password) {
        const result = await request("POST", "api/auth/login", { json: { email, password } });
        csrfToken = result.csrfToken;
        return result.user;
    },

    register: (name, email, password) => request("POST", "api/auth/register", { json: { name, email, password } }),

    async me() {
        const result = await request("GET", "api/auth/me");
        csrfToken = result.csrfToken;
        return result.user;
    },

    async logout() {
        try {
            await request("POST", "api/auth/logout");
        } finally {
            csrfToken = null;
        }
    },

    listUsers: (filters = {}) => request("GET", withQuery("api/users", filters)),
    getUser: (id) => request("GET", user(id)),
    createUser: (fields) => request("POST", "api/users", { json: fields }),
    patchUser: (id, changes) => request("PATCH", user(id), { json: changes }),
    changeRole: (id, role) => request("PATCH", `${user(id)}/role`, { json: { role } }),
    changePassword: (id, currentPassword, newPassword) =>
        request("PATCH", `${user(id)}/password`, { json: { currentPassword, newPassword } }),
    deleteUser: (id) => request("DELETE", user(id)),

    uploadAvatar: (id, file) => request("PUT", `${user(id)}/avatar`, { file }),
    deleteAvatar: (id) => request("DELETE", `${user(id)}/avatar`),
};
