package pcshop.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import pcshop.business.analytics.TrackingEvent;
import pcshop.business.order.Order;
import pcshop.business.user.User;
import pcshop.dao.TrackingEventDAO;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Helper phát sự kiện chuyển đổi server-side (purchase / payment_failed) vào tracking_events
 * với event_id cố định theo mã đơn hàng để chống đếm trùng tuyệt đối khi F5 / callback lặp.
 */
public class ConversionTrackingService {

    private static final String SESSION_ORDER_UTM_PREFIX = "pcshopOrderUtm_";

    private final TrackingEventDAO trackingEventDAO = new TrackingEventDAO();

    public static String purchaseEventId(int orderId) {
        return "purchase_order_" + orderId;
    }

    public static String paymentFailedEventId(int orderId) {
        return "payment_failed_order_" + orderId;
    }

    /**
     * Lưu lại UTM từ form checkout vào session gắn với orderId để giữ nguyên attribution
     * khi người dùng chuyển hướng sang cổng thanh toán VNPay / Sandbox rồi quay về.
     */
    public void rememberOrderUtm(HttpServletRequest req, int orderId) {
        if (req == null || orderId <= 0) return;
        Map<String, String> utm = extractUtmFromRequest(req);
        if (utm.isEmpty()) return;
        HttpSession session = req.getSession(true);
        session.setAttribute(SESSION_ORDER_UTM_PREFIX + orderId, utm);
    }

    public boolean recordPurchase(HttpServletRequest req, Order order, String paymentMethod) {
        if (order == null || order.getId() <= 0) return false;
        TrackingEvent event = buildBaseEvent(req, order, paymentMethod, purchaseEventId(order.getId()), "purchase", "/thanks");
        event.setEventValue(order.getTotalAmount());
        event.setCurrency("VND");
        return trackingEventDAO.saveIfNotExists(event);
    }

    public boolean recordPaymentFailed(HttpServletRequest req, Order order, String paymentMethod) {
        if (order == null || order.getId() <= 0) return false;
        TrackingEvent event = buildBaseEvent(req, order, paymentMethod, paymentFailedEventId(order.getId()), "payment_failed", "/payment/result");
        event.setEventValue(order.getTotalAmount());
        event.setCurrency("VND");
        return trackingEventDAO.saveIfNotExists(event);
    }

    @SuppressWarnings("unchecked")
    private TrackingEvent buildBaseEvent(HttpServletRequest req,
                                         Order order,
                                         String paymentMethod,
                                         String eventId,
                                         String eventName,
                                         String defaultPagePath) {
        TrackingEvent event = new TrackingEvent();
        event.setEventId(eventId);
        event.setEventName(eventName);
        event.setOccurredAt(new Date());
        event.setPagePath(req != null && req.getServletPath() != null ? req.getServletPath() : defaultPagePath);
        event.setPaymentMethod(paymentMethod != null ? paymentMethod.trim().toUpperCase(Locale.ROOT) : "COD");

        Map<String, String> utm = null;
        if (req != null) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                event.setSessionId(truncate(session.getId(), 80));
                if (session.getAttribute("user") instanceof User user && user.getId() > 0) {
                    event.setUserId(user.getId());
                }
                Object savedUtm = session.getAttribute(SESSION_ORDER_UTM_PREFIX + order.getId());
                if (savedUtm instanceof Map<?, ?> map) {
                    utm = (Map<String, String>) map;
                }
            }
            event.setIpAddress(truncate(AuditLogService.extractClientIp(req), 64));
            if (utm == null || utm.isEmpty()) {
                utm = extractUtmFromRequest(req);
            }
        }

        if (event.getUserId() == null && order.getCustomerId() > 0) {
            event.setUserId(order.getCustomerId());
        }

        if (utm != null && !utm.isEmpty()) {
            event.setUtmSource(normalizeUtm(utm.get("source")));
            event.setUtmMedium(normalizeUtm(utm.get("medium")));
            event.setUtmCampaign(normalizeUtm(utm.get("campaign")));
            event.setUtmContent(normalizeUtm(utm.get("content")));
            event.setUtmTerm(normalizeUtm(utm.get("term")));
        }

        return event;
    }

    private Map<String, String> extractUtmFromRequest(HttpServletRequest req) {
        Map<String, String> utm = new LinkedHashMap<>();
        putIfPresent(utm, "source", req.getParameter("utm_source"));
        putIfPresent(utm, "medium", req.getParameter("utm_medium"));
        putIfPresent(utm, "campaign", req.getParameter("utm_campaign"));
        putIfPresent(utm, "content", req.getParameter("utm_content"));
        putIfPresent(utm, "term", req.getParameter("utm_term"));
        return utm;
    }

    private void putIfPresent(Map<String, String> map, String key, String value) {
        String normalized = normalizeUtm(value);
        if (normalized != null) {
            map.put(key, normalized);
        }
    }

    private String normalizeUtm(String val) {
        if (val == null) return null;
        String cleaned = val.replaceAll("[\\u0000-\\u001f\\u007f]", "").trim().toLowerCase(Locale.ROOT);
        if (cleaned.isEmpty()) return null;
        return truncate(cleaned, 120);
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
