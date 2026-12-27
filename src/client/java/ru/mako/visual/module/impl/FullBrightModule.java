package ru.mako.visual.module.impl;

import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;

/**
 * Maximum world brightness. The vanilla gamma option and options.txt are never
 * touched: the lightmap render state is overridden only for the current frame,
 * so HUD/text rendering stays untouched and disabling restores the original
 * brightness immediately.
 */
public final class FullBrightModule extends Module {
	public FullBrightModule() {
		super(
			"fullbright",
			"FullBright",
			"Максимальная яркость мира без изменения HUD, текста и пользовательской настройки яркости.",
			ModuleCategory.VISUALS
		);
	}

	public static @Nullable FullBrightModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof FullBrightModule fullBright) {
				return fullBright;
			}
		}

		return null;
	}

	public static boolean isActive() {
		FullBrightModule module = find();
		return module != null && module.isEnabled();
	}
}
