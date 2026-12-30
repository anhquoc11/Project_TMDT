package pcshop.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pcshop.business.product.Product;
import pcshop.dao.ProductDAO;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

@WebServlet(urlPatterns = {"/robots.txt", "/sitemap.xml"})
public class TechnicalSeoServlet extends HttpServlet {

    private final ProductDAO productDAO = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String baseUrl = getBaseUrl(request);
        if ("/robots.txt".equals(request.getServletPath())) {
            writeRobots(response, baseUrl, request.getContextPath());
        } else {
            writeSitemap(response, baseUrl, request.getContextPath());
        }
    }

    private void writeRobots(HttpServletResponse response, String baseUrl, String contextPath) throws IOException {
        response.setHeader("Cache-Control", "public, max-age=3600");
        response.setContentType("text/plain;charset=UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            writer.println("User-agent: *");
            writer.println("Allow: /");
            writer.println("Disallow: " + contextPath + "/admin");
            writer.println("Disallow: " + contextPath + "/cart");
            writer.println("Disallow: " + contextPath + "/checkout");
            writer.println("Disallow: " + contextPath + "/profile");
            writer.println("Disallow: " + contextPath + "/order");
            writer.println("Disallow: " + contextPath + "/login");
            writer.println("Disallow: " + contextPath + "/login.jsp");
            writer.println("Disallow: " + contextPath + "/register");
            writer.println("Disallow: " + contextPath + "/register.jsp");
            writer.println("Disallow: " + contextPath + "/forgot-password");
            writer.println("Disallow: " + contextPath + "/forgot_password.jsp");
            writer.println("Sitemap: " + baseUrl + contextPath + "/sitemap.xml");
        }
    }

    private void writeSitemap(HttpServletResponse response, String baseUrl, String contextPath) throws IOException {
        List<Product> products = productDAO.findAll();
        response.setHeader("Cache-Control", "public, max-age=3600");
        response.setContentType("application/xml;charset=UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            writer.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
            writer.println("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">");
            writeUrl(writer, baseUrl + contextPath + "/");
            writeUrl(writer, baseUrl + contextPath + "/catalog");
            writeUrl(writer, baseUrl + contextPath + "/pc-builder");
            for (Product product : products) {
                writeUrl(writer, baseUrl + contextPath + "/product?id=" + product.getId());
            }
            writer.println("</urlset>");
        }
    }

    private void writeUrl(PrintWriter writer, String url) {
        writer.println("  <url><loc>" + escapeXml(url) + "</loc></url>");
    }

    private String getBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        int port = request.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + request.getServerName()
                + (standardPort ? "" : ":" + port);
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
