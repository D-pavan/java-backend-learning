import { $, el } from "./dom.js";

export function toast(message, type = "success") {
    const node = el("div", { class: `toast toast-${type}` }, message);
    $("#toasts").append(node);
    setTimeout(() => {
        node.classList.add("leaving");
        node.addEventListener("animationend", () => node.remove(), { once: true });
    }, type === "error" ? 5000 : 3200);
}
