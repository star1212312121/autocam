package com.seaz.wdmlib.gui;

import java.util.function.Predicate;
import net.minecraft.client.gui.components.EditBox;

/** A text field that refuses what does not fit, which the game itself dropped. See EditBoxMixin. */
public interface TextFilter {

    void wdmlib$setFilter(Predicate<String> filter);

    static void set(EditBox box, Predicate<String> filter) {
        ((TextFilter) box).wdmlib$setFilter(filter);
    }
}
