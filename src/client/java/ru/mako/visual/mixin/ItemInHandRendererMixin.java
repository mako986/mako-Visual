package ru.mako.visual.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.module.impl.SwingAnimationModule;

/**
 * Replaces the vanilla first-person item swing transform while SwingAnimation is
 * enabled. Only the normal item swing path (swingArm) is cancelled; map, bow,
 * crossbow, food, shield and spear branches keep their original rendering.
 *
 * <p>Mapping note: ItemInHandRenderer#swingArm(float, PoseStack, int, HumanoidArm)
 * and #renderPlayerArm(PoseStack, SubmitNodeCollector, int, float, float, HumanoidArm)
 * are private 26.2 methods. Re-check these names and descriptors against
 * Loom-decompiled sources after updating Minecraft.</p>
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void makoVisual$customSwingArm(
		final float swingProgress,
		final PoseStack poseStack,
		final int light,
		final HumanoidArm arm,
		final CallbackInfo callbackInfo
	) {
		SwingAnimationModule swingAnimation = SwingAnimationModule.find();
		if (swingAnimation == null || !swingAnimation.isEnabled() || swingProgress <= 0.0F) {
			return;
		}

		if (swingAnimation.keepBaseBob()) {
			swingAnimation.applyBaseBob(poseStack, arm, swingProgress);
		}
		swingAnimation.applyCustomPose(poseStack, arm, swingProgress);
		callbackInfo.cancel();
	}

	@Inject(method = "renderPlayerArm", at = @At("HEAD"))
	private void makoVisual$customEmptyHandSwing(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int light,
		final float equipProgress,
		final float swingProgress,
		final HumanoidArm arm,
		final CallbackInfo callbackInfo
	) {
		SwingAnimationModule swingAnimation = SwingAnimationModule.find();
		if (swingAnimation == null || !swingAnimation.isEnabled() || swingProgress <= 0.0F) {
			return;
		}

		swingAnimation.applyCustomPose(poseStack, arm, swingProgress);
	}
}
