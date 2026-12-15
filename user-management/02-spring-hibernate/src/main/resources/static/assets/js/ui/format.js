export function initials(name) {
    const parts = name.trim().split(/\s+/);
    const first = parts[0]?.[0] ?? "?";
    const last = parts.length > 1 ? parts[parts.length - 1][0] : "";
    return (first + last).toUpperCase();
}

const GRADIENTS = [
    ["#7c3aed", "#ec4899"],
    ["#06b6d4", "#3b82f6"],
    ["#f97316", "#ef4444"],
    ["#10b981", "#06b6d4"],
    ["#8b5cf6", "#06b6d4"],
    ["#f59e0b", "#ec4899"],
    ["#14b8a6", "#84cc16"],
];

export function avatarGradient(email) {
    const hash = [...email].reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) >>> 0, 7);
    const [from, to] = GRADIENTS[hash % GRADIENTS.length];
    return `linear-gradient(135deg, ${from}, ${to})`;
}

const DATE = new Intl.DateTimeFormat(undefined, { dateStyle: "medium" });
const DATE_TIME = new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" });

export const formatDate = (iso) => DATE.format(new Date(iso));
export const formatDateTime = (iso) => DATE_TIME.format(new Date(iso));
