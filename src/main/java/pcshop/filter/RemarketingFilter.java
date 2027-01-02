package pcshop.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import pcshop.service.RemarketingSegmentService;

import java.io.IOException;
import java.util.Set;

/**
 * Gắn dữ liệu segment remarketing (pcshop-remarketing-*) vào request cho header.jsp
 * để remarketing.js tự động hiển thị banner đúng phân khúc kèm UTM tracking.
 */
@WebFilter("/*")
public class RemarketingFilter implements Filter {

    private static final Set<String> SKIP_PREFIXES = Set.of(
            "/admin", "/api/", "/styles/", "/js/", "/picture/", "/checkout",
            "/payment/", "/login", "/register", "/logout", "/forgot-password", "/quote/"
    );

    private final RemarketingSegmentService remarketingService = new RemarketingSegmentService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest req && "GET".equalsIgnoreCase(req.getMethod()) && shouldInject(req)) {
            try {
                RemarketingSegmentService.RemarketingOffer offer = remarketingService.resolveOfferForRequest(req, false);
                if (offer != null) {
                    req.setAttribute("remarketingSegment", offer.segment());
                    req.setAttribute("remarketingTitle", offer.title());
                    req.setAttribute("remarketingMessage", offer.message());
                    req.setAttribute("remarketingCta", offer.cta());
                    req.setAttribute("remarketingUrl", offer.url());
                }
            } catch (Exception ignored) {
                // Không bao giờ làm gián đoạn render trang chính nếu dịch vụ remarketing gặp lỗi
            }
        }
        chain.doFilter(request, response);
    }

    private boolean shouldInject(HttpServletRequest req) {
        String path = req.getServletPath();
        if (path == null || path.isEmpty()) return false;
        String lower = path.toLowerCase();
        for (String prefix : SKIP_PREFIXES) {
            if (lower.startsWith(prefix)) return false;
        }
        return !(lower.endsWith(".css") || lower.endsWith(".js") || lower.endsWith(".png")
                || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
                || lower.endsWith(".svg") || lower.endsWith(".ico") || lower.endsWith(".gif")
                || lower.endsWith(".woff2") || lower.endsWith(".map"));
    }
}
