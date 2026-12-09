package ru.mirea.petgo.android.csv;

public class ImportRowError {

    private long line;
    private String message;

    public long getLine() {
        return line;
    }

    public String getMessage() {
        return message;
    }
}