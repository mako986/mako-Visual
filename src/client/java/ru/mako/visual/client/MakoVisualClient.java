package ru.mako.visual.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.resources.Identifier;
import ru.mako.visual.MakoVisual;
import ru.mako.visual.config.ConfigManager;
import ru.mako.visual.hud.CustomCrosshairElement;
import ru.mako.visual.hud.MakoHudElement;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.impl.AutoSprintModule;
import ru.mako.visual.module.impl.ChinaHatModule;
import ru.mako.visual.module.impl.CustomCrosshairModule;
import ru.mako.visual.module.impl.FireModule;
import ru.mako.visual.module.impl.FullBrightModule;
import ru.mako.visual.module.impl.HitEffectsModule;
import ru.mako.visual.module.impl.HitboxModule;
import ru.mako.visual.module.impl.JumpCircleModule;
import ru.mako.visual.module.impl.KillEffectsModule;
import ru.mako.visual.module.impl.SwingAnimationModule;
import ru.mako.visual.module.impl.TargetESPModule;
import ru.mako.visual.module.impl.TrailsModule;
import ru.mako.visual.module.impl.ZoomModule;

/**
 * Client entrypoint of mako Visual.
 *
 * <p>26.2 rendering/tick hooks used here: ClientTickEvents.END_CLIENT_TICK,
 * LevelRenderEvents.COLLECT_SUBMITS and HudElementRegistry. The old
 * WorldRenderEvents/HudRenderCallback APIs are not used.</p>
 */
public final class MakoVisualClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MakoVisual.LOGGER.info("mako Visual: инициализация клиента для Minecraft 26.2");

		ModuleManager modules = ModuleManager.get();
		modules.register(new ChinaHatModule());
		modules.register(new TrailsModule());
		modules.register(new HitboxModule());
		modules.register(new AutoSprintModule());
		modules.register(new FullBrightModule());
		modules.register(new FireModule());
		modules.register(new CustomCrosshairModule());
		modules.register(new ZoomModule());
		modules.register(new JumpCircleModule());
		modules.register(new HitEffectsModule());
		modules.register(new KillEffectsModule());
		modules.register(new TargetESPModule());
		modules.register(new SwingAnimationModule());

		ConfigManager.get().load(modules);

		ClientTickEvents.END_CLIENT_TICK.register(modules::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(modules::renderWorld);
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.SUBTITLES,
			Identifier.fromNamespaceAndPath(MakoVisual.MOD_ID, "hud"),
			new MakoHudElement()
		);
		HudElementRegistry.replaceElement(
			VanillaHudElements.CROSSHAIR,
			CustomCrosshairElement::new
		);

		MakoVisual.LOGGER.info(
			"mako Visual: готово — модулей: {}, конфиг: {}",
			modules.modules().size(),
			ConfigManager.get().path()
		);
	}
}
