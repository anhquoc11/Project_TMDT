<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Chiến dịch &amp; UTM | PCShop Admin</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/admin.css?v=12">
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
                    <p>Lưu, chỉnh sửa và quản lý trạng thái campaign; sao chép link UTM để triển khai.</p>
                </div>
            </div>

            <c:if test="${not empty success}">
                <div class="marketing-flash marketing-flash-success" role="status"><c:out value="${success}"/></div>
            </c:if>
            <c:if test="${not empty error}">
                <div class="marketing-flash marketing-flash-error" role="alert"><c:out value="${error}"/></div>
            </c:if>

            <section class="card-box marketing-intro">
                <strong>Campaign được lưu trong hệ thống.</strong>
                <p>Trang này quản lý thông tin và trạng thái campaign, đồng thời tạo link UTM. Hệ thống không tự gửi email/quảng cáo; lượt truy cập và chuyển đổi được ghi nhận riêng qua tracking.</p>
            </section>

            <div class="marketing-grid">
                <section class="card-box">
                    <h2><c:choose><c:when test="${not empty campaignForm.id}">Chỉnh sửa campaign</c:when><c:otherwise>Tạo campaign</c:otherwise></c:choose></h2>
                    <form action="${pageContext.request.contextPath}/admin/marketing" method="post"
                          data-campaign-form data-context-path="${pageContext.request.contextPath}"
                          data-edit-landing-path="<c:out value='${campaignForm.landingPath}'/>">
                        <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="action" value="saveCampaign">
                        <input type="hidden" name="campaignId" value="<c:out value='${campaignForm.id}'/>">
                        <div class="form-grid">
                            <div class="form-group full">
                                <label for="campaignLandingUrl">Trang đích trong PCShop</label>
                                <input id="campaignLandingUrl" name="landingUrl" type="url" required
                                       maxlength="1500" data-campaign-url
                                       value="<c:out value='${submittedLandingUrl}'/>">
                            </div>
                            <div class="form-group">
                                <label for="campaignSource">Source *</label>
                                <input id="campaignSource" name="utm_source" required maxlength="120"
                                       value="<c:out value='${campaignForm.utmSource}'/>"
                                       placeholder="facebook, email, affiliate">
                            </div>
                            <div class="form-group">
                                <label for="campaignMedium">Medium *</label>
                                <select id="campaignMedium" name="utm_medium" required>
                                    <option value="">Chọn kênh</option>
                                    <option value="social" ${campaignForm.utmMedium == 'social' ? 'selected' : ''}>Mạng xã hội</option>
                                    <option value="email" ${campaignForm.utmMedium == 'email' ? 'selected' : ''}>Email</option>
                                    <option value="affiliate" ${campaignForm.utmMedium == 'affiliate' ? 'selected' : ''}>Affiliate</option>
                                    <option value="cpc" ${campaignForm.utmMedium == 'cpc' ? 'selected' : ''}>Quảng cáo trả phí</option>
                                    <option value="referral" ${campaignForm.utmMedium == 'referral' ? 'selected' : ''}>Giới thiệu</option>
                                    <option value="remarketing" ${campaignForm.utmMedium == 'remarketing' ? 'selected' : ''}>Remarketing</option>
                                    <option value="share" ${campaignForm.utmMedium == 'share' ? 'selected' : ''}>Chia sẻ</option>
                                </select>
                            </div>
                            <div class="form-group">
                                <label for="campaignName">Campaign *</label>
                                <input id="campaignName" name="utm_campaign" required maxlength="120"
                                       value="<c:out value='${campaignForm.utmCampaign}'/>"
                                       placeholder="summer_pc_build">
                            </div>
                            <div class="form-group">
                                <label for="campaignContent">Content</label>
                                <input id="campaignContent" name="utm_content" maxlength="120"
                                       value="<c:out value='${campaignForm.utmContent}'/>"
                                       placeholder="banner_top">
                            </div>
                            <div class="form-group full">
                                <label for="campaignTerm">Term</label>
                                <input id="campaignTerm" name="utm_term" maxlength="120"
                                       value="<c:out value='${campaignForm.utmTerm}'/>"
                                       placeholder="Từ khóa tùy chọn">
                            </div>
                        </div>
                        <div class="campaign-form-actions">
                            <button type="button" class="btn btn-outline" data-generate-campaign>Tạo trước link</button>
                            <button type="submit" class="btn"><c:choose><c:when test="${not empty campaignForm.id}">Lưu thay đổi</c:when><c:otherwise>Lưu campaign</c:otherwise></c:choose></button>
                            <c:if test="${not empty campaignForm.id}">
                                <a class="btn btn-outline" href="${pageContext.request.contextPath}/admin/marketing">Hủy sửa</a>
                            </c:if>
                        </div>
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

            <section class="card-box marketing-campaign-list" data-campaign-list
                     data-context-path="${pageContext.request.contextPath}">
                <h2>Campaign đã lưu</h2>
                <p class="marketing-preview-note">Tạm dừng sẽ ngăn sao chép link mới trong trang này; link đã phát hành vẫn hoạt động.</p>
                <c:choose>
                    <c:when test="${empty campaigns}">
                        <p class="marketing-empty">Chưa có campaign nào. Tạo campaign đầu tiên ở biểu mẫu phía trên.</p>
                    </c:when>
                    <c:otherwise>
                        <div class="marketing-table-wrap">
                            <table class="admin-table marketing-campaign-table">
                                <thead>
                                <tr>
                                    <th>Campaign</th>
                                    <th>Source / Medium</th>
                                    <th>Link UTM</th>
                                    <th>Trạng thái</th>
                                    <th>Thao tác</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:forEach var="campaign" items="${campaigns}">
                                    <tr data-saved-campaign
                                        data-landing-path="<c:out value='${campaign.landingPath}'/>"
                                        data-utm-source="<c:out value='${campaign.utmSource}'/>"
                                        data-utm-medium="<c:out value='${campaign.utmMedium}'/>"
                                        data-utm-campaign="<c:out value='${campaign.utmCampaign}'/>"
                                        data-utm-content="<c:out value='${campaign.utmContent}'/>"
                                        data-utm-term="<c:out value='${campaign.utmTerm}'/>"
                                        data-active="${campaign.active}">
                                        <td>
                                            <strong><c:out value="${campaign.utmCampaign}"/></strong>
                                            <c:if test="${not empty campaign.utmContent}">
                                                <br><small>Content: <c:out value="${campaign.utmContent}"/></small>
                                            </c:if>
                                        </td>
                                        <td>
                                            <c:out value="${campaign.utmSource}"/>
                                            <br><small><c:out value="${campaign.utmMedium}"/></small>
                                        </td>
                                        <td class="campaign-link-cell">
                                            <input type="text" readonly data-saved-campaign-url aria-label="Link UTM campaign">
                                            <button type="button" class="btn btn-outline btn-sm" data-copy-saved-campaign>Sao chép</button>
                                            <span class="marketing-copy-status" data-saved-copy-status role="status"></span>
                                        </td>
                                        <td>
                                            <span class="badge ${campaign.active ? 'badge-on' : 'badge-off'}">
                                                <c:choose><c:when test="${campaign.active}">Đang chạy</c:when><c:otherwise>Tạm dừng</c:otherwise></c:choose>
                                            </span>
                                        </td>
                                        <td>
                                            <div class="campaign-row-actions">
                                                <a class="btn btn-outline btn-sm"
                                                   href="${pageContext.request.contextPath}/admin/marketing?editCampaignId=${campaign.id}">Sửa</a>
                                                <form action="${pageContext.request.contextPath}/admin/marketing" method="post">
                                                    <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                                                    <input type="hidden" name="action" value="toggleCampaign">
                                                    <input type="hidden" name="campaignId" value="<c:out value='${campaign.id}'/>">
                                                    <button type="submit" class="btn btn-sm ${campaign.active ? 'btn-danger' : ''}">
                                                        <c:choose><c:when test="${campaign.active}">Tạm dừng</c:when><c:otherwise>Kích hoạt</c:otherwise></c:choose>
                                                    </button>
                                                </form>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                    </c:otherwise>
                </c:choose>
            </section>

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
    <script src="${pageContext.request.contextPath}/js/marketing-campaign.js?v=2" defer></script>
</body>
</html>
