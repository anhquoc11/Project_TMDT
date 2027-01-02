<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Chiến dịch &amp; UTM | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=11">
</head>
<body class="admin-body">
    <div class="admin-layout">
        <jsp:include page="/admin/_sidebar.jsp">
            <jsp:param name="active" value="marketing" />
        </jsp:include>

        <main class="admin-main">
            <div class="admin-topbar">
                <div>
                    <h1>Chiến dịch &amp; UTM</h1>
                    <p>Tạo liên kết campaign nội bộ để gắn nguồn traffic và đo attribution khi backend tracking sẵn sàng.</p>
                </div>
            </div>

            <section class="card-box marketing-intro">
                <strong>Chỉ tạo link, chưa lưu chiến dịch.</strong>
                <p>Trình tạo này không gửi email, không lưu dữ liệu khách hàng và không giả lập lượt click/conversion. Việc lưu campaign, audience và báo cáo cần API/backend.</p>
            </section>

            <div class="marketing-grid">
                <section class="card-box">
                    <h2>Tạo liên kết UTM</h2>
                    <form data-campaign-form data-context-path="${pageContext.request.contextPath}">
                        <div class="form-grid">
                            <div class="form-group full">
                                <label for="campaignLandingUrl">Trang đích trong PCShop</label>
                                <input id="campaignLandingUrl" type="url" required
                                       data-campaign-url>
                            </div>
                            <div class="form-group">
                                <label for="campaignSource">Source *</label>
                                <input id="campaignSource" name="utm_source" required maxlength="120"
                                       placeholder="facebook, email, affiliate">
                            </div>
                            <div class="form-group">
                                <label for="campaignMedium">Medium *</label>
                                <select id="campaignMedium" name="utm_medium" required>
                                    <option value="">Chọn kênh</option>
                                    <option value="social">Mạng xã hội</option>
                                    <option value="email">Email</option>
                                    <option value="affiliate">Affiliate</option>
                                    <option value="cpc">Quảng cáo trả phí</option>
                                    <option value="referral">Giới thiệu</option>
                                </select>
                            </div>
                            <div class="form-group">
                                <label for="campaignName">Campaign *</label>
                                <input id="campaignName" name="utm_campaign" required maxlength="120"
                                       placeholder="summer_pc_build">
                            </div>
                            <div class="form-group">
                                <label for="campaignContent">Content</label>
                                <input id="campaignContent" name="utm_content" maxlength="120"
                                       placeholder="banner_top">
                            </div>
                            <div class="form-group full">
                                <label for="campaignTerm">Term</label>
                                <input id="campaignTerm" name="utm_term" maxlength="120"
                                       placeholder="Từ khóa tùy chọn">
                            </div>
                        </div>
                        <button type="submit" class="btn">Tạo liên kết</button>
                    </form>
                </section>

                <section class="card-box marketing-result" aria-live="polite">
                    <h2>Liên kết campaign</h2>
                    <p class="marketing-empty" data-campaign-empty>Điền thông tin campaign để tạo liên kết có thể sao chép.</p>
                    <div class="marketing-output" data-campaign-output hidden>
                        <label for="generatedCampaignUrl">URL có UTM</label>
                        <textarea id="generatedCampaignUrl" rows="5" readonly data-campaign-result></textarea>
                        <button type="button" class="btn btn-outline" data-copy-campaign>Sao chép URL</button>
                        <p class="marketing-copy-status" data-copy-status role="status"></p>
                    </div>
                    <div class="marketing-note">
                        UTM keys được chuẩn hóa thành <code>utm_source</code>, <code>utm_medium</code>,
                        <code>utm_campaign</code>, <code>utm_content</code> và <code>utm_term</code>.
                    </div>
                </section>
            </div>

            <section class="card-box marketing-preview-section">
                <h2>Xem trước nội dung remarketing</h2>
                <p class="marketing-preview-note">
                    Đây là bản xem trước nội dung theo nhóm, không phải dữ liệu thành viên của segment.
                    Segment thực tế và quyền hiển thị phải do backend cung cấp.
                </p>
                <div class="form-grid">
                    <div class="form-group">
                        <label for="previewSegment">Nhóm nội dung</label>
                        <select id="previewSegment" data-preview-segment>
                            <option value="gaming">Gaming PC</option>
                            <option value="workstation">Workstation</option>
                            <option value="creator">Creator / Streaming</option>
                            <option value="general">Khách hàng chung</option>
                        </select>
                    </div>
                    <div class="form-group">
                        <label for="previewCta">Nội dung nút</label>
                        <input id="previewCta" data-preview-cta value="Khám phá cấu hình">
                    </div>
                    <div class="form-group full">
                        <label for="previewTitle">Tiêu đề</label>
                        <input id="previewTitle" data-preview-title value="Tối ưu cấu hình PC của bạn">
                    </div>
                    <div class="form-group full">
                        <label for="previewMessage">Thông điệp</label>
                        <textarea id="previewMessage" rows="3" data-preview-message>Khám phá linh kiện phù hợp với nhu cầu sử dụng của bạn.</textarea>
                    </div>
                </div>
                <article class="remarketing-preview-card" data-preview-card>
                    <span data-preview-label>Gaming PC</span>
                    <h3 data-preview-heading>Tối ưu cấu hình PC của bạn</h3>
                    <p data-preview-copy>Khám phá linh kiện phù hợp với nhu cầu sử dụng của bạn.</p>
                    <a href="${pageContext.request.contextPath}/pc-builder" data-preview-link>Khám phá cấu hình</a>
                </article>
            </section>
        </main>
    </div>
    <script src="${pageContext.request.contextPath}/js/marketing-campaign.js?v=1" defer></script>
</body>
</html>
