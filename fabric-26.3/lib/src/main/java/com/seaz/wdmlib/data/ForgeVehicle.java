package com.seaz.wdmlib.data;

/** What Forge asked an entity that others ride. */
public interface ForgeVehicle {

    /** False: riders keep standing. */
    default boolean shouldRiderSit() {
        return true;
    }
}
