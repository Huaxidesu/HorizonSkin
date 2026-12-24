package com.huaxidesu.horizonskin.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** 玩家皮肤请求代际：同一稳定身份只允许最新请求应用结果。 */
final class SkinRequestTracker<K> {

    private final Map<K, Long> generations = new LinkedHashMap<K, Long>();
    private final AtomicLong sequence = new AtomicLong();

    synchronized long begin(K key) {
        long generation = sequence.incrementAndGet();
        generations.put(key, Long.valueOf(generation));
        return generation;
    }

    synchronized boolean isTracked(K key) {
        return generations.containsKey(key);
    }

    synchronized boolean isCurrent(K key, long generation) {
        Long current = generations.get(key);
        return current != null && current.longValue() == generation;
    }

    synchronized void clear() {
        generations.clear();
    }

    synchronized Map<K, Long> snapshot() {
        return new LinkedHashMap<K, Long>(generations);
    }
}
