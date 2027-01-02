package pcshop.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

@WebFilter("/*")
public class CsrfProtectionFilter implements Filter {

    public static final String SESSION_ATTRIBUTE = "pcshopCsrfToken";
    private static final String REQUEST_ATTRIBUTE = "csrfToken";
    private static final String HEADER_NAME = "X-CSRF-Token";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }

        if (isSafeMethod(httpRequest.getMethod())) {
            HttpSession session = httpRequest.getSession(true);
            String token = getOrCreateToken(session);
            httpRequest.setAttribute(REQUEST_ATTRIBUTE, token);
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        Object expectedValue = session != null ? session.getAttribute(SESSION_ATTRIBUTE) : null;
        String provided = httpRequest.getHeader(HEADER_NAME);
        if (provided == null || provided.isBlank()) {
            if (httpRequest.getContentType() != null
                    && httpRequest.getContentType().toLowerCase().startsWith("multipart/form-data")) {
                Part tokenPart = httpRequest.getPart("csrfToken");
                if (tokenPart != null) {
                    try (InputStream input = tokenPart.getInputStream()) {
                        provided = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    }
                }
            } else {
                provided = httpRequest.getParameter("csrfToken");
            }
        }

        if (!(expectedValue instanceof String expected) || provided == null
                || !MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        provided.getBytes(StandardCharsets.UTF_8))) {
            httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF token is missing or invalid.");
            return;
        }
        httpRequest.setAttribute(REQUEST_ATTRIBUTE, expected);
        chain.doFilter(request, response);
    }

    private boolean isSafeMethod(String method) {
        return "GET".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }

    private String getOrCreateToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        String token = createToken();
        session.setAttribute(SESSION_ATTRIBUTE, token);
        return token;
    }

    public static void rotateToken(HttpSession session) {
        if (session != null) {
            session.setAttribute(SESSION_ATTRIBUTE, createToken());
        }
    }

    private static String createToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
