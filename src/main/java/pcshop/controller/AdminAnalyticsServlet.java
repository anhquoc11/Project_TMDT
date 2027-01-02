package pcshop.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pcshop.service.AnalyticsService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Servlet cung cấp dữ liệu phân tích JSON (/admin/analytics/data),
 * chi tiết drill-down (/admin/analytics/drilldown)
 * và trang phân tích chuyên sâu (/admin/analytics) cho SV3.
 */
@WebServlet(urlPatterns = {"/admin/analytics", "/admin/analytics/data", "/admin/analytics/drilldown"})
public class AdminAnalyticsServlet extends HttpServlet {

    private final AnalyticsService analyticsService = new AnalyticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getServletPath();
        String rangeParam = req.getParameter("range");
        String fromStr = req.getParameter("from");
        String toStr = req.getParameter("to");
        Integer categoryId = parsePositiveInt(req.getParameter("categoryId"));
        String utmSource = req.getParameter("utmSource");

        AnalyticsService.DateRange range = analyticsService.resolveDateRange(rangeParam, fromStr, toStr);

        if ("/admin/analytics/drilldown".equals(path)) {
            Integer productId = parsePositiveInt(req.getParameter("productId"));
            resp.setContentType("application/json; charset=UTF-8");
            resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
            resp.getWriter().write(analyticsService.toJson(
                    Map.of("items", analyticsService.getDrilldownOrders(range, categoryId, productId))
            ));
            return;
        }

        Map<String, Object> payload = analyticsService.getDashboardPayload(range, categoryId, utmSource);

        if ("/admin/analytics/data".equals(path)) {
            resp.setContentType("application/json; charset=UTF-8");
            resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
            resp.getWriter().write(analyticsService.toJson(payload));
            return;
        }

        req.setAttribute("analyticsJson", analyticsService.toJson(payload));
        req.setAttribute("rangeStart", range.startDate().toString());
        req.setAttribute("rangeEnd", range.endDate().toString());
        req.getRequestDispatcher("/admin/analytics.jsp").forward(req, resp);
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
