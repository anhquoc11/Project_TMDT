(function () {
    "use strict";

    const form = document.querySelector("[data-campaign-form]");
    if (!form) return;

    const landingUrl = form.querySelector("[data-campaign-url]");
    const output = document.querySelector("[data-campaign-output]");
    const result = document.querySelector("[data-campaign-result]");
    const emptyState = document.querySelector("[data-campaign-empty]");
    const copyStatus = document.querySelector("[data-copy-status]");
    const generateButton = document.querySelector("[data-generate-campaign]");
    const fields = ["utm_source", "utm_medium", "utm_campaign", "utm_content", "utm_term"];
    const contextPath = form.dataset.contextPath || "";
    if (!landingUrl.value.trim()) {
        const editLandingPath = form.dataset.editLandingPath;
        landingUrl.value = editLandingPath
            ? new URL(contextPath + editLandingPath, window.location.origin).toString()
            : window.location.origin + contextPath + "/catalog";
    }

    function cleanValue(value) {
        return value.trim().replace(/[\u0000-\u001f\u007f]/g, "").slice(0, 120).toLowerCase();
    }

    function addUtm(destination, values) {
        fields.forEach((name) => {
            const value = cleanValue(values[name] || "");
            if (value) destination.searchParams.set(name, value);
            else destination.searchParams.delete(name);
        });
        return destination;
    }

    generateButton.addEventListener("click", function () {
        if (!form.reportValidity()) return;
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
        destination = addUtm(destination, Object.fromEntries(
            fields.map((name) => [name, form.elements[name].value])
        ));
        result.value = destination.toString();
        output.hidden = false;
        emptyState.hidden = true;
        copyStatus.textContent = "";
    });

    async function copyLink(value, field, status) {
        if (!value) return;
        try {
            await navigator.clipboard.writeText(value);
            status.textContent = "Đã sao chép liên kết campaign.";
        } catch (error) {
            field.focus();
            field.select();
            status.textContent = "Không thể tự sao chép. URL đã được chọn; hãy nhấn Ctrl+C.";
        }
    }

    document.querySelector("[data-copy-campaign]").addEventListener("click", function () {
        copyLink(result.value, result, copyStatus);
    });

    const campaignList = document.querySelector("[data-campaign-list]");
    if (campaignList) {
        campaignList.querySelectorAll("[data-saved-campaign]").forEach((row) => {
            const destination = new URL(
                contextPath + row.dataset.landingPath,
                window.location.origin
            );
            const linkField = row.querySelector("[data-saved-campaign-url]");
            const copyButton = row.querySelector("[data-copy-saved-campaign]");
            const status = row.querySelector("[data-saved-copy-status]");
            if (row.dataset.active !== "true") {
                linkField.value = "Campaign đang tạm dừng.";
                copyButton.disabled = true;
                return;
            }
            destination.searchParams.set("utm_source", row.dataset.utmSource || "");
            destination.searchParams.set("utm_medium", row.dataset.utmMedium || "");
            destination.searchParams.set("utm_campaign", row.dataset.utmCampaign || "");
            if (row.dataset.utmContent) destination.searchParams.set("utm_content", row.dataset.utmContent);
            else destination.searchParams.delete("utm_content");
            if (row.dataset.utmTerm) destination.searchParams.set("utm_term", row.dataset.utmTerm);
            else destination.searchParams.delete("utm_term");

            linkField.value = destination.toString();
            copyButton.addEventListener("click", function () {
                copyLink(linkField.value, linkField, status);
            });
        });
    }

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
