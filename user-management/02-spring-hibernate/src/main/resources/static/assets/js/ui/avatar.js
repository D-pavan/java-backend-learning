import { el } from "./dom.js";
import { avatarGradient, initials } from "./format.js";

export function renderAvatar(node, user) {
    node.textContent = initials(user.name);
    node.style.setProperty("--avatar", avatarGradient(user.email));
    if (user.avatar) {
        const img = el("img", { src: user.avatar.url, alt: "" });
        img.addEventListener("error", () => img.remove());
        node.append(img);
    }
}

export function avatar(user, size = "md") {
    const node = el("div", { class: `avatar avatar-${size}` });
    renderAvatar(node, user);
    return node;
}
