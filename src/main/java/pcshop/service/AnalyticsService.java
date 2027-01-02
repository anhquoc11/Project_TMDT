package pcshop.service;

import pcshop.dao.AnalyticsDAO;
import pcshop.util.JsonUtil;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service chuẩn hóa dữ liệu phân tích, tính toán KPI, funnel, network graph và xuất JSON cho Dashboard.
 */
public class AnalyticsService {

    private final AnalyticsDAO analyticsDAO = new AnalyticsDAO();

    public record DateRange(Date from, Date to, LocalDate startDate, LocalDate endDate, long days, boolean groupByWeek) {
    }

    public DateRange resolveDateRange(String rangeParam, String fromStr, String toStr) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        LocalDate start;
        LocalDate end = today;

        if ("custom".equalsIgnoreCase(rangeParam) && fromStr != null && toStr != null
                && !fromStr.isBlank() && !toStr.isBlank()) {
            try {
                start = LocalDate.parse(fromStr.trim());
                end = LocalDate.parse(toStr.trim());
                if (end.isBefore(start)) {
                    LocalDate tmp = start;
                    start = end;
                    end = tmp;
                }
            } catch (Exception e) {
                start = today.minusDays(29);
            }
        } else if ("7d".equalsIgnoreCase(rangeParam)) {
            start = today.minusDays(6);
        } else if ("90d".equalsIgnoreCase(rangeParam)) {
            start = today.minusDays(89);
        } else {
            start = today.minusDays(29);
        }

        long days = Math.max(1, ChronoUnit.DAYS.between(start, end) + 1);
        Date from = Date.from(start.atStartOfDay(zone).toInstant());
        Date to = Date.from(end.plusDays(1).atStartOfDay(zone).toInstant());
        boolean groupByWeek = days > 45;
        return new DateRange(from, to, start, end, days, groupByWeek);
    }

    public Map<String, Object> getDashboardPayload(DateRange range, Integer categoryId, String utmSource) {
        Map<String, Object> payload = new LinkedHashMap<>();

        Map<String, Object> kpis = analyticsDAO.getOrderKpis(range.from(), range.to(), categoryId);
        long savedConfigs = analyticsDAO.countSavedConfigs(range.from(), range.to());
        long quotesCreated = analyticsDAO.countQuotes(range.from(), range.to());

        Map<String, Long> funnelMap = analyticsDAO.getFunnelCounts(range.from(), range.to(), utmSource);
        long productView = funnelMap.getOrDefault("product_view", 0L);
        long buildStarted = funnelMap.getOrDefault("build_started", 0L);
        long componentSelected = funnelMap.getOrDefault("component_selected", 0L);
        long buildCompleted = funnelMap.getOrDefault("build_completed", 0L);
        long shareConfig = funnelMap.getOrDefault("share_configuration", 0L);
        long beginCheckout = funnelMap.getOrDefault("begin_checkout", 0L);
        long purchaseEvents = funnelMap.getOrDefault("purchase", 0L);
        long buildConverted = analyticsDAO.countBuildConvertedSessions(range.from(), range.to(), utmSource);

        double buildConversionRate = buildStarted > 0 ? (buildConverted * 100.0 / buildStarted) : 0.0;

        kpis.put("savedConfigs", savedConfigs);
        kpis.put("quotesCreated", quotesCreated);
        kpis.put("buildStarted", buildStarted);
        kpis.put("buildConverted", buildConverted);
        kpis.put("buildConversionRate", buildConversionRate);

        List<Map<String, Object>> funnelSteps = new ArrayList<>();
        funnelSteps.add(funnelStep("Xem sản phẩm", productView));
        funnelSteps.add(funnelStep("Bắt đầu Build PC", buildStarted));
        funnelSteps.add(funnelStep("Chọn linh kiện", componentSelected));
        funnelSteps.add(funnelStep("Hoàn tất cấu hình", buildCompleted));
        funnelSteps.add(funnelStep("Chia sẻ cấu hình", shareConfig));
        funnelSteps.add(funnelStep("Bắt đầu thanh toán", beginCheckout));
        funnelSteps.add(funnelStep("Mua hàng thành công", purchaseEvents));

        List<Map<String, Object>> pairs = analyticsDAO.getCoPurchasedPairs(range.from(), range.to(), categoryId, 18);
        Map<String, Object> networkGraph = buildCoPurchaseGraph(pairs);

        payload.put("range", Map.of(
                "startDate", range.startDate().toString(),
                "endDate", range.endDate().toString(),
                "days", range.days(),
                "groupByWeek", range.groupByWeek()
        ));
        payload.put("filters", Map.of(
                "categoryId", categoryId != null ? categoryId : 0,
                "utmSource", utmSource != null ? utmSource : ""
        ));
        payload.put("filterOptions", analyticsDAO.getFilterOptions());
        payload.put("kpis", kpis);
        payload.put("revenueSeries", analyticsDAO.getRevenueSeries(range.from(), range.to(), range.groupByWeek(), categoryId));
        payload.put("categoryMargins", analyticsDAO.getCategoryMargin(range.from(), range.to(), categoryId));
        payload.put("coPurchaseNetwork", networkGraph);
        payload.put("funnel", funnelSteps);
        payload.put("utmTraffic", analyticsDAO.getUtmTraffic(range.from(), range.to(), utmSource));
        payload.put("security", analyticsDAO.getSecuritySummary(range.from(), range.to()));
        return payload;
    }

    public List<Map<String, Object>> getDrilldownOrders(DateRange range, Integer categoryId, Integer productId) {
        return analyticsDAO.getDrilldownOrders(range.from(), range.to(), categoryId, productId, 30);
    }

    private Map<String, Object> funnelStep(String name, long value) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("name", name);
        step.put("value", value);
        return step;
    }

    private Map<String, Object> buildCoPurchaseGraph(List<Map<String, Object>> pairs) {
        Map<String, Map<String, Object>> nodeMap = new LinkedHashMap<>();
        List<Map<String, Object>> links = new ArrayList<>();

        for (Map<String, Object> pair : pairs) {
            String srcId = String.valueOf(pair.get("sourceId"));
            String tgtId = String.valueOf(pair.get("targetId"));
            String srcName = String.valueOf(pair.get("sourceName"));
            String tgtName = String.valueOf(pair.get("targetName"));
            String srcCat = String.valueOf(pair.get("sourceCategory"));
            String tgtCat = String.valueOf(pair.get("targetCategory"));
            long count = ((Number) pair.get("count")).longValue();

            nodeMap.computeIfAbsent(srcId, k -> createNode(srcId, srcName, srcCat));
            nodeMap.computeIfAbsent(tgtId, k -> createNode(tgtId, tgtName, tgtCat));

            incrementNodeWeight(nodeMap.get(srcId), count);
            incrementNodeWeight(nodeMap.get(tgtId), count);

            Map<String, Object> link = new LinkedHashMap<>();
            link.put("source", srcId);
            link.put("target", tgtId);
            link.put("sourceName", srcName);
            link.put("targetName", tgtName);
            link.put("value", count);
            links.add(link);
        }

        Map<String, Object> graph = new LinkedHashMap<>();
        graph.put("nodes", new ArrayList<>(nodeMap.values()));
        graph.put("links", links);
        return graph;
    }

    private Map<String, Object> createNode(String id, String name, String category) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", id);
        node.put("name", name);
        node.put("category", category);
        node.put("value", 0L);
        return node;
    }

    private void incrementNodeWeight(Map<String, Object> node, long delta) {
        long current = ((Number) node.get("value")).longValue();
        node.put("value", current + delta);
    }

    @SuppressWarnings("unchecked")
    public String toJson(Object value) {
        if (value == null) return "null";
        if (value instanceof Boolean || value instanceof Integer || value instanceof Long) {
            return String.valueOf(value);
        }
        if (value instanceof Double d) {
            return Double.isFinite(d) ? String.valueOf(Math.round(d * 100.0) / 100.0) : "0";
        }
        if (value instanceof Number n) {
            return String.valueOf(n);
        }
        if (value instanceof String s) {
            return JsonUtil.quote(s);
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append(JsonUtil.quote(String.valueOf(entry.getKey()))).append(':').append(toJson(entry.getValue()));
            }
            sb.append('}');
            return sb.toString();
        }
        if (value instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(toJson(list.get(i)));
            }
            sb.append(']');
            return sb.toString();
        }
        return JsonUtil.quote(String.valueOf(value));
    }
}
