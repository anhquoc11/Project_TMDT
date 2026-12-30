package pcshop.util;

import pcshop.business.product.Product;
import pcshop.business.product.ProductVariant;
import pcshop.business.product.Review;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProductSchemaMarkup {

    private ProductSchemaMarkup() {
    }

    public static String create(Product product, List<Review> reviews, double averageRating,
                                long reviewCount, String productUrl, String imageUrl) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("@context", "https://schema.org");
        schema.put("@type", "Product");
        schema.put("name", product.getName());
        schema.put("url", productUrl);

        if (hasText(product.getDescription())) {
            schema.put("description", product.getDescription());
        }
        if (hasText(product.getBrand())) {
            schema.put("brand", Map.of("@type", "Brand", "name", product.getBrand()));
        }
        if (hasText(imageUrl)) {
            schema.put("image", List.of(imageUrl));
        }

        List<ProductVariant> activeVariants = (product.getVariants() == null ? List.<ProductVariant>of() : product.getVariants()).stream()
                .filter(variant -> variant.isActive() && Double.isFinite(variant.getPrice())
                        && variant.getPrice() >= 0)
                .toList();
        if (!activeVariants.isEmpty()) {
            double lowPrice = activeVariants.stream()
                    .mapToDouble(ProductVariant::getPrice)
                    .min()
                    .orElseThrow();
            double highPrice = activeVariants.stream()
                    .mapToDouble(ProductVariant::getPrice)
                    .max()
                    .orElseThrow();
            boolean inStock = activeVariants.stream().anyMatch(ProductVariant::isInStock);

            Map<String, Object> offer = new LinkedHashMap<>();
            offer.put("@type", "AggregateOffer");
            offer.put("priceCurrency", "VND");
            offer.put("lowPrice", lowPrice);
            offer.put("highPrice", highPrice);
            offer.put("offerCount", activeVariants.size());
            offer.put("availability", inStock
                    ? "https://schema.org/InStock"
                    : "https://schema.org/OutOfStock");
            offer.put("url", productUrl);
            schema.put("offers", offer);
        }

        if (reviewCount > 0 && Double.isFinite(averageRating)
                && averageRating >= 1 && averageRating <= 5) {
            schema.put("aggregateRating", Map.of(
                    "@type", "AggregateRating",
                    "ratingValue", averageRating,
                    "reviewCount", reviewCount,
                    "bestRating", 5,
                    "worstRating", 1));
        }

        List<Map<String, Object>> reviewSchemas = new ArrayList<>();
        for (Review review : reviews) {
            if (review.getRating() < 1 || review.getRating() > 5 || !hasText(review.getComment())) {
                continue;
            }

            Map<String, Object> reviewSchema = new LinkedHashMap<>();
            reviewSchema.put("@type", "Review");
            reviewSchema.put("author", Map.of(
                    "@type", "Person",
                    "name", "Khách hàng #" + review.getCustomerId()));
            reviewSchema.put("reviewRating", Map.of(
                    "@type", "Rating",
                    "ratingValue", review.getRating(),
                    "bestRating", 5,
                    "worstRating", 1));
            reviewSchema.put("reviewBody", review.getComment());
            Date createdAt = review.getCreatedAt();
            if (createdAt != null) {
                reviewSchema.put("datePublished", DateTimeFormatter.ISO_INSTANT.format(createdAt.toInstant()));
            }
            reviewSchemas.add(reviewSchema);
        }
        if (!reviewSchemas.isEmpty()) {
            schema.put("review", reviewSchemas);
        }

        return toJson(schema);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String text) {
            return "\"" + escapeJson(text) + "\"";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Map<?, ?> map) {
            List<String> entries = new ArrayList<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                entries.add(toJson(String.valueOf(entry.getKey())) + ":" + toJson(entry.getValue()));
            }
            return "{" + String.join(",", entries) + "}";
        }
        if (value instanceof Iterable<?> values) {
            List<String> entries = new ArrayList<>();
            for (Object item : values) {
                entries.add(toJson(item));
            }
            return "[" + String.join(",", entries) + "]";
        }
        throw new IllegalArgumentException("Unsupported JSON-LD value type: " + value.getClass().getName());
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                case '<' -> escaped.append("\\u003c");
                case '>' -> escaped.append("\\u003e");
                case '&' -> escaped.append("\\u0026");
                case '\u2028' -> escaped.append("\\u2028");
                case '\u2029' -> escaped.append("\\u2029");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
