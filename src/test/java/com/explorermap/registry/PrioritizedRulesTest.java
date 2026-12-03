package com.explorermap.registry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrioritizedRulesTest {

    private static final int NAMESPACE = 0, TAG = 1, EXACT = 2;

    private static List<String> all(PrioritizedRules<String, String> rules) {
        return rules.matching(scope -> true);
    }

    @Test
    void startsEmptyAndMatchesNothing() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        assertTrue(rules.isEmpty());
        assertEquals(List.of(), all(rules));
    }

    @Test
    void higherPriorityComesFirst() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        rules.add("a", EXACT, 0, "low");
        rules.add("a", EXACT, 10, "high");
        rules.add("a", EXACT, 5, "middle");
        assertEquals(List.of("high", "middle", "low"), all(rules));
        assertFalse(rules.isEmpty());
    }

    @Test
    void atEqualPriorityTheNarrowerScopeComesFirst() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        rules.add("ns", NAMESPACE, 0, "namespace");
        rules.add("exact", EXACT, 0, "exact");
        rules.add("tag", TAG, 0, "tag");
        assertEquals(List.of("exact", "tag", "namespace"), all(rules));
    }

    @Test
    void priorityBeatsScopeSoAModCanOverrideAnother() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        rules.add("exact", EXACT, 0, "exactOfOneMod");
        rules.add("ns", NAMESPACE, 1, "namespaceOfAnother");
        assertEquals(List.of("namespaceOfAnother", "exactOfOneMod"), all(rules));
    }

    @Test
    void theLaterOfTwoEqualRegistrationsComesFirst() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        rules.add("a", EXACT, 0, "first");
        rules.add("a", EXACT, 0, "second");
        rules.add("a", EXACT, 0, "third");
        assertEquals(List.of("third", "second", "first"), all(rules));
    }

    @Test
    void onlyRegistrationsWhoseScopeMatchesAreReturned() {
        PrioritizedRules<String, String> rules = new PrioritizedRules<>();
        rules.add("desert", EXACT, 0, "forDesert");
        rules.add("forest", EXACT, 0, "forForest");
        rules.add("desert", NAMESPACE, 0, "forDesertToo");
        assertEquals(List.of("forDesert", "forDesertToo"), rules.matching("desert"::equals));
        assertEquals(List.of(), rules.matching("ocean"::equals));
    }
}
