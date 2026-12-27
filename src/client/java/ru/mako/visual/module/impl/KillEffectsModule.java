package ru.mako.visual.module.impl;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * World-space effect when an entity attacked by the local player dies.
 * MultiPlayerGameModeMixin remembers attacked targets via {@link #onAttack(Entity)};
 * the client tick watches those targets for the alive -> dead/dying transition.
 */
public final class KillEffectsModule extends Module {
	private static final int MAX_EFFECTS = 32;
	private static final int MAX_TRACKED = 64;
	private static final int RING_SEGMENTS = 40;
	private static final int PILLAR_COUNT = 16;
	private static final int BURST_COUNT = 28;
	private static final int SPARK_COUNT = 32;

	private final EnumSetting<KillEffectType> type = this.addSetting(
		new EnumSetting<>("type", "Тип", KillEffectType.BURST, KillEffectType.class, KillEffectType::label)
	);
	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет", 0xFF5A6E));
	private final NumberSetting duration = this.addSetting(new NumberSetting("duration", "Длительность (сек)", 1.0, 0.2, 3.0, 0.05));

	private final List<TrackedTarget> tracked = new ArrayList<>();
	private final List<Effect> effects = new ArrayList<>();
	private @Nullable ClientLevel lastLevel;

	public KillEffectsModule() {
		super("killeffects", "KillEffects", "Эффект при гибели поражённой цели: вспышка, кольцо, столб или искры с настройкой цвета и длительности.", ModuleCategory.VISUALS);
	}

	public static @Nullable KillEffectsModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof KillEffectsModule killEffects) {
				return killEffects;
			}
		}

		return null;
	}

	@Override
	protected void onEnable() {
		this.tracked.clear();
		this.effects.clear();
		this.lastLevel = null;
	}

	@Override
	protected void onDisable() {
		this.tracked.clear();
		this.effects.clear();
		this.lastLevel = null;
	}

	public void onAttack(final Entity target) {
		if (!this.isEnabled() || target == null || !target.isAlive() || target.isSpectator()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (minecraft.player == null || level == null || target == minecraft.player) {
			return;
		}

		if (level != this.lastLevel) {
			this.tracked.clear();
			this.lastLevel = level;
		}

		for (TrackedTarget entry : this.tracked) {
			if (entry.entityId == target.getId() && entry.level == level) {
				return;
			}
		}

		if (this.tracked.size() >= MAX_TRACKED) {
			this.tracked.remove(0);
		}
		this.tracked.add(new TrackedTarget(target.getId(), level));
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			this.tracked.clear();
			this.effects.clear();
			this.lastLevel = null;
			return;
		}

		if (level != this.lastLevel) {
			this.tracked.clear();
			this.effects.clear();
			this.lastLevel = level;
		}

		long now = System.nanoTime();
		long maxNanos = (long)(Math.max(0.05F, this.duration.value().floatValue()) * 1_000_000_000.0);
		this.effects.removeIf(effect -> now - effect.startNanos > maxNanos);

		Iterator<TrackedTarget> iterator = this.tracked.iterator();
		while (iterator.hasNext()) {
			TrackedTarget entry = iterator.next();
			Entity entity = entry.level.getEntity(entry.entityId);
			if (entity == null || entity.isRemoved() || entity.level() != level) {
				iterator.remove();
				continue;
			}

			boolean dead = entity instanceof LivingEntity living ? living.isDeadOrDying() : !entity.isAlive();
			if (!dead) {
				continue;
			}

			iterator.remove();
			if (entity == player || entity.isSpectator()) {
				continue;
			}

			float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			Vec3 position = entity.getPosition(partialTick);
			if (this.effects.size() >= MAX_EFFECTS) {
				this.effects.remove(0);
			}
			this.effects.add(new Effect(
				position,
				Math.max(0.8F, entity.getBbHeight()),
				now,
				now * 31L + entity.getId()
			));
		}
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		if (this.effects.isEmpty()) {
			return;
		}

		CameraRenderState camera = context.levelState().cameraRenderState;
		if (!camera.initialized) {
			return;
		}

		long now = System.nanoTime();
		float configuredDuration = this.duration.value().floatValue();
		if (configuredDuration <= 0.0F) {
			return;
		}

		long durationNanos = (long)(configuredDuration * 1_000_000_000.0);
		int rgb = this.color.value();
		KillEffectType effectType = this.type.value();
		DrawableGizmoPrimitives gizmos = new DrawableGizmoPrimitives();
		boolean hasGeometry = false;

		Iterator<Effect> iterator = this.effects.iterator();
		while (iterator.hasNext()) {
			Effect effect = iterator.next();
			long elapsed = now - effect.startNanos;
			if (elapsed < 0L) {
				continue;
			}

			float progress = elapsed / (float)durationNanos;
			if (progress >= 1.0F) {
				iterator.remove();
				continue;
			}

			int alpha = Math.clamp(Math.round((1.0F - progress) * (1.0F - progress) * 250.0F), 0, 255);
			if (alpha <= 0) {
				continue;
			}

			int effectColor = ARGB.color(alpha, rgb);
			switch (effectType) {
				case BURST -> addBurst(gizmos, effect, progress, effectColor);
				case RING -> addRing(gizmos, effect, progress, effectColor);
				case PILLAR -> addPillar(gizmos, effect, progress, effectColor);
				case SPARKS -> addSparks(gizmos, effect, progress, effectColor);
			}
			hasGeometry = true;
		}

		if (hasGeometry) {
			gizmos.submit(context.submitNodeCollector(), camera, false);
		}
	}

	private static float easeOut(final float value) {
		float remaining = 1.0F - value;
		return 1.0F - remaining * remaining;
	}

	private static void addBurst(
		final DrawableGizmoPrimitives gizmos,
		final Effect effect,
		final float progress,
		final int color
	) {
		Vec3 center = effect.position.add(0.0, effect.height * 0.5, 0.0);
		double reach = 0.4 + 1.2 * easeOut(progress);
		float trailProgress = Math.max(0.0F, progress - 0.12F);
		double trailReach = 0.4 + 1.2 * easeOut(trailProgress);
		double seedAngle = ((effect.seed % 1000L + 1000L) % 1000L) / 1000.0 * Math.PI * 2.0;

		for (int index = 0; index < BURST_COUNT; index++) {
			double yaw = seedAngle + index * 2.399963229728653;
			double directionX = Math.cos(yaw);
			double directionZ = Math.sin(yaw);
			double directionY = 0.2 + 0.8 * ((index + 0.5) / BURST_COUNT);
			Vec3 tail = new Vec3(
				center.x + directionX * trailReach,
				center.y + directionY * trailReach - 0.45 * trailProgress * trailProgress,
				center.z + directionZ * trailReach
			);
			Vec3 head = new Vec3(
				center.x + directionX * reach,
				center.y + directionY * reach - 0.45 * progress * progress,
				center.z + directionZ * reach
			);
			gizmos.addLine(tail, head, color, 2.5F);
		}
	}

	private static void addRing(
		final DrawableGizmoPrimitives gizmos,
		final Effect effect,
		final float progress,
		final int color
	) {
		float radius = 0.25F + 1.6F * easeOut(progress);
		float width = 0.12F * (1.0F - 0.4F * progress);
		addHorizontalRing(gizmos, effect.position.x, effect.position.y + 0.04, effect.position.z, radius, width, color);
		if (effect.height > 1.0F) {
			addHorizontalRing(gizmos, effect.position.x, effect.position.y + effect.height * 0.55, effect.position.z, radius * 0.7F, width * 0.8F, color);
		}
	}

	private static void addPillar(
		final DrawableGizmoPrimitives gizmos,
		final Effect effect,
		final float progress,
		final int color
	) {
		double radius = 0.35 + 0.3 * easeOut(progress);
		double height = (0.8 + effect.height) * easeOut(progress);
		for (int index = 0; index < PILLAR_COUNT; index++) {
			double angle = Math.PI * 2.0 * index / PILLAR_COUNT;
			double x = effect.position.x + Math.cos(angle) * radius;
			double z = effect.position.z + Math.sin(angle) * radius;
			double columnHeight = height * (0.65 + 0.35 * ((index % 3) / 2.0));
			gizmos.addLine(
				new Vec3(x, effect.position.y, z),
				new Vec3(x, effect.position.y + columnHeight, z),
				color,
				2.0F
			);
		}
	}

	private static void addSparks(
		final DrawableGizmoPrimitives gizmos,
		final Effect effect,
		final float progress,
		final int color
	) {
		Vec3 center = effect.position.add(0.0, effect.height * 0.5, 0.0);
		double reach = 0.4 + 1.6 * easeOut(progress);
		float trailProgress = Math.max(0.0F, progress - 0.12F);
		double trailReach = 0.4 + 1.6 * easeOut(trailProgress);
		double seedAngle = ((effect.seed % 1000L + 1000L) % 1000L) / 1000.0 * Math.PI * 2.0;

		for (int index = 0; index < SPARK_COUNT; index++) {
			double yaw = seedAngle + index * 2.399963229728653;
			double spread = 0.4 + 0.6 * ((index * 0.61803398875) % 1.0);
			double directionX = Math.cos(yaw) * spread;
			double directionZ = Math.sin(yaw) * spread;
			double directionY = 0.15 + 0.75 * ((index + 0.5) / SPARK_COUNT);
			Vec3 tail = new Vec3(
				center.x + directionX * trailReach,
				center.y + directionY * trailReach - 0.8 * trailProgress * trailProgress,
				center.z + directionZ * trailReach
			);
			Vec3 head = new Vec3(
				center.x + directionX * reach,
				center.y + directionY * reach - 0.8 * progress * progress,
				center.z + directionZ * reach
			);
			gizmos.addLine(tail, head, color, 2.0F);
		}
	}

	private static void addHorizontalRing(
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

	public enum KillEffectType {
		BURST("Вспышка"),
		RING("Кольцо"),
		PILLAR("Столб"),
		SPARKS("Искры");

		private final String label;

		KillEffectType(final String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}

	private record TrackedTarget(int entityId, ClientLevel level) {
	}

	private record Effect(Vec3 position, float height, long startNanos, long seed) {
	}
}
