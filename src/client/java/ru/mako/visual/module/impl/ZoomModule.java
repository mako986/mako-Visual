package ru.mako.visual.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import ru.mako.visual.config.KeyCombo;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.KeySetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Smooth camera zoom implemented as a multiplier applied to Camera#calculateFov.
 * The vanilla FOV option is never modified, so when the zoom stops (or the module
 * is disabled) the multiplier reaches exactly 1.0 and the original FOV is restored.
 */
public final class ZoomModule extends Module {
	private static final double PROGRESS_EPSILON = 1.0E-4;

	private final EnumSetting<ZoomMode> mode = this.addSetting(
		new EnumSetting<>("mode", "Режим", ZoomMode.HOLD, ZoomMode.class, ZoomMode::label)
	);
	private final KeySetting key = this.addSetting(
		new KeySetting("key", "Клавиша", new KeyCombo(GLFW.GLFW_KEY_C, 0))
	);
	private final NumberSetting factor = this.addSetting(new NumberSetting("factor", "Кратность", 3.0, 1.5, 10.0, 0.5));
	private final NumberSetting smooth = this.addSetting(new NumberSetting("smooth", "Плавность (сек)", 0.15, 0.0, 1.0, 0.05));
	private final BooleanSetting sensitivity = this.addSetting(new BooleanSetting("sensitivity", "Чувствительность при зуме", true));
	private final NumberSetting sensitivityFactor = this.addSetting(
		new NumberSetting("sensitivityFactor", "Множитель чувствительности", 0.5, 0.1, 1.0, 0.05)
	);

	private boolean held;
	private boolean toggled;
	private boolean zooming;
	private double progress;
	private long lastFrameNanos;

	public ZoomModule() {
		super(
			"zoom",
			"Zoom",
			"Плавное приближение камеры по клавише (удержание или переключение) с возвратом FOV и опциональным снижением чувствительности.",
			ModuleCategory.VISUALS
		);
	}

	public static @Nullable ZoomModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof ZoomModule zoom) {
				return zoom;
			}
		}

		return null;
	}

	@Override
	protected void onEnable() {
		this.resetState();
	}

	@Override
	protected void onDisable() {
		this.resetState();
	}

	private void resetState() {
		this.held = false;
		this.toggled = false;
		this.zooming = false;
		this.progress = 0.0;
		this.lastFrameNanos = 0L;
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ClientLevel level = minecraft.level;
		if (player == null || level == null || minecraft.gui.screen() != null) {
			this.held = false;
			this.toggled = false;
			this.zooming = false;
			return;
		}

		if (this.mode.value() == ZoomMode.HOLD && this.held && !isPhysicallyDown(minecraft, this.key.value())) {
			this.held = false;
		}

		this.zooming = switch (this.mode.value()) {
			case HOLD -> this.held;
			case TOGGLE -> this.toggled;
		};
	}

	public void onKeyPressed(final KeyEvent event) {
		if (!this.isEnabled() || !this.key.value().matches(event)) {
			return;
		}

		if (this.mode.value() == ZoomMode.HOLD) {
			this.held = true;
		} else {
			this.toggled = !this.toggled;
		}
	}

	public void onKeyReleased(final KeyEvent event) {
		if (this.mode.value() == ZoomMode.HOLD && event.key() == this.key.value().key()) {
			this.held = false;
		}
	}

	/** Per-frame smooth zoom state update; returns the FOV multiplier. */
	public float fovMultiplier() {
		if (!this.isEnabled()) {
			this.progress = 0.0;
			return 1.0F;
		}

		boolean target = this.zooming;
		long now = System.nanoTime();
		if (this.lastFrameNanos == 0L) {
			this.lastFrameNanos = now;
		}

		double deltaSeconds = Math.clamp((now - this.lastFrameNanos) / 1_000_000_000.0, 0.0, 0.25);
		this.lastFrameNanos = now;
		double duration = this.smooth.value();

		if (duration <= 1.0E-4) {
			this.progress = target ? 1.0 : 0.0;
		} else {
			double step = deltaSeconds / duration;
			this.progress = target
				? Math.min(1.0, this.progress + step)
				: Math.max(0.0, this.progress - step);
		}

		if (target && this.progress >= 1.0 - PROGRESS_EPSILON) {
			this.progress = 1.0;
		} else if (!target && this.progress <= PROGRESS_EPSILON) {
			this.progress = 0.0;
		}

		if (this.progress <= 0.0) {
			return 1.0F;
		}

		double zoomMultiplier = 1.0 / Math.max(1.0, this.factor.value());
		return (float)(1.0 + (zoomMultiplier - 1.0) * this.progress);
	}

	/** Mouse sensitivity multiplier while the zoom is active. */
	public float sensitivityMultiplier() {
		if (!this.isEnabled() || !this.sensitivity.value() || this.progress <= 0.0) {
			return 1.0F;
		}

		double target = this.sensitivityFactor.value();
		return (float)(1.0 + (target - 1.0) * this.progress);
	}

	private static boolean isPhysicallyDown(final Minecraft minecraft, final KeyCombo combo) {
		Window window = minecraft.getWindow();
		if (!InputConstants.isKeyDown(window, combo.key())) {
			return false;
		}

		int modifiers = 0;
		if (isAnyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT)) {
			modifiers |= KeyCombo.MODIFIER_SHIFT;
		}
		if (isAnyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)) {
			modifiers |= KeyCombo.MODIFIER_CONTROL;
		}
		if (isAnyDown(window, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT)) {
			modifiers |= KeyCombo.MODIFIER_ALT;
		}
		if (isAnyDown(window, GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_RIGHT_SUPER)) {
			modifiers |= KeyCombo.MODIFIER_SUPER;
		}

		return (modifiers & combo.modifiers()) == combo.modifiers();
	}

	private static boolean isAnyDown(final Window window, final int first, final int second) {
		return InputConstants.isKeyDown(window, first) || InputConstants.isKeyDown(window, second);
	}
}
