package ru.mirea.petgo.android.audit;

public class AuditEvent {
    String id;
    String actorId;
    String action;
    String entityType;
    String entityId;
    String occurredAt;
    String correlationId;
    String description;
}
