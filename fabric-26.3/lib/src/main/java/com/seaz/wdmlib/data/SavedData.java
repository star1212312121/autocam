package com.seaz.wdmlib.data;

import java.io.File;
import net.minecraft.nbt.CompoundTag;

/** World data in the shape Forge 1.20.1 mods use; {@link WorldData} keeps it in the same file as before. */
public abstract class SavedData {

    private boolean dirty;

    public abstract CompoundTag save(CompoundTag tag);

    /** Writes the file if there is something new. A mod may replace this with its own way of writing. */
    public void save(File file) {
        if (isDirty()) {
            WorldData.write(file.toPath(), this);
        }
    }

    public void setDirty() {
        setDirty(true);
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public boolean isDirty() {
        return dirty;
    }
}
