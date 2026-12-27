package ru.mako.visual.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.mako.visual.module.impl.CustomCrosshairModule;

/**
 * Wraps the vanilla crosshair HUD element. The original element is delegated to
 * whenever CustomCrosshair is disabled or the vanilla 2D crosshair would not be
 * drawn (third person, spectator without target, HUD hidden, 3D debug crosshair).
 */
public final class CustomCrosshairElement implements HudElement {
	private final HudElement original;

	public CustomCrosshairElement(final HudElement original) {
		this.original = original;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		CustomCrosshairModule module = CustomCrosshairModule.find();
		if (module != null && module.isEnabled() && module.shouldReplaceVanilla(minecraft)) {
			module.render(graphics);
			return;
		}

		this.original.extractRenderState(graphics, deltaTracker);
	}
}
