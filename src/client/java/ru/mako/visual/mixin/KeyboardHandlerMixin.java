package ru.mako.visual.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.config.ConfigManager;
import ru.mako.visual.module.impl.ZoomModule;
import ru.mako.visual.screen.ClickGuiScreen;
import ru.mako.visual.screen.MakoTitleScreen;

/**
 * Observes raw key presses before vanilla screens consume them. The configured
 * mako Visual combination opens ClickGuiScreen in-game and from the title menu.
 *
 * <p>Mapping note: KeyboardHandler#keyPress(long, int, KeyEvent), KeyEvent#key()
 * and KeyEvent#modifiers() are official 26.2 names; verify them against the
 * Loom-decompiled KeyboardHandler after updating Minecraft.</p>
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void makoVisual$openMenuOnKeyPress(final long handle, final int action, final KeyEvent event, final CallbackInfo callbackInfo) {
		if (action != GLFW.GLFW_PRESS) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (handle != minecraft.getWindow().handle()) {
			return;
		}

		Screen currentScreen = minecraft.gui.screen();
		if (currentScreen != null && !(currentScreen instanceof MakoTitleScreen) && !(currentScreen instanceof TitleScreen)) {
			return;
		}

		if (ConfigManager.get().openKey().matches(event)) {
			minecraft.gui.setScreen(new ClickGuiScreen(currentScreen));
			callbackInfo.cancel();
		}
	}

	@Inject(method = "keyPress", at = @At("HEAD"))
	private void makoVisual$handleZoomKey(final long handle, final int action, final KeyEvent event, final CallbackInfo callbackInfo) {
		if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_RELEASE) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (handle != minecraft.getWindow().handle()) {
			return;
		}

		ZoomModule zoom = ZoomModule.find();
		if (zoom == null || !zoom.isEnabled()) {
			return;
		}

		if (action == GLFW.GLFW_PRESS) {
			if (minecraft.gui.screen() != null || ConfigManager.get().openKey().matches(event)) {
				return;
			}

			zoom.onKeyPressed(event);
		} else {
			zoom.onKeyReleased(event);
		}
	}
}
