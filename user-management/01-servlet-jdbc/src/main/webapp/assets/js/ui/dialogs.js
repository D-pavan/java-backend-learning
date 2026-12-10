import { ApiError } from "../api/client.js";
import { session } from "../state/session.js";
import { $, el, show } from "./dom.js";
import { messagesOf } from "./errors.js";

document.addEventListener("click", (event) => {
    if (event.target.closest("[data-close]")) event.target.closest("dialog")?.close();
});
document.querySelectorAll("dialog").forEach((dialog) =>
    dialog.addEventListener("click", (event) => {
        if (event.target === dialog) dialog.close();
    }));

export function showErrors(container, messages) {
    container.replaceChildren(...messages.map((message) => el("li", {}, message)));
    show(container, messages.length > 0);
}

export function openFormDialog(selector, { title, values = {}, prepare, submit }) {
    const dialog = $(selector);
    const form = $("form", dialog);
    const errors = $(".form-errors", dialog);
    const button = $("button[type=submit]", form);

    form.reset();
    if (title) $(".dialog-title", dialog).textContent = title;
    Object.entries(values).forEach(([name, value]) => {
        const field = form.elements[name];
        if (field.type === "checkbox") field.checked = Boolean(value);
        else field.value = value ?? "";
    });
    prepare?.(form);
    showErrors(errors, []);

    form.onsubmit = async (event) => {
        event.preventDefault();
        button.disabled = true;
        showErrors(errors, []);
        try {
            await submit(new FormData(form), form);
            dialog.close();
        } catch (error) {
            if (error instanceof ApiError && error.status === 401) {
                dialog.close();
                session.lost();
            } else {
                showErrors(errors, messagesOf(error));
            }
        } finally {
            button.disabled = false;
        }
    };
    dialog.showModal();
    form.querySelector("input:not([type=hidden]):not([type=checkbox])")?.focus();
}

export function confirmDialog({ title, message, confirmLabel = "Confirm", danger = false, icon = "⚠️" }) {
    const dialog = $("#confirm-dialog");
    $("#confirm-icon").textContent = icon;
    $("#confirm-title").textContent = title;
    $("#confirm-message").textContent = message;
    const ok = $("#confirm-ok");
    ok.textContent = confirmLabel;
    ok.className = `btn ${danger ? "btn-danger" : "btn-primary"}`;

    return new Promise((resolve) => {
        const finish = (answer) => {
            ok.onclick = null;
            $("#confirm-cancel").onclick = null;
            dialog.onclose = null;
            if (dialog.open) dialog.close();
            resolve(answer);
        };
        ok.onclick = () => finish(true);
        $("#confirm-cancel").onclick = () => finish(false);
        dialog.onclose = () => finish(false);
        dialog.showModal();
        $("#confirm-cancel").focus();
    });
}
