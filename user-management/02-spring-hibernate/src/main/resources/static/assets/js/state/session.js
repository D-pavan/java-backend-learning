let me = null;
const changeListeners = [];
const lostListeners = [];

export const session = {
    get me() {
        return me;
    },

    get isAdmin() {
        return me?.role === "ADMIN";
    },

    set(user) {
        me = user;
        changeListeners.forEach((listener) => listener(me));
    },

    onChange(listener) {
        changeListeners.push(listener);
    },

    lost() {
        me = null;
        lostListeners.forEach((listener) => listener());
    },

    onLost(listener) {
        lostListeners.push(listener);
    },
};
