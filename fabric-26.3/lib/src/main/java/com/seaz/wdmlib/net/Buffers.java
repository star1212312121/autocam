package com.seaz.wdmlib.net;

import com.seaz.wdmlib.WdmLib;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;

/** What a message could write by itself in 1.20.1. */
public final class Buffers {

    private Buffers() {
    }

    public static void writeComponent(FriendlyByteBuf buffer, Component text) {
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buffer, text);
    }

    public static Component readComponent(FriendlyByteBuf buffer) {
        return ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buffer);
    }

    public static void writeItem(FriendlyByteBuf buffer, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(new RegistryFriendlyByteBuf(buffer, WdmLib.registries()), stack);
    }

    public static ItemStack readItem(FriendlyByteBuf buffer) {
        return ItemStack.OPTIONAL_STREAM_CODEC.decode(new RegistryFriendlyByteBuf(buffer, WdmLib.registries()));
    }
}
