package ru.mirea.petgo.android.bulk;

import java.util.List;

import ru.mirea.petgo.android.walkrequest.RequestStatus;

public class BulkRequest {

    private final List<String> ids;
    private final BulkAction action;
    private final RequestStatus status;
    private final String tagId;

    public BulkRequest(
            List<String> ids,
            BulkAction action,
            RequestStatus status,
            String tagId) {
        this.ids = ids;
        this.action = action;
        this.status = status;
        this.tagId = tagId;
    }

    public static BulkRequest archive(List<String> ids) {
        return new BulkRequest(ids, BulkAction.ARCHIVE, null, null);
    }

    public static BulkRequest restore(List<String> ids) {
        return new BulkRequest(ids, BulkAction.RESTORE, null, null);
    }

    public static BulkRequest changeStatus(
            List<String> ids,
            RequestStatus status) {
        return new BulkRequest(
                ids,
                BulkAction.CHANGE_STATUS,
                status,
                null);
    }

    public static BulkRequest addTag(
            List<String> ids,
            String tagId) {
        return new BulkRequest(
                ids,
                BulkAction.ADD_TAG,
                null,
                tagId);
    }

    public static BulkRequest removeTag(
            List<String> ids,
            String tagId) {
        return new BulkRequest(
                ids,
                BulkAction.REMOVE_TAG,
                null,
                tagId);
    }

    public List<String> getIds() {
        return ids;
    }

    public BulkAction getAction() {
        return action;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public String getTagId() {
        return tagId;
    }
}