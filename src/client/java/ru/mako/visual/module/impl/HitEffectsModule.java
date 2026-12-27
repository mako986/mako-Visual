package ru.mako.visual.module.impl;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.IntSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * World-space visual feedback when the local player attacks an entity.
 * MultiPlayerGameModeMixin reports the attacked target through {@link #onAttack(Entity)}.
 */
public final class HitEffectsModule extends Module {
	private static final int MAX_EFFECTS = 64;
	private static final int RING_SEGMENTS = 36;

	private final EnumSetting<HitEffectType> type = this.addSetting(
		new EnumSetting<>("type", "Тип", HitEffectType.SPARKS, HitEffectType.class, HitEffectType::label)
	);
	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет", 0xFFC24D));
	private final IntSetting count = this.addSetting(new IntSetting("count", "Количество", 12, 1, 64, 1));
	private final NumberSetting duration = this.addSetting(new NumberSetting("duration", "Длительность (сек)", 0.4, 0.1, 2.0, 0.05));

	private final List<Effect> effects = new ArrayList<>();

	public HitEffectsModule() {
		super("hiteffects", "HitEffects", "Визуальный отклик при ударе по сущности: искры, росчерк, кольцо или вспышка с настройкой цвета, количества и длительности.", ModuleCategory.VISUALS);
	}

	public static @Nullable HitEffectsModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof HitEffectsModule hitEffects) {
				return hitEffects;
			}
		}

		return null;
	}

	@Override
	protected void onEnable() {
		this.effects.clear();
	}

	@Override
	protected void onDisable() {
		this.effects.clear();
	}

	public void onAttack(final Entity target) {
		if (!this.isEnabled() || target == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.level == null || target == minecraft.player) {
			return;
		}

		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 position = target.getPosition(partialTick).add(0.0, target.getBbHeight() * 0.55, 0.0);
		long now = System.nanoTime();
		if (this.effects.size() >= MAX_EFFECTS) {
			this.effects.remove(0);
		}

		this.effects.add(new Effect(position, now, now * 31L + target.getId()));
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		if (this.effects.isEmpty()) {
			return;
		}

		long now = System.nanoTime();
		long maxNanos = (long)(Math.max(0.05F, this.duration.value().floatValue()) * 1_000_000_000.0);
		this.effects.removeIf(effect -> now - effect.startNanos > maxNanos);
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
		int particleCount = this.count.value();
		HitEffectType effectType = this.type.value();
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

			int alpha = Math.clamp(Math.round((1.0F - progress) * (1.0F - progress) * 245.0F), 0, 255);
			if (alpha <= 0) {
				continue;
			}

			int effectColor = ARGB.color(alpha, rgb);
			switch (effectType) {
				case SPARKS -> addSparks(gizmos, effect.position, particleCount, effect.seed, progress, effectColor);
				case SLASH -> addSlash(gizmos, effect.position, particleCount, effect.seed, progress, effectColor);
				case RING -> addRing(gizmos, effect.position, 0.25F + 1.15F * easeOut(progress), 0.08F, effectColor);
				case FLASH -> addFlash(gizmos, effect.position, particleCount, effect.seed, progress, effectColor);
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

	private static void addSparks(
		final DrawableGizmoPrimitives gizmos,
		final Vec3 center,
		final int requestedCount,
		final long seed,
		final float progress,
		final int color
	) {
		int count = Math.max(1, requestedCount);
		double reach = 0.35 + 1.05 * easeOut(progress);
		float trailProgress = Math.max(0.0F, progress - 0.14F);
		double trailReach = 0.35 + 1.05 * easeOut(trailProgress);
		double seedAngle = ((seed % 1000L + 1000L) % 1000L) / 1000.0 * Math.PI * 2.0;

		for (int index = 0; index < count; index++) {
			double yaw = seedAngle + index * 2.399963229728653;
			double spread = 0.35 + 0.65 * ((index * 0.61803398875) % 1.0);
			double directionX = Math.cos(yaw) * spread;
			double directionZ = Math.sin(yaw) * spread;
			double directionY = 0.25 + 0.55 * ((index + 0.5) / count);
			Vec3 tail = new Vec3(
				center.x + directionX * trailReach,
				center.y + directionY * trailReach - 0.55 * trailProgress * trailProgress,
				center.z + directionZ * trailReach
			);
			Vec3 head = new Vec3(
				center.x + directionX * reach,
				center.y + directionY * reach - 0.55 * progress * progress,
				center.z + directionZ * reach
			);
			gizmos.addLine(tail, head, color, 2.0F);
		}
	}

	private static void addSlash(
		final DrawableGizmoPrimitives gizmos,
		final Vec3 center,
		final int requestedCount,
		final long seed,
		final float progress,
		final int color
	) {
		int segments = Math.max(4, requestedCount);
		double startAngle = ((seed % 360L + 360L) % 360L) / 360.0 * Math.PI * 2.0;
		double sweep = Math.PI * 0.9;
		double radius = 0.55 + 0.35 * progress;
		double verticalOffset = 0.35 * Math.sin(progress * Math.PI);
		Vec3 previous = null;

		for (int index = 0; index <= segments; index++) {
			double fraction = index / (double)segments;
			double angle = startAngle + sweep * fraction;
			double arcLift = Math.sin(fraction * Math.PI) * 0.4 - 0.2;
			Vec3 point = new Vec3(
				center.x + Math.cos(angle) * radius,
				center.y + arcLift + verticalOffset * 0.25,
				center.z + Math.sin(angle) * radius
			);
			if (previous != null) {
				gizmos.addLine(previous, point, color, 3.0F);
			}
			previous = point;
		}
	}

	private static void addFlash(
		final DrawableGizmoPrimitives gizmos,
		final Vec3 center,
		final int requestedCount,
		final long seed,
		final float progress,
		final int color
	) {
		int rays = Math.max(4, requestedCount);
		double length = 0.25 + 0.6 * easeOut(progress);
		double startAngle = ((seed % 360L + 360L) % 360L) / 360.0 * Math.PI * 2.0;

		for (int index = 0; index < rays; index++) {
			double yaw = startAngle + Math.PI * 2.0 * index / rays;
			double directionY = (index % 2 == 0 ? 0.35 : -0.15);
			Vec3 direction = new Vec3(Math.cos(yaw), directionY, Math.sin(yaw)).normalize();
			gizmos.addLine(center, center.add(direction.scale(length)), color, 2.5F);
		}
	}

	private static void addRing(
		final DrawableGizmoPrimitives gizmos,
		final Vec3 center,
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
			Vec3 inner0 = new Vec3(center.x + cos0 * innerRadius, center.y, center.z + sin0 * innerRadius);
			Vec3 outer0 = new Vec3(center.x + cos0 * radius, center.y, center.z + sin0 * radius);
			Vec3 outer1 = new Vec3(center.x + cos1 * radius, center.y, center.z + sin1 * radius);
			Vec3 inner1 = new Vec3(center.x + cos1 * innerRadius, center.y, center.z + sin1 * innerRadius);
			gizmos.addQuad(inner0, outer0, outer1, inner1, color);
		}
	}

	public enum HitEffectType {
		SPARKS("Искры"),
		SLASH("Росчерк"),
		RING("Кольцо"),
		FLASH("Вспышка");

		private final String label;

		HitEffectType(final String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}

	private record Effect(Vec3 position, long startNanos, long seed) {
	}
}
