import { $ } from "./dom.js";
import { FormError } from "./errors.js";

const ALLOWED = ["image/png", "image/jpeg", "image/gif", "image/webp"];
const MAX_BYTES = 2 * 1024 * 1024;

export function pickPhoto() {
    const input = $("#photo-input");
    input.value = "";
    return new Promise((resolve) => {
        input.onchange = () => resolve(input.files[0] ?? null);
        input.oncancel = () => resolve(null);
        input.click();
    });
}

export function checkPhoto(file) {
    if (!ALLOWED.includes(file.type)) throw new FormError("Choose a PNG, JPEG, GIF or WEBP image");
    if (file.size > MAX_BYTES) throw new FormError("The image must be at most 2 MB");
}
