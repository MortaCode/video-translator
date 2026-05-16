package com.translate.translate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple LRU cache for translations to avoid redundant API calls.
 */
public class TranslationCache {

    private final int maxSize;
    private final LinkedHashMap<String, String> cache;

    public TranslationCache(int maxSize) {
        this.maxSize = maxSize;
        this.cache = new LinkedHashMap<>(maxSize, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > TranslationCache.this.maxSize;
            }
        };
    }

    public String get(String text) {
        return cache.get(text);
    }

    public void put(String text, String translation) {
        cache.put(text, translation);
    }

    public boolean contains(String text) {
        return cache.containsKey(text);
    }

    public int size() {
        return cache.size();
    }
}
