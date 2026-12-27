package ru.mako.visual.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import ru.mako.visual.module.impl.ZoomModule;

/**
 * Scales mouse look sensitivity while Zoom is active.
 *
 * <p>Mapping note: MouseHandler#turnPlayer(double) calls
 * LocalPlayer#turn(double, double) in 26.2. When Zoom is inactive the original
 * arguments are forwarded unchanged.</p>
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Redirect(
		method = "turnPlayer",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"
		)
	)
	private void makoVisual$applyZoomSensitivity(final LocalPlayer player, final double xo, final double yo) {
		ZoomModule zoom = ZoomModule.find();
		if (zoom != null && zoom.isEnabled()) {
			float multiplier = zoom.sensitivityMultiplier();
			if (multiplier != 1.0F) {
				player.turn(xo * multiplier, yo * multiplier);
				return;
			}
		}

		player.turn(xo, yo);
	}
}
