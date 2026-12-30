(function () {
    "use strict";

    const form = document.querySelector("[data-campaign-form]");
    if (!form) return;

    const landingUrl = form.querySelector("[data-campaign-url]");
    const output = document.querySelector("[data-campaign-output]");
    const result = document.querySelector("[data-campaign-result]");
    const emptyState = document.querySelector("[data-campaign-empty]");
    const copyStatus = document.querySelector("[data-copy-status]");
    const fields = ["utm_source", "utm_medium", "utm_campaign", "utm_content", "utm_term"];
    landingUrl.value = window.location.origin + form.dataset.contextPath + "/catalog";

    function cleanValue(value) {
        return value.trim().replace(/[\u0000-\u001f\u007f]/g, "").slice(0, 120);
    }

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        let destination;
        try {
            destination = new URL(landingUrl.value, window.location.origin);
        } catch (error) {
            landingUrl.setCustomValidity("Nhập URL trang đích hợp lệ.");
            landingUrl.reportValidity();
            return;
        }
        if (destination.origin !== window.location.origin) {
            landingUrl.setCustomValidity("Trang đích phải thuộc website PCShop hiện tại.");
            landingUrl.reportValidity();
            return;
        }
        landingUrl.setCustomValidity("");
        if (destination.username || destination.password) {
            landingUrl.setCustomValidity("URL trang đích không được chứa thông tin đăng nhập.");
            landingUrl.reportValidity();
            return;
        }

        fields.forEach((name) => {
            const value = cleanValue(form.elements[name].value);
            if (value) destination.searchParams.set(name, value);
            else destination.searchParams.delete(name);
        });
        result.value = destination.toString();
        output.hidden = false;
        emptyState.hidden = true;
        copyStatus.textContent = "";
    });

    document.querySelector("[data-copy-campaign]").addEventListener("click", async function () {
        if (!result.value) return;
        try {
            await navigator.clipboard.writeText(result.value);
            copyStatus.textContent = "Đã sao chép liên kết campaign.";
        } catch (error) {
            result.focus();
            result.select();
            copyStatus.textContent = "Không thể tự sao chép. URL đã được chọn; hãy nhấn Ctrl+C.";
        }
    });

    const segmentSelect = document.querySelector("[data-preview-segment]");
    const segmentLabels = {
        gaming: "Gaming PC",
        workstation: "Workstation",
        creator: "Creator / Streaming",
        general: "Khách hàng chung"
    };
    const previewFields = [
        ["[data-preview-title]", "[data-preview-heading]"],
        ["[data-preview-message]", "[data-preview-copy]"],
        ["[data-preview-cta]", "[data-preview-link]"]
    ];

    function updatePreview() {
        document.querySelector("[data-preview-label]").textContent = segmentLabels[segmentSelect.value];
        previewFields.forEach(([inputSelector, outputSelector]) => {
            document.querySelector(outputSelector).textContent =
                document.querySelector(inputSelector).value.trim();
        });
    }

    [segmentSelect, ...previewFields.map(([inputSelector]) => document.querySelector(inputSelector))]
        .forEach((input) => input.addEventListener("input", updatePreview));
    segmentSelect.addEventListener("change", updatePreview);
})();
