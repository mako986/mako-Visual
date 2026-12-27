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
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Expanding, fading ring under the local player's feet on jump.
 * Rings are spawned on the onGround -> airborne transition with positive
 * vertical velocity, stored with nanosecond timestamps and rendered every frame
 * until they expire.
 */
public final class JumpCircleModule extends Module {
	private static final int SEGMENTS = 48;
	private static final int MAX_RINGS = 16;
	private static final float START_RADIUS = 0.18F;
	private static final float BASE_WIDTH = 0.11F;
	private static final float BASE_ALPHA = 0.9F;

	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет", 0x53B4FF));
	private final NumberSetting radius = this.addSetting(new NumberSetting("radius", "Радиус", 1.35, 0.4, 4.0, 0.05));
	private final NumberSetting duration = this.addSetting(new NumberSetting("duration", "Длительность (сек)", 0.7, 0.2, 2.0, 0.05));
	private final BooleanSetting blend = this.addSetting(new BooleanSetting("blend", "Плавное затухание (blend)", true));
	private final BooleanSetting depth = this.addSetting(new BooleanSetting("depth", "Учитывать глубину (depth)", true));

	private final List<Ring> rings = new ArrayList<>();
	private boolean wasOnGround;
	private @Nullable ClientLevel lastLevel;
	private int lastPlayerId = -1;

	public JumpCircleModule() {
		super("jumpcircle", "JumpCircle", "Расширяющееся кольцо под ногами при прыжке: цвет, радиус, длительность, затухание и глубина.", ModuleCategory.VISUALS);
	}

	public static @Nullable JumpCircleModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof JumpCircleModule jumpCircle) {
				return jumpCircle;
			}
		}

		return null;
	}

	@Override
	protected void onEnable() {
		this.reset();
	}

	@Override
	protected void onDisable() {
		this.reset();
	}

	private void reset() {
		this.rings.clear();
		this.wasOnGround = false;
		this.lastLevel = null;
		this.lastPlayerId = -1;
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			this.reset();
			return;
		}

		if (level != this.lastLevel || player.getId() != this.lastPlayerId) {
			this.rings.clear();
			this.lastLevel = level;
			this.lastPlayerId = player.getId();
			this.wasOnGround = player.onGround();
			return;
		}

		boolean onGround = player.onGround();
		boolean jumped = this.wasOnGround && !onGround && player.getDeltaMovement().y > 0.01;
		this.wasOnGround = onGround;

		long now = System.nanoTime();
		long maxNanos = (long)(this.duration.value() * 1_000_000_000.0);
		Iterator<Ring> iterator = this.rings.iterator();
		while (iterator.hasNext()) {
			if (now - iterator.next().startNanos > maxNanos) {
				iterator.remove();
			}
		}

		if (jumped) {
			if (this.rings.size() >= MAX_RINGS) {
				this.rings.remove(0);
			}
			this.rings.add(new Ring(player.getX(), player.getY() + 0.02, player.getZ(), now));
		}
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || this.rings.isEmpty()) {
			return;
		}

		CameraRenderState camera = context.levelState().cameraRenderState;
		if (!camera.initialized) {
			return;
		}

		float configuredDuration = this.duration.value().floatValue();
		if (configuredDuration <= 0.0F) {
			return;
		}

		long now = System.nanoTime();
		long durationNanos = (long)(configuredDuration * 1_000_000_000.0);
		float maxRadius = this.radius.value().floatValue();
		int rgb = this.color.value();
		boolean useBlend = this.blend.value();
		boolean useDepth = this.depth.value();
		DrawableGizmoPrimitives gizmos = new DrawableGizmoPrimitives();

		Iterator<Ring> iterator = this.rings.iterator();
		while (iterator.hasNext()) {
			Ring ring = iterator.next();
			long elapsed = now - ring.startNanos;
			if (elapsed < 0L) {
				continue;
			}

			float progress = elapsed / (float)durationNanos;
			if (progress >= 1.0F) {
				iterator.remove();
				continue;
			}

			float expanded = 1.0F - (float)Math.pow(1.0F - progress, 3.0);
			float outerRadius = START_RADIUS + (maxRadius - START_RADIUS) * expanded;
			float ringWidth = BASE_WIDTH * (1.0F - 0.55F * progress);
			float innerRadius = Math.max(0.01F, outerRadius - ringWidth);
			float fade = useBlend ? (1.0F - progress) * (1.0F - progress) : 1.0F - progress;
			int alpha = Math.clamp(Math.round(BASE_ALPHA * fade * 255.0F), 0, 255);
			if (alpha <= 0) {
				continue;
			}

			int vertexColor = ARGB.color(alpha, rgb);
			for (int segment = 0; segment < SEGMENTS; segment++) {
				double angle0 = Math.PI * 2.0 * segment / SEGMENTS;
				double angle1 = Math.PI * 2.0 * (segment + 1) / SEGMENTS;
				double cos0 = Math.cos(angle0);
				double sin0 = Math.sin(angle0);
				double cos1 = Math.cos(angle1);
				double sin1 = Math.sin(angle1);
				Vec3 inner0 = new Vec3(ring.x + cos0 * innerRadius, ring.y, ring.z + sin0 * innerRadius);
				Vec3 outer0 = new Vec3(ring.x + cos0 * outerRadius, ring.y, ring.z + sin0 * outerRadius);
				Vec3 outer1 = new Vec3(ring.x + cos1 * outerRadius, ring.y, ring.z + sin1 * outerRadius);
				Vec3 inner1 = new Vec3(ring.x + cos1 * innerRadius, ring.y, ring.z + sin1 * innerRadius);
				gizmos.addQuad(inner0, outer0, outer1, inner1, vertexColor);
			}
		}

		// When depth is disabled the ring is submitted to the always-on-top gizmo phase.
		gizmos.submit(context.submitNodeCollector(), camera, !useDepth);
	}

	private record Ring(double x, double y, double z, long startNanos) {
	}
}
