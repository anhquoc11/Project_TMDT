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
 * Servlet cung cấp dữ liệu phân tích JSON (/admin/analytics/data)
 * và trang phân tích chuyên sâu (/admin/analytics) cho SV3.
 * Được bảo vệ bởi AdminFilter (/admin/*).
 */
@WebServlet(urlPatterns = {"/admin/analytics", "/admin/analytics/data"})
public class AdminAnalyticsServlet extends HttpServlet {

    private final AnalyticsService analyticsService = new AnalyticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getServletPath();
        String rangeParam = req.getParameter("range");
        String fromStr = req.getParameter("from");
        String toStr = req.getParameter("to");

        AnalyticsService.DateRange range = analyticsService.resolveDateRange(rangeParam, fromStr, toStr);
        Map<String, Object> payload = analyticsService.getDashboardPayload(range);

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
}
