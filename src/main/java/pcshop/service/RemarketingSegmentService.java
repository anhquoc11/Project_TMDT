package pcshop.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import pcshop.business.user.User;
import pcshop.dao.DBUtil;
import pcshop.util.JsonUtil;

import java.util.List;
import java.util.Locale;

/**
 * Xác định phân khúc khách hàng (gaming | workstation | creator | general)
 * dựa trên hành vi thực tế trong tracking_events và cấu hình Build PC đã lưu,
 * phục vụ meta tags pcshop-remarketing-* trong header.jsp và API /api/remarketing/segment.
 */
public class RemarketingSegmentService {

    private static final String SESSION_CACHE_KEY = "pcshopRemarketingOffer";
    private static final String SESSION_CACHE_TIME_KEY = "pcshopRemarketingOfferAt";
    private static final long CACHE_TTL_MS = 60L * 1000L; // 60 giây

    public record RemarketingOffer(
            String segment,
            String title,
            String message,
            String cta,
            String url,
            int gamingScore,
            int workstationScore,
            int creatorScore
    ) {
        public String toJson() {
            return "{"
                    + "\"segment\":" + JsonUtil.quote(segment) + ","
                    + "\"title\":" + JsonUtil.quote(title) + ","
                    + "\"message\":" + JsonUtil.quote(message) + ","
                    + "\"cta\":" + JsonUtil.quote(cta) + ","
                    + "\"url\":" + JsonUtil.quote(url) + ","
                    + "\"utm\":{"
                    + "\"utm_source\":\"pcshop\","
                    + "\"utm_medium\":\"remarketing\","
                    + "\"utm_campaign\":" + JsonUtil.quote("remarketing_" + segment)
                    + "},"
                    + "\"scores\":{"
                    + "\"gaming\":" + gamingScore + ","
                    + "\"workstation\":" + workstationScore + ","
                    + "\"creator\":" + creatorScore
                    + "}"
                    + "}";
        }
    }

    public RemarketingOffer resolveOfferForRequest(HttpServletRequest req, boolean bypassCache) {
        if (req == null) {
            return buildOffer("general", "", 0, 0, 0);
        }
        HttpSession session = req.getSession(false);
        String ctx = req.getContextPath() != null ? req.getContextPath() : "";

        if (!bypassCache && session != null) {
            Object cached = session.getAttribute(SESSION_CACHE_KEY);
            Object cachedAt = session.getAttribute(SESSION_CACHE_TIME_KEY);
            if (cached instanceof RemarketingOffer offer && cachedAt instanceof Long ts
                    && (System.currentTimeMillis() - ts) < CACHE_TTL_MS) {
                return offer;
            }
        }

        String sessionId = session != null ? session.getId() : null;
        Integer userId = (session != null && session.getAttribute("user") instanceof User u && u.getId() > 0)
                ? u.getId() : null;

        RemarketingOffer offer = computeOffer(sessionId, userId, ctx);
        if (session != null) {
            session.setAttribute(SESSION_CACHE_KEY, offer);
            session.setAttribute(SESSION_CACHE_TIME_KEY, System.currentTimeMillis());
        }
        return offer;
    }

    public RemarketingOffer computeOffer(String sessionId, Integer userId, String contextPath) {
        int gaming = 0;
        int workstation = 0;
        int creator = 0;

        boolean hasSession = sessionId != null && !sessionId.isBlank();
        boolean hasUser = userId != null && userId > 0;

        if (hasSession || hasUser) {
            EntityManager em = DBUtil.getEntityManager();
            try {
                // 1) Tín hiệu từ sản phẩm đã xem / thêm giỏ / chọn Build PC trong tracking_events
                StringBuilder sql = new StringBuilder(
                        "SELECT COALESCE(p.name, ''), COALESCE(c.name, ''), COALESCE(t.component_type, ''), COALESCE(t.utm_campaign, '') "
                        + "FROM tracking_events t "
                        + "LEFT JOIN products p ON p.id = t.product_id "
                        + "LEFT JOIN categories c ON c.id = p.category_id "
                        + "WHERE t.event_name IN ('product_view', 'add_to_cart', 'component_selected', 'build_completed') AND ("
                );
                if (hasSession && hasUser) {
                    sql.append("t.session_id = :sid OR t.user_id = :uid");
                } else if (hasSession) {
                    sql.append("t.session_id = :sid");
                } else {
                    sql.append("t.user_id = :uid");
                }
                sql.append(") ORDER BY t.occurred_at DESC");

                Query q = em.createNativeQuery(sql.toString());
                if (hasSession) q.setParameter("sid", sessionId);
                if (hasUser) q.setParameter("uid", userId);
                q.setMaxResults(40);

                @SuppressWarnings("unchecked")
                List<Object[]> rows = q.getResultList();
                for (Object[] r : rows) {
                    String combined = (String.valueOf(r[0]) + " " + String.valueOf(r[1]) + " "
                            + String.valueOf(r[2]) + " " + String.valueOf(r[3])).toLowerCase(Locale.ROOT);
                    gaming += scoreGaming(combined);
                    workstation += scoreWorkstation(combined);
                    creator += scoreCreator(combined);
                }

                // 2) Tín hiệu từ cấu hình Build PC đã lưu của user
                if (hasUser) {
                    @SuppressWarnings("unchecked")
                    List<Object[]> cfgRows = em.createNativeQuery(
                                    "SELECT COALESCE(config_name, ''), COALESCE(psu_wattage, 0) FROM user_pc_configs WHERE user_id = :uid ORDER BY id DESC")
                            .setParameter("uid", userId)
                            .setMaxResults(3)
                            .getResultList();
                    for (Object[] cr : cfgRows) {
                        String name = String.valueOf(cr[0]).toLowerCase(Locale.ROOT);
                        int psu = cr[1] instanceof Number n ? n.intValue() : 0;
                        gaming += scoreGaming(name);
                        workstation += scoreWorkstation(name) + (psu >= 850 ? 2 : 0);
                        creator += scoreCreator(name);
                    }
                }
            } catch (Exception e) {
                System.err.println("[RemarketingSegmentService] Fallback về general: " + e.getMessage());
            } finally {
                em.close();
            }
        }

        String segment = pickSegment(gaming, workstation, creator);
        return buildOffer(segment, contextPath != null ? contextPath : "", gaming, workstation, creator);
    }

    public static String pickSegment(int gaming, int workstation, int creator) {
        int max = Math.max(gaming, Math.max(workstation, creator));
        if (max <= 0) {
            return "general";
        }
        if (gaming == max) return "gaming";
        if (workstation == max) return "workstation";
        return "creator";
    }

    public static int scoreGaming(String text) {
        int score = 0;
        if (containsAny(text, "gaming", "rtx", "rx ", "vga", "gpu", "radeon", "geforce")) score += 3;
        if (containsAny(text, "144hz", "165hz", "240hz", "ryzen 7", "i5-", "i7-", "mechanical", "rgb")) score += 1;
        return score;
    }

    public static int scoreWorkstation(String text) {
        int score = 0;
        if (containsAny(text, "workstation", "xeon", "threadripper", "quadro", "ecc", "proart")) score += 4;
        if (containsAny(text, "i9", "ryzen 9", "64gb", "128gb", "server", "rack")) score += 2;
        return score;
    }

    public static int scoreCreator(String text) {
        int score = 0;
        if (containsAny(text, "creator", "stream", "capture", "webcam", "micro", "mic ")) score += 4;
        if (containsAny(text, "4k", "oled", "studio", "render", "color", "2tb", "4tb", "nvme")) score += 2;
        return score;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private RemarketingOffer buildOffer(String segment, String ctx, int gaming, int workstation, int creator) {
        String baseUtm = "utm_source=pcshop&utm_medium=remarketing&utm_campaign=remarketing_" + segment;
        return switch (segment) {
            case "gaming" -> new RemarketingOffer(
                    "gaming",
                    "Tối ưu FPS với cấu hình Gaming PC",
                    "Kiểm tra độ tương thích CPU, VGA và nguồn PSU ngay trên trình Build PC tự động.",
                    "Build Gaming PC",
                    ctx + "/pc-builder?" + baseUtm,
                    gaming, workstation, creator
            );
            case "workstation" -> new RemarketingOffer(
                    "workstation",
                    "Cấu hình Workstation bền bỉ & chuẩn kỹ thuật",
                    "Chọn linh kiện đa nhân, RAM dung lượng lớn và xuất báo giá PDF có chữ ký xác thực.",
                    "Xem linh kiện Workstation",
                    ctx + "/catalog?type=PCComponent&" + baseUtm,
                    gaming, workstation, creator
            );
            case "creator" -> new RemarketingOffer(
                    "creator",
                    "Bộ máy chuẩn Creator & Streaming",
                    "Hoàn thiện góc làm việc sáng tạo với SSD tốc độ cao, màn hình chuẩn màu và phụ kiện stream.",
                    "Khám phá cấu hình Creator",
                    ctx + "/pc-builder?" + baseUtm,
                    gaming, workstation, creator
            );
            default -> new RemarketingOffer(
                    "general",
                    "Tự lắp cấu hình PC đúng nhu cầu, đúng ngân sách",
                    "Kiểm tra tương thích tự động, lưu báo giá PDF xác thực và đặt cả bộ chỉ trong 1 bước.",
                    "Thử Build PC ngay",
                    ctx + "/pc-builder?" + baseUtm,
                    gaming, workstation, creator
            );
        };
    }
}
