package ru.mako.visual.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.module.impl.HitEffectsModule;
import ru.mako.visual.module.impl.KillEffectsModule;
import ru.mako.visual.module.impl.TargetESPModule;

/**
 * Observes successful local player attacks after the vanilla attack packet/logic
 * has run and forwards the attacked entity to the combat visual modules.
 *
 * <p>Mapping note: MultiPlayerGameMode#attack(Player, Entity) is the official
 * 26.2 client attack entry point. Re-check the method name/descriptor against
 * Loom-decompiled sources after updating Minecraft.</p>
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack", at = @At("TAIL"))
	private void makoVisual$onAttack(final Player player, final Entity target, final CallbackInfo callbackInfo) {
		Minecraft minecraft = Minecraft.getInstance();
		if (player != minecraft.player || target == null) {
			return;
		}

		HitEffectsModule hitEffects = HitEffectsModule.find();
		if (hitEffects != null && hitEffects.isEnabled()) {
			hitEffects.onAttack(target);
		}

		KillEffectsModule killEffects = KillEffectsModule.find();
		if (killEffects != null && killEffects.isEnabled()) {
			killEffects.onAttack(target);
		}

		TargetESPModule targetEsp = TargetESPModule.find();
		if (targetEsp != null && targetEsp.isEnabled()) {
			targetEsp.onAttack(target);
		}
	}
}
