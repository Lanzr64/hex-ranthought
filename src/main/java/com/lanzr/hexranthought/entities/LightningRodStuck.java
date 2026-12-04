package com.lanzr.hexranthought.entities;

/** Synchronized count of lightning rods lodged in a living entity's model. */
public interface LightningRodStuck {
    int hex_ranthought$getStuckRodCount();

    void hex_ranthought$addStuckRod();
}
