package ru.mako.visual;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MakoVisual {
	public static final String MOD_ID = "mako-visual";
	public static final String MOD_NAME = "mako Visual";
	public static final String CONFIG_FILE_NAME = "mako-visual.json";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

	private MakoVisual() {
	}

	public static String version() {
		return FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.map(container -> container.getMetadata().getVersion().getFriendlyString())
			.orElse("dev");
	}
}
