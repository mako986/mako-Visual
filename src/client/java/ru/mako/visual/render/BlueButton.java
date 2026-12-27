package ru.mako.visual.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Blue gradient button used by the custom title screen and ClickGUI.
 * Supports disabled, hover, focus and pressed states without vanilla textures.
 */
public final class BlueButton extends AbstractWidget {
	private final Runnable action;
	private final boolean compact;
	private boolean pressed;

	public BlueButton(final int x, final int y, final int width, final int height, final Component message, final Runnable action) {
		this(x, y, width, height, message, action, false);
	}

	public BlueButton(final int x, final int y, final int width, final int height, final Component message, final Runnable action, final boolean compact) {
		super(x, y, width, height, message);
		this.action = action;
		this.compact = compact;
	}

	@Override
	public void onClick(final net.minecraft.client.input.MouseButtonEvent event, final boolean doubleClick) {
		this.pressed = true;
		this.action.run();
	}

	@Override
	public void onRelease(final net.minecraft.client.input.MouseButtonEvent event) {
		this.pressed = false;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.isFocused() && this.active && event.isSelection()) {
			this.playDownSound(Minecraft.getInstance().getSoundManager());
			this.action.run();
			return true;
		}

		return false;
	}

	@Override
	protected void extractWidgetRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		boolean hovered = this.isHoveredOrFocused() && this.active;
		boolean down = this.pressed && this.active && this.isHovered();
		if (this.pressed && !this.isHovered()) {
			this.pressed = false;
		}

		int x = this.getX();
		int y = this.getY();
		int width = this.getWidth();
		int height = this.getHeight();
		int radius = this.compact ? 3 : Math.min(5, height / 3);
		float alpha = this.alpha;

		int topColor;
		int bottomColor;
		int borderColor;
		int textColor;
		if (!this.active) {
			topColor = 0xFF1C2C45;
			bottomColor = 0xFF142136;
			borderColor = 0xFF2C4262;
			textColor = 0xFF7D92AE;
		} else if (down) {
			topColor = 0xFF0D3580;
			bottomColor = 0xFF0A255B;
			borderColor = 0xFF7CC4FF;
			textColor = 0xFFD7EAFF;
		} else if (hovered) {
			topColor = 0xFF3D93FF;
			bottomColor = 0xFF1B5FD0;
			borderColor = 0xFFA8D8FF;
			textColor = 0xFFFFFFFF;
		} else {
			topColor = 0xFF2268D6;
			bottomColor = 0xFF134394;
			borderColor = 0xFF4E9CEB;
			textColor = 0xFFF2F8FF;
		}

		if (hovered) {
			UiPainter.roundedFill(graphics, x - 2, y - 2, width + 4, height + 4, radius + 2, UiPainter.withAlpha(0xFF4DA6FF, 0.30F * alpha));
		}

		UiPainter.roundedFill(graphics, x, y + 2, width, height, radius, UiPainter.withAlpha(0xFF000000, 0.38F * alpha));
		UiPainter.roundedVerticalGradient(
			graphics,
			x - 1,
			y - 1,
			width + 2,
			height + 2,
			radius + 1,
			UiPainter.withAlpha(borderColor, alpha),
			UiPainter.withAlpha(borderColor, alpha)
		);
		UiPainter.roundedVerticalGradient(
			graphics,
			x,
			y,
			width,
			height,
			radius,
			UiPainter.withAlpha(topColor, alpha),
			UiPainter.withAlpha(bottomColor, alpha)
		);

		if (this.active && width > 12) {
			// Thin specular highlight along the top edge.
			graphics.fill(x + radius + 2, y + 1, x + width - radius - 2, y + 2, UiPainter.withAlpha(0x66FFFFFF, alpha * (hovered ? 1.0F : 0.55F)));
		}

		int textY = y + (down ? 1 : 0);
		UiPainter.drawCenteredFitted(
			graphics,
			Minecraft.getInstance().font,
			this.getMessage().getString(),
			x,
			textY,
			width,
			height,
			UiPainter.withAlpha(textColor, alpha),
			true,
			this.compact ? 0.55F : 0.62F
		);
		this.handleCursor(graphics);
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
