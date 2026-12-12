package ru.mirea.petgo.android.walkrequest;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class WalkRequestContractTest {
    @Test
    public void listAndExportShareServerFiltersWithoutPagination() {
        WalkRequestFilters filters = new WalkRequestFilters();
        filters.search = "Рекс";
        filters.petId = UUID.fromString("6f16db92-16a0-4b9f-9461-6a50c04d79e7");
        filters.isPriority = false;
        filters.priority = RequestPriority.NORMAL;
        filters.priceOperation = WalkRequestFilters.PriceOperation.LTE;
        filters.priceValue = new BigDecimal("1250.50");
        filters.dateFrom = LocalDateTime.of(2026, 12, 12, 0, 0);
        filters.sort = WalkRequestFilters.Sort.PRICE_ASC;

        Map<String, String> export = filters.toQuery();
        assertEquals("Рекс", export.get("search"));
        assertEquals(filters.petId.toString(), export.get("petId"));
        assertEquals("false", export.get("isPriority"));
        assertEquals("false", export.get("isArchived"));
        assertEquals("NORMAL", export.get("priority"));
        assertEquals("LTE", export.get("priceOperation"));
        assertEquals("1250.50", export.get("priceValue"));
        assertEquals("2026-12-12T00:00", export.get("dateFrom"));
        assertEquals("price,asc", export.get("sort"));
        assertFalse(export.containsKey("page"));
        assertFalse(export.containsKey("size"));

        Map<String, String> page = filters.toPageQuery(2, 20);
        assertEquals("2", page.remove("page"));
        assertEquals("20", page.remove("size"));
        assertEquals(export, page);
    }

    @Test
    public void springPageAndWalkRequestKeepTheVersionAndTag() {
        String json = """
                {"content":[{"id":"request-id","version":7,"ownerName":"Иван",
                 "status":"CREATED","priority":"HIGH","isArchived":false,
                 "tags":[{"id":"tag-id","name":"Парковый маршрут"}]}],
                 "number":0,"totalPages":2}
                """;
        WalkPage<WalkRequestDto> page = new Gson().fromJson(json,
                new TypeToken<WalkPage<WalkRequestDto>>() {}.getType());
        WalkRequestDto request = page.items().get(0);
        assertTrue(page.hasNext());
        assertEquals(Long.valueOf(7), request.version());
        assertEquals("Иван", request.ownerName());
        assertEquals(RequestStatus.CREATED, request.status());
        assertEquals(RequestPriority.HIGH, request.priority());
        assertFalse(request.archived());
        assertEquals("tag-id", request.tags().get(0).getId());
    }

    @Test
    public void updateSendsVersionAndOmitsCreateOnlyFields() {
        Gson gson = new Gson();
        var input = new WalkRequestApi.Update(7L, null, null, 30, "Адрес", "", new BigDecimal("700"));
        var body = gson.toJsonTree(input).getAsJsonObject();
        assertEquals(7, body.get("version").getAsLong());
        assertEquals(30, body.get("durationMinutes").getAsInt());
        assertFalse(body.has("petId"));
        assertFalse(body.has("ownerId"));
        assertFalse(body.has("status"));
        assertFalse(body.has("scheduledAt"));
    }
}
