package ru.mako.visual.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.IntSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Conical China Hat rendered above living entities as native custom geometry.
 */
public final class ChinaHatModule extends Module {
	private static final double MAX_DISTANCE_SQR = 96.0 * 96.0;
	private static final float BASE_OFFSET = 0.07F;

	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет у основания", 0x2F8FFF));
	private final ColorSetting colorTop = this.addSetting(new ColorSetting("colorTop", "Цвет верхушки", 0xA06BFF));
	private final BooleanSetting gradient = this.addSetting(new BooleanSetting("gradient", "Градиент", true));
	private final NumberSetting radius = this.addSetting(new NumberSetting("radius", "Радиус", 0.55, 0.2, 1.2, 0.05));
	private final NumberSetting height = this.addSetting(new NumberSetting("height", "Высота", 0.45, 0.1, 1.2, 0.05));
	private final NumberSetting opacity = this.addSetting(new NumberSetting("opacity", "Прозрачность", 0.8, 0.1, 1.0, 0.05));
	private final BooleanSetting showFirstPerson = this.addSetting(new BooleanSetting("showFirstPerson", "Показывать от 1-го лица", false));
	private final BooleanSetting onlyPlayers = this.addSetting(new BooleanSetting("onlyPlayers", "Только игроки", false));
	private final IntSetting segments = this.addSetting(new IntSetting("segments", "Сегменты конуса", 32, 12, 64, 4));

	public ChinaHatModule() {
		super("china_hat", "China Hat", "Конусная шляпа с настраиваемым градиентом над головой игроков и сущностей.", ModuleCategory.VISUALS);
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null) {
			return;
		}

		CameraRenderState camera = context.levelState().cameraRenderState;
		if (!camera.initialized) {
			return;
		}

		PoseStack poseStack = context.poseStack();
		SubmitNodeCollector collector = context.submitNodeCollector();
		Vec3 cameraPos = camera.pos;
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();

		float baseRadius = this.radius.value().floatValue();
		float coneHeight = this.height.value().floatValue();
		float alpha = this.opacity.value().floatValue();
		int bottomAlpha = ARGB.as8BitChannel(alpha);
		int topAlpha = ARGB.as8BitChannel(alpha * 0.72F);
		int bottomRgb = this.color.value();
		int topRgb = this.gradient.value() ? this.colorTop.value() : bottomRgb;
		int bottomColor = ARGB.color(bottomAlpha, bottomRgb);
		int topColor = ARGB.color(topAlpha, topRgb);
		int segmentCount = this.segments.value();

		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity) || entity.isInvisible()) {
				continue;
			}

			if (this.onlyPlayers.value() && !(entity instanceof Player)) {
				continue;
			}

			if (entity == minecraft.player && firstPerson && !this.showFirstPerson.value()) {
				continue;
			}

			Vec3 position = entity.getPosition(partialTick);
			if (position.distanceToSqr(cameraPos) > MAX_DISTANCE_SQR) {
				continue;
			}

			// Coordinates are camera-relative because the level model-view matrix is already
			// positioned at the camera when custom geometry is submitted.
			float centerX = (float)(position.x - cameraPos.x);
			float centerZ = (float)(position.z - cameraPos.z);
			float baseY = (float)(position.y + entity.getBbHeight() + BASE_OFFSET - cameraPos.y);
			float apexY = baseY + coneHeight;

			collector.submitCustomGeometry(poseStack, RenderTypes.debugTriangleFan(), (pose, buffer) -> {
				buffer.addVertex(pose, centerX, apexY, centerZ).setColor(topColor);
				for (int i = 0; i <= segmentCount; i++) {
					double angle = Math.PI * 2.0 * i / segmentCount;
					float x = centerX + (float)(Math.cos(angle) * baseRadius);
					float z = centerZ + (float)(Math.sin(angle) * baseRadius);
					buffer.addVertex(pose, x, baseY, z).setColor(bottomColor);
				}
			});
		}
	}
}
