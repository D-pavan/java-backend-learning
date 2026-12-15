import { api } from "../api/client.js";
import { session } from "../state/session.js";
import { showErrors } from "../ui/dialogs.js";
import { $, show } from "../ui/dom.js";
import { messagesOf } from "../ui/errors.js";
import { toast } from "../ui/toast.js";

export function selectTab(name) {
    $(".tabs").dataset.active = name;
    document.querySelectorAll(".tab").forEach((tab) => tab.classList.toggle("active", tab.dataset.tab === name));
    show($("#login-form"), name === "login");
    show($("#register-form"), name === "register");
    showErrors($("#auth-errors"), []);
}

async function submitting(form, action) {
    const button = form.querySelector("button[type=submit]");
    button.disabled = true;
    showErrors($("#auth-errors"), []);
    try {
        await action(new FormData(form));
        form.reset();
    } catch (error) {
        showErrors($("#auth-errors"), messagesOf(error));
    } finally {
        button.disabled = false;
    }
}

export function initAuth() {
    document.querySelectorAll(".tab").forEach((tab) => tab.addEventListener("click", () => selectTab(tab.dataset.tab)));

    $("#login-form").addEventListener("submit", (event) => {
        event.preventDefault();
        submitting(event.target, async (data) => {
            const user = await api.login(data.get("email"), data.get("password"));
            toast(`Welcome back, ${user.name}!`);
            session.set(user);
        });
    });

    $("#register-form").addEventListener("submit", (event) => {
        event.preventDefault();
        submitting(event.target, async (data) => {
            const email = data.get("email");
            const password = data.get("password");
            await api.register(data.get("name"), email, password);
            const user = await api.login(email, password);
            toast(`Account created. Hi ${user.name}! 🎉`);
            session.set(user);
        });
    });

    $("#logout-btn").addEventListener("click", async () => {
        try {
            await api.logout();
        } catch {
        }
        toast("You're logged out. See you soon!");
        session.set(null);
    });
}
