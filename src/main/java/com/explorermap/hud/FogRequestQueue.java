package com.explorermap.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Keeps track of which maps the client has been told its discovery of, and asks for the rest in small batches. A map
 * that is being drawn without the client having its data is asked for once, and again only after a while if the server
 * stayed silent. Plain Java (the clock is passed in), so it is unit tested.
 *
 * @param <K> how a map is identified
 */
final class FogRequestQueue<K> {

    private final LongSupplier clockMillis;
    private final long retryAfterMillis;

    private final Set<K> known = new HashSet<>();
    private final Map<K, Long> requestedAt = new HashMap<>();
    private final Set<K> pending = new LinkedHashSet<>();

    FogRequestQueue(LongSupplier clockMillis, long retryAfterMillis) {
        this.clockMillis = clockMillis;
        this.retryAfterMillis = retryAfterMillis;
    }

    /** The client has this map's data: nothing more to ask for. */
    void markKnown(K key) {
        known.add(key);
        pending.remove(key);
        requestedAt.remove(key);
    }

    boolean isKnown(K key) {
        return known.contains(key);
    }

    /** A map is being drawn and its data is not here: queue a request unless one is queued or was sent lately. */
    void need(K key) {
        if (known.contains(key) || pending.contains(key)) return;
        Long at = requestedAt.get(key);
        if (at != null && clockMillis.getAsLong() - at < retryAfterMillis) return;
        pending.add(key);
    }

    /** Up to {@code max} queued maps, oldest first, which count as requested from now on. */
    List<K> drain(int max) {
        List<K> batch = new ArrayList<>();
        long now = clockMillis.getAsLong();
        Iterator<K> it = pending.iterator();
        while (it.hasNext() && batch.size() < max) {
            K key = it.next();
            it.remove();
            requestedAt.put(key, now);
            batch.add(key);
        }
        return batch;
    }

    void reset() {
        known.clear();
        requestedAt.clear();
        pending.clear();
    }
}
