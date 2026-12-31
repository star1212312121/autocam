package com.seaz.wdmlib.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Data of mods that is saved with an entity, in the same place as Forge did, so old worlds keep theirs. */
public final class PersistentData {

    /** The part of a player's data that stays after dying. */
    public static final String PERSISTED_NBT_TAG = "PlayerPersisted";

    public static final String SAVED_AS = "ForgeData";

    /** Every entity is one, see EntityMixin. */
    public interface Holder {

        CompoundTag wdmlib$persistentData();

        void wdmlib$setPersistentData(CompoundTag data);
    }

    private PersistentData() {
    }

    public static CompoundTag of(Entity entity) {
        return ((Holder) entity).wdmlib$persistentData();
    }

    /** The part that survives death; changes to it are saved. */
    public static CompoundTag persisted(Player player) {
        CompoundTag all = of(player);
        CompoundTag kept = all.getCompoundOrEmpty(PERSISTED_NBT_TAG);
        all.put(PERSISTED_NBT_TAG, kept);
        return kept;
    }

    public static void copyAfterDeath(Player from, Player to) {
        CompoundTag old = of(from);

        if (old.contains(PERSISTED_NBT_TAG)) {
            of(to).put(PERSISTED_NBT_TAG, old.getCompoundOrEmpty(PERSISTED_NBT_TAG));
        }
    }
}
