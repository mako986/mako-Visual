package ru.mako.visual.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.module.impl.FullBrightModule;

/**
 * FullBright overrides only the per-frame world lightmap render state. GUI/HUD
 * rendering uses a separate pipeline and keeps its own colors; the vanilla
 * gamma option is not modified, so disabling restores the exact original
 * brightness on the next lightmap update.
 *
 * <p>Mapping note: LightmapRenderStateExtractor#extract(LightmapRenderState, float)
 * and LightmapRenderState public fields are official 26.2 names.</p>
 */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
	@Inject(method = "extract", at = @At("RETURN"))
	private void makoVisual$applyFullBright(
		final LightmapRenderState renderState,
		final float partialTicks,
		final CallbackInfo callbackInfo
	) {
		if (!FullBrightModule.isActive()) {
			return;
		}

		// White ambient light makes the lightmap shader output full white at every
		// sky/block light level; reset darkness/boss darkening so nothing dims it.
		renderState.ambientColor = LightmapRenderStateExtractor.WHITE;
		renderState.brightness = 1.0F;
		renderState.darknessEffectScale = 0.0F;
		renderState.bossOverlayWorldDarkening = 0.0F;
	}
}
