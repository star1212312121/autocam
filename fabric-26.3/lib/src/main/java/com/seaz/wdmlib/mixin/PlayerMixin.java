package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.event.LivingAttackEvent;
import com.seaz.wdmlib.event.LivingHurtEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerInteractEvent;
import com.seaz.wdmlib.event.TickEvent;
import com.seaz.wdmlib.pose.ForcedPose;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin implements PlayerInteractEvent.RightClickBlock.Clicking, ForcedPose.Holder {

    @Unique
    private Event.Result wdmlib$useBlock = Event.Result.DEFAULT;

    @Unique
    private Event.Result wdmlib$useItem = Event.Result.DEFAULT;

    @Unique
    private Pose wdmlib$forcedPose;

    @Override
    public void wdmlib$setForcedPose(Pose pose) {
        wdmlib$forcedPose = pose;
    }

    @Override
    public Pose wdmlib$getForcedPose() {
        return wdmlib$forcedPose;
    }

    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void wdmlib$keepForcedPose(CallbackInfo callback) {
        if (wdmlib$forcedPose != null) {
            ((Player) (Object) this).setPose(wdmlib$forcedPose);
            callback.cancel();
        }
    }

    @Override
    public void wdmlib$setClick(Event.Result block, Event.Result item) {
        wdmlib$useBlock = block;
        wdmlib$useItem = item;
    }

    @Override
    public Event.Result wdmlib$useBlock() {
        return wdmlib$useBlock;
    }

    @Override
    public Event.Result wdmlib$useItem() {
        return wdmlib$useItem;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void wdmlib$beforeTick(CallbackInfo callback) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, (Player) (Object) this));
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void wdmlib$afterTick(CallbackInfo callback) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, (Player) (Object) this));
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void wdmlib$attack(ServerLevel level, DamageSource source, float amount,
                               CallbackInfoReturnable<Boolean> callback) {
        if (MinecraftForge.EVENT_BUS.post(new LivingAttackEvent((Player) (Object) this, source, amount))) {
            callback.setReturnValue(false);
        }
    }

    /** Players do not call the method of their parent here. */
    @WrapMethod(method = "actuallyHurt")
    private void wdmlib$hurt(ServerLevel level, DamageSource source, float amount, Operation<Void> original) {
        Player self = (Player) (Object) this;

        if (self.isInvulnerableTo(level, source)) {
            return;
        }

        LivingHurtEvent event = new LivingHurtEvent(self, source, amount);

        if (!MinecraftForge.EVENT_BUS.post(event) && event.getAmount() > 0.0F) {
            original.call(level, source, event.getAmount());
        }
    }
}
