(function () {
    "use strict";

    const allowedEvents = new Set([
        "page_view",
        "product_view",
        "add_to_cart",
        "build_started",
        "component_selected",
        "build_completed",
        "share_configuration",
        "begin_checkout",
        "purchase",
        "payment_failed"
    ]);
    const allowedProperties = new Set([
        "product_id",
        "variant_id",
        "component_type",
        "component_count",
        "value",
        "currency",
        "payment_method"
    ]);

    function safeProperties(properties) {
        const result = {};
        Object.keys(properties || {}).forEach((key) => {
            if (!allowedProperties.has(key)) return;
            const value = properties[key];
            if (typeof value === "number" && Number.isFinite(value)) {
                result[key] = value;
            } else if (typeof value === "string") {
                result[key] = value.replace(/[\u0000-\u001f\u007f]/g, "").slice(0, 80);
            }
        });
        return result;
    }

    function getEndpoint() {
        const meta = document.querySelector('meta[name="pcshop-tracking-endpoint"]');
        if (!meta || !meta.content.trim()) return null;
        try {
            const endpoint = new URL(meta.content, window.location.origin);
            if (endpoint.origin !== window.location.origin) {
                throw new Error("Tracking endpoint must be same-origin.");
            }
            return endpoint.toString();
        } catch (error) {
            console.error("PCShop tracking endpoint configuration is invalid.", error);
            return null;
        }
    }

    function track(eventName, properties, eventIdOverride) {
        if (!allowedEvents.has(eventName)) {
            throw new Error("Unsupported PCShop tracking event: " + eventName);
        }
        const customEventId = (typeof eventIdOverride === "string" && eventIdOverride.trim())
            ? eventIdOverride.replace(/[\u0000-\u001f\u007f]/g, "").trim().slice(0, 64)
            : "";
        const event = Object.assign({
            event_name: eventName,
            event_id: customEventId || (window.crypto && window.crypto.randomUUID
                ? window.crypto.randomUUID()
                : Date.now().toString(36) + Math.random().toString(36).slice(2)),
            occurred_at: new Date().toISOString(),
            page_path: window.location.pathname,
            utm: window.PCShopAttribution ? window.PCShopAttribution.get() : null
        }, safeProperties(properties));

        window.dataLayer = window.dataLayer || [];
        window.dataLayer.push(event);
        window.dispatchEvent(new CustomEvent("pcshop:tracking", { detail: event }));

        const endpoint = getEndpoint();
        if (endpoint) {
            const csrfMeta = document.querySelector('meta[name="pcshop-csrf-token"]');
            const headers = { "Content-Type": "application/json" };
            if (csrfMeta && csrfMeta.content.trim()) {
                headers["X-CSRF-Token"] = csrfMeta.content.trim();
            }
            fetch(endpoint, {
                method: "POST",
                credentials: "same-origin",
                headers: headers,
                body: JSON.stringify(event),
                keepalive: true
            }).catch((error) => {
                console.error("PCShop tracking event could not be delivered.", error);
            });
        }
        return event;
    }

    window.PCShopTracking = { track: track };

    if (!/(?:^|\/)admin(?:\/|$)/.test(window.location.pathname)) {
        track("page_view", {});
    }

    const product = document.querySelector("[data-product-view]");
    if (product) {
        track("product_view", { product_id: Number(product.dataset.productId) });
    }

    document.addEventListener("submit", function (event) {
        const form = event.target;
        if (!(form instanceof HTMLFormElement)) return;
        const eventName = form.dataset.trackEvent;
        if (eventName === "add_to_cart") {
            track("add_to_cart", {
                product_id: Number(form.dataset.productId),
                variant_id: Number(form.elements.variantId && form.elements.variantId.value),
                value: Number(form.dataset.productPrice),
                currency: "VND"
            });
        } else if (eventName === "begin_checkout") {
            const paymentMethod = form.querySelector('[name="paymentMethod"]:checked');
            track("begin_checkout", {
                payment_method: paymentMethod ? paymentMethod.value : ""
            });
        }
    }, true);

    const purchase = document.querySelector("[data-purchase-value]");
    if (purchase && purchase.dataset.purchaseValue.trim()) {
        const purchaseOrderId = (purchase.dataset.orderId || "").trim();
        const purchaseEventId = (purchase.dataset.eventId || "").trim()
            || (purchaseOrderId ? "purchase_order_" + purchaseOrderId : "");
        const purchaseProps = {
            value: Number(purchase.dataset.purchaseValue),
            currency: "VND"
        };
        if (purchase.dataset.paymentMethod) {
            purchaseProps.payment_method = purchase.dataset.paymentMethod;
        }
        track("purchase", purchaseProps, purchaseEventId);
    }

    const failedPayment = document.querySelector('[data-payment-failed="true"]');
    if (failedPayment) {
        const failedOrderId = (failedPayment.dataset.orderId || "").trim();
        const failedEventId = (failedPayment.dataset.eventId || "").trim()
            || (failedOrderId ? "payment_failed_order_" + failedOrderId : "");
        const failedProps = {};
        if (failedPayment.dataset.paymentMethod) {
            failedProps.payment_method = failedPayment.dataset.paymentMethod;
        }
        track("payment_failed", failedProps, failedEventId);
    }
})();
