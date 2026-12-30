(function () {
    "use strict";

    const root = document.querySelector("[data-builder-root]");
    if (!root) return;

    const selects = Array.from(root.querySelectorAll("[data-component-select]"));
    const shareUrlInput = root.querySelector("[data-share-url]");
    const shareStatus = root.querySelector("[data-share-status]");
    const buildSelectionInput = root.querySelector("[data-build-selection]");
    const slotCount = root.querySelector("[data-slot-count]");
    const selectedCount = root.querySelector("[data-selected-count]");
    const totalPrice = root.querySelector("[data-total-price]");
    const totalPower = root.querySelector("[data-total-power]");
    const compatibilitySummary = root.querySelector("[data-compatibility-summary]");
    const formatter = new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 0 });
    const requiredSlots = new Set(["cpu", "mainboard", "ram", "vga", "ssd", "psu", "case", "cooler"]);
    let buildStarted = false;
    let completedBuildKey = "";
    let userInteracted = false;

    selects.forEach((select) => {
        Array.from(select.options).forEach((option) => {
            if (option.value && option.dataset.available !== "true") option.disabled = true;
        });
    });

    function normalizeType(value) {
        return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "")
            .toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
    }

    function slotKey(value) {
        const type = normalizeType(value);
        if (type.includes("cpu") || type.includes("processor")) return "cpu";
        if (type.includes("mainboard") || type.includes("motherboard") || type === "main") return "mainboard";
        if (type === "ram" || type.includes("memory")) return "ram";
        if (type === "vga" || type.includes("gpu") || type.includes("graphics")) return "vga";
        if (type === "ssd" || type.includes("storage") || type.includes("nvme")) return "ssd";
        if (type === "psu" || type.includes("power supply") || type.includes("nguon")) return "psu";
        if (type === "case" || type.includes("chassis") || type.includes("vo case")) return "case";
        if (type.includes("cooler") || type.includes("cooling") || type.includes("tan nhiet")) return "cooler";
        return type;
    }

    function selectedEntries() {
        return selects.filter((select) => select.value).map((select) => ({
            type: select.dataset.componentType,
            id: select.value
        }));
    }

    function makeShareUrl(entries) {
        const url = new URL(window.location.href);
        url.search = "";
        url.hash = "";
        url.searchParams.set("build", JSON.stringify(entries));
        url.searchParams.set("utm_source", "pcshop");
        url.searchParams.set("utm_medium", "share");
        url.searchParams.set("utm_campaign", "pc_builder");
        return url.toString();
    }

    function currentOption(select) {
        return select.options[select.selectedIndex] || null;
    }

    function updateSummary() {
        const entries = selectedEntries();
        const requiredSelects = selects.filter((select) => requiredSlots.has(slotKey(select.dataset.componentType)));
        const requiredSelected = requiredSelects.filter((select) => select.value);
        const chosenOptions = selects.map(currentOption).filter((option) => option && option.value);
        const price = chosenOptions.reduce((sum, option) => sum + (Number(option.dataset.price) || 0), 0);
        const power = chosenOptions.reduce((sum, option) => {
            const type = slotKey(option.closest("select").dataset.componentType);
            return sum + (type === "psu" ? 0 : (Number(option.dataset.power) || 0));
        }, 0);
        const warnings = chosenOptions.filter((option) => option.dataset.compatible === "false").length;

        selectedCount.textContent = String(entries.length);
        slotCount.textContent = String(selects.length);
        totalPrice.textContent = formatter.format(price);
        totalPower.textContent = formatter.format(power);

        selects.forEach((select) => {
            const selected = Boolean(select.value);
            const status = select.closest(".builder-slot").querySelector("[data-slot-status]");
            const message = select.closest(".builder-slot").querySelector("[data-slot-message]");
            const option = currentOption(select);
            status.textContent = selected ? "Đã chọn" : "Chưa chọn";
            status.classList.toggle("is-selected", selected);
            message.classList.toggle("is-warning", selected && option.dataset.compatible === "false");
            if (!selected) {
                message.textContent = "Chọn sản phẩm còn hàng trong nhóm này.";
            } else if (root.dataset.hasConfig !== "true") {
                message.textContent = "Chưa nhập thông số máy để kiểm tra tương thích.";
            } else if (option.dataset.compatible === "false") {
                message.textContent = option.dataset.message || "Backend đang báo có cảnh báo theo thông số đã lưu.";
            } else {
                message.textContent = option.dataset.message || "Backend báo khớp với các thông số đang lưu.";
            }
        });

        compatibilitySummary.classList.toggle("is-warning", warnings > 0);
        if (entries.length === 0) {
            compatibilitySummary.textContent = "Chọn linh kiện để bắt đầu cấu hình.";
        } else if (root.dataset.hasConfig !== "true") {
            compatibilitySummary.textContent = "Hãy nhập thông số nền để backend kiểm tra từng linh kiện; chưa có xác nhận tương thích toàn bộ cấu hình.";
        } else if (warnings > 0) {
            compatibilitySummary.textContent = warnings + " linh kiện có cảnh báo theo thông số backend hiện có. Hãy xem lại trước khi mua.";
        } else {
            compatibilitySummary.textContent = "Chưa có cảnh báo theo thông số backend hiện có. Đây chưa phải xác nhận tương thích toàn bộ cấu hình.";
        }

        shareUrlInput.value = makeShareUrl(entries);
        buildSelectionInput.value = JSON.stringify(entries);
        const hasAllRequired = requiredSelects.length === requiredSlots.size && requiredSelected.length === requiredSlots.size;
        const buildKey = JSON.stringify(entries);
        if (userInteracted && hasAllRequired && buildKey !== completedBuildKey) {
            completedBuildKey = buildKey;
            if (window.PCShopTracking) {
                window.PCShopTracking.track("build_completed", {
                    component_count: entries.length,
                    value: price,
                    currency: "VND"
                });
            }
        }
        if (!hasAllRequired) completedBuildKey = "";
    }

    function setSelection(type, id) {
        const select = selects.find((item) => item.dataset.componentType === type);
        if (!select) return false;
        const option = Array.from(select.options).find((item) => item.value === String(id));
        if (!option || option.disabled) return false;
        select.value = option.value;
        return true;
    }

    function restoreSharedBuild() {
        const params = new URLSearchParams(window.location.search);
        const sharedBuild = params.get("build") || buildSelectionInput.value;
        let invalidSelection = false;

        if (sharedBuild) {
            try {
                const entries = JSON.parse(sharedBuild);
                if (!Array.isArray(entries) || entries.length > selects.length) {
                    throw new Error("Invalid shared build shape");
                }
                entries.forEach((entry) => {
                    if (!entry || typeof entry.type !== "string" || !/^\d+$/.test(String(entry.id))
                            || !setSelection(entry.type, entry.id)) {
                        invalidSelection = true;
                    }
                });
            } catch (error) {
                invalidSelection = true;
            }
        } else if (params.has("add")) {
            const id = params.get("add");
            const option = selects.flatMap((select) => Array.from(select.options))
                .find((item) => item.value === id && !item.disabled);
            if (option) {
                const select = option.closest("select");
                select.value = id;
                userInteracted = true;
                trackSelection(select);
            } else {
                invalidSelection = true;
            }
        }

        if (invalidSelection) {
            shareStatus.textContent = "Một số sản phẩm trong liên kết không còn khả dụng; các mục hợp lệ đã được khôi phục.";
        }
    }

    function trackSelection(select) {
        if (!buildStarted) {
            buildStarted = true;
            if (window.PCShopTracking) window.PCShopTracking.track("build_started", {});
        }
        const option = currentOption(select);
        if (option && option.value && window.PCShopTracking) {
            window.PCShopTracking.track("component_selected", {
                product_id: Number(option.value),
                component_type: select.dataset.componentType,
                value: Number(option.dataset.price) || 0,
                currency: "VND"
            });
        }
    }

    selects.forEach((select) => {
        select.addEventListener("change", function () {
            userInteracted = true;
            trackSelection(select);
            updateSummary();
        });
    });

    root.querySelector("[data-reset-build]").addEventListener("click", function () {
        selects.forEach((select) => { select.value = ""; });
        buildStarted = false;
        completedBuildKey = "";
        shareStatus.textContent = "Đã xóa lựa chọn trên trang này.";
        updateSummary();
    });

    root.querySelector("[data-share-build]").addEventListener("click", async function () {
        const entries = selectedEntries();
        if (entries.length === 0) {
            shareStatus.textContent = "Chọn ít nhất một linh kiện trước khi chia sẻ.";
            return;
        }
        shareUrlInput.value = makeShareUrl(entries);
        try {
            await navigator.clipboard.writeText(shareUrlInput.value);
            shareStatus.textContent = "Đã sao chép liên kết cấu hình.";
        } catch (error) {
            shareUrlInput.focus();
            shareUrlInput.select();
            shareStatus.textContent = "Không thể tự sao chép. Liên kết đã được chọn; hãy nhấn Ctrl+C.";
        }
        if (window.PCShopTracking) {
            window.PCShopTracking.track("share_configuration", {
                component_count: entries.length
            });
        }
    });

    restoreSharedBuild();
    updateSummary();
})();
