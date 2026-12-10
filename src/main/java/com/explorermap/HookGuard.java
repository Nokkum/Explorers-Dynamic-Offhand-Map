package com.explorermap;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Runs the mod's additions to vanilla behavior (the hooks in vanilla's crafting, clicking and map drawing, and the
 * background tasks) so that a failure in them is logged and skipped instead of taking the game down with it: an
 * exception there would crash a server tick, disconnect the player whose click it was, or crash every frame of
 * drawing a map. The first few failures of each kind are logged with their stack trace; after that they are silent.
 */
public final class HookGuard {

    private static final int LOGGED_PER_SITE = 3;
    private static final Map<String, AtomicInteger> FAILURES = new ConcurrentHashMap<>();

    private HookGuard() {}

    public static void run(String site, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            report(site, e);
        }
    }

    /** The action's answer, or the fallback if it failed. */
    public static <T> T call(String site, Supplier<T> action, T fallback) {
        try {
            return action.get();
        } catch (RuntimeException e) {
            report(site, e);
            return fallback;
        }
    }

    /** The action's answer, or false if it failed. */
    public static boolean test(String site, BooleanSupplier action) {
        try {
            return action.getAsBoolean();
        } catch (RuntimeException e) {
            report(site, e);
            return false;
        }
    }

    /** For a caller that catches the exception itself, as a hot loop does to avoid creating a lambda each time. */
    public static void failed(String site, RuntimeException e) {
        report(site, e);
    }

    private static void report(String site, RuntimeException e) {
        try {
            int count = FAILURES.computeIfAbsent(site, key -> new AtomicInteger()).incrementAndGet();
            if (count <= LOGGED_PER_SITE) {
                ExplorerMapMod.LOGGER.error("[ExplorerMap] {} failed and was skipped{}", site,
                        count == LOGGED_PER_SITE ? " (further failures here are not logged)" : "", e);
            }
        } catch (RuntimeException ignored) {
            // Reporting a failure must never be the thing that fails.
        }
    }
}
