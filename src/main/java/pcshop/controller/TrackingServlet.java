package pcshop.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import pcshop.business.analytics.TrackingEvent;
import pcshop.business.user.User;
import pcshop.dao.TrackingEventDAO;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Endpoint tiếp nhận sự kiện hành vi từ site-tracking.js (POST /api/tracking).
 */
@WebServlet("/api/tracking")
public class TrackingServlet extends HttpServlet {

    private static final int MAX_BODY_CHARS = 8192;

    private static final Set<String> ALLOWED_EVENTS = Set.of(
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
    );

    private final TrackingEventDAO trackingEventDAO = new TrackingEventDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setContentType("application/json; charset=UTF-8");

        String body = readBody(req);
        if (body == null || body.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"status\":\"error\",\"message\":\"Empty payload\"}");
            return;
        }

        String eventName = extractString(body, "event_name", 40);
        if (eventName == null || !ALLOWED_EVENTS.contains(eventName)) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"status\":\"error\",\"message\":\"Unsupported event_name\"}");
            return;
        }

        String eventId = extractString(body, "event_id", 64);
        if (eventId == null || eventId.isBlank()) {
            eventId = UUID.randomUUID().toString();
        }

        TrackingEvent event = new TrackingEvent();
        event.setEventId(eventId);
        event.setEventName(eventName);

        HttpSession session = req.getSession(true);
        event.setSessionId(truncate(session.getId(), 80));
        Object userObj = session.getAttribute("user");
        if (userObj instanceof User user && user.getId() > 0) {
            event.setUserId(user.getId());
        }

        event.setPagePath(extractString(body, "page_path", 255));
        event.setProductId(extractInt(body, "product_id"));
        event.setVariantId(extractInt(body, "variant_id"));
        event.setComponentType(extractString(body, "component_type", 60));
        event.setComponentCount(extractInt(body, "component_count"));
        event.setEventValue(extractDouble(body, "value"));
        event.setCurrency(extractString(body, "currency", 10));
        event.setPaymentMethod(extractString(body, "payment_method", 40));

        String utmBlock = extractObjectBlock(body, "utm");
        if (utmBlock != null) {
            event.setUtmSource(normalizeUtm(extractString(utmBlock, "source", 120)));
            event.setUtmMedium(normalizeUtm(extractString(utmBlock, "medium", 120)));
            event.setUtmCampaign(normalizeUtm(extractString(utmBlock, "campaign", 120)));
            event.setUtmContent(normalizeUtm(extractString(utmBlock, "content", 120)));
            event.setUtmTerm(normalizeUtm(extractString(utmBlock, "term", 120)));
        }

        event.setIpAddress(extractClientIp(req));
        event.setDeviceType(detectDeviceType(req.getHeader("User-Agent")));
        event.setOccurredAt(parseIsoDate(extractString(body, "occurred_at", 40)));

        boolean saved = trackingEventDAO.saveIfNotExists(event);
        resp.setStatus(HttpServletResponse.SC_ACCEPTED);
        resp.getWriter().write("{\"status\":\"ok\",\"saved\":" + saved + "}");
    }

    private String readBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            char[] buf = new char[1024];
            int total = 0;
            int read;
            while ((read = reader.read(buf)) != -1) {
                total += read;
                if (total > MAX_BODY_CHARS) {
                    return null;
                }
                sb.append(buf, 0, read);
            }
        }
        return sb.toString();
    }

    private String extractObjectBlock(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\{([^}]*)\\}");
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private String extractString(String json, String key, int maxLen) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
        Matcher m = p.matcher(json);
        if (!m.find()) {
            return null;
        }
        String raw = m.group(1)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replaceAll("[\\u0000-\\u001f\\u007f]", "")
                .trim();
        return raw.isEmpty() ? null : truncate(raw, maxLen);
    }

    private Integer extractInt(String json, String key) {
        Double val = extractDouble(json, key);
        return val != null ? val.intValue() : null;
    }

    private Double extractDouble(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher m = p.matcher(json);
        if (!m.find()) {
            return null;
        }
        try {
            return Double.parseDouble(m.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Date parseIsoDate(String iso) {
        if (iso == null) {
            return new Date();
        }
        try {
            return Date.from(Instant.parse(iso));
        } catch (Exception e) {
            return new Date();
        }
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return truncate(forwarded.split(",")[0].trim(), 64);
        }
        return truncate(req.getRemoteAddr(), 64);
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }

    private String normalizeUtm(String val) {
        if (val == null) return null;
        String cleaned = val.trim().toLowerCase(Locale.ROOT);
        return cleaned.isEmpty() ? null : cleaned;
    }

    private String detectDeviceType(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Desktop";
        }
        String ua = userAgent.toLowerCase(Locale.ROOT);
        if (ua.contains("ipad") || ua.contains("tablet") || (ua.contains("android") && !ua.contains("mobile"))) {
            return "Tablet";
        }
        if (ua.contains("mobile") || ua.contains("iphone") || ua.contains("ipod") || ua.contains("android")) {
            return "Mobile";
        }
        return "Desktop";
    }
}
