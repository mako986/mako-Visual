package ru.mako.visual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.loader.api.FabricLoader;
import ru.mako.visual.MakoVisual;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.Setting;

/**
 * Reads and writes config/mako-visual.json. Unknown modules and unknown settings
 * from future or older builds are ignored without discarding the rest of the file.
 */
public final class ConfigManager {
	private static final ConfigManager INSTANCE = new ConfigManager();
	private static final int CONFIG_VERSION = 1;

	private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private KeyCombo openKey = KeyCombo.DEFAULT;
	private boolean hudEnabled = true;

	private ConfigManager() {
	}

	public static ConfigManager get() {
		return INSTANCE;
	}

	public Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(MakoVisual.CONFIG_FILE_NAME);
	}

	public KeyCombo openKey() {
		return this.openKey;
	}

	public void setOpenKey(final KeyCombo openKey, final ModuleManager modules) {
		this.openKey = openKey == null ? KeyCombo.DEFAULT : openKey;
		this.save(modules);
	}

	public boolean hudEnabled() {
		return this.hudEnabled;
	}

	public void setHudEnabled(final boolean hudEnabled, final ModuleManager modules) {
		this.hudEnabled = hudEnabled;
		this.save(modules);
	}

	public void load(final ModuleManager modules) {
		Path path = this.path();
		if (!Files.exists(path)) {
			this.openKey = KeyCombo.DEFAULT;
			this.hudEnabled = true;
			this.save(modules);
			MakoVisual.LOGGER.info("mako Visual: создан конфиг {}", path);
			return;
		}

		JsonObject root;
		try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(reader);
			if (!parsed.isJsonObject()) {
				throw new IOException("корень файла должен быть JSON-объектом");
			}
			root = parsed.getAsJsonObject();
		} catch (Exception exception) {
			MakoVisual.LOGGER.error("mako Visual: не удалось прочитать конфиг {}, создаю резервную копию и значения по умолчанию", path, exception);
			this.backupBrokenConfig(path);
			this.openKey = KeyCombo.DEFAULT;
			this.hudEnabled = true;
			for (Module module : modules.modules()) {
				module.setEnabled(false);
				for (Setting<?> setting : module.settings()) {
					setting.reset();
				}
			}
			this.save(modules);
			return;
		}

		this.openKey = KeyCombo.fromJson(root.get("openKey"));
		if (root.has("hudEnabled") && root.get("hudEnabled").isJsonPrimitive() && root.get("hudEnabled").getAsJsonPrimitive().isBoolean()) {
			this.hudEnabled = root.get("hudEnabled").getAsBoolean();
		}

		if (root.has("modules") && root.get("modules").isJsonObject()) {
			JsonObject modulesObject = root.getAsJsonObject("modules");
			for (Module module : modules.modules()) {
				if (!modulesObject.has(module.id()) || !modulesObject.get(module.id()).isJsonObject()) {
					continue;
				}

				JsonObject moduleObject = modulesObject.getAsJsonObject(module.id());
				if (moduleObject.has("enabled") && moduleObject.get("enabled").isJsonPrimitive() && moduleObject.get("enabled").getAsJsonPrimitive().isBoolean()) {
					module.setEnabled(moduleObject.get("enabled").getAsBoolean());
				}

				if (moduleObject.has("settings") && moduleObject.get("settings").isJsonObject()) {
					JsonObject settingsObject = moduleObject.getAsJsonObject("settings");
					for (Setting<?> setting : module.settings()) {
						if (!settingsObject.has(setting.id())) {
							continue;
						}

						try {
							setting.fromJson(settingsObject.get(setting.id()));
						} catch (RuntimeException exception) {
							MakoVisual.LOGGER.warn(
								"mako Visual: некорректное значение {}.{}.{} — оставляю значение по умолчанию ({})",
								module.id(),
								setting.id(),
								settingsObject.get(setting.id()),
								exception.getMessage()
							);
							setting.reset();
						}
					}
				}
			}
		}

		MakoVisual.LOGGER.info("mako Visual: конфиг загружен из {} (меню: {})", path, this.openKey.displayName());
	}

	public void save(final ModuleManager modules) {
		JsonObject root = new JsonObject();
		root.addProperty("displayName", MakoVisual.MOD_NAME);
		root.addProperty("modId", MakoVisual.MOD_ID);
		root.addProperty("configVersion", CONFIG_VERSION);
		root.add("openKey", this.openKey.toJson());
		root.addProperty("hudEnabled", this.hudEnabled);

		JsonObject modulesObject = new JsonObject();
		for (Module module : modules.modules()) {
			JsonObject moduleObject = new JsonObject();
			moduleObject.addProperty("enabled", module.isEnabled());

			JsonObject settingsObject = new JsonObject();
			for (Setting<?> setting : module.settings()) {
				settingsObject.add(setting.id(), setting.toJson());
			}

			moduleObject.add("settings", settingsObject);
			modulesObject.add(module.id(), moduleObject);
		}

		root.add("modules", modulesObject);

		Path path = this.path();
		Path temporary = path.resolveSibling(path.getFileName().toString() + ".tmp");
		try {
			Files.createDirectories(path.getParent());
			try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
				this.gson.toJson(root, writer);
				writer.newLine();
			}

			try {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException ignored) {
				Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException exception) {
			MakoVisual.LOGGER.error("mako Visual: не удалось сохранить конфиг {}", path, exception);
		}
	}

	private void backupBrokenConfig(final Path path) {
		try {
			String suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
			Path backup = path.resolveSibling(path.getFileName().toString() + ".broken-" + suffix);
			Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
			MakoVisual.LOGGER.warn("mako Visual: резервная копия повреждённого конфига сохранена в {}", backup);
		} catch (IOException exception) {
			MakoVisual.LOGGER.warn("mako Visual: не удалось создать резервную копию конфига", exception);
		}
	}
}
