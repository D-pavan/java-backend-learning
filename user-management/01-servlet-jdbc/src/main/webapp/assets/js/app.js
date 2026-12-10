import { api, ApiError } from "./api/client.js";
import { selectTab, initAuth } from "./features/auth.js";
import { initProfile, renderProfile } from "./features/profile.js";
import { initUsers, loadUsers } from "./features/users.js";
import { session } from "./state/session.js";
import { $, show } from "./ui/dom.js";
import { handleError } from "./ui/errors.js";
import { toast } from "./ui/toast.js";

const VIEWS = ["#loading-view", "#auth-view", "#home-view"];

function showView(id) {
    VIEWS.forEach((view) => show($(view), view === id));
}

function showAuth() {
    show($("#session"), false);
    document.querySelectorAll("dialog[open]").forEach((dialog) => dialog.close());
    selectTab("login");
    showView("#auth-view");
}

session.onChange(async (me) => {
    if (!me) {
        showAuth();
        return;
    }
    renderProfile(me);
    show($("#session"), true);
    show($("#admin-panel"), session.isAdmin);
    show($("#users-note"), !session.isAdmin);
    showView("#home-view");
    if (session.isAdmin) {
        try {
            await loadUsers();
        } catch (error) {
            handleError(error);
        }
    }
});

session.onLost(() => {
    toast("Your session ended. Please sign in again.", "error");
    showAuth();
});

initAuth();
initProfile();
initUsers();

try {
    session.set(await api.me());
} catch (error) {
    showAuth();
    if (!(error instanceof ApiError && error.status === 401)) {
        toast("Can't reach the server. Is it running?", "error");
    }
}
