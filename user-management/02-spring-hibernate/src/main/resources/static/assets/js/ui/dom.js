export const $ = (selector, root = document) => root.querySelector(selector);

export function el(tag, attributes = {}, ...children) {
    const node = document.createElement(tag);
    Object.entries(attributes).forEach(([name, value]) => {
        if (name.startsWith("on")) node.addEventListener(name.slice(2), value);
        else node.setAttribute(name, value);
    });
    children.filter((child) => child != null).forEach((child) => node.append(child));
    return node;
}

export function show(node, visible = true) {
    node.hidden = !visible;
}
