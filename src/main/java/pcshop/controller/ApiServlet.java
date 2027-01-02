package pcshop.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import pcshop.business.pcbuilder.UserPCConfig;
import pcshop.business.product.PCComponent;
import pcshop.business.product.Product;
import pcshop.business.product.ProductVariant;
import pcshop.business.user.Admin;
import pcshop.business.user.User;
import pcshop.dao.InventoryDAO;
import pcshop.dao.ProductDAO;
import pcshop.service.InventoryService;
import pcshop.service.PCBuilderService;
import pcshop.service.QuoteService;
import pcshop.service.RemarketingSegmentService;
import pcshop.util.JsonUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = {
        "/api/products",
        "/api/products/*",
        "/api/inventory/summary",
        "/api/pc-builder/check",
        "/api/quote/verify",
        "/api/remarketing/segment"
})
public class ApiServlet extends HttpServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final InventoryDAO inventoryDAO = new InventoryDAO();
    private final PCBuilderService pcBuilderService = new PCBuilderService();
    private final QuoteService quoteService = new QuoteService();
    private final RemarketingSegmentService remarketingService = new RemarketingSegmentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        String path = req.getServletPath();

        switch (path) {
            case "/api/products" -> handleProductsApi(req, resp);
            case "/api/inventory/summary" -> handleInventorySummaryApi(req, resp);
            case "/api/quote/verify" -> handleQuoteVerifyApi(req, resp);
            case "/api/remarketing/segment" -> handleRemarketingSegmentApi(req, resp);
            default -> resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        if ("/api/pc-builder/check".equals(req.getServletPath())) {
            handleBuildCheckApi(req, resp);
            return;
        }
        resp.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        resp.getWriter().write("{\"error\":\"Method not allowed\"}");
    }

    private void handleProductsApi(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo != null && pathInfo.length() > 1) {
            int id = parseInt(pathInfo.substring(1), 0);
            Product p = id > 0 ? productDAO.findByIdWithDetails(id) : null;
            if (p == null || !p.isActive()) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write("{\"error\":\"Không tìm thấy sản phẩm\"}");
                return;
            }
            resp.getWriter().write(productToJson(p, true));
            return;
        }

        String keyword = req.getParameter("q");
        int categoryId = parseInt(req.getParameter("categoryId"), 0);
        String type = req.getParameter("type");
        int page = Math.max(1, parseInt(req.getParameter("page"), 1));
        int pageSize = Math.max(1, Math.min(50, parseInt(req.getParameter("size"), 12)));

        List<Product> products = productDAO.findProducts(
                keyword,
                categoryId > 0 ? categoryId : null,
                type,
                null,
                null,
                req.getParameter("sort"),
                page,
                pageSize
        );
        long total = productDAO.countProducts(keyword, categoryId > 0 ? categoryId : null, type, null, null);

        StringBuilder sb = new StringBuilder();
        sb.append("{\"total\":").append(total)
                .append(",\"page\":").append(page)
                .append(",\"size\":").append(pageSize)
                .append(",\"items\":[");
        for (int i = 0; i < products.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(productToJson(products.get(i), false));
        }
        sb.append("]}");
        resp.getWriter().write(sb.toString());
    }

    private void handleInventorySummaryApi(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        User currentUser = session != null && session.getAttribute("user") instanceof User u ? u : null;
        if (currentUser == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Chưa đăng nhập\"}");
            return;
        }
        if (!(currentUser instanceof Admin)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"error\":\"Không có quyền truy cập\"}");
            return;
        }
        int threshold = Math.max(1, Math.min(100,
                parseInt(req.getParameter("threshold"), InventoryService.DEFAULT_LOW_STOCK_THRESHOLD)));
        InventoryDAO.InventoryStats stats = inventoryDAO.getSummaryStats(threshold);
        String json = "{"
                + "\"threshold\":" + threshold + ","
                + "\"totalSkus\":" + stats.getTotalSkus() + ","
                + "\"totalUnits\":" + stats.getTotalUnits() + ","
                + "\"lowStockCount\":" + stats.getLowStockCount() + ","
                + "\"outOfStockCount\":" + stats.getOutOfStockCount() + ","
                + "\"inactiveCount\":" + stats.getInactiveCount() + ","
                + "\"inventoryValue\":" + Math.round(stats.getInventoryValue())
                + "}";
        resp.getWriter().write(json);
    }

    private void handleBuildCheckApi(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String idsRaw = req.getParameter("productIds");
        List<PCComponent> components = new ArrayList<>();
        if (idsRaw != null && !idsRaw.isBlank()) {
            for (String token : idsRaw.split(",")) {
                int id = parseInt(token, 0);
                if (id > 0) {
                    Product p = productDAO.findByIdWithDetails(id);
                    if (p instanceof PCComponent pc && pc.isActive()) {
                        components.add(pc);
                    }
                }
            }
        }
        HttpSession session = req.getSession(false);
        UserPCConfig baseConfig = session != null ? (UserPCConfig) session.getAttribute("myPcConfig") : null;
        PCBuilderService.BuildEvaluation eval = pcBuilderService.evaluateFullBuild(components, baseConfig);
        resp.getWriter().write(eval.toJson());
    }

    private void handleRemarketingSegmentApi(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean refresh = "true".equalsIgnoreCase(req.getParameter("refresh"));
        RemarketingSegmentService.RemarketingOffer offer = remarketingService.resolveOfferForRequest(req, refresh);
        resp.getWriter().write(offer.toJson());
    }

    private void handleQuoteVerifyApi(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String code = req.getParameter("code");
        String sig = req.getParameter("sig");
        QuoteService.VerificationResult res = quoteService.verifyQuote(code, sig);
        String json = "{"
                + "\"valid\":" + res.valid() + ","
                + "\"status\":" + JsonUtil.quote(res.status()) + ","
                + "\"message\":" + JsonUtil.quote(res.message()) + ","
                + "\"quoteCode\":" + JsonUtil.quote(res.quote() != null ? res.quote().getQuoteCode() : null) + ","
                + "\"totalPrice\":" + (res.quote() != null ? Math.round(res.quote().getTotalPrice()) : 0)
                + "}";
        resp.getWriter().write(json);
    }

    private String productToJson(Product p, boolean includeVariants) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(p.getId())
                .append(",\"name\":").append(JsonUtil.quote(p.getName()))
                .append(",\"brand\":").append(JsonUtil.quote(p.getBrand()))
                .append(",\"type\":").append(JsonUtil.quote(p.getProductType()))
                .append(",\"category\":").append(JsonUtil.quote(p.getCategory() != null ? p.getCategory().getName() : null))
                .append(",\"price\":").append(Math.round(p.getPrice()))
                .append(",\"image\":").append(JsonUtil.quote(p.getDisplayImageUrl()));
        if (includeVariants) {
            sb.append(",\"variants\":[");
            List<ProductVariant> vars = p.getVariants();
            for (int i = 0; i < vars.size(); i++) {
                if (i > 0) sb.append(',');
                ProductVariant v = vars.get(i);
                sb.append("{\"id\":").append(v.getId())
                        .append(",\"sku\":").append(JsonUtil.quote(v.getSku()))
                        .append(",\"price\":").append(Math.round(v.getPrice()))
                        .append(",\"stockQuantity\":").append(v.getStockQuantity())
                        .append(",\"inStock\":").append(v.isInStock())
                        .append(",\"active\":").append(v.isActive())
                        .append("}");
            }
            sb.append("]");
        }
        sb.append("}");
        return sb.toString();
    }

    private int parseInt(String value, int defaultVal) {
        if (value == null || value.isBlank()) return defaultVal;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }
}
