package ru.mako.visual.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.IntSetting;

/**
 * Custom HUD crosshair. It replaces the vanilla crosshair sprite only while
 * enabled and only in situations where the vanilla 2D crosshair would be drawn
 * with a visible HUD; in all other cases the original HUD element is delegated
 * to untouched.
 */
public final class CustomCrosshairModule extends Module {
	private final EnumSetting<CrosshairStyle> style = this.addSetting(
		new EnumSetting<>("style", "Стиль", CrosshairStyle.CROSS, CrosshairStyle.class, CrosshairStyle::label)
	);
	private final IntSetting size = this.addSetting(new IntSetting("size", "Размер", 10, 2, 32, 1));
	private final IntSetting thickness = this.addSetting(new IntSetting("thickness", "Толщина", 2, 1, 8, 1));
	private final IntSetting gap = this.addSetting(new IntSetting("gap", "Зазор", 3, 0, 16, 1));
	private final ColorSetting color = this.addSetting(new ColorSetting("color", "Цвет", 0xFFFFFF));

	public CustomCrosshairModule() {
		super(
			"custom_crosshair",
			"CustomCrosshair",
			"Собственный прицел вместо ванильного: стиль, размер, толщина, зазор и цвет. Не отображается при скрытом HUD.",
			ModuleCategory.VISUALS
		);
	}

	public static @Nullable CustomCrosshairModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof CustomCrosshairModule crosshair) {
				return crosshair;
			}
		}

		return null;
	}

	public boolean shouldReplaceVanilla(final Minecraft minecraft) {
		if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null) {
			return false;
		}

		if (minecraft.gui.hud.isHidden()) {
			return false;
		}

		if (!minecraft.options.getCameraType().isFirstPerson()) {
			return false;
		}

		// Let the vanilla 3D debug crosshair (F3+B style debug entry) take over.
		if (minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) {
			return false;
		}

		return minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR
			|| canRenderCrosshairForSpectator(minecraft, minecraft.hitResult);
	}

	private static boolean canRenderCrosshairForSpectator(final Minecraft minecraft, final @Nullable HitResult hitResult) {
		if (hitResult == null) {
			return false;
		}

		if (hitResult.getType() == HitResult.Type.ENTITY && hitResult instanceof EntityHitResult entityHit) {
			return entityHit.getEntity() instanceof MenuProvider;
		}

		if (hitResult.getType() == HitResult.Type.BLOCK && hitResult instanceof BlockHitResult blockHit) {
			Level level = minecraft.level;
			if (level == null) {
				return false;
			}

			BlockPos pos = blockHit.getBlockPos();
			return level.getBlockState(pos).getMenuProvider(level, pos) != null;
		}

		return false;
	}

	public void render(final GuiGraphicsExtractor graphics) {
		graphics.nextStratum();

		int rgb = this.color.value() & 0xFFFFFF;
		int argb = 0xFF000000 | rgb;
		int centerX = graphics.guiWidth() / 2;
		int centerY = graphics.guiHeight() / 2;
		int armSize = this.size.value();
		int lineThickness = this.thickness.value();
		int gapSize = Math.min(this.gap.value(), armSize);

		switch (this.style.value()) {
			case CROSS -> this.drawCross(graphics, centerX, centerY, armSize, lineThickness, gapSize, argb);
			case DOT -> this.drawDot(graphics, centerX, centerY, armSize, lineThickness, argb);
			case CROSS_DOT -> {
				this.drawCross(graphics, centerX, centerY, armSize, lineThickness, gapSize, argb);
				this.drawDot(graphics, centerX, centerY, armSize, lineThickness, argb);
			}
			case DIAGONAL -> this.drawDiagonal(graphics, centerX, centerY, armSize, lineThickness, gapSize, argb);
		}
	}

	private void drawCross(
		final GuiGraphicsExtractor graphics,
		final int centerX,
		final int centerY,
		final int armSize,
		final int lineThickness,
		final int gapSize,
		final int color
	) {
		if (gapSize >= armSize) {
			return;
		}

		int half = lineThickness / 2;
		int left = centerX - half;
		int top = centerY - half;

		// Top / bottom arms.
		graphics.fill(left, centerY - armSize, left + lineThickness, centerY - gapSize, color);
		graphics.fill(left, centerY + gapSize, left + lineThickness, centerY + armSize, color);
		// Left / right arms.
		graphics.fill(centerX - armSize, top, centerX - gapSize, top + lineThickness, color);
		graphics.fill(centerX + gapSize, top, centerX + armSize, top + lineThickness, color);
	}

	private void drawDot(
		final GuiGraphicsExtractor graphics,
		final int centerX,
		final int centerY,
		final int armSize,
		final int lineThickness,
		final int color
	) {
		int dotSize = Math.max(1, Math.min(armSize, Math.max(lineThickness, armSize / 3)));
		int half = dotSize / 2;
		graphics.fill(centerX - half, centerY - half, centerX - half + dotSize, centerY - half + dotSize, color);
	}

	private void drawDiagonal(
		final GuiGraphicsExtractor graphics,
		final int centerX,
		final int centerY,
		final int armSize,
		final int lineThickness,
		final int gapSize,
		final int color
	) {
		if (gapSize >= armSize) {
			return;
		}

		int half = lineThickness / 2;
		for (int distance = gapSize; distance < armSize; distance++) {
			this.drawDiagonalPixel(graphics, centerX - distance, centerY - distance, half, lineThickness, color);
			this.drawDiagonalPixel(graphics, centerX + distance, centerY - distance, half, lineThickness, color);
			this.drawDiagonalPixel(graphics, centerX - distance, centerY + distance, half, lineThickness, color);
			this.drawDiagonalPixel(graphics, centerX + distance, centerY + distance, half, lineThickness, color);
		}
	}

	private void drawDiagonalPixel(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final int half,
		final int thickness,
		final int color
	) {
		graphics.fill(x - half, y - half, x - half + thickness, y - half + thickness, color);
	}
}
