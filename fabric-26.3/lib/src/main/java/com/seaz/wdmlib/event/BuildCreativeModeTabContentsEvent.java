package com.seaz.wdmlib.event;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Adds items to the tabs of the game or of another mod. */
public final class BuildCreativeModeTabContentsEvent extends Event {

    private final ResourceKey<CreativeModeTab> key;
    private final CreativeModeTab.Output output;

    public BuildCreativeModeTabContentsEvent(ResourceKey<CreativeModeTab> key, CreativeModeTab.Output output) {
        this.key = key;
        this.output = output;
    }

    public ResourceKey<CreativeModeTab> getTabKey() {
        return key;
    }

    public void accept(Supplier<? extends ItemLike> item) {
        output.accept(item.get());
    }

    public void accept(ItemLike item) {
        output.accept(item);
    }

    public void accept(ItemStack stack) {
        output.accept(stack);
    }
}
