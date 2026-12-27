package ru.mako.visual.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.mako.visual.screen.MakoTitleScreen;

/**
 * Every attempt to display vanilla TitleScreen (startup, disconnect, parent
 * screens of multiplayer/Realms menus) is redirected to MakoTitleScreen.
 *
 * <p>Mapping note: Gui#setScreen and TitleScreen's exact class are official 26.2
 * names. If a future Minecraft version adds overloads, restrict the method
 * descriptor explicitly.</p>
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private @Nullable Screen makoVisual$replaceTitleScreen(@Nullable final Screen screen) {
		if (screen != null && screen.getClass() == TitleScreen.class) {
			return new MakoTitleScreen();
		}

		return screen;
	}
}
