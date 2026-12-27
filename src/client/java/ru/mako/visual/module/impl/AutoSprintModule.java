package ru.mako.visual.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;

/**
 * Automatically sprints while the player is moving forward on foot.
 * Item use (including eating), low food, slowness/blindness and other vanilla
 * sprint restrictions are respected; sprinting is stopped when disabled.
 */
public final class AutoSprintModule extends Module {
	public AutoSprintModule() {
		super(
			"auto_sprint",
			"AutoSprint",
			"Автоматический спринт при движении вперёд с учётом еды, использования предметов, голода и эффектов замедления/ослепления.",
			ModuleCategory.VISUALS
		);
	}

	@Override
	protected void onDisable() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && player.isSprinting()) {
			player.setSprinting(false);
		}
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}

		if (canAutoSprint(player)) {
			if (!player.isSprinting()) {
				player.setSprinting(true);
			}
		} else if (player.isSprinting()) {
			player.setSprinting(false);
		}
	}

	private static boolean canAutoSprint(final LocalPlayer player) {
		if (!player.isAlive() || player.isSpectator() || player.isDeadOrDying() || player.isSleeping()) {
			return false;
		}

		if (player.isPassenger() || !player.input.hasForwardImpulse() || player.input.keyPresses.backward()) {
			return false;
		}

		// Eating/using any item (bow, shield, food, potion, ...) blocks auto-sprint.
		if (player.isUsingItem()) {
			return false;
		}

		if (player.isShiftKeyDown() || player.isMovingSlowly() && !player.isUnderWater()) {
			return false;
		}

		if (player.isFallFlying() && !player.isUnderWater()) {
			return false;
		}

		// Do not fight against movement-restricting effects.
		if (player.hasEffect(MobEffects.SLOWNESS) || player.hasEffect(MobEffects.BLINDNESS)) {
			return false;
		}

		if (player.horizontalCollision && !player.minorHorizontalCollision) {
			return false;
		}

		// Same hunger rule as vanilla: at least 3 food bars, unless flight is allowed.
		return player.getAbilities().mayfly || player.getFoodData().hasEnoughFood();
	}
}
