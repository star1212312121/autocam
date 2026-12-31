package com.seaz.wdmlib.data;

/** An entity that wants to know when it comes into the world and when it leaves, on both sides. */
public interface WorldEntity {

    default void onAddedToWorld() {
    }

    default void onRemovedFromWorld() {
    }
}
