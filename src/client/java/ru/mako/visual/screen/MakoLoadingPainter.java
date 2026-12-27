package ru.mako.visual.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import ru.mako.visual.render.UiPainter;

/**
 * Minimal blue loading screen that shares its palette with the title screen.
 * Rendering only: world loading/ticking is still handled by LevelLoadingScreen.
 */
public final class MakoLoadingPainter {
	private MakoLoadingPainter() {
	}

	public static void background(final GuiGraphicsExtractor graphics, final int width, final int height) {
		graphics.fillGradient(0, 0, width, height, 0xFF07162B, 0xFF030811);
		graphics.fillGradient(0, 0, width, Math.max(40, height / 2), 0x55215FBF, 0x00215FBF);
		graphics.fillGradient(0, height / 2, width, height, 0x0012305C, 0x8812305C);

		int gridColor = 0x0C69B8FF;
		int gridStep = 32;
		for (int x = (width / 2) % gridStep; x < width; x += gridStep) {
			graphics.fill(x, 0, x + 1, height, gridColor);
		}
		for (int y = (height / 2) % gridStep; y < height; y += gridStep) {
			graphics.fill(0, y, width, y + 1, gridColor);
		}

		int centerX = width / 2;
		int centerY = height / 2;
		UiPainter.roundedFill(graphics, centerX - 190, centerY - 190, 380, 380, 190, 0x083B8CFF);
		UiPainter.roundedFill(graphics, centerX - 125, centerY - 125, 250, 250, 125, 0x102E7BFF);
		UiPainter.roundedFill(graphics, centerX - 72, centerY - 72, 144, 144, 72, 0x162E7BFF);
	}

	public static void foreground(final GuiGraphicsExtractor graphics, final Font font, final int width, final int height, final boolean hasProgress, final float progress) {
		long now = Util.getMillis();
		int centerX = width / 2;
		int centerY = height / 2;
		float brandScale = width < 360 || height < 220 ? 1.6F : 2.0F;
		String brand = "mako Visual";
		int brandWidth = font.width(brand);
		int brandY = Math.max(10, centerY - 58);
		UiPainter.drawScaledText(graphics, font, brand, centerX - brandWidth * brandScale / 2.0F, brandY, brandScale, UiPainter.TEXT, true);

		int lineY = brandY + Math.round(9.0F * brandScale) + 3;
		UiPainter.roundedFill(graphics, centerX - 18, lineY, 36, 2, 1, UiPainter.ACCENT);

		String status = Component.translatable("multiplayer.downloadingTerrain").getString();
		float subtitleScale = 0.9F;
		int subtitleWidth = font.width(status);
		UiPainter.drawScaledText(
			graphics,
			font,
			status,
			centerX - subtitleWidth * subtitleScale / 2.0F,
			lineY + 8,
			subtitleScale,
			UiPainter.TEXT_SOFT,
			false
		);

		int barWidth = Mth.clamp(width - 100, 120, 260);
		int barHeight = 6;
		int barX = centerX - barWidth / 2;
		int barY = centerY + 14;
		UiPainter.roundedFill(graphics, barX - 1, barY - 1, barWidth + 2, barHeight + 2, (barHeight + 2) / 2, 0x884A9EFF);
		UiPainter.roundedFill(graphics, barX, barY, barWidth, barHeight, barHeight / 2, 0xE6081428);

		if (hasProgress) {
			int innerWidth = barWidth - 2;
			int fillWidth = Math.round(innerWidth * Math.clamp(progress, 0.0F, 1.0F));
			if (fillWidth > 0) {
				UiPainter.roundedFill(graphics, barX + 1, barY + 1, Math.max(fillWidth, barHeight - 2), barHeight - 2, (barHeight - 2) / 2, UiPainter.ACCENT);
				if (fillWidth > 14) {
					graphics.fill(barX + 4, barY + 1, barX + 1 + fillWidth - 3, barY + 2, 0x88FFFFFF);
				}
				int headX = barX + 1 + fillWidth - 2;
				UiPainter.roundedFill(graphics, headX, barY - 2, 3, barHeight + 4, 1, 0xFFB9DEFF);
			}

			String percent = Math.round(Math.clamp(progress, 0.0F, 1.0F) * 100.0F) + "%";
			graphics.centeredText(font, percent, centerX, barY + barHeight + 7, UiPainter.TEXT_SOFT);
		} else {
			// Indeterminate segment glides along the track when the server has not
			// reported numeric progress yet.
			float phase = (now % 1700L) / 1700.0F;
			float wave = 1.0F - Math.abs(phase * 2.0F - 1.0F);
			int segmentWidth = Math.max(18, Math.round(barWidth * 0.28F));
			int segmentX = barX + Math.round((barWidth - segmentWidth) * wave);
			UiPainter.roundedFill(graphics, segmentX, barY, segmentWidth, barHeight, barHeight / 2, UiPainter.ACCENT);
			if (segmentWidth > 12) {
				graphics.fill(segmentX + 5, barY + 1, segmentX + segmentWidth - 5, barY + 2, 0x88FFFFFF);
			}
		}

		// Subtle pulsing dots near the footer show that rendering is alive even
		// while the loading thread is busy.
		int dots = (int)((now / 350L) % 4L);
		String pulse = ".".repeat(dots);
		String footer = "mako Visual  ·  Minecraft 26.2  " + pulse;
		graphics.centeredText(font, footer, centerX, Math.max(barY + 28, height - 16), UiPainter.withAlpha(UiPainter.TEXT_MUTED, 0.85F));
	}
}
