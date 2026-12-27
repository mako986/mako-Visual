package ru.mako.visual.module.impl;

import java.util.Arrays;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Movement ribbon behind the local player. Samples are kept in a fixed-size ring
 * buffer with nanosecond timestamps; the ribbon is rebuilt every frame from samples
 * that are still inside the configured TTL.
 */
public final class TrailsModule extends Module {
	private static final int CAPACITY = 256;
	private static final double MIN_SAMPLE_DISTANCE_SQR = 0.0009; // 0.03 blocks
	private static final double TELEPORT_DISTANCE_SQR = 64.0; // 8 blocks in a single tick
	private static final double TRAIL_HEIGHT_FACTOR = 0.32;

	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет у игрока", 0x53B4FF));
	private final ColorSetting colorTail = this.addSetting(new ColorSetting("colorTail", "Цвет хвоста", 0x8A5CFF));
	private final BooleanSetting gradient = this.addSetting(new BooleanSetting("gradient", "Градиент", true));
	private final NumberSetting opacity = this.addSetting(new NumberSetting("opacity", "Прозрачность", 0.86, 0.1, 1.0, 0.05));
	private final NumberSetting length = this.addSetting(new NumberSetting("length", "Длина (сек)", 1.6, 0.3, 4.0, 0.1));
	private final NumberSetting width = this.addSetting(new NumberSetting("width", "Ширина ленты", 0.22, 0.05, 0.8, 0.01));
	private final BooleanSetting core = this.addSetting(new BooleanSetting("core", "Яркое ядро", true));

	private final double[] sampleX = new double[CAPACITY];
	private final double[] sampleY = new double[CAPACITY];
	private final double[] sampleZ = new double[CAPACITY];
	private final long[] sampleTime = new long[CAPACITY];
	private int head;
	private int size;
	private @Nullable ClientLevel lastLevel;
	private int lastPlayerId = -1;

	// Scratch buffers reused by the renderer. A snapshot of the finished mesh is
	// copied into the submit lambda, so no mutable state is captured there.
	private final float[] pointX = new float[CAPACITY + 1];
	private final float[] pointY = new float[CAPACITY + 1];
	private final float[] pointZ = new float[CAPACITY + 1];
	private final long[] pointTime = new long[CAPACITY + 1];

	public TrailsModule() {
		super("trails", "Trails", "Плавный шлейф движения за игроком: кольцевой буфер точек с TTL, градиентом и ярким ядром.", ModuleCategory.VISUALS);
	}

	@Override
	protected void onEnable() {
		this.clear();
		this.lastLevel = null;
		this.lastPlayerId = -1;
	}

	@Override
	protected void onDisable() {
		this.clear();
		this.lastLevel = null;
		this.lastPlayerId = -1;
	}

	@Override
	public void onClientTick(final Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if (level == null || player == null) {
			this.clear();
			this.lastLevel = null;
			this.lastPlayerId = -1;
			return;
		}

		if (level != this.lastLevel || player.getId() != this.lastPlayerId) {
			this.clear();
			this.lastLevel = level;
			this.lastPlayerId = player.getId();
		}

		long now = System.nanoTime();
		long ttlNanos = (long)(this.length.value() * 1_000_000_000.0);
		this.prune(now, ttlNanos);

		double x = player.getX();
		double y = player.getY() + player.getBbHeight() * TRAIL_HEIGHT_FACTOR;
		double z = player.getZ();

		if (this.size > 0) {
			int last = (this.head - 1 + CAPACITY) % CAPACITY;
			double dx = x - this.sampleX[last];
			double dy = y - this.sampleY[last];
			double dz = z - this.sampleZ[last];
			double distanceSqr = dx * dx + dy * dy + dz * dz;
			if (distanceSqr > TELEPORT_DISTANCE_SQR) {
				this.clear();
			} else if (distanceSqr < MIN_SAMPLE_DISTANCE_SQR) {
				return;
			}
		}

		this.push(x, y, z, now);
	}

	private void push(final double x, final double y, final double z, final long time) {
		this.sampleX[this.head] = x;
		this.sampleY[this.head] = y;
		this.sampleZ[this.head] = z;
		this.sampleTime[this.head] = time;
		this.head = (this.head + 1) % CAPACITY;
		if (this.size < CAPACITY) {
			this.size++;
		}
	}

	private void prune(final long now, final long ttlNanos) {
		while (this.size > 0) {
			int oldest = (this.head - this.size + CAPACITY) % CAPACITY;
			if (now - this.sampleTime[oldest] <= ttlNanos) {
				break;
			}

			this.size--;
		}
	}

	private void clear() {
		this.head = 0;
		this.size = 0;
	}

	@Override
	public void onWorldRender(final LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		ClientLevel level = minecraft.level;
		if (player == null || level == null || level != this.lastLevel || player.getId() != this.lastPlayerId || this.size == 0) {
			return;
		}

		long now = System.nanoTime();
		long ttlNanos = (long)(this.length.value() * 1_000_000_000.0);
		int count = 0;

		for (int i = 0; i < this.size; i++) {
			int index = (this.head - this.size + i + CAPACITY) % CAPACITY;
			if (now - this.sampleTime[index] > ttlNanos) {
				continue;
			}

			Vec3 camera = context.levelState().cameraRenderState.pos;
			this.pointX[count] = (float)(this.sampleX[index] - camera.x);
			this.pointY[count] = (float)(this.sampleY[index] - camera.y);
			this.pointZ[count] = (float)(this.sampleZ[index] - camera.z);
			this.pointTime[count] = this.sampleTime[index];
			count++;
		}

		if (count >= CAPACITY) {
			// Keep only the newest CAPACITY - 1 samples so one slot stays free for
			// the interpolated render-time head below.
			int keep = CAPACITY - 1;
			System.arraycopy(this.pointX, count - keep, this.pointX, 0, keep);
			System.arraycopy(this.pointY, count - keep, this.pointY, 0, keep);
			System.arraycopy(this.pointZ, count - keep, this.pointZ, 0, keep);
			System.arraycopy(this.pointTime, count - keep, this.pointTime, 0, keep);
			count = keep;
		}

		// Interpolated render-time head gives a smooth connection even when the
		// client tick rate is lower than the frame rate.
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 current = player.getPosition(partialTick);
		Vec3 camera = context.levelState().cameraRenderState.pos;
		double headY = current.y + player.getBbHeight() * TRAIL_HEIGHT_FACTOR;
		this.pointX[count] = (float)(current.x - camera.x);
		this.pointY[count] = (float)(headY - camera.y);
		this.pointZ[count] = (float)(current.z - camera.z);
		this.pointTime[count] = now;
		count++;

		if (count < 2) {
			return;
		}

		int maxQuads = (count - 1) * (this.core.value() ? 2 : 1);
		MeshBuilder mesh = new MeshBuilder(maxQuads);
		int headRgb = this.color.value();
		int tailRgb = this.gradient.value() ? this.colorTail.value() : headRgb;
		float baseOpacity = this.opacity.value().floatValue();

		this.appendRibbon(mesh, count, now, ttlNanos, 1.0F, 0.0F, 1.0F, baseOpacity, headRgb, tailRgb);
		if (this.core.value()) {
			this.appendRibbon(mesh, count, now, ttlNanos, 0.34F, 0.55F, 0.82F, baseOpacity, headRgb, tailRgb);
		}

		if (mesh.vertexCount == 0) {
			return;
		}

		float[] positions = Arrays.copyOf(mesh.positions, mesh.vertexCount * 3);
		int[] colors = Arrays.copyOf(mesh.colors, mesh.vertexCount);
		int vertexCount = mesh.vertexCount;
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugQuads(), (pose, buffer) -> {
			for (int vertex = 0; vertex < vertexCount; vertex++) {
				int offset = vertex * 3;
				buffer.addVertex(pose, positions[offset], positions[offset + 1], positions[offset + 2]).setColor(colors[vertex]);
			}
		});
	}

	private void appendRibbon(
		final MeshBuilder mesh,
		final int count,
		final long now,
		final long ttlNanos,
		final float widthScale,
		final float whiten,
		final float alphaScale,
		final float baseOpacity,
		final int headRgb,
		final int tailRgb
	) {
		float halfWidthBase = this.width.value().floatValue() * widthScale * 0.5F;
		boolean hasPrevious = false;
		float previousLeftX = 0.0F;
		float previousLeftY = 0.0F;
		float previousLeftZ = 0.0F;
		float previousRightX = 0.0F;
		float previousRightY = 0.0F;
		float previousRightZ = 0.0F;
		int previousColor = 0;
		float sideX = 1.0F;
		float sideY = 0.0F;
		float sideZ = 0.0F;

		for (int i = 0; i < count; i++) {
			float age = (float)(now - this.pointTime[i]) / (float)ttlNanos;
			float life = 1.0F - Math.clamp(age, 0.0F, 1.0F);
			float x = this.pointX[i];
			float y = this.pointY[i];
			float z = this.pointZ[i];

			int previousIndex = Math.max(0, i - 1);
			int nextIndex = Math.min(count - 1, i + 1);
			float tangentX = this.pointX[nextIndex] - this.pointX[previousIndex];
			float tangentY = this.pointY[nextIndex] - this.pointY[previousIndex];
			float tangentZ = this.pointZ[nextIndex] - this.pointZ[previousIndex];

			// Camera sits at the origin of camera-relative coordinates, so the vector
			// to the camera is simply -point. Side = normalize(tangent x toCamera).
			float toCameraX = -x;
			float toCameraY = -y;
			float toCameraZ = -z;
			float crossX = tangentY * toCameraZ - tangentZ * toCameraY;
			float crossY = tangentZ * toCameraX - tangentX * toCameraZ;
			float crossZ = tangentX * toCameraY - tangentY * toCameraX;
			float crossLength = (float)Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
			if (crossLength > 1.0E-5F) {
				sideX = crossX / crossLength;
				sideY = crossY / crossLength;
				sideZ = crossZ / crossLength;
			}

			float taper = 0.22F + 0.78F * (float)Math.sqrt(life);
			float halfWidth = halfWidthBase * taper;
			float leftX = x + sideX * halfWidth;
			float leftY = y + sideY * halfWidth;
			float leftZ = z + sideZ * halfWidth;
			float rightX = x - sideX * halfWidth;
			float rightY = y - sideY * halfWidth;
			float rightZ = z - sideZ * halfWidth;

			int rgb = this.gradient.value() ? mixRgb(tailRgb, headRgb, life) : headRgb;
			if (whiten > 0.0F) {
				rgb = mixRgb(rgb, 0xFFFFFF, whiten);
			}

			int alpha = Math.clamp(Math.round(baseOpacity * alphaScale * (float)Math.pow(life, 1.25) * 255.0F), 0, 255);
			int vertexColor = ARGB.color(alpha, rgb);

			if (hasPrevious) {
				// Skip degenerate segments produced while the player stands still.
				float segmentX = x - this.pointX[previousIndex];
				float segmentZ = z - this.pointZ[previousIndex];
				if (i > 0 && segmentX * segmentX + segmentZ * segmentZ > 1.0E-8F) {
					mesh.quad(
						previousLeftX, previousLeftY, previousLeftZ, previousColor,
						previousRightX, previousRightY, previousRightZ, previousColor,
						rightX, rightY, rightZ, vertexColor,
						leftX, leftY, leftZ, vertexColor
					);
				}
			}

			hasPrevious = true;
			previousLeftX = leftX;
			previousLeftY = leftY;
			previousLeftZ = leftZ;
			previousRightX = rightX;
			previousRightY = rightY;
			previousRightZ = rightZ;
			previousColor = vertexColor;
		}
	}

	private static int mixRgb(final int fromRgb, final int toRgb, final float t) {
		int from = ARGB.opaque(fromRgb);
		int to = ARGB.opaque(toRgb);
		return ARGB.transparent(ru.mako.visual.render.UiPainter.lerpColor(from, to, t));
	}

	private static final class MeshBuilder {
		private final float[] positions;
		private final int[] colors;
		private int vertexCount;

		private MeshBuilder(final int maxQuads) {
			this.positions = new float[maxQuads * 4 * 3];
			this.colors = new int[maxQuads * 4];
		}

		private void quad(
			final float ax, final float ay, final float az, final int colorA,
			final float bx, final float by, final float bz, final int colorB,
			final float cx, final float cy, final float cz, final int colorC,
			final float dx, final float dy, final float dz, final int colorD
		) {
			int base = this.vertexCount;
			if (base + 4 > this.colors.length) {
				return;
			}

			this.vertex(ax, ay, az, colorA);
			this.vertex(bx, by, bz, colorB);
			this.vertex(cx, cy, cz, colorC);
			this.vertex(dx, dy, dz, colorD);
		}

		private void vertex(final float x, final float y, final float z, final int color) {
			int offset = this.vertexCount * 3;
			this.positions[offset] = x;
			this.positions[offset + 1] = y;
			this.positions[offset + 2] = z;
			this.colors[this.vertexCount] = color;
			this.vertexCount++;
		}
	}
}
