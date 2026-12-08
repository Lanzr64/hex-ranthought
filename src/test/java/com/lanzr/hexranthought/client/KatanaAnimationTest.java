package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.items.KatanaCombat.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class KatanaAnimationTest {
    @Test
    void drawHoldsTheHandPoseUntilTheDrawnStackArrives() {
        var animation = new KatanaClient.Animation(Action.DRAW, 100, 0);

        assertFalse(animation.hasSettled(104, true));
        assertTrue(animation.withdrawal(104, 0) < 1);
        assertFalse(animation.hasSettled(110, false));
        assertEquals(1.0F, animation.withdrawal(110, 0.5F));
        assertTrue(animation.hasSettled(111, true));
    }

    @Test
    void sheatheHoldsTheBeltPoseUntilTheSheathedStackArrives() {
        var animation = new KatanaClient.Animation(Action.SHEATHE, 100, 0);

        assertFalse(animation.hasSettled(105, false));
        assertTrue(animation.withdrawal(105, 0) > 0);
        assertFalse(animation.hasSettled(112, true));
        assertEquals(0.0F, animation.withdrawal(112, 0.5F));
        assertTrue(animation.hasSettled(113, false));
    }
}
