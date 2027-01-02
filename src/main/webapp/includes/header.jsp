<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${empty pageTitle ? 'PCShop - Linh kiện máy tính & Build PC' : pageTitle}"/></title>
    <meta name="pcshop-csrf-token" content="<c:out value='${csrfToken}'/>">
    <c:set var="defaultOgImage" value="${pageContext.request.scheme}://${pageContext.request.serverName}:${pageContext.request.serverPort}${pageContext.request.contextPath}/picture/hero-pc.png"/>
    <c:set var="ogTitle" value="${pageTitle}"/>
    <c:if test="${empty ogTitle}">
        <c:set var="ogTitle" value="PCShop - Linh kiện máy tính &amp; Build PC"/>
    </c:if>
    <c:set var="ogDescription" value="${pageDescription}"/>
    <c:if test="${empty ogDescription}">
        <c:set var="ogDescription" value="Mua linh kiện PC và xây dựng cấu hình máy tính phù hợp tại PCShop."/>
    </c:if>
    <meta property="og:site_name" content="PCShop">
    <meta property="og:title" content="<c:out value='${ogTitle}'/>">
    <meta property="og:description" content="<c:out value='${ogDescription}'/>">
    <meta property="og:type" content="${not empty productJsonLd ? 'product' : 'website'}">
    <meta property="og:url" content="<c:out value='${empty canonicalUrl ? pageContext.request.requestURL : canonicalUrl}'/>">
    <meta property="og:image" content="<c:out value='${empty ogImageUrl ? defaultOgImage : ogImageUrl}'/>">
    <c:if test="${not empty pageDescription}">
        <meta name="description" content="<c:out value='${pageDescription}'/>">
    </c:if>
    <c:if test="${not empty canonicalUrl}">
        <link rel="canonical" href="<c:out value='${canonicalUrl}'/>">
    </c:if>
    <c:if test="${not empty remarketingSegment and not empty remarketingTitle}">
        <meta name="pcshop-remarketing-segment" content="<c:out value='${remarketingSegment}'/>">
        <meta name="pcshop-remarketing-title" content="<c:out value='${remarketingTitle}'/>">
        <meta name="pcshop-remarketing-message" content="<c:out value='${remarketingMessage}'/>">
        <meta name="pcshop-remarketing-cta" content="<c:out value='${remarketingCta}'/>">
        <meta name="pcshop-remarketing-url" content="<c:out value='${remarketingUrl}'/>">
    </c:if>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=6">
    <c:if test="${not empty extraCss}">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/${extraCss}?v=5">
    </c:if>
    <c:if test="${not empty productJsonLd}">
        <script type="application/ld+json">${productJsonLd}</script>
    </c:if>
    <meta name="pcshop-tracking-endpoint" content="${pageContext.request.contextPath}/api/tracking">
    <script src="${pageContext.request.contextPath}/js/utm-capture.js?v=1" defer></script>
    <script src="${pageContext.request.contextPath}/js/site-tracking.js?v=3" defer></script>
    <script src="${pageContext.request.contextPath}/js/remarketing.js?v=2" defer></script>
    <style>
        body {
            font-family: 'Inter', system-ui, -apple-system, sans-serif;
            background-color: #f8fafc;
            color: #0f172a;
            margin: 0;
        }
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
        .site-header {
            background: #0f172a;
            border-bottom: 1px solid rgba(255, 255, 255, 0.08);
            position: sticky;
            top: 0;
            z-index: 1000;
            box-shadow: 0 4px 16px rgba(15, 23, 42, 0.14);
        }
        .header-inner {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 20px;
            min-height: 70px;
            max-width: 1200px;
            margin: 0 auto;
            padding: 0 20px;
            box-sizing: border-box;
        }
        .brand {
            display: inline-flex;
            align-items: center;
            gap: 10px;
            text-decoration: none;
            color: #ffffff;
            font-weight: 800;
            font-size: 1.3rem;
            letter-spacing: -0.02em;
            flex-shrink: 0;
        }
        .brand-badge {
            width: 34px;
            height: 34px;
            border-radius: 10px;
            background: linear-gradient(135deg, #2563eb 0%, #38bdf8 100%);
            color: #ffffff;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            font-weight: 800;
            font-size: 1.05rem;
            box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
        }
        .brand-accent {
            color: #38bdf8;
        }
        .nav-links {
            display: flex;
            align-items: center;
            gap: 6px;
        }
        .nav-links a {
            color: #cbd5e1;
            text-decoration: none;
            font-size: 0.92rem;
            font-weight: 600;
            padding: 8px 14px;
            border-radius: 10px;
            transition: color 0.2s, background 0.2s;
            white-space: nowrap;
        }
        .nav-links a:hover {
            color: #ffffff;
            background: rgba(255, 255, 255, 0.08);
        }
        .header-search {
            flex: 1;
            max-width: 280px;
            position: relative;
        }
        .header-search input {
            width: 100%;
            padding: 9px 14px;
            border-radius: 999px;
            border: 1px solid rgba(255, 255, 255, 0.14);
            background: rgba(255, 255, 255, 0.08);
            color: #ffffff;
            font-family: inherit;
            font-size: 0.86rem;
            outline: none;
            box-sizing: border-box;
            transition: border-color 0.2s, background 0.2s;
        }
        .header-search input::placeholder {
            color: #94a3b8;
        }
        .header-search input:focus {
            border-color: #38bdf8;
            background: rgba(255, 255, 255, 0.13);
        }
        .nav-actions {
            display: flex;
            align-items: center;
            gap: 10px;
            flex-shrink: 0;
        }
        .cart-link {
            display: inline-flex;
            align-items: center;
            gap: 8px;
            color: #e2e8f0;
            text-decoration: none;
            font-size: 0.88rem;
            font-weight: 600;
            padding: 8px 12px;
            border-radius: 10px;
            border: 1px solid rgba(255, 255, 255, 0.14);
            background: rgba(255, 255, 255, 0.06);
            transition: background 0.2s, border-color 0.2s;
            white-space: nowrap;
        }
        .cart-link:hover {
            background: rgba(255, 255, 255, 0.12);
            border-color: rgba(255, 255, 255, 0.28);
        }
        .cart-badge {
            background: #2563eb;
            color: #ffffff;
            font-size: 0.75rem;
            font-weight: 800;
            padding: 2px 7px;
            border-radius: 999px;
            min-width: 20px;
            text-align: center;
        }
        .nav-btn {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            padding: 8px 15px;
            border-radius: 10px;
            font-size: 0.88rem;
            font-weight: 700;
            text-decoration: none;
            white-space: nowrap;
            transition: background 0.2s, border-color 0.2s;
            font-family: inherit;
            cursor: pointer;
        }
        .nav-btn-outline {
            color: #e2e8f0;
            border: 1px solid rgba(255, 255, 255, 0.18);
            background: transparent;
        }
        .nav-btn-outline:hover {
            color: #ffffff;
            background: rgba(255, 255, 255, 0.1);
        }
        .nav-btn-primary {
            color: #ffffff;
            background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
            border: none;
        }
        .nav-btn-primary:hover {
            background: linear-gradient(135deg, #1d4ed8 0%, #1e40af 100%);
        }
        .nav-btn-danger {
            color: #fca5a5;
            border: 1px solid rgba(248, 113, 113, 0.35);
            background: rgba(239, 68, 68, 0.12);
        }
        .nav-btn-danger:hover {
            background: rgba(239, 68, 68, 0.24);
            color: #ffffff;
        }
        @media (max-width: 1024px) {
            .header-search { display: none; }
        }
        @media (max-width: 768px) {
            .header-inner { flex-wrap: wrap; padding: 12px 20px; }
            .nav-links { order: 3; width: 100%; overflow-x: auto; }
        }
    </style>
</head>
<body>

<header class="site-header">
    <div class="header-inner">
        <a href="${pageContext.request.contextPath}/index.jsp" class="brand">
            <span class="brand-badge">P</span>
            <span>PC<span class="brand-accent">Shop</span></span>
        </a>

        <nav class="nav-links">
            <a href="${pageContext.request.contextPath}/index.jsp">Trang chủ</a>
            <a href="${pageContext.request.contextPath}/catalog">Sản phẩm</a>
            <a href="${pageContext.request.contextPath}/pc-builder">Build PC</a>
            <a href="${pageContext.request.contextPath}/admin/dashboard">Quản trị</a>
        </nav>

        <form action="${pageContext.request.contextPath}/catalog" method="GET" class="header-search">
            <input type="text" name="keyword" value="<c:out value='${keyword}'/>" placeholder="Tìm CPU, VGA, RAM, Mainboard...">
        </form>

        <div class="nav-actions">
            <a href="${pageContext.request.contextPath}/cart" class="cart-link">
                <span>Giỏ hàng</span>
                <span class="cart-badge">${empty sessionScope.cartCount ? 0 : sessionScope.cartCount}</span>
            </a>

            <c:choose>
                <c:when test="${not empty sessionScope.user}">
                    <a href="${pageContext.request.contextPath}/profile" class="nav-btn nav-btn-outline">
                        <c:out value="${sessionScope.user.fullName}"/>
                    </a>
                    <form action="${pageContext.request.contextPath}/logout" method="post" style="margin: 0;">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <button type="submit" class="nav-btn nav-btn-danger">Đăng xuất</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login" class="nav-btn nav-btn-outline">Đăng nhập</a>
                    <a href="${pageContext.request.contextPath}/register" class="nav-btn nav-btn-primary">Đăng ký</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</header>

<main>
    <div class="container">