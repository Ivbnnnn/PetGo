package ru.mirea.petgo.android.bulk;

import java.util.List;

public class BulkResponse {

    private int total;
    private int succeeded;
    private int failed;
    private List<BulkItemResult> results;

    public int getTotal() {
        return total;
    }

    public int getSucceeded() {
        return succeeded;
    }

    public int getFailed() {
        return failed;
    }

    public List<BulkItemResult> getResults() {
        return results;
    }
}