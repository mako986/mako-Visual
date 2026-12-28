package ru.mako.visual.module.impl;

import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;

/**
 * Replaces the first-person fire overlay with a tiny strip at the bottom edge
 * of the screen. While disabled, the vanilla ScreenEffectRenderer path is used.
 */
public final class FireModule extends Module {
	public FireModule() {
		super(
			"fire",
			"Fire",
			"Огонь при горении рисуется тонкой полоской у нижнего края экрана вместо полноэкранного оверлея.",
			ModuleCategory.VISUALS
		);
	}

	public static @Nullable FireModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof FireModule fire) {
				return fire;
			}
		}

		return null;
	}

	public static boolean isActive() {
		FireModule module = find();
		return module != null && module.isEnabled();
	}
}
