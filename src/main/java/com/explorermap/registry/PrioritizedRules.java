package com.explorermap.registry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Registrations that apply to some things and not others (a scope), where several can apply to the same thing and the
 * order they are tried in matters. Highest priority first; among equal priorities the narrower scope first; and among
 * those the one registered last, so a later registration of the same kind overrides an earlier one. Safe to register
 * to and read from different threads. Plain Java, so it is unit tested.
 *
 * @param <S> what a registration is scoped to
 * @param <P> what is registered
 */
public final class PrioritizedRules<S, P> {

    private record Rule<S, P>(S scope, int specificity, int priority, long order, P provider) {}

    private final List<Rule<S, P>> rules = new CopyOnWriteArrayList<>();
    private long nextOrder;

    /** Higher {@code specificity} means a narrower scope. */
    public synchronized void add(S scope, int specificity, int priority, P provider) {
        rules.add(new Rule<>(scope, specificity, priority, nextOrder++, provider));
        rules.sort(Comparator.<Rule<S, P>>comparingInt(Rule::priority)
                .thenComparingInt(Rule::specificity)
                .thenComparingLong(Rule::order)
                .reversed());
    }

    /** What applies to something, best first: those registrations whose scope the test accepts. */
    public List<P> matching(Predicate<S> scopeMatches) {
        List<P> matching = new ArrayList<>();
        for (Rule<S, P> rule : rules) {
            if (scopeMatches.test(rule.scope())) matching.add(rule.provider());
        }
        return matching;
    }

    public boolean isEmpty() {
        return rules.isEmpty();
    }
}
