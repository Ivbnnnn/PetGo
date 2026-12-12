package ru.mirea.petgo.android.walkrequest;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class WalkRequestFilters implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum PriceOperation { EQ, GT, LT, GTE, LTE }

    public enum Sort {
        DATE_DESC("scheduledAt,desc"), DATE_ASC("scheduledAt,asc"),
        PRICE_ASC("price,asc"), PRICE_DESC("price,desc"),
        DURATION_ASC("durationMinutes,asc"), DURATION_DESC("durationMinutes,desc");

        private final String query;

        Sort(String query) {
            this.query = query;
        }
    }

    public String search;
    public UUID petId;
    public UUID ownerId;
    public UUID walkerId;
    public UUID tagId;
    public RequestStatus status;
    public RequestPriority priority;
    public Boolean isPriority;
    public Boolean isArchived = false;
    public LocalDateTime dateFrom;
    public LocalDateTime dateTo;
    public BigDecimal minPrice;
    public BigDecimal maxPrice;
    public PriceOperation priceOperation;
    public BigDecimal priceValue;
    public Sort sort = Sort.DATE_DESC;

    public Map<String, String> toQuery() {
        Map<String, String> query = new LinkedHashMap<>();
        put(query, "search", search);
        put(query, "petId", petId);
        put(query, "ownerId", ownerId);
        put(query, "walkerId", walkerId);
        put(query, "tagId", tagId);
        put(query, "status", status);
        put(query, "priority", priority);
        put(query, "isPriority", isPriority);
        put(query, "isArchived", isArchived);
        put(query, "dateFrom", dateFrom);
        put(query, "dateTo", dateTo);
        put(query, "minPrice", minPrice);
        put(query, "maxPrice", maxPrice);
        put(query, "priceOperation", priceOperation);
        put(query, "priceValue", priceValue);
        query.put("sort", sort.query);
        return query;
    }

    public Map<String, String> toPageQuery(int page, int size) {
        Map<String, String> query = toQuery();
        query.put("page", Integer.toString(page));
        query.put("size", Integer.toString(size));
        return query;
    }

    private static void put(Map<String, String> query, String key, Object value) {
        if (value != null && !value.toString().trim().isEmpty()) {
            query.put(key, value.toString());
        }
    }
}
