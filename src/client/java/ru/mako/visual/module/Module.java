package ru.mako.visual.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import ru.mako.visual.module.setting.Setting;

/**
 * A visual feature. Modules own their settings and receive client tick and world
 * render callbacks only while enabled. Register new modules in MakoVisualClient.
 */
public abstract class Module {
	private final String id;
	private final String name;
	private final String description;
	private final ModuleCategory category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;

	protected Module(final String id, final String name, final String description, final ModuleCategory category) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public final String id() {
		return this.id;
	}

	public final String name() {
		return this.name;
	}

	public final String description() {
		return this.description;
	}

	public final ModuleCategory category() {
		return this.category;
	}

	public final List<Setting<?>> settings() {
		return Collections.unmodifiableList(this.settings);
	}

	public final boolean isEnabled() {
		return this.enabled;
	}

	public final void setEnabled(final boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}

		this.enabled = enabled;
		if (enabled) {
			this.onEnable();
		} else {
			this.onDisable();
		}
	}

	public final void toggle() {
		this.setEnabled(!this.enabled);
	}

	protected final <S extends Setting<?>> S addSetting(final S setting) {
		this.settings.add(setting);
		return setting;
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Called once per client tick while the module is enabled. */
	public void onClientTick(final Minecraft minecraft) {
	}

	/** Called during LevelRenderEvents.COLLECT_SUBMITS while the module is enabled. */
	public void onWorldRender(final LevelRenderContext context) {
	}
}
