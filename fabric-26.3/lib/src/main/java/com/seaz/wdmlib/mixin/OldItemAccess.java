package com.seaz.wdmlib.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.util.datafix.fixes.ItemStackComponentizationFix$ItemStackData")
public interface OldItemAccess {

    @Accessor("item")
    String wdmlib$item();
}
