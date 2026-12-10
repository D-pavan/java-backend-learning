import { api } from "../api/client.js";
import { session } from "../state/session.js";
import { avatar, renderAvatar } from "../ui/avatar.js";
import { badges } from "../ui/badges.js";
import { confirmDialog, openFormDialog } from "../ui/dialogs.js";
import { $, el, show } from "../ui/dom.js";
import { handleError } from "../ui/errors.js";
import { formatDate, formatDateTime } from "../ui/format.js";
import { toast } from "../ui/toast.js";
import { changedFields, uploadPhotoFor } from "./profile.js";

let users = [];

export async function loadUsers() {
    users = await api.listUsers({ role: $("#filter-role").value, active: $("#filter-active").value });
    renderUsers();
}

function matchesSearch(user, query) {
    return !query || user.name.toLowerCase().includes(query) || user.email.toLowerCase().includes(query);
}

function renderUsers() {
    const query = $("#search").value.trim().toLowerCase();
    const shown = users
        .filter((user) => matchesSearch(user, query))
        .toSorted((a, b) => (a.role === b.role ? a.name.localeCompare(b.name) : a.role === "ADMIN" ? -1 : 1));

    $("#users-count").textContent = shown.length === users.length ? String(users.length) : `${shown.length} / ${users.length}`;
    show($("#users-empty"), shown.length === 0);
    $("#users-grid").replaceChildren(...shown.map((user, index) => {
        const card = userCard(user);
        card.style.animationDelay = `${Math.min(index, 12) * 35}ms`;
        return card;
    }));
}

function userCard(user) {
    const isMe = user.id === session.me.id;
    const open = el("div", { class: "user-open", role: "button", tabindex: "0", title: "Show details",
            onclick: () => run(() => showDetails(user.id)),
            onkeydown: (event) => event.key === "Enter" && run(() => showDetails(user.id)) },
        avatar(user),
        el("div", { class: "user-info" },
            el("p", { class: "user-name", title: user.name }, isMe ? `${user.name} (you)` : user.name),
            el("p", { class: "user-email", title: user.email }, user.email),
            el("div", { class: "badges" }, ...badges(user))));

    return el("article", { class: `card user-card${isMe ? " me" : ""}${user.active ? "" : " inactive"}` },
        open,
        el("div", { class: "card-actions" }, ...actionButtons(user, "icon-btn")));
}

function actionButtons(user, cssClass) {
    const isMe = user.id === session.me.id;
    const button = (label, title, action, extra = "") =>
        el("button", { class: `${cssClass} ${extra}`.trim(), type: "button", title,
            onclick: () => run(() => action(user)) }, label);

    return [
        button("✏️ Edit", "Edit name, email and status", editUser),
        button("📷 Photo", "Upload a new photo", changePhoto),
        user.avatar ? button("🖼️ Remove photo", "Remove the photo", removePhoto) : null,
        isMe ? null : button(user.role === "ADMIN" ? "⬇️ Make user" : "⭐ Make admin", "Change role", toggleRole),
        isMe ? null : button(user.active ? "⏸️ Deactivate" : "▶️ Activate", "Switch the account off/on", toggleActive),
        isMe ? null : button("🗑️ Delete", "Delete this user", deleteUser, "danger"),
    ].filter(Boolean);
}

async function run(action) {
    try {
        await action();
    } catch (error) {
        handleError(error);
    }
}

async function changed(user) {
    if (user && user.id === session.me.id) session.set(user);
    await loadUsers();
}

async function showDetails(id) {
    const user = await api.getUser(id);
    const dialog = $("#user-dialog");
    renderAvatar($("#details-avatar"), user);
    $("#details-name").textContent = user.name;
    $("#details-email").textContent = user.email;
    $("#details-badges").replaceChildren(...badges(user));
    const fact = (label, value) => el("div", {}, el("dt", {}, label), el("dd", {}, value));
    $("#details-facts").replaceChildren(
        fact("User ID", `#${user.id}`),
        fact("Role", user.role === "ADMIN" ? "Admin" : "User"),
        fact("Member since", formatDate(user.createdAt)),
        fact("Last updated", formatDateTime(user.updatedAt)),
        fact("Photo", user.avatar ? `${user.avatar.mediaType.replace("image/", "").toUpperCase()}, `
            + `${Math.ceil(user.avatar.sizeBytes / 1024)} KB` : "None"));
    $("#details-actions").replaceChildren(...actionButtons(user, "btn btn-soft").map((btn) => {
        btn.addEventListener("click", () => dialog.close(), { capture: true });
        return btn;
    }));
    dialog.showModal();
}

function editUser(user) {
    const isMe = user.id === session.me.id;
    openFormDialog("#edit-dialog", {
        title: isMe ? "Edit your profile" : `Edit ${user.name}`,
        values: { name: user.name, email: user.email, active: user.active },
        prepare: (form) => show(form.querySelector("[data-field=active]"), !isMe),
        submit: async (data) => {
            const updated = await api.patchUser(user.id, changedFields(user, data, { includeActive: !isMe }));
            toast(`Saved ${updated.name}`);
            await changed(updated);
        },
    });
}

async function changePhoto(user) {
    const updated = await uploadPhotoFor(user);
    if (updated) await changed(updated);
}

async function removePhoto(user) {
    const sure = await confirmDialog({ title: `Remove ${user.name}'s photo?`, message: "Their initials will show instead.",
        confirmLabel: "Remove", danger: true, icon: "🖼️" });
    if (!sure) return;
    await api.deleteAvatar(user.id);
    toast("Photo removed");
    await changed(user.id === session.me.id ? await api.me() : null);
}

async function toggleRole(user) {
    const toAdmin = user.role !== "ADMIN";
    const sure = await confirmDialog({
        title: toAdmin ? `Make ${user.name} an admin?` : `Make ${user.name} a regular user?`,
        message: toAdmin ? "Admins can see, change and delete every account." : "They lose access to the admin panel.",
        confirmLabel: toAdmin ? "Make admin" : "Make user", icon: toAdmin ? "⭐" : "⬇️",
    });
    if (!sure) return;
    const updated = await api.changeRole(user.id, toAdmin ? "ADMIN" : "USER");
    toast(`${updated.name} is now ${toAdmin ? "an admin" : "a user"}`);
    await changed(updated);
}

async function toggleActive(user) {
    if (user.active) {
        const sure = await confirmDialog({ title: `Deactivate ${user.name}?`,
            message: "They're signed out right away and can't sign in until reactivated.",
            confirmLabel: "Deactivate", danger: true, icon: "⏸️" });
        if (!sure) return;
    }
    const updated = await api.patchUser(user.id, { active: !user.active });
    toast(`${updated.name} is ${updated.active ? "active again" : "deactivated"}`);
    await changed(updated);
}

async function deleteUser(user) {
    const sure = await confirmDialog({ title: `Delete ${user.name}?`,
        message: `${user.email} and their photo are removed for good. This can't be undone.`,
        confirmLabel: "Delete", danger: true, icon: "🗑️" });
    if (!sure) return;
    await api.deleteUser(user.id);
    toast(`${user.name} was deleted`);
    await loadUsers();
}

function createUser() {
    openFormDialog("#create-dialog", {
        values: { role: "USER" },
        submit: async (data) => {
            const created = await api.createUser({
                name: data.get("name").trim(), email: data.get("email").trim(),
                password: data.get("password"), role: data.get("role"),
            });
            toast(`Created ${created.name} 🎉`);
            await loadUsers();
        },
    });
}

export function initUsers() {
    $("#search").addEventListener("input", renderUsers);
    $("#filter-role").addEventListener("change", () => run(loadUsers));
    $("#filter-active").addEventListener("change", () => run(loadUsers));
    $("#refresh-btn").addEventListener("click", () => run(async () => {
        session.set(await api.me());
        toast("Up to date");
    }));
    $("#new-user-btn").addEventListener("click", createUser);
}
