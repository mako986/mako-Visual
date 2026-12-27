package ru.mako.visual.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import ru.mako.visual.MakoVisual;

/**
 * Central registry and dispatcher for visual modules.
 */
public final class ModuleManager {
	private static final ModuleManager INSTANCE = new ModuleManager();

	private final List<Module> modules = new ArrayList<>();
	private final Set<String> failedInRender = new HashSet<>();
	private final Set<String> failedInTick = new HashSet<>();

	private ModuleManager() {
	}

	public static ModuleManager get() {
		return INSTANCE;
	}

	public void register(final Module module) {
		if (this.findById(module.id()).isPresent()) {
			throw new IllegalArgumentException("Module with id '" + module.id() + "' is already registered");
		}

		this.modules.add(module);
		MakoVisual.LOGGER.info("mako Visual: зарегистрирован модуль {} ({})", module.name(), module.id());
	}

	public List<Module> modules() {
		return Collections.unmodifiableList(this.modules);
	}

	public Optional<Module> findById(final String id) {
		for (Module module : this.modules) {
			if (module.id().equals(id)) {
				return Optional.of(module);
			}
		}

		return Optional.empty();
	}

	public int activeCount() {
		int count = 0;
		for (Module module : this.modules) {
			if (module.isEnabled()) {
				count++;
			}
		}

		return count;
	}

	public void tick(final Minecraft minecraft) {
		for (Module module : this.modules) {
			if (!module.isEnabled()) {
				continue;
			}

			try {
				module.onClientTick(minecraft);
			} catch (RuntimeException exception) {
				if (this.failedInTick.add(module.id())) {
					MakoVisual.LOGGER.error("mako Visual: ошибка тика модуля {}", module.id(), exception);
				}
			}
		}
	}

	public void renderWorld(final LevelRenderContext context) {
		for (Module module : this.modules) {
			if (!module.isEnabled()) {
				continue;
			}

			try {
				module.onWorldRender(context);
			} catch (RuntimeException exception) {
				if (this.failedInRender.add(module.id())) {
					MakoVisual.LOGGER.error("mako Visual: ошибка рендера модуля {}", module.id(), exception);
				}
			}
		}
	}
}
