package ru.mirea.petgo.android.csv;

import java.util.List;

public class ImportReport {

    private int totalRows;
    private int validRows;
    private int errorRows;
    private int toCreate;
    private int toUpdate;
    private int skipped;
    private boolean applied;
    private List<ImportRowError> errors;

    public int getTotalRows() {
        return totalRows;
    }

    public int getValidRows() {
        return validRows;
    }

    public int getErrorRows() {
        return errorRows;
    }

    public int getToCreate() {
        return toCreate;
    }

    public int getToUpdate() {
        return toUpdate;
    }

    public int getSkipped() {
        return skipped;
    }

    public boolean isApplied() {
        return applied;
    }

    public List<ImportRowError> getErrors() {
        return errors;
    }
}