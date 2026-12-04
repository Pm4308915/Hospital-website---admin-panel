package com.shreya.hospital.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SlugUtil {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SlugUtil() {}

    public static String toSlug(String input, String fallbackPrefix) {
        if (input == null || input.isBlank()) {
            return fallbackPrefix + "-" + System.currentTimeMillis();
        }
        String s = input.trim().toLowerCase(Locale.ENGLISH)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return s.isEmpty() ? (fallbackPrefix + "-" + System.currentTimeMillis()) : s;
    }

    public static List<String> fromJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public static String toJsonList(List<String> list) {
        if (list == null) return "[]";
        try {
            return MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
