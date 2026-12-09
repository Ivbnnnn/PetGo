package ru.mirea.petgo.android.bulk;

public class BulkItemResult {

    private String id;
    private boolean success;
    private String error;

    public String getId() {
        return id;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getError() {
        return error;
    }
}