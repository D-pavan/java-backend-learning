import { api } from "../api/client.js";
import { session } from "../state/session.js";
import { renderAvatar } from "../ui/avatar.js";
import { badges } from "../ui/badges.js";
import { confirmDialog, openFormDialog } from "../ui/dialogs.js";
import { $, show } from "../ui/dom.js";
import { FormError, handleError } from "../ui/errors.js";
import { formatDate, formatDateTime } from "../ui/format.js";
import { checkPhoto, pickPhoto } from "../ui/photo.js";
import { toast } from "../ui/toast.js";

export function renderProfile(user) {
    renderAvatar($("#session-avatar"), user);
    $("#session-name").textContent = user.name;

    renderAvatar($("#profile-avatar"), user);
    $("#profile-name").textContent = user.name;
    $("#profile-email").textContent = user.email;
    $("#profile-badges").replaceChildren(...badges(user));
    $("#profile-id").textContent = `#${user.id}`;
    $("#profile-created").textContent = formatDate(user.createdAt);
    $("#profile-updated").textContent = formatDateTime(user.updatedAt);
    show($("#remove-photo-btn"), Boolean(user.avatar));
    $("#photo-btn").title = user.avatar ? "Change photo" : "Add a photo";
}

export function changedFields(user, data, { includeActive }) {
    const changes = {};
    const name = data.get("name").trim();
    const email = data.get("email").trim();
    if (name !== user.name) changes.name = name;
    if (email.toLowerCase() !== user.email) changes.email = email;
    if (includeActive) {
        const active = data.get("active") === "on";
        if (active !== user.active) changes.active = active;
    }
    if (Object.keys(changes).length === 0) throw new FormError("Nothing changed");
    return changes;
}

export async function uploadPhotoFor(user) {
    const file = await pickPhoto();
    if (!file) return null;
    checkPhoto(file);
    const updated = await api.uploadAvatar(user.id, file);
    toast(user.id === session.me.id ? "Looking good! 📸" : `Photo updated for ${user.name}`);
    return updated;
}

export function initProfile() {
    $("#edit-profile-btn").addEventListener("click", () => {
        const me = session.me;
        openFormDialog("#edit-dialog", {
            title: "Edit your profile",
            values: { name: me.name, email: me.email },
            prepare: (form) => show(form.querySelector("[data-field=active]"), false),
            submit: async (data) => {
                session.set(await api.patchUser(me.id, changedFields(me, data, { includeActive: false })));
                toast("Profile saved");
            },
        });
    });

    $("#change-password-btn").addEventListener("click", () => {
        openFormDialog("#password-dialog", {
            submit: async (data) => {
                if (data.get("newPassword") !== data.get("repeatPassword")) {
                    throw new FormError("The new passwords don't match");
                }
                await api.changePassword(session.me.id, data.get("currentPassword"), data.get("newPassword"));
                toast("Password changed 🔒");
            },
        });
    });

    $("#photo-btn").addEventListener("click", async () => {
        try {
            const updated = await uploadPhotoFor(session.me);
            if (updated) session.set(updated);
        } catch (error) {
            handleError(error);
        }
    });

    $("#remove-photo-btn").addEventListener("click", async () => {
        const sure = await confirmDialog({
            title: "Remove your photo?", message: "Your initials will show instead.", confirmLabel: "Remove", danger: true,
            icon: "🖼️",
        });
        if (!sure) return;
        try {
            await api.deleteAvatar(session.me.id);
            session.set(await api.me());
            toast("Photo removed");
        } catch (error) {
            handleError(error);
        }
    });
}
