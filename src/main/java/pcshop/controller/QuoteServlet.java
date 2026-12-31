package pcshop.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import pcshop.business.pcbuilder.Quote;
import pcshop.business.pcbuilder.UserPCConfig;
import pcshop.business.product.PCComponent;
import pcshop.business.product.Product;
import pcshop.business.user.User;
import pcshop.dao.ProductDAO;
import pcshop.dao.QuoteDAO;
import pcshop.service.AuditLogService;
import pcshop.service.QuoteService;
import pcshop.util.JsonUtil;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

@WebServlet(urlPatterns = {"/quote/create", "/quote/pdf", "/quote/print", "/quote/verify"})
public class QuoteServlet extends HttpServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final QuoteDAO quoteDAO = new QuoteDAO();
    private final QuoteService quoteService = new QuoteService();
    private final AuditLogService auditLogService = new AuditLogService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        req.setCharacterEncoding("UTF-8");
        if (!"/quote/create".equals(req.getServletPath())) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        resp.setContentType("application/json; charset=UTF-8");
        String idsRaw = req.getParameter("productIds");
        List<PCComponent> components = loadComponentsFromIds(idsRaw);
        if (components.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Vui lòng chọn ít nhất một linh kiện để xuất báo giá.\"}");
            return;
        }

        HttpSession session = req.getSession(false);
        User currentUser = session != null && session.getAttribute("user") instanceof User u ? u : null;
        UserPCConfig baseConfig = session != null ? (UserPCConfig) session.getAttribute("myPcConfig") : null;

        try {
            Quote quote = quoteService.createQuote(components, baseConfig, currentUser);
            auditLogService.logFromRequest(
                    req,
                    "QUOTE_CREATED",
                    "INFO",
                    quote.getQuoteCode(),
                    "Tạo báo giá PDF/QR gồm " + components.size() + " linh kiện, tổng: "
                            + Math.round(quote.getTotalPrice()) + "đ"
            );

            String ctx = req.getContextPath();
            String baseUrl = getBaseUrl(req) + ctx;
            String verifyPath = "/quote/verify?code=" + URLEncoder.encode(quote.getQuoteCode(), StandardCharsets.UTF_8)
                    + "&sig=" + URLEncoder.encode(quote.getHmacSignature(), StandardCharsets.UTF_8);
            String pdfUrl = ctx + "/quote/pdf?code=" + URLEncoder.encode(quote.getQuoteCode(), StandardCharsets.UTF_8);
            String printUrl = ctx + "/quote/print?code=" + URLEncoder.encode(quote.getQuoteCode(), StandardCharsets.UTF_8);
            String expiresStr = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(quote.getExpiresAt());

            String json = "{"
                    + "\"quoteCode\":" + JsonUtil.quote(quote.getQuoteCode()) + ","
                    + "\"signature\":" + JsonUtil.quote(quote.getHmacSignature()) + ","
                    + "\"verifyUrl\":" + JsonUtil.quote(baseUrl + verifyPath) + ","
                    + "\"verifyPath\":" + JsonUtil.quote(ctx + verifyPath) + ","
                    + "\"pdfUrl\":" + JsonUtil.quote(pdfUrl) + ","
                    + "\"printUrl\":" + JsonUtil.quote(printUrl) + ","
                    + "\"expiresAt\":" + JsonUtil.quote(expiresStr) + ","
                    + "\"totalPrice\":" + Math.round(quote.getTotalPrice()) + ","
                    + "\"compatible\":" + quote.isCompatible()
                    + "}";
            resp.getWriter().write(json);
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":" + JsonUtil.quote(e.getMessage()) + "}");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        String code = req.getParameter("code");

        switch (path) {
            case "/quote/pdf" -> servePdf(req, resp, code);
            case "/quote/print" -> servePrintView(req, resp, code);
            case "/quote/verify" -> serveVerifyView(req, resp, code);
            default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void servePdf(HttpServletRequest req, HttpServletResponse resp, String code) throws IOException {
        Quote quote = quoteDAO.findByCode(code);
        if (quote == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy báo giá.");
            return;
        }
        String verifyUrl = getBaseUrl(req) + req.getContextPath()
                + "/quote/verify?code=" + quote.getQuoteCode()
                + "&sig=" + quote.getHmacSignature();

        byte[] pdfBytes = quoteService.renderPdf(quote, verifyUrl);
        resp.setContentType("application/pdf");
        resp.setHeader("Content-Disposition", "attachment; filename=\"baogia-" + quote.getQuoteCode() + ".pdf\"");
        resp.setContentLength(pdfBytes.length);
        try (OutputStream out = resp.getOutputStream()) {
            out.write(pdfBytes);
        }
    }

    private void servePrintView(HttpServletRequest req, HttpServletResponse resp, String code)
            throws ServletException, IOException {
        Quote quote = quoteDAO.findByCode(code);
        if (quote == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Không tìm thấy báo giá.");
            return;
        }
        String verifyUrl = getBaseUrl(req) + req.getContextPath()
                + "/quote/verify?code=" + quote.getQuoteCode()
                + "&sig=" + quote.getHmacSignature();

        req.setAttribute("quote", quote);
        req.setAttribute("items", quoteService.parseSnapshotItems(quote));
        req.setAttribute("verifyUrl", verifyUrl);
        req.getRequestDispatcher("/quote_print.jsp").forward(req, resp);
    }

    private void serveVerifyView(HttpServletRequest req, HttpServletResponse resp, String code)
            throws ServletException, IOException {
        String sig = req.getParameter("sig");
        QuoteService.VerificationResult result = quoteService.verifyQuote(code, sig);
        req.setAttribute("result", result);
        req.setAttribute("quote", result.quote());
        req.setAttribute("items", result.quote() != null ? quoteService.parseSnapshotItems(result.quote()) : List.of());
        req.getRequestDispatcher("/quote_verify.jsp").forward(req, resp);
    }

    private List<PCComponent> loadComponentsFromIds(String idsRaw) {
        List<PCComponent> list = new ArrayList<>();
        if (idsRaw == null || idsRaw.isBlank()) return list;
        for (String token : idsRaw.split(",")) {
            try {
                int id = Integer.parseInt(token.trim());
                if (id > 0) {
                    Product p = productDAO.findByIdWithDetails(id);
                    if (p instanceof PCComponent pc && pc.isActive()) {
                        list.add(pc);
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }

    private String getBaseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        int port = req.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + req.getServerName() + (standardPort ? "" : ":" + port);
    }
}
