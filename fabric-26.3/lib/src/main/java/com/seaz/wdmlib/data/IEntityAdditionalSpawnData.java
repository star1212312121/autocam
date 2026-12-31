package com.seaz.wdmlib.data;

import net.minecraft.network.FriendlyByteBuf;

/** An entity that tells clients more about itself at the moment they first see it. */
public interface IEntityAdditionalSpawnData {

    void writeSpawnData(FriendlyByteBuf buffer);

    void readSpawnData(FriendlyByteBuf buffer);
}
