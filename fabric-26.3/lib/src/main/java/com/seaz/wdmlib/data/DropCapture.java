package com.seaz.wdmlib.data;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

/** Holds back the items that a piece of work puts into the world, so that somebody can look at them first. */
public final class DropCapture {

    /** One list per piece of work, the innermost one counts; the server's thread only. */
    private static List<ItemEntity> held;

    private DropCapture() {
    }

    public static List<ItemEntity> during(Runnable work) {
        List<ItemEntity> before = held;
        List<ItemEntity> mine = new ArrayList<>();
        held = mine;

        try {
            work.run();
        } finally {
            held = before;
        }

        return mine;
    }

    /** true = it is not to come into the world now */
    public static boolean take(Entity entity) {
        if (held == null || !(entity instanceof ItemEntity item) || !item.level().getServer().isSameThread()) {
            return false;
        }

        held.add(item);
        return true;
    }
}
