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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Highlights the current focus/attack target with a ground ring, a bounding box
 * or both. Position and bounding box are interpolated with the render partial tick
 * so the highlight stays smooth between entity ticks.
 */
public final class TargetESPModule extends Module {
	private static final long ATTACK_HOLD_NANOS = 2_500_000_000L;
	private static final int RING_SEGMENTS = 40;

	private final EnumSetting<TargetStyle> style = this.addSetting(
		new EnumSetting<>("style", "Стиль", TargetStyle.BOTH, TargetStyle.class, TargetStyle::label)
	);
	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет", 0x53B4FF));
	private final NumberSetting opacity = this.addSetting(new NumberSetting("opacity", "Прозрачность", 0.85, 0.1, 1.0, 0.05));

	private int lastAttackedEntityId = -1;
	private long lastAttackNanos;
	private @Nullable ClientLevel lastAttackedLevel;

	public TargetESPModule() {
		super("targetesp", "TargetESP", "Подсветка текущей цели атаки/фокуса: кольцо под ногами, рамка-бокс или оба варианта с интерполяцией позиции.", ModuleCategory.VISUALS);
	}

	public static @Nullable TargetESPModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof TargetESPModule targetEsp) {
				return targetEsp;
			}
		}

		return null;
	}

	@Override
	protected void onEnable() {
		this.clearAttackTarget();
	}

	@Override
	protected void onDisable() {
		this.clearAttackTarget();
	}

	private void clearAttackTarget() {
		this.lastAttackedEntityId = -1;
		this.lastAttackNanos = 0L;
		this.lastAttackedLevel = null;
	}

	public void onAttack(final Entity target) {
		if (!this.isEnabled() || target == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.level == null || target == minecraft.player) {
			return;
		}

		this.lastAttackedEntityId = target.getId();
		this.lastAttackNanos = System.nanoTime();
		this.lastAttackedLevel = minecraft.level;
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		if (minecraft.level == null || minecraft.player == null) {
			this.clearAttackTarget();
			return;
		}

		if (this.lastAttackedLevel != minecraft.level) {
			this.clearAttackTarget();
			return;
		}

		if (this.lastAttackNanos != 0L && System.nanoTime() - this.lastAttackNanos > ATTACK_HOLD_NANOS) {
			this.clearAttackTarget();
		}
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			return;
		}

		Entity target = this.resolveTarget(minecraft, level, player);
		if (target == null) {
			return;
		}

		CameraRenderState camera = context.levelState().cameraRenderState;
		if (!camera.initialized) {
			return;
		}

		float partialTick = minecraft.getDeltaTracker()
			.getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(target));
		Vec3 latestPosition = target.position();
		Vec3 currentPosition = target.getPosition(partialTick);
		Vec3 offset = currentPosition.subtract(latestPosition);
		AABB box = target.getBoundingBox().move(offset);

		int alpha = ARGB.as8BitChannel(this.opacity.value().floatValue());
		int rgb = this.color.value();
		int highlightColor = ARGB.color(alpha, rgb);
		DrawableGizmoPrimitives gizmos = new DrawableGizmoPrimitives();
		TargetStyle targetStyle = this.style.value();

		if (targetStyle == TargetStyle.BOX || targetStyle == TargetStyle.BOTH) {
			new CuboidGizmo(box.inflate(0.04), GizmoStyle.stroke(highlightColor, 2.5F), false).emit(gizmos, 1.0F);
		}

		if (targetStyle == TargetStyle.RING || targetStyle == TargetStyle.BOTH) {
			double seconds = (System.nanoTime() % 2_000_000_000L) / 1_000_000_000.0;
			float pulse = 0.5F + 0.5F * (float)Math.sin(seconds * Math.PI * 2.0);
			float radius = (float)Math.max(box.getXsize(), box.getZsize()) * 0.5F + 0.16F + 0.05F * pulse;
			addRing(gizmos, currentPosition.x, box.minY + 0.03, currentPosition.z, radius, 0.09F, highlightColor);
		}

		gizmos.submit(context.submitNodeCollector(), camera, false);
	}

	private @Nullable Entity resolveTarget(final Minecraft minecraft, final ClientLevel level, final LocalPlayer player) {
		if (minecraft.hitResult instanceof EntityHitResult entityHit) {
			Entity hitEntity = entityHit.getEntity();
			if (this.isValidTarget(hitEntity, player, level)) {
				return hitEntity;
			}
		}

		if (this.lastAttackedEntityId >= 0
			&& this.lastAttackNanos != 0L
			&& this.lastAttackedLevel == level
			&& System.nanoTime() - this.lastAttackNanos <= ATTACK_HOLD_NANOS) {
			Entity attacked = level.getEntity(this.lastAttackedEntityId);
			if (this.isValidTarget(attacked, player, level)) {
				return attacked;
			}
		}

		return null;
	}

	private boolean isValidTarget(@Nullable final Entity entity, final LocalPlayer player, final ClientLevel level) {
		if (entity == null || entity == player || entity.isRemoved() || entity.isSpectator() || entity.isInvisible()) {
			return false;
		}

		if (entity.level() != level || !entity.isAlive()) {
			return false;
		}

		return !(entity instanceof LivingEntity living) || !living.isDeadOrDying();
	}

	private static void addRing(
		final DrawableGizmoPrimitives gizmos,
		final double centerX,
		final double centerY,
		final double centerZ,
		final float radius,
		final float width,
		final int color
	) {
		float innerRadius = Math.max(0.01F, radius - width);
		for (int segment = 0; segment < RING_SEGMENTS; segment++) {
			double angle0 = Math.PI * 2.0 * segment / RING_SEGMENTS;
			double angle1 = Math.PI * 2.0 * (segment + 1) / RING_SEGMENTS;
			double cos0 = Math.cos(angle0);
			double sin0 = Math.sin(angle0);
			double cos1 = Math.cos(angle1);
			double sin1 = Math.sin(angle1);
			Vec3 inner0 = new Vec3(centerX + cos0 * innerRadius, centerY, centerZ + sin0 * innerRadius);
			Vec3 outer0 = new Vec3(centerX + cos0 * radius, centerY, centerZ + sin0 * radius);
			Vec3 outer1 = new Vec3(centerX + cos1 * radius, centerY, centerZ + sin1 * radius);
			Vec3 inner1 = new Vec3(centerX + cos1 * innerRadius, centerY, centerZ + sin1 * innerRadius);
			gizmos.addQuad(inner0, outer0, outer1, inner1, color);
		}
	}

	public enum TargetStyle {
		RING("Кольцо"),
		BOX("Бокс"),
		BOTH("Кольцо + бокс");

		private final String label;

		TargetStyle(final String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}
}
