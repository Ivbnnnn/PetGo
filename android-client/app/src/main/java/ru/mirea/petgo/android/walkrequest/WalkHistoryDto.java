package ru.mirea.petgo.android.walkrequest;

public record WalkHistoryDto(String id, String requestId, Integer actualDuration, String route,
                             String ownerReview, String walkerReview, Integer rating,
                             String completedAt) {}
