<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Build PC Tự Động &amp; Kiểm Tra Tương thích | PCShop</title>
    <meta name="description" content="Chọn linh kiện PC, xem tổng giá và công suất tham khảo, đồng thời chia sẻ cấu hình bằng liên kết tại PCShop.">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=6">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/page.css?v=4">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/pc-builder.css?v=1">
</head>
<body>
    <jsp:include page="/includes/header.jsp" />

    <main class="container page-shell">
        <div class="builder-page-heading">
            <div>
                <h1 class="page-title">Build PC Tự Động</h1>
                <p class="page-subtitle">
                    Chọn linh kiện để xem tổng giá và công suất ước tính. Cảnh báo tương thích bên dưới dùng kết quả backend hiện có.
                </p>
            </div>
            <a href="${pageContext.request.contextPath}/catalog" class="btn-secondary-hero">Xem toàn bộ linh kiện</a>
        </div>

        <c:if test="${not empty success}">
            <div class="builder-notice builder-notice-success" role="status"><c:out value="${success}" /></div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="builder-notice builder-notice-error" role="alert"><c:out value="${error}" /></div>
        </c:if>

        <div class="pc-builder-layout" data-builder-root data-context-path="${pageContext.request.contextPath}"
             data-has-config="${hasConfig}">
            <section class="builder-card builder-parts-card" aria-labelledby="builderPartsTitle">
                <div class="builder-section-heading">
                    <div>
                        <span class="builder-eyebrow">CẤU HÌNH CỦA BẠN</span>
                        <h2 id="builderPartsTitle">Chọn linh kiện</h2>
                    </div>
                    <button type="button" class="builder-reset-button" data-reset-build>Làm mới</button>
                </div>

                <p class="builder-help">
                    Hệ thống tự động kiểm tra tương thích chéo CPU ↔ Mainboard (Socket), Mainboard ↔ RAM, Mainboard ↔ Case và công suất nguồn (PSU) qua API <code>/api/pc-builder/check</code>.
                </p>

                <form action="${pageContext.request.contextPath}/pc-builder" method="post" class="builder-spec-form">
                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                    <h3>Thông số nền để kiểm tra</h3>
                    <p>Backend dùng các thông số này để lọc và cảnh báo socket, RAM, form factor và công suất.</p>
                    <input type="hidden" name="build" data-build-selection
                           value="<c:out value='${param.build}'/>">
                    <div class="builder-spec-grid">
                        <div>
                            <label for="builderSocket">Socket CPU</label>
                            <input id="builderSocket" name="socket" maxlength="50"
                                   value="<c:out value='${userConfig.socket}'/>" placeholder="Ví dụ: AM5">
                        </div>
                        <div>
                            <label for="builderRamType">Chuẩn RAM</label>
                            <input id="builderRamType" name="ramType" maxlength="50"
                                   value="<c:out value='${userConfig.ramType}'/>" placeholder="Ví dụ: DDR5">
                        </div>
                        <div>
                            <label for="builderFormFactor">Form factor</label>
                            <input id="builderFormFactor" name="formFactor" maxlength="50"
                                   value="<c:out value='${userConfig.formFactor}'/>" placeholder="Ví dụ: ATX">
                        </div>
                        <div>
                            <label for="builderPsuWattage">Công suất nguồn (W)</label>
                            <input id="builderPsuWattage" type="number" name="psuWattage" min="0"
                                   value="${userConfig.psuWattage}" placeholder="Ví dụ: 750">
                        </div>
                    </div>
                    <input type="hidden" name="configName" value="<c:out value='${empty userConfig.configName ? "PC của tôi" : userConfig.configName}'/>">
                    <button type="submit" class="builder-save-specs">Lưu thông số &amp; kiểm tra</button>
                </form>

                <c:choose>
                    <c:when test="${empty componentTypes}">
                        <div class="builder-empty" role="status">
                            Chưa có linh kiện đang kinh doanh để đưa vào Build PC.
                            <a href="${pageContext.request.contextPath}/catalog">Mở danh mục sản phẩm</a>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="builder-slot-grid">
                            <c:forEach var="componentType" items="${componentTypes}">
                                <div class="builder-slot">
                                    <label for="component-${componentType}" class="builder-slot-label">
                                        <span><c:out value="${componentType}" /></span>
                                        <span class="builder-slot-status" data-slot-status>Chưa chọn</span>
                                    </label>
                                    <select id="component-${componentType}"
                                            class="builder-component-select"
                                            data-component-select
                                            data-component-type="<c:out value='${componentType}'/>">
                                        <option value="">-- Chọn <c:out value="${componentType}" /> --</option>
                                        <c:forEach var="result" items="${results}">
                                            <c:if test="${result.component.componentType == componentType}">
                                                <option value="${result.component.id}"
                                                        data-price="${result.component.price}"
                                                        data-power="${result.component.powerConsumptionW}"
                                                        data-available="${not empty result.component.firstActiveVariant and result.component.firstActiveVariant.inStock}"
                                                        data-compatible="${result.compatible}"
                                                        data-message="<c:out value='${result.messages}'/>">
                                                    <c:out value="${result.component.name}" /> —
                                                    <fmt:formatNumber value="${result.component.price}" type="number" groupingUsed="true" />₫
                                                    <c:choose>
                                                        <c:when test="${empty result.component.firstActiveVariant or not result.component.firstActiveVariant.inStock}"> · Hết hàng</c:when>
                                                        <c:when test="${not hasConfig}"> · Chưa có dữ liệu so sánh</c:when>
                                                        <c:when test="${result.compatible}"> · Theo thông số đã lưu</c:when>
                                                        <c:otherwise> · Có cảnh báo thông số</c:otherwise>
                                                    </c:choose>
                                                </option>
                                            </c:if>
                                        </c:forEach>
                                    </select>
                                    <p class="builder-slot-message" data-slot-message aria-live="polite">
                                        Chọn sản phẩm còn hàng trong nhóm này.
                                    </p>
                                </div>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>

            <aside class="builder-summary" aria-labelledby="builderSummaryTitle">
                <section class="builder-card">
                    <span class="builder-eyebrow">TÓM TẮT</span>
                    <h2 id="builderSummaryTitle">Cấu hình hiện tại</h2>

                    <div class="builder-summary-state" data-compatibility-summary role="status">
                        Chọn linh kiện để bắt đầu cấu hình.
                    </div>

                    <dl class="builder-metrics">
                        <div>
                            <dt>Linh kiện đã chọn</dt>
                            <dd><span data-selected-count>0</span> / <span data-slot-count>0</span></dd>
                        </div>
                        <div>
                            <dt>Công suất ước tính</dt>
                            <dd><span data-total-power>0</span> W</dd>
                        </div>
                    </dl>

                    <div class="builder-total-row">
                        <span>Tổng giá tham khảo</span>
                        <strong><span data-total-price>0</span>₫</strong>
                    </div>
                    <p class="builder-disclaimer">
                        Giá và tồn kho có thể thay đổi. Công suất chỉ cộng các thông số backend đang cung cấp.
                    </p>

                    <div class="builder-cart-state">
                        <form action="${pageContext.request.contextPath}/cart" method="POST" data-add-build-form style="width:100%;">
                            <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="action" value="addBuildToCart">
                            <input type="hidden" name="productIds" value="" data-build-product-ids>
                            <button type="submit" class="btn-primary-hero" style="width:100%; border:none; cursor:pointer;" data-add-build-btn disabled>
                                Thêm cả bộ vào giỏ hàng
                            </button>
                        </form>
                        <span data-build-cart-hint>Chọn ít nhất một linh kiện còn hàng để thêm cả bộ vào giỏ.</span>
                    </div>

                    <div class="builder-share">
                        <h3>Chia sẻ cấu hình</h3>
                        <p>Liên kết chỉ chứa mã sản phẩm công khai, không chứa thông tin tài khoản.</p>
                        <label for="builderShareUrl">Liên kết cấu hình</label>
                        <input id="builderShareUrl" type="url" readonly data-share-url>
                        <button type="button" class="btn-secondary-hero" data-share-build>
                            Sao chép liên kết
                        </button>
                        <p class="builder-share-status" data-share-status role="status" aria-live="polite"></p>
                    </div>
                </section>

                <section class="quote-panel" id="quote" aria-labelledby="quoteTitle">
                    <div class="quote-panel-heading">
                        <span class="quote-icon" aria-hidden="true">PDF</span>
                        <div>
                            <span class="quote-kicker">BÁO GIÁ CẤU HÌNH</span>
                            <h3 id="quoteTitle">Báo giá PDF &amp; mã xác thực</h3>
                        </div>
                    </div>
                    <p class="quote-description">
                        Tạo báo giá lưu trữ kèm chữ ký HMAC-SHA256 chống giả mạo, xuất file PDF hoặc bản in A4 tiếng Việt.
                    </p>
                    <button type="button" class="quote-download-button" data-create-quote disabled>
                        Xuất báo giá PDF &amp; xác thực <span aria-hidden="true">→</span>
                    </button>
                    <div data-quote-result hidden style="margin-top:12px; padding:12px; border-radius:10px; background:#eff6ff; border:1px solid #bfdbfe; font-size:0.8rem;">
                        <div><strong>Mã báo giá:</strong> <code data-quote-code></code></div>
                        <div style="margin-top:4px; color:#475569;">Hiệu lực đến: <span data-quote-expires></span></div>
                        <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:10px;">
                            <a data-quote-pdf href="#" style="font-weight:700; color:#1d4ed8;">Tải PDF</a>
                            <a data-quote-print href="#" target="_blank" style="font-weight:700; color:#059669;">Bản in A4</a>
                            <a data-quote-verify href="#" target="_blank" style="font-weight:700; color:#334155;">Xác minh HMAC</a>
                        </div>
                    </div>
                    <p data-quote-status role="status" aria-live="polite" style="font-size:0.78rem; color:#64748b; margin:8px 0 0;"></p>
                </section>
            </aside>
        </div>
    </main>

    <jsp:include page="/includes/footer.jsp" />
    <script src="${pageContext.request.contextPath}/js/pc-builder.js?v=2" defer></script>
</body>
</html>
