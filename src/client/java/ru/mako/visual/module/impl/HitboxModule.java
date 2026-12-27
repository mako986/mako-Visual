package ru.mako.visual.module.impl;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.gizmos.CuboidGizmo;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Custom entity hitboxes submitted as thick gizmo lines. This is completely
 * independent from vanilla F3+B (EntityHitboxDebugRenderer) and works while
 * the vanilla debug hitbox flag is off.
 */
public final class HitboxModule extends Module {
	private static final double MAX_DISTANCE_SQR = 128.0 * 128.0;

	private final EnumSetting<HitboxTargetMode> mode = this.addSetting(new EnumSetting<>("mode", "Режим", HitboxTargetMode.ALL, HitboxTargetMode.class, HitboxTargetMode::label));
	private final NumberSetting lineWidth = this.addSetting(new NumberSetting("lineWidth", "Толщина линий", 2.0, 0.5, 6.0, 0.5));
	private final ColorSetting playerColor = this.addSetting(new ColorSetting("playerColor", "Цвет игроков", 0x3DA5FF));
	private final ColorSetting enemyColor = this.addSetting(new ColorSetting("enemyColor", "Цвет врагов", 0xFF4D5E));
	private final ColorSetting mobColor = this.addSetting(new ColorSetting("mobColor", "Цвет остальных", 0x8FE36B));
	private final BooleanSetting fill = this.addSetting(new BooleanSetting("fill", "Заливка хитбокса", false));
	private final NumberSetting fillOpacity = this.addSetting(new NumberSetting("fillOpacity", "Прозрачность заливки", 0.15, 0.05, 0.5, 0.05));
	private final BooleanSetting lookVector = this.addSetting(new BooleanSetting("lookVector", "Линия взгляда", true));

	public HitboxModule() {
		super("hitbox", "Hitbox", "Собственные хитбоксы сущностей: режимы «все / игроки / враги», цвета, толщина линий и заливка.", ModuleCategory.VISUALS);
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		LocalPlayer self = minecraft.player;
		if (level == null || self == null) {
			return;
		}

		CameraRenderState camera = context.levelState().cameraRenderState;
		Vec3 cameraPos = camera.pos;
		float lineWidth = this.lineWidth.value().floatValue();
		int fillAlpha = ARGB.as8BitChannel(this.fillOpacity.value().floatValue());
		boolean withFill = this.fill.value();
		boolean withLookVector = this.lookVector.value();
		HitboxTargetMode targetMode = this.mode.value();
		DrawableGizmoPrimitives gizmos = new DrawableGizmoPrimitives();

		for (Entity entity : level.entitiesForRendering()) {
			if (entity == self || entity.isInvisible()) {
				continue;
			}

			boolean isPlayer = entity instanceof Player;
			boolean hostile = isHostile(entity, self);
			boolean enemyPlayer = isPlayer && isEnemyPlayer((Player)entity, self);

			if (targetMode == HitboxTargetMode.PLAYERS && !isPlayer) {
				continue;
			}
			if (targetMode == HitboxTargetMode.ENEMIES && !(enemyPlayer || hostile)) {
				continue;
			}

			float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
			Vec3 latest = entity.position();
			Vec3 current = entity.getPosition(partialTick);
			if (current.distanceToSqr(cameraPos) > MAX_DISTANCE_SQR) {
				continue;
			}

			Vec3 offset = current.subtract(latest);
			AABB box = entity.getBoundingBox().move(offset);
			int rgb;
			if (isPlayer) {
				rgb = enemyPlayer ? this.enemyColor.value() : this.playerColor.value();
			} else if (hostile) {
				rgb = this.enemyColor.value();
			} else {
				rgb = this.mobColor.value();
			}

			int stroke = ARGB.opaque(rgb);
			GizmoStyle style = withFill
				? GizmoStyle.strokeAndFill(stroke, lineWidth, ARGB.color(fillAlpha, rgb))
				: GizmoStyle.stroke(stroke, lineWidth);
			new CuboidGizmo(box, style, false).emit(gizmos, 1.0F);

			if (withLookVector) {
				Vec3 eye = current.add(0.0, entity.getEyeHeight(), 0.0);
				Vec3 view = entity.getViewVector(partialTick);
				gizmos.addLine(eye, eye.add(view.scale(2.0)), ARGB.color(215, rgb), Math.max(0.75F, lineWidth * 0.5F));
			}
		}

		gizmos.submit(context.submitNodeCollector(), camera, false);
	}

	private static boolean isHostile(final Entity entity, final LocalPlayer self) {
		if (entity instanceof Enemy) {
			return true;
		}

		if (entity instanceof Mob mob) {
			LivingEntity target = mob.getTarget();
			return target == self && !mob.isAlliedTo(self);
		}

		return false;
	}

	private static boolean isEnemyPlayer(final Player player, final LocalPlayer self) {
		// Players in the same scoreboard team (or allied teams) are never treated as enemies.
		return !player.isAlliedTo(self);
	}
}
