package pcshop.controller;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pcshop.business.marketing.MarketingCampaign;
import pcshop.dao.MarketingCampaignDAO;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/admin/marketing")
public class AdminMarketingServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AdminMarketingServlet.class.getName());
    private static final String VIEW = "/admin/marketing.jsp";
    private static final String FLASH_SUCCESS = "marketingCampaignSuccess";

    private final MarketingCampaignDAO campaignDAO = new MarketingCampaignDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Object success = req.getSession().getAttribute(FLASH_SUCCESS);
        if (success != null) {
            req.setAttribute("success", success);
            req.getSession().removeAttribute(FLASH_SUCCESS);
        }

        MarketingCampaign campaignForm = new MarketingCampaign();
        String editId = req.getParameter("editCampaignId");
        if (editId != null && !editId.isBlank()) {
            Integer id = parsePositiveInt(editId);
            campaignForm = id != null ? campaignDAO.findById(id) : null;
            if (campaignForm == null) {
                req.setAttribute("error", "Không tìm thấy campaign cần sửa.");
                campaignForm = new MarketingCampaign();
            }
        }
        showPage(req, resp, campaignForm);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        if ("saveCampaign".equals(action)) {
            saveCampaign(req, resp);
        } else if ("toggleCampaign".equals(action)) {
            toggleCampaign(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thao tác campaign không hợp lệ.");
        }
    }

    private void saveCampaign(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        MarketingCampaign campaign = new MarketingCampaign();
        String submittedLandingUrl = req.getParameter("landingUrl");
        try {
            submittedLandingUrl = clean(submittedLandingUrl, 1500);
            Integer id = parseOptionalId(req.getParameter("campaignId"));
            if (id != null) {
                MarketingCampaign existing = campaignDAO.findById(id);
                if (existing == null) {
                    throw new IllegalArgumentException("Campaign cần sửa không còn tồn tại.");
                }
                campaign = existing;
            }

            String source = optionalUtm(req.getParameter("utm_source"));
            String medium = optionalUtm(req.getParameter("utm_medium"));
            String campaignName = optionalUtm(req.getParameter("utm_campaign"));
            campaign.setUtmSource(source);
            campaign.setUtmMedium(medium);
            campaign.setUtmCampaign(campaignName);
            campaign.setUtmContent(optionalUtm(req.getParameter("utm_content")));
            campaign.setUtmTerm(optionalUtm(req.getParameter("utm_term")));

            requiredUtm(source, "Source");
            requiredUtm(medium, "Medium");
            requiredUtm(campaignName, "Campaign");
            if (campaignDAO.existsByUtmCampaign(campaignName, campaign.getId())) {
                throw new IllegalArgumentException("utm_campaign này đã được dùng cho campaign khác.");
            }
            campaign.setLandingPath(toApplicationPath(req, submittedLandingUrl));

            campaignDAO.save(campaign);
            req.getSession().setAttribute(FLASH_SUCCESS,
                    id == null ? "Đã lưu campaign." : "Đã cập nhật campaign.");
            resp.sendRedirect(req.getContextPath() + "/admin/marketing");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("submittedLandingUrl", formSafeLandingUrl(submittedLandingUrl));
            showPage(req, resp, campaign);
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Không thể lưu campaign marketing.", e);
            req.setAttribute("error", "Không thể lưu campaign do lỗi cơ sở dữ liệu.");
            req.setAttribute("submittedLandingUrl", formSafeLandingUrl(submittedLandingUrl));
            showPage(req, resp, campaign);
        }
    }

    private void toggleCampaign(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        Integer id = parsePositiveInt(req.getParameter("campaignId"));
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã campaign không hợp lệ.");
            return;
        }

        try {
            if (!campaignDAO.toggleActive(id)) {
                req.getSession().setAttribute(FLASH_SUCCESS, "Campaign không còn tồn tại.");
            } else {
                req.getSession().setAttribute(FLASH_SUCCESS, "Đã cập nhật trạng thái campaign.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/marketing");
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Không thể cập nhật trạng thái campaign.", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Không thể cập nhật trạng thái campaign.");
        }
    }

    private void showPage(HttpServletRequest req, HttpServletResponse resp, MarketingCampaign campaignForm)
            throws ServletException, IOException {
        List<MarketingCampaign> campaigns = campaignDAO.findAll();
        req.setAttribute("campaignForm", campaignForm);
        req.setAttribute("campaigns", campaigns);
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    private void requiredUtm(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " không được để trống.");
        }
    }

    private String optionalUtm(String raw) {
        String value = clean(raw, 120);
        return value.isEmpty() ? null : value.toLowerCase(Locale.ROOT);
    }

    private String clean(String raw, int maxLength) {
        if (raw == null) {
            return "";
        }
        String value = raw.replaceAll("[\\u0000-\\u001f\\u007f]", "").trim();
        if (value.length() > maxLength) {
            throw new IllegalArgumentException("Giá trị không được vượt quá " + maxLength + " ký tự.");
        }
        return value;
    }

    private String toApplicationPath(HttpServletRequest req, String rawUrl) {
        try {
            URI destination = new URI(rawUrl).normalize();
            String scheme = destination.getScheme();
            if (scheme == null || destination.getHost() == null || destination.getUserInfo() != null
                    || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException("Trang đích phải là URL HTTP(S) nội bộ hợp lệ.");
            }

            if (!scheme.equalsIgnoreCase(req.getScheme())
                    || !destination.getHost().equalsIgnoreCase(req.getServerName())
                    || effectivePort(destination) != req.getServerPort()) {
                throw new IllegalArgumentException("Trang đích phải thuộc website PCShop hiện tại.");
            }

            String rawPath = destination.getRawPath();
            String decodedPath = destination.getPath();
            if (rawPath == null || rawPath.isBlank()) {
                rawPath = req.getContextPath() + "/";
                decodedPath = rawPath;
            }
            if (decodedPath.indexOf('\\') >= 0) {
                throw new IllegalArgumentException("Trang đích chứa đường dẫn không hợp lệ.");
            }
            for (String segment : decodedPath.split("/")) {
                if (".".equals(segment) || "..".equals(segment)) {
                    throw new IllegalArgumentException("Trang đích không được vượt ra ngoài PCShop.");
                }
            }
            String contextPath = req.getContextPath();
            boolean decodedPathIsInternal = decodedPath.equals(contextPath)
                    || decodedPath.startsWith(contextPath + "/");
            boolean rawPathIsInternal = rawPath.equals(contextPath)
                    || rawPath.startsWith(contextPath + "/");
            if (!decodedPathIsInternal || !rawPathIsInternal) {
                throw new IllegalArgumentException("Trang đích phải nằm trong PCShop.");
            }

            String appPath = rawPath.substring(contextPath.length());
            if (appPath.isEmpty()) {
                appPath = "/";
            }
            if (appPath.length() > 1000) {
                throw new IllegalArgumentException("Đường dẫn trang đích quá dài.");
            }

            StringBuilder landingPath = new StringBuilder(appPath);
            if (destination.getRawQuery() != null) {
                landingPath.append('?').append(destination.getRawQuery());
            }
            if (destination.getRawFragment() != null) {
                landingPath.append('#').append(destination.getRawFragment());
            }
            if (landingPath.length() > 1500) {
                throw new IllegalArgumentException("Đường dẫn trang đích quá dài.");
            }
            return landingPath.toString();
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Nhập URL trang đích hợp lệ.", e);
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() >= 0) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int id = Integer.parseInt(raw.trim());
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseOptionalId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Integer id = parsePositiveInt(raw);
        if (id == null) {
            throw new IllegalArgumentException("Mã campaign không hợp lệ.");
        }
        return id;
    }

    private String formSafeLandingUrl(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 1500 ? value : value.substring(0, 1500);
    }
}
