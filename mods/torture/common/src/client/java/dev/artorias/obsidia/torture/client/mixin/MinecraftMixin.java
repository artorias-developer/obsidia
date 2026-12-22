package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.client.CageAttackAim;
import dev.artorias.obsidia.torture.client.CageDoorAim;
import dev.artorias.obsidia.torture.client.GallowsStoolAim;
import dev.artorias.obsidia.torture.client.GuillotineAim;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a right click hit the open door of a cage ({@link CageDoorAim}), the fallen stool of a gallows
 * ({@link GallowsStoolAim}) or the winch and lever of a guillotine ({@link GuillotineAim}), a left click hit the prisoner of a cage through
 * its bars ({@link CageAttackAim}), lets a captor let go of the prisoner they lead without aiming at it and keeps a
 * shackled player from swinging at the air.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /**
     * Shadow of what the player aims at, found again by vanilla every tick and frame.
     */
    @Shadow
    @Nullable
    public HitResult hitResult;
    /**
     * Shadow of the own player.
     */
    @Shadow
    @Nullable
    public LocalPlayer player;
    /**
     * Whether the running use comes from the key being held, not from a new press.
     */
    @Unique
    private boolean obsidia$useHeld;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private MinecraftMixin() {
    }

    /**
     * Before vanilla attacks what the player aims at, puts the prisoner of the aimed cage there if the ray meets it
     * behind the bars. Costs a block lookup per click, and an entity query when it aims at a cage.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "startAttack", at = @At("HEAD"))
    private void obsidia$aimAtCagedPrisoner(CallbackInfoReturnable<Boolean> info) {
        if (this.player != null)
            this.hitResult = CageAttackAim.aim(this.player, this.hitResult);
    }

    /**
     * Keeps a held left click from breaking a cage while the prisoner is aimed at behind its bars: vanilla then goes on
     * as if an entity were aimed at and stops breaking. Costs a block lookup per tick only while the attack key is held
     * on a block, and an entity query when it is a cage.
     *
     * @param leftClick whether the attack key is held
     * @param info      callback of the injection, unused
     */
    @Inject(method = "continueAttack", at = @At("HEAD"))
    private void obsidia$keepAimAtCagedPrisoner(boolean leftClick, CallbackInfo info) {
        if (leftClick && this.player != null)
            this.hitResult = CageAttackAim.aim(this.player, this.hitResult);
    }

    /**
     * Drops the left click of a shackled player that aims at no block: it could hit nothing, so there is no swing
     * either, here or for others. Blocks can still be broken. Costs a lookup per click.
     *
     * @param info callback of the injection, set to not attacked when the click is dropped
     */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void obsidia$holdShackledSwing(CallbackInfoReturnable<Boolean> info) {
        if (this.player != null && this.hitResult != null && this.hitResult.getType() != HitResult.Type.BLOCK && Shackles.isShackled(this.player))
            info.setReturnValue(false);
    }

    /**
     * Before vanilla uses what the player aims at, puts the cage there if its open door is in front of it, the gallows
     * if its fallen stool is, or the guillotine if its winch or lever is. Without any of them in the way the aim stays
     * vanilla's.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void obsidia$aimAtCageDoor(CallbackInfo info) {
        if (this.player != null)
            this.hitResult = GuillotineAim.aim(this.player, GallowsStoolAim.aim(this.player, CageDoorAim.aim(this.player, this.hitResult)));
    }

    /**
     * Notes that a use repeats because the key is held (the second call in the method), so that the press that started
     * leading, or used something else, does not let the prisoner go while it lasts.
     *
     * @param minecraft the client
     * @param original  vanilla's call
     */
    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 1))
    private void obsidia$noteHeldUse(Minecraft minecraft, Operation<Void> original) {
        this.obsidia$useHeld = true;
        original.call(minecraft);
        this.obsidia$useHeld = false;
    }

    /**
     * Lets go of the led prisoner when a new right click was used by nothing else: vanilla leaves the method earlier when
     * an entity, a block or an item took the click. Sends the server an ordinary click on the prisoner, which it checks
     * like any other. A key, or an empty hand while sneaking, is meant for the prisoner itself (taking the shackles off,
     * searching), so missing with them does nothing.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "startUseItem", at = @At("TAIL"))
    private void obsidia$letGoWithoutAiming(CallbackInfo info) {
        if (this.obsidia$useHeld || this.player == null)
            return;

        LivingEntity prisoner = Leading.getPrisoner(this.player);
        ItemStack stack = this.player.getMainHandItem();
        boolean sneaking = this.player.isShiftKeyDown();

        if (prisoner == null || stack.is(ModItems.KEY) || sneaking && stack.isEmpty())
            return;

        this.player.connection.send(ServerboundInteractPacket.createInteractionPacket(prisoner, sneaking, InteractionHand.MAIN_HAND));
    }
}
