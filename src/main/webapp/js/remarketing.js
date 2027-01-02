(function () {
    "use strict";

    const allowedSegments = new Set(["gaming", "workstation", "creator", "general"]);
    const placement = document.querySelector("[data-remarketing-placement]");
    if (!placement) return;

    const readMeta = (name) => {
        const element = document.querySelector('meta[name="' + name + '"]');
        return element ? element.content.trim() : "";
    };
    const segment = readMeta("pcshop-remarketing-segment");
    const title = readMeta("pcshop-remarketing-title");
    const message = readMeta("pcshop-remarketing-message");
    const callToAction = readMeta("pcshop-remarketing-cta");
    const target = readMeta("pcshop-remarketing-url");

    if (!allowedSegments.has(segment) || !title || !message || !callToAction || !target) return;

    let link;
    try {
        link = new URL(target, window.location.origin);
    } catch (error) {
        console.error("PCShop remarketing link is invalid.", error);
        return;
    }
    if (link.origin !== window.location.origin) return;

    const defaultUtm = {
        utm_source: "pcshop",
        utm_medium: "remarketing",
        utm_campaign: "remarketing_" + segment
    };
    Object.keys(defaultUtm).forEach((name) => {
        if (!link.searchParams.get(name)) {
            link.searchParams.set(name, defaultUtm[name]);
        }
    });

    placement.querySelector("[data-remarketing-title]").textContent = title;
    placement.querySelector("[data-remarketing-message]").textContent = message;
    const action = placement.querySelector("[data-remarketing-link]");
    action.textContent = callToAction;
    action.href = link.toString();
    action.setAttribute("aria-label", callToAction);
    placement.hidden = false;
})();
