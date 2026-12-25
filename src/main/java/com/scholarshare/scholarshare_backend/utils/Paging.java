package com.scholarshare.scholarshare_backend.utils;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Locale;

/** Small helpers shared by the services that return pages. */
public final class Paging {

    public static final int MAX_PAGE_SIZE = 50;

    private Paging() {
    }

    /** Zero-based page, size limited to 1..50 so nobody can ask for the whole table. */
    public static Pageable of(int page, int size) {
        return of(page, size, Sort.unsorted());
    }

    public static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);
    }

    /** Trimmed search text, or null when the user typed nothing. */
    public static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    /** "Web" -> "%web%" for a case-insensitive LIKE (escape character: backslash). Blank -> null = "no filter". */
    public static String likePattern(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
