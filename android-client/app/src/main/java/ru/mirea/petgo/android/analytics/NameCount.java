package ru.mirea.petgo.android.analytics;

public class NameCount {

    private String name;
    private long count;

    public NameCount() {
    }

    public NameCount(String name, long count) {
        this.name = name;
        this.count = count;
    }

    public String getName() {
        return name;
    }

    public long getCount() {
        return count;
    }
}