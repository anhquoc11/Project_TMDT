<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="PCShop - Linh kiện máy tính & Build PC" scope="request"/>
<c:set var="pageDescription" value="Khám phá linh kiện PC chính hãng, xem đánh giá sản phẩm và xây dựng cấu hình máy tính phù hợp với PCShop." scope="request"/>
<jsp:include page="/includes/header.jsp"/>

<style>
    main {
        display: block !important;
        width: 100% !important;
    }
    main > .container {
        display: block !important;
        width: 100% !important;
        max-width: 1200px !important;
        margin: 0 auto !important;
        padding: 0 20px !important;
        box-sizing: border-box !important;
    }
    .home-hero-card {
        background: linear-gradient(135deg, #f8fafc 0%, #eff6ff 55%, #e0f2fe 100%);
        border: 1px solid #e2e8f0;
        border-radius: 20px;
        padding: 44px 40px;
        margin: 28px 0 24px;
        display: grid;
        grid-template-columns: 1.05fr 0.95fr;
        gap: 32px;
        align-items: center;
    }
    .hero-badge {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        background: #dbeafe;
        color: #1d4ed8;
        font-size: 0.78rem;
        font-weight: 800;
        letter-spacing: 0.04em;
        text-transform: uppercase;
        padding: 6px 14px;
        border-radius: 999px;
        margin-bottom: 16px;
    }
    .home-hero-card h1 {
        font-size: 2.5rem;
        line-height: 1.18;
        font-weight: 800;
        color: #0f172a;
        margin: 0 0 14px;
        letter-spacing: -0.02em;
    }
    .home-hero-card p {
        font-size: 1rem;
        line-height: 1.65;
        color: #475569;
        margin: 0 0 26px;
    }
    .hero-cta-group {
        display: flex;
        flex-wrap: wrap;
        gap: 12px;
    }
    .btn-hero-blue {
        display: inline-flex;
        align-items: center;
        background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
        color: #ffffff;
        padding: 12px 22px;
        border-radius: 12px;
        font-weight: 700;
        font-size: 0.94rem;
        text-decoration: none;
        box-shadow: 0 6px 16px rgba(37, 99, 235, 0.25);
    }
    .btn-hero-light {
        display: inline-flex;
        align-items: center;
        background: #ffffff;
        color: #0f172a;
        border: 1px solid #cbd5e1;
        padding: 12px 22px;
        border-radius: 12px;
        font-weight: 700;
        font-size: 0.94rem;
        text-decoration: none;
    }

    /* === KHUNG ẢNH CASE PC + BADGE NỔI === */
    .hero-visual-wrap {
        position: relative;
        display: flex;
        justify-content: center;
        align-items: center;
        min-height: 330px;
    }
    .hero-pc-img {
        max-width: 100%;
        max-height: 350px;
        object-fit: contain;
        border-radius: 16px;
        mix-blend-mode: multiply;
        filter: drop-shadow(0 18px 28px rgba(15, 23, 42, 0.16));
    }
    .float-chip {
        position: absolute;
        background: rgba(255, 255, 255, 0.96);
        border: 1px solid #e2e8f0;
        border-radius: 10px;
        padding: 8px 13px;
        font-size: 0.8rem;
        font-weight: 700;
        color: #0f172a;
        box-shadow: 0 8px 20px rgba(15, 23, 42, 0.1);
        white-space: nowrap;
    }
    .chip-cpu { top: 24px; left: -6px; }
    .chip-vga { top: 48%; left: -16px; }
    .chip-psu { bottom: 26px; left: 8px; }
    .chip-ok {
        bottom: 42%;
        right: -6px;
        background: #ecfdf5;
        border-color: #a7f3d0;
        color: #047857;
    }

    .service-strip {
        display: grid;
        grid-template-columns: repeat(4, 1fr);
        gap: 16px;
        margin-bottom: 40px;
    }
    .service-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 14px;
        padding: 16px;
        display: flex;
        align-items: center;
        gap: 12px;
        box-shadow: 0 4px 12px rgba(15, 23, 42, 0.04);
    }
    .service-icon {
        width: 42px;
        height: 42px;
        border-radius: 10px;
        background: #eff6ff;
        color: #2563eb;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 1.2rem;
        flex-shrink: 0;
    }
    .service-card h4 { font-size: 0.9rem; font-weight: 700; color: #0f172a; margin: 0 0 2px; }
    .service-card p { font-size: 0.78rem; color: #64748b; margin: 0; }
    .section-head-modern {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin: 32px 0 18px;
    }
    .section-head-modern h2 { font-size: 1.4rem; font-weight: 800; color: #0f172a; margin: 0; }
    .section-head-modern a { font-size: 0.9rem; font-weight: 700; color: #2563eb; text-decoration: none; }
    .cat-grid-modern {
        display: grid;
        grid-template-columns: repeat(4, 1fr);
        gap: 18px;
        margin-bottom: 40px;
    }
    .cat-card-modern {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 16px;
        padding: 20px;
        text-decoration: none;
        display: block;
        transition: transform 0.2s, border-color 0.2s, box-shadow 0.2s;
    }
    .cat-card-modern:hover {
        transform: translateY(-3px);
        border-color: #2563eb;
        box-shadow: 0 10px 20px rgba(15, 23, 42, 0.08);
    }
    .cat-pill {
        display: inline-block;
        background: #eff6ff;
        color: #2563eb;
        font-size: 0.76rem;
        font-weight: 800;
        padding: 4px 10px;
        border-radius: 8px;
        margin-bottom: 12px;
    }
    .cat-card-modern h3 { font-size: 1.05rem; font-weight: 800; color: #0f172a; margin: 0 0 6px; }
    .cat-card-modern p { font-size: 0.86rem; color: #64748b; line-height: 1.5; margin: 0; }
    .why-grid {
        display: grid;
        grid-template-columns: repeat(3, 1fr);
        gap: 18px;
        margin-bottom: 48px;
    }
    .why-card {
        background: #ffffff;
        border: 1px solid #e2e8f0;
        border-radius: 16px;
        padding: 22px;
        box-shadow: 0 2px 8px rgba(15, 23, 42, 0.03);
    }
    .why-card h3 { font-size: 1.02rem; font-weight: 800; color: #0f172a; margin: 0 0 8px; }
    .why-card p { font-size: 0.9rem; color: #64748b; line-height: 1.6; margin: 0; }
    @media (max-width: 1024px) {
        .home-hero-card { grid-template-columns: 1fr; padding: 32px 24px; }
        .service-strip, .cat-grid-modern { grid-template-columns: repeat(2, 1fr); }
        .why-grid { grid-template-columns: 1fr; }
        .float-chip { display: none; }
    }
    @media (max-width: 600px) {
        .home-hero-card h1 { font-size: 1.9rem; }
        .service-strip, .cat-grid-modern { grid-template-columns: 1fr; }
    }
</style>

<section class="home-hero-card">
    <div>
        <span class="hero-badge">⚡ Chính hãng • Bảo hành tận nơi</span>
        <h1>Xây dựng dàn PC mơ ước của bạn</h1>
        <p>
            Linh kiện máy tính thế hệ mới, giá cạnh tranh, tích hợp công cụ PC Builder
            tự động kiểm tra tương thích socket CPU, chuẩn RAM và công suất nguồn (W).
        </p>
        <div class="hero-cta-group">
            <a href="${pageContext.request.contextPath}/pc-builder" class="btn-hero-blue">Bắt đầu Build PC ngay</a>
            <a href="${pageContext.request.contextPath}/catalog" class="btn-hero-light">Khám phá sản phẩm</a>
        </div>
    </div>

    <div class="hero-visual-wrap">
        <img src="${pageContext.request.contextPath}/picture/hero-pc.png"
             alt="PC Gaming Build"
             class="hero-pc-img">
        <div class="float-chip chip-cpu">CPU: Intel Core i5-14400F</div>
        <div class="float-chip chip-vga">VGA: RTX 4060 Ti</div>
        <div class="float-chip chip-psu">Nguồn: 650W PSU</div>
        <div class="float-chip chip-ok">Tương thích ✓</div>
    </div>
</section>

<section class="service-strip">
    <div class="service-card">
        <div class="service-icon">🔗</div>
        <div>
            <h4>Kiểm tra tương thích</h4>
            <p>Thuật toán Socket, RAM, TDP</p>
        </div>
    </div>
    <div class="service-card">
        <div class="service-icon">📄</div>
        <div>
            <h4>Báo giá PDF xác thực</h4>
            <p>Xuất file kèm mã QR</p>
        </div>
    </div>
    <div class="service-card">
        <div class="service-icon">💳</div>
        <div>
            <h4>Trả góp 0% Sandbox</h4>
            <p>Thanh toán VNPay an toàn</p>
        </div>
    </div>
    <div class="service-card">
        <div class="service-icon">🚚</div>
        <div>
            <h4>Giao hàng &amp; Lắp đặt</h4>
            <p>Hỗ trợ tận nơi toàn quốc</p>
        </div>
    </div>
</section>

<div class="section-head-modern">
    <h2>Danh mục nổi bật</h2>
    <a href="${pageContext.request.contextPath}/catalog">Xem tất cả →</a>
</div>

<section class="cat-grid-modern">
    <a href="${pageContext.request.contextPath}/catalog?type=PCComponent" class="cat-card-modern">
        <div class="cat-pill">CPU</div>
        <h3>Vi xử lý</h3>
        <p>Intel Core &amp; AMD Ryzen đa nhân hiệu năng cao</p>
    </a>
    <a href="${pageContext.request.contextPath}/catalog?type=PCComponent" class="cat-card-modern">
        <div class="cat-pill">VGA</div>
        <h3>Card đồ họa</h3>
        <p>NVIDIA RTX &amp; AMD Radeon chiến game, đồ họa</p>
    </a>
    <a href="${pageContext.request.contextPath}/catalog?type=PCComponent" class="cat-card-modern">
        <div class="cat-pill">RAM</div>
        <h3>Bộ nhớ trong</h3>
        <p>DDR4 &amp; DDR5 tốc độ cao, tản nhiệt đẹp mắt</p>
    </a>
    <a href="${pageContext.request.contextPath}/catalog?type=Peripheral" class="cat-card-modern">
        <div class="cat-pill">GEAR</div>
        <h3>Thiết bị ngoại vi</h3>
        <p>Bàn phím cơ, chuột gaming, tai nghe chính hãng</p>
    </a>
</section>

<div class="section-head-modern">
    <h2>Vì sao chọn PCShop?</h2>
</div>

<section class="why-grid">
    <div class="why-card">
        <h3>Kiểm tra tương thích tự động</h3>
        <p>Chọn CPU, Mainboard, RAM, Case — hệ thống tự cảnh báo ngay nếu lệch socket hoặc chuẩn kích thước.</p>
    </div>
    <div class="why-card">
        <h3>Ưu đãi Voucher linh hoạt</h3>
        <p>Áp dụng mã giảm giá sản phẩm và mã miễn phí vận chuyển ngay tại bước thanh toán.</p>
    </div>
    <div class="why-card">
        <h3>Theo dõi đơn hàng dễ dàng</h3>
        <p>Quản lý địa chỉ giao hàng, xem lại lịch sử đơn và tích lũy hạng thành viên trực tuyến.</p>
    </div>
</section>

<jsp:include page="/includes/footer.jsp"/>