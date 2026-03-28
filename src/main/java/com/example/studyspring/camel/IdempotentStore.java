package com.example.studyspring.camel;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Simple in-memory idempotent store for demo purposes.
 * Not suitable for production (use a DB or Redis-backed store instead).
 */
public class IdempotentStore {
    private final ConcurrentMap<String, Boolean> processed = new ConcurrentHashMap<>();

    public boolean isProcessed(String id) {
        return processed.containsKey(id);
    }

    public boolean markProcessed(String id) {
        return processed.putIfAbsent(id, Boolean.TRUE) == null;
    }

    public void clear() {
        processed.clear();
    }
}

