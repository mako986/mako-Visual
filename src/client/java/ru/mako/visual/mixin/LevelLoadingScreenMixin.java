package ru.mako.visual.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.screen.MakoLoadingPainter;

/**
 * Replaces only the drawing of vanilla LevelLoadingScreen; its tick/close logic
 * stays untouched so world loading can never hang because of the custom visuals.
 *
 * <p>Mapping note for future Minecraft updates: extractBackground/extractRenderState,
 * LevelLoadTracker, LevelLoadTracker#hasProgress and the shadowed field names are
 * official 26.2 names. Re-check them with the Loom-decompiled sources after a
 * Minecraft update.</p>
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
	@Shadow
	private LevelLoadTracker loadTracker;
	@Shadow
	private float smoothedProgress;
	@Shadow
	private long lastNarration;

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void makoVisual$extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo callbackInfo) {
		Screen self = (Screen)(Object)this;
		MakoLoadingPainter.background(graphics, self.width, self.height);
		callbackInfo.cancel();
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void makoVisual$extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo callbackInfo) {
		Screen self = (Screen)(Object)this;
		long now = Util.getMillis();
		if (now - this.lastNarration > 2000L) {
			this.lastNarration = now;
			self.triggerImmediateNarration(true);
		}

		MakoLoadingPainter.foreground(graphics, self.getFont(), self.width, self.height, this.loadTracker.hasProgress(), this.smoothedProgress);
		callbackInfo.cancel();
	}
}
