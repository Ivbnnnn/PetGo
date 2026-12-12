package ru.mirea.petgo.android.walkrequest;

import java.util.Collections;
import java.util.List;

public record WalkPage<T>(List<T> content, int totalPages, int number) {
    public List<T> items() {
        return content == null ? Collections.emptyList() : content;
    }

    public boolean hasNext() {
        return number + 1 < totalPages;
    }
}
