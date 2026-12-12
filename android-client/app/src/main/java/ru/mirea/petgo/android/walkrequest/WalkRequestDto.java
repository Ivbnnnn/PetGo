package ru.mirea.petgo.android.walkrequest;

import java.math.BigDecimal;
import java.util.List;

import ru.mirea.petgo.android.tag.TagDto;

public record WalkRequestDto(
        String id, String externalId, String petId, String ownerId, String walkerId,
        String districtId, String scheduledAt, Integer durationMinutes, String address,
        String description, BigDecimal price, RequestStatus status, RequestPriority priority,
        Boolean isArchived, Long version, String createdAt, String updatedAt,
        List<TagDto> tags, String ownerName, String walkerName
) {
    boolean archived() {
        return Boolean.TRUE.equals(isArchived);
    }

    boolean finished() {
        return status == RequestStatus.COMPLETED || status == RequestStatus.CANCELLED;
    }
}
