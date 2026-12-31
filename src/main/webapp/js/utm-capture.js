(function () {
    "use strict";

    const storageKey = "pcshop.utm-attribution.v1";
    const maxAgeMs = 30 * 24 * 60 * 60 * 1000;
    const fields = ["source", "medium", "campaign", "content", "term"];
    let memoryValue = null;

    function cleanValue(value) {
        return String(value || "").replace(/[\u0000-\u001f\u007f]/g, "").trim().slice(0, 120);
    }

    function readStored() {
        try {
            const raw = window.localStorage.getItem(storageKey);
            if (!raw) return memoryValue;
            const parsed = JSON.parse(raw);
            if (!parsed || !Number.isFinite(parsed.expiresAt) || parsed.expiresAt <= Date.now()) {
                window.localStorage.removeItem(storageKey);
                memoryValue = null;
                return null;
            }
            return parsed;
        } catch (error) {
            console.warn("PCShop UTM storage is unavailable; keeping attribution for this page only.", error);
            return memoryValue;
        }
    }

    function captureFromUrl() {
        const params = new URLSearchParams(window.location.search);
        const hasUtm = fields.some((field) => params.has("utm_" + field));
        if (!hasUtm) return;

        const attribution = { capturedAt: Date.now(), expiresAt: Date.now() + maxAgeMs };
        fields.forEach((field) => {
            attribution[field] = cleanValue(params.get("utm_" + field));
        });
        memoryValue = attribution;
        try {
            window.localStorage.setItem(storageKey, JSON.stringify(attribution));
        } catch (error) {
            console.warn("PCShop could not persist UTM attribution; it is available for this page only.", error);
        }
    }

    function getAttribution() {
        const stored = readStored();
        if (!stored) return null;
        const attribution = {};
        fields.forEach((field) => {
            attribution[field] = cleanValue(stored[field]);
        });
        return attribution;
    }

    function attachToForm(form) {
        const attribution = getAttribution();
        if (!attribution) return;
        fields.forEach((field) => {
            const name = "utm_" + field;
            let input = form.querySelector('input[type="hidden"][name="' + name + '"]');
            if (!input) {
                input = document.createElement("input");
                input.type = "hidden";
                input.name = name;
                form.appendChild(input);
            }
            input.value = attribution[field];
        });
    }

    captureFromUrl();
    window.PCShopAttribution = { get: getAttribution };
    document.querySelectorAll("form[data-utm-attach]").forEach(attachToForm);
    document.addEventListener("submit", function (event) {
        if (event.target instanceof HTMLFormElement && event.target.matches("form[data-utm-attach]")) {
            attachToForm(event.target);
        }
    }, true);
})();
