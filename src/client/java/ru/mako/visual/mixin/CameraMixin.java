package ru.mako.visual.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.mako.visual.module.impl.ZoomModule;

/**
 * Applies the Zoom module multiplier to the computed camera FOV.
 *
 * <p>Mapping note: Camera#calculateFov(float) is a private 26.2 method. The
 * vanilla options.fov value is never changed; with multiplier 1.0 the original
 * return value is used unchanged.</p>
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void makoVisual$applyZoom(final float partialTicks, final CallbackInfoReturnable<Float> callbackInfo) {
		ZoomModule zoom = ZoomModule.find();
		if (zoom == null || !zoom.isEnabled()) {
			return;
		}

		float multiplier = zoom.fovMultiplier();
		if (multiplier != 1.0F) {
			callbackInfo.setReturnValue(callbackInfo.getReturnValueF() * multiplier);
		}
	}
}
