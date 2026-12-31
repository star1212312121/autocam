package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Dynamic;
import com.seaz.wdmlib.data.OldBlockItems;
import net.minecraft.util.datafix.fixes.ItemStackComponentizationFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Old items of mods keep the data of their block (see {@link OldBlockItems}). */
@Mixin(ItemStackComponentizationFix.class)
public abstract class ItemStackComponentizationFixMixin {

    @ModifyReturnValue(method = "fixBlockEntityTag", at = @At("RETURN"))
    private static Dynamic<?> wdmlib$nameBlockEntity(Dynamic<?> fixed, @Coerce Object item, Dynamic<?> before, String id) {
        if (fixed.get("id").result().isPresent() || fixed.equals(fixed.emptyMap())) {
            return fixed;
        }

        return OldBlockItems.blockEntity(((OldItemAccess) item).wdmlib$item())
                .<Dynamic<?>>map(name -> fixed.set("id", fixed.createString(name)))
                .orElse(fixed);
    }
}
