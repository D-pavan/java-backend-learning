import { el } from "./dom.js";

export const roleBadge = (role) =>
    el("span", { class: `badge badge-${role.toLowerCase()}` }, role === "ADMIN" ? "★ Admin" : "User");

export const statusBadge = (active) =>
    el("span", { class: `badge badge-${active ? "active" : "inactive"}` }, active ? "Active" : "Inactive");

export const badges = (user) => [roleBadge(user.role), statusBadge(user.active)];
