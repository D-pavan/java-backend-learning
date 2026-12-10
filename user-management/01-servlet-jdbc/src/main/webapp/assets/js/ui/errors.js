import { ApiError } from "../api/client.js";
import { session } from "../state/session.js";
import { toast } from "./toast.js";

export class FormError extends Error {}

export function messagesOf(error) {
    if (error instanceof ApiError || error instanceof FormError) return error.errors ?? [error.message];
    return ["Can't reach the server. Is it running?"];
}

export function handleError(error) {
    if (error instanceof ApiError && error.status === 401) {
        session.lost();
        return;
    }
    toast(messagesOf(error).join(" · "), "error");
}
