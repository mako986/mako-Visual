package ru.mako.visual.hud;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.mako.visual.config.ConfigManager;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.render.UiPainter;

/**
 * Compact mako Visual overlay in the top-left corner. It shows active modules
 * or the current menu keybind and can be disabled from the ClickGUI.
 */
public final class MakoHudElement implements HudElement {
	private static final int X = 6;
	private static final int Y = 6;

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.gui.hud.isHidden() || minecraft.gui.screen() != null) {
			return;
		}

		if (!ConfigManager.get().hudEnabled() || minecraft.getDebugOverlay().showDebugScreen()) {
			return;
		}

		Font font = minecraft.font;
		List<Module> enabledModules = new ArrayList<>();
		for (Module module : ModuleManager.get().modules()) {
			if (module.isEnabled()) {
				enabledModules.add(module);
			}
		}

		String brand = "mako Visual";
		String status;
		boolean hasActive = !enabledModules.isEmpty();
		if (hasActive) {
			List<String> names = new ArrayList<>(enabledModules.size());
			for (Module module : enabledModules) {
				names.add(module.name());
			}
			status = String.join("  ·  ", names);
		} else {
			status = "Меню: " + ConfigManager.get().openKey().displayName();
		}

		String badge = hasActive ? Integer.toString(enabledModules.size()) : "";
		int badgeWidth = hasActive ? Math.max(10, font.width(badge) + 5) : 0;
		// Reserve room for the count badge so it can never cover the brand text.
		int width = Math.max(font.width(brand) + (hasActive ? badgeWidth + 6 : 0), font.width(status)) + 20;
		int height = 28;
		UiPainter.roundedFill(graphics, X + 1, Y + 2, width, height, 5, 0x44000000);
		UiPainter.roundedFill(graphics, X - 1, Y - 1, width + 2, height + 2, 6, 0xBB4A9EFF);
		UiPainter.roundedFill(graphics, X, Y, width, height, 5, 0xD90B1A30);
		UiPainter.roundedFill(graphics, X + 2, Y + 5, 2, height - 10, 1, UiPainter.ACCENT_BRIGHT);

		graphics.text(font, brand, X + 9, Y + 5, UiPainter.TEXT, true);
		graphics.text(font, status, X + 9, Y + 15, hasActive ? UiPainter.ACCENT_BRIGHT : UiPainter.TEXT_MUTED, false);

		if (hasActive) {
			int badgeX = X + width - badgeWidth - 5;
			int badgeY = Y + 5;
			UiPainter.roundedFill(graphics, badgeX, badgeY, badgeWidth, 10, 5, UiPainter.ACCENT);
			UiPainter.drawCenteredFitted(graphics, font, badge, badgeX, badgeY, badgeWidth, 10, 0xFFFFFFFF, false, 0.7F);
		}
	}
}
