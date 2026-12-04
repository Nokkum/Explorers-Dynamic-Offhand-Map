package com.explorermap.hud;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FogRequestQueueTest {

    private final AtomicLong clock = new AtomicLong(1_000);
    private final FogRequestQueue<String> queue = new FogRequestQueue<>(clock::get, 30_000);

    @Test
    void aMapThatIsNeededIsAskedForOnce() {
        queue.need("a");
        queue.need("a");
        queue.need("a");
        assertEquals(List.of("a"), queue.drain(16));
        assertEquals(List.of(), queue.drain(16));
    }

    @Test
    void aKnownMapIsNeverAskedFor() {
        queue.markKnown("a");
        queue.need("a");
        assertTrue(queue.isKnown("a"));
        assertEquals(List.of(), queue.drain(16));
    }

    @Test
    void learningOfAMapWhileItWasQueuedCancelsTheRequest() {
        queue.need("a");
        queue.markKnown("a");
        assertEquals(List.of(), queue.drain(16));
    }

    @Test
    void aRequestThatGotNoAnswerIsRepeatedOnlyAfterAWhile() {
        queue.need("a");
        queue.drain(16);

        clock.addAndGet(10_000);
        queue.need("a");
        assertEquals(List.of(), queue.drain(16));

        clock.addAndGet(25_000);
        queue.need("a");
        assertEquals(List.of("a"), queue.drain(16));
    }

    @Test
    void aBatchHoldsAtMostTheLimitAndTheRestWaitsItsTurn() {
        for (String key : List.of("a", "b", "c", "d", "e")) queue.need(key);
        assertEquals(List.of("a", "b"), queue.drain(2));
        assertEquals(List.of("c", "d"), queue.drain(2));
        assertEquals(List.of("e"), queue.drain(2));
    }

    @Test
    void resettingForgetsEverything() {
        queue.markKnown("a");
        queue.need("b");
        queue.drain(16);
        queue.reset();
        assertFalse(queue.isKnown("a"));
        queue.need("a");
        queue.need("b");
        assertEquals(List.of("a", "b"), queue.drain(16));
    }
}
