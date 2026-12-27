package ru.mako.visual.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

/**
 * Small immediate-mode drawing kit built only on GuiGraphicsExtractor.fill/fillGradient.
 * It provides the shared blue visual language for the title screen, loading screen,
 * ClickGUI and HUD.
 */
public final class UiPainter {
	public static final int TEXT = 0xFFEAF4FF;
	public static final int TEXT_SOFT = 0xFFB8D0EE;
	public static final int TEXT_MUTED = 0xFF86A3C7;
	public static final int ACCENT = 0xFF4DA6FF;
	public static final int ACCENT_BRIGHT = 0xFF8BCBFF;
	public static final int ACCENT_DARK = 0xFF1D4F9E;
	public static final int PANEL = 0xF00B1A30;
	public static final int PANEL_ALT = 0xF00E213D;
	public static final int PANEL_DEEP = 0xF0071222;
	public static final int BORDER = 0xFF2B5B9E;
	public static final int BORDER_SOFT = 0xFF1D3B66;
	public static final int SUCCESS = 0xFF62E39A;
	public static final int WARNING = 0xFFFFC66B;

	private UiPainter() {
	}

	public static int withAlpha(final int argb, final float multiplier) {
		int alpha = Math.clamp((int)(ARGB.alpha(argb) * multiplier + 0.5F), 0, 255);
		return ARGB.color(alpha, argb);
	}

	public static int lerpColor(final int from, final int to, final float t) {
		float clamped = Math.clamp(t, 0.0F, 1.0F);
		return ARGB.color(
			Math.round(ARGB.alpha(from) + (ARGB.alpha(to) - ARGB.alpha(from)) * clamped),
			Math.round(ARGB.red(from) + (ARGB.red(to) - ARGB.red(from)) * clamped),
			Math.round(ARGB.green(from) + (ARGB.green(to) - ARGB.green(from)) * clamped),
			Math.round(ARGB.blue(from) + (ARGB.blue(to) - ARGB.blue(from)) * clamped)
		);
	}

	public static void roundedFill(final GuiGraphicsExtractor graphics, final int x, final int y, final int width, final int height, final int radius, final int color) {
		if (width <= 0 || height <= 0 || ARGB.alpha(color) == 0) {
			return;
		}

		int r = Math.min(radius, Math.min(width, height) / 2);
		if (r <= 0) {
			graphics.fill(x, y, x + width, y + height, color);
			return;
		}

		graphics.fill(x, y + r, x + width, y + height - r, color);
		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5;
			int inset = (int)Math.round(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy)));
			int top = y + row;
			int bottom = y + height - 1 - row;
			graphics.fill(x + inset, top, x + width - inset, top + 1, color);
			if (bottom != top) {
				graphics.fill(x + inset, bottom, x + width - inset, bottom + 1, color);
			}
		}
	}

	public static void roundedVerticalGradient(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final int width,
		final int height,
		final int radius,
		final int topColor,
		final int bottomColor
	) {
		if (width <= 0 || height <= 0) {
			return;
		}

		int r = Math.min(radius, Math.min(width, height) / 2);
		if (r <= 0 || height <= 1) {
			graphics.fill(x, y, x + width, y + height, lerpColor(topColor, bottomColor, 0.5F));
			return;
		}

		for (int row = 0; row < height; row++) {
			int inset = 0;
			if (row < r) {
				double dy = r - row - 0.5;
				inset = (int)Math.round(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy)));
			} else if (row >= height - r) {
				double dy = r - (height - 1 - row) - 0.5;
				inset = (int)Math.round(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy)));
			}

			float t = (float)row / (float)(height - 1);
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, lerpColor(topColor, bottomColor, t));
		}
	}

	public static void panel(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final int width,
		final int height,
		final int radius,
		final int fill,
		final int border
	) {
		roundedFill(graphics, x + 2, y + 4, width, height, radius, withAlpha(0xFF000000, 0.42F));
		roundedFill(graphics, x - 1, y - 1, width + 2, height + 2, radius + 1, border);
		roundedFill(graphics, x, y, width, height, radius, fill);
		if (width > radius * 2 + 6 && height > radius * 2 + 8) {
			graphics.fillGradient(x + radius, y + 1, x + width - radius, y + Math.min(9, height / 3), 0x227CC4FF, 0x007CC4FF);
		}
	}

	public static void toggle(final GuiGraphicsExtractor graphics, final int x, final int y, final int width, final int height, final boolean on, final float alpha, final boolean interactive) {
		int track = on ? (interactive ? ACCENT : 0xFF3569A8) : 0xFF213650;
		int knob = on ? 0xFFF4FAFF : 0xFFA7BBD6;
		roundedFill(graphics, x, y, width, height, height / 2, withAlpha(track, alpha));
		roundedFill(graphics, x + 1, y + 1, width - 2, height - 2, (height - 2) / 2, withAlpha(on ? 0xFF1F64C4 : 0xFF16283F, alpha));
		int knobSize = height - 4;
		int knobX = on ? x + width - knobSize - 2 : x + 2;
		roundedFill(graphics, knobX, y + 2, knobSize, knobSize, knobSize / 2, withAlpha(knob, alpha));
	}

	public static void drawCenteredFitted(
		final GuiGraphicsExtractor graphics,
		final Font font,
		final Component text,
		final int x,
		final int y,
		final int width,
		final int height,
		final int color,
		final boolean shadow
	) {
		drawCenteredFitted(graphics, font, text.getString(), x, y, width, height, color, shadow, 0.5F);
	}

	public static void drawCenteredFitted(
		final GuiGraphicsExtractor graphics,
		final Font font,
		final String text,
		final int x,
		final int y,
		final int width,
		final int height,
		final int color,
		final boolean shadow,
		final float minimumScale
	) {
		int textWidth = font.width(text);
		if (textWidth <= 0 || ARGB.alpha(color) == 0) {
			return;
		}

		float scale = Math.max(minimumScale, Math.min(1.0F, (width - 6.0F) / textWidth));
		float drawX = x + width / 2.0F - textWidth * scale / 2.0F;
		float drawY = y + height / 2.0F - 4.0F * scale;
		graphics.pose().pushMatrix();
		graphics.pose().translate(drawX, drawY);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color, shadow);
		graphics.pose().popMatrix();
	}

	public static float drawLeftFitted(
		final GuiGraphicsExtractor graphics,
		final Font font,
		final String text,
		final float x,
		final float y,
		final float maxWidth,
		final int color,
		final boolean shadow,
		final float minimumScale
	) {
		int textWidth = font.width(text);
		if (textWidth <= 0) {
			return 0.0F;
		}

		float scale = Math.max(minimumScale, Math.min(1.0F, maxWidth / textWidth));
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color, shadow);
		graphics.pose().popMatrix();
		return textWidth * scale;
	}

	public static void drawScaledText(
		final GuiGraphicsExtractor graphics,
		final Font font,
		final String text,
		final float x,
		final float y,
		final float scale,
		final int color,
		final boolean shadow
	) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color, shadow);
		graphics.pose().popMatrix();
	}

	public static void divider(final GuiGraphicsExtractor graphics, final int x0, final int x1, final int y, final int color) {
		graphics.fill(x0, y, x1, y + 1, color);
	}

	public static void sliderTrack(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final int width,
		final int height,
		final float normalized,
		final int fillColor,
		final float alpha
	) {
		float value = Math.clamp(normalized, 0.0F, 1.0F);
		roundedFill(graphics, x, y, width, height, height / 2, withAlpha(0xFF081426, alpha));
		roundedFill(graphics, x, y, width, height, height / 2, withAlpha(0xFF203B60, alpha));
		roundedFill(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(0, (height - 2) / 2), withAlpha(0xFF0A1930, alpha));
		int innerWidth = width - 2;
		int fillWidth = Math.max(0, Math.round(innerWidth * value));
		if (fillWidth > 0) {
			roundedFill(graphics, x + 1, y + 1, Math.max(fillWidth, 2), height - 2, Math.max(0, (height - 2) / 2), withAlpha(fillColor, alpha));
		}

		int knobSize = height + 2;
		int knobX = x - 1 + Math.round((width - knobSize + 2) * value);
		roundedFill(graphics, knobX, y - 1, knobSize, knobSize, knobSize / 2, withAlpha(0xFF0A1830, alpha));
		roundedFill(graphics, knobX + 1, y, knobSize - 2, knobSize - 2, (knobSize - 2) / 2, withAlpha(0xFFF1F8FF, alpha));
	}
}
