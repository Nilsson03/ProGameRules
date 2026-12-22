package ru.nilsson03.gamerules.inventory;

import java.util.List;

public final class MenuPage<T> {
    private final int index;
    private final int total;
    private final List<T> items;

    public MenuPage(List<T> entries, int capacity, int requestedPage) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Page capacity must be positive");
        }
        total = entries.isEmpty() ? 1 : (entries.size() - 1) / capacity + 1;
        index = Math.max(0, Math.min(requestedPage, total - 1));
        int start = index * capacity;
        items = entries.subList(start, start + Math.min(capacity, entries.size() - start));
    }

    public int getIndex() {
        return index;
    }

    public int getTotal() {
        return total;
    }

    public List<T> getItems() {
        return items;
    }
}
