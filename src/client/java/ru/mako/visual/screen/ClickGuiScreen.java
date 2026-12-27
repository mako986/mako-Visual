package ru.mako.visual.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import ru.mako.visual.MakoVisual;
import ru.mako.visual.config.ConfigManager;
import ru.mako.visual.config.KeyCombo;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.ColorSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.IntSetting;
import ru.mako.visual.module.setting.KeySetting;
import ru.mako.visual.module.setting.NumberSetting;
import ru.mako.visual.module.setting.Setting;
import ru.mako.visual.render.UiPainter;

/**
 * ClickGUI / HUD overlay of mako Visual. The layout is generated from the module
 * registry and each module's settings, so registering a new module or setting
 * automatically adds it to this screen.
 */
public final class ClickGuiScreen extends Screen {
	private static final int SETTING_ROW_GAP = 4;
	private static final Component SCREEN_TITLE = Component.literal("mako Visual — визуалы");

	private final @Nullable Screen parent;
	private final List<ModuleHit> moduleHits = new ArrayList<>();
	private final List<ControlHit> controlHits = new ArrayList<>();
	private Layout layout = new Layout();
	private int selectedIndex;
	private boolean capturingKey;
	private @Nullable KeySetting capturingKeySetting;
	private double settingsScroll;
	private double sidebarScroll;
	private int contentHeight;
	private int sidebarContentHeight;
	private @Nullable DragTarget dragTarget;
	private int lastMouseX;
	private int lastMouseY;

	public ClickGuiScreen(final @Nullable Screen parent) {
		super(SCREEN_TITLE);
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		if (this.minecraft.level == null) {
			this.extractPanorama(graphics, partialTick);
		}

		this.extractBlurredBackground(graphics);
		graphics.fillGradient(0, 0, this.width, this.height, 0xB8061020, 0xE0020711);
		graphics.fillGradient(0, 0, this.width, Math.max(40, this.height / 3), 0x222B7BFF, 0x002B7BFF);
	}

	// ---------------------------------------------------------------------
	// Rendering
	// ---------------------------------------------------------------------

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		this.lastMouseX = mouseX;
		this.lastMouseY = mouseY;
		this.layout = this.buildLayout();
		this.moduleHits.clear();
		this.controlHits.clear();

		this.drawWindow(graphics);
		this.drawSidebar(graphics);
		this.drawContent(graphics);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private Layout buildLayout() {
		Layout result = new Layout();
		int margin = Mth.clamp(Math.round(Math.min(this.width, this.height) * 0.045F), 6, 26);
		result.winW = Math.min(Math.max(200, this.width - margin * 2), 780);
		result.winH = Math.min(Math.max(140, this.height - margin * 2), 540);
		result.winX = (this.width - result.winW) / 2;
		result.winY = (this.height - result.winH) / 2;
		result.compact = result.winH < 310 || result.winW < 540;
		int pad = result.compact ? 10 : 18;

		result.sidebarW = Mth.clamp(Math.round(result.winW * (result.compact ? 0.35F : 0.29F)), 122, 222);
		result.sidebarW = Math.min(result.sidebarW, Math.max(110, result.winW - 170));
		result.contentX = result.winX + result.sidebarW;
		result.contentW = result.winW - result.sidebarW;

		result.closeSize = result.compact ? 14 : 16;
		result.closeX = result.winX + result.winW - result.closeSize - 8;
		result.closeY = result.winY + 8;

		result.keyCardH = result.compact ? 62 : 68;
		result.keyCardX = result.winX + 8;
		result.keyCardW = Math.max(80, result.sidebarW - 16);
		result.keyCardY = result.winY + result.winH - 8 - result.keyCardH;

		result.sectionLabelY = result.winY + (result.compact ? 45 : 55);
		result.moduleListTop = result.sectionLabelY + 12;
		result.moduleListBottom = result.keyCardY - 7;
		result.moduleRowH = result.compact ? 25 : 30;
		result.moduleGap = 3;

		result.headerH = result.compact ? 66 : 78;
		result.settingsX = result.contentX + pad;
		result.settingsW = Math.max(60, result.contentW - pad * 2 - 8);
		result.settingsY = result.winY + result.headerH;
		result.footerY = result.winY + result.winH - (result.compact ? 17 : 21);
		result.settingsH = Math.max(24, result.footerY - 5 - result.settingsY);

		result.titleX = result.contentX + pad;
		result.titleY = result.winY + (result.compact ? 10 : 14);
		result.titleScale = result.compact ? 1.35F : 1.65F;
		result.toggleW = result.compact ? 44 : 52;
		result.toggleH = result.compact ? 14 : 16;
		result.toggleX = result.contentX + result.contentW - result.toggleW - pad;
		result.toggleY = result.winY + (result.compact ? 10 : 14);
		return result;
	}

	private void drawWindow(final GuiGraphicsExtractor graphics) {
		Layout l = this.layout;
		UiPainter.panel(graphics, l.winX, l.winY, l.winW, l.winH, 8, UiPainter.PANEL, UiPainter.BORDER);
		// faint interior gradient at the top of the window
		graphics.fillGradient(l.winX + 8, l.winY + 1, l.winX + l.winW - 8, l.winY + Math.min(70, l.winH / 4), 0x1F4DA6FF, 0x004DA6FF);
		graphics.fill(l.contentX - 1, l.winY + 7, l.contentX, l.winY + l.winH - 7, 0xFF1D3B66);
		graphics.fill(l.contentX, l.winY + 7, l.contentX + 1, l.winY + l.winH - 7, 0x33000000);
	}

	private void drawSidebar(final GuiGraphicsExtractor graphics) {
		Layout l = this.layout;
		int headerX = l.winX + 10;
		int headerY = l.winY + (l.compact ? 9 : 11);
		int logoSize = l.compact ? 17 : 21;

		UiPainter.roundedFill(graphics, headerX - 1, headerY - 1, logoSize + 2, logoSize + 2, 6, 0xFF6DB8FF);
		UiPainter.roundedVerticalGradient(graphics, headerX, headerY, logoSize, logoSize, 5, 0xFF3D93FF, 0xFF12408D);
		UiPainter.drawCenteredFitted(graphics, this.font, "M", headerX, headerY, logoSize, logoSize, 0xFFFFFFFF, true, 0.8F);

		int brandX = headerX + logoSize + 6;
		int brandAvailable = Math.max(30, l.sidebarW - 10 - logoSize - 6 - 8);
		float brandScale = Math.min(1.12F, brandAvailable / (float)Math.max(1, this.font.width("mako Visual")));
		brandScale = Math.max(0.72F, brandScale);
		UiPainter.drawScaledText(graphics, this.font, "mako Visual", brandX, headerY + (logoSize - 9.0F * brandScale) / 2.0F + 0.5F, brandScale, UiPainter.TEXT, true);

		// Section header
		UiPainter.drawScaledText(graphics, this.font, "ВИЗУАЛЫ", l.winX + 12, l.sectionLabelY, 0.86F, UiPainter.ACCENT_BRIGHT, false);
		int sectionTextWidth = Math.round(this.font.width("ВИЗУАЛЫ") * 0.86F);
		int lineStart = l.winX + 12 + sectionTextWidth + 6;
		int lineEnd = l.winX + l.sidebarW - 12;
		if (lineEnd > lineStart) {
			graphics.fill(lineStart, l.sectionLabelY + 4, lineEnd, l.sectionLabelY + 5, 0x662B5B9E);
		}

		List<Module> modules = ModuleManager.get().modules();
		this.sidebarContentHeight = modules.size() * (l.moduleRowH + l.moduleGap) - l.moduleGap;
		int listViewHeight = Math.max(1, l.moduleListBottom - l.moduleListTop);
		double maxSidebarScroll = Math.max(0, this.sidebarContentHeight - listViewHeight);
		this.sidebarScroll = Math.clamp(this.sidebarScroll, 0.0, maxSidebarScroll);
		int sidebarScrollPx = (int)Math.round(this.sidebarScroll);

		int clipLeft = l.winX + 4;
		int clipRight = l.winX + l.sidebarW - 4;
		graphics.enableScissor(clipLeft, l.moduleListTop, clipRight, l.moduleListBottom);

		int rowX = l.winX + 8;
		int rowW = Math.max(60, l.sidebarW - 16);
		int rowY = l.moduleListTop - sidebarScrollPx;
		for (int i = 0; i < modules.size(); i++) {
			Module module = modules.get(i);
			int rowBottom = rowY + l.moduleRowH;
			if (rowBottom > l.moduleListTop && rowY < l.moduleListBottom) {
				boolean selected = i == this.selectedIndex;
				boolean hovered = this.lastMouseX >= rowX && this.lastMouseX < rowX + rowW && this.lastMouseY >= rowY && this.lastMouseY < rowBottom;
				this.drawModuleRow(graphics, module, rowX, rowY, rowW, l.moduleRowH, selected, hovered);

				int hitTop = Math.max(rowY, l.moduleListTop);
				int hitBottom = Math.min(rowBottom, l.moduleListBottom);
				int toggleW = l.compact ? 22 : 26;
				int toggleX = rowX + rowW - toggleW - 6;
				if (hitBottom > hitTop) {
					this.moduleHits.add(new ModuleHit(module, rowX, hitTop, rowW, hitBottom - hitTop, toggleX - 3));
				}
			}

			rowY += l.moduleRowH + l.moduleGap;
		}

		graphics.disableScissor();

		if (maxSidebarScroll > 0.0) {
			int trackX = l.winX + l.sidebarW - 4;
			int trackH = listViewHeight - 2;
			UiPainter.roundedFill(graphics, trackX, l.moduleListTop, 2, trackH, 1, 0x441D3B66);
			int thumbH = Math.max(12, Math.round(trackH * (float)(listViewHeight / (double)this.sidebarContentHeight)));
			int thumbY = l.moduleListTop + Math.round((trackH - thumbH) * (float)(this.sidebarScroll / maxSidebarScroll));
			UiPainter.roundedFill(graphics, trackX, thumbY, 2, thumbH, 1, UiPainter.ACCENT);
		}

		this.drawKeybindCard(graphics);
	}

	private void drawModuleRow(
		final GuiGraphicsExtractor graphics,
		final Module module,
		final int x,
		final int y,
		final int width,
		final int height,
		final boolean selected,
		final boolean hovered
	) {
		Layout l = this.layout;
		if (selected) {
			UiPainter.roundedFill(graphics, x - 1, y - 1, width + 2, height + 2, 6, 0xAA4DA6FF);
			UiPainter.roundedVerticalGradient(graphics, x, y, width, height, 5, 0xFF2368CE, 0xFF123B82);
			UiPainter.roundedFill(graphics, x + 2, y + 5, 2, height - 10, 1, 0xFFC4E3FF);
		} else if (hovered) {
			UiPainter.roundedFill(graphics, x - 1, y - 1, width + 2, height + 2, 6, 0xFF2D5A96);
			UiPainter.roundedFill(graphics, x, y, width, height, 5, 0xFF11253F);
		} else {
			UiPainter.roundedFill(graphics, x, y, width, height, 5, 0x99102137);
		}

		int toggleW = l.compact ? 22 : 26;
		int toggleH = l.compact ? 10 : 12;
		int toggleX = x + width - toggleW - 6;
		int toggleY = y + (height - toggleH) / 2;
		int nameX = x + 8;
		int nameAvailable = Math.max(20, toggleX - nameX - 5);
		String name = module.name();
		float nameScale = Math.max(0.62F, Math.min(1.0F, nameAvailable / (float)Math.max(1, this.font.width(name))));
		int nameColor = selected ? 0xFFFFFFFF : (module.isEnabled() ? UiPainter.TEXT : UiPainter.TEXT_SOFT);
		UiPainter.drawScaledText(graphics, this.font, name, nameX, y + (height - 9.0F * nameScale) / 2.0F, nameScale, nameColor, true);
		UiPainter.toggle(graphics, toggleX, toggleY, toggleW, toggleH, module.isEnabled(), 1.0F, true);
	}

	private void drawKeybindCard(final GuiGraphicsExtractor graphics) {
		Layout l = this.layout;
		int x = l.keyCardX;
		int y = l.keyCardY;
		int w = l.keyCardW;
		int h = l.keyCardH;
		long now = Util.getMillis();
		int border = this.capturingKey ? UiPainter.lerpColor(UiPainter.ACCENT, UiPainter.ACCENT_BRIGHT, 0.5F + 0.5F * Mth.sin(now / 150.0F)) : UiPainter.BORDER;
		UiPainter.panel(graphics, x, y, w, h, 5, UiPainter.PANEL_ALT, border);

		int innerX = x + 8;
		int innerW = w - 16;
		UiPainter.drawScaledText(graphics, this.font, "КЛАВИША МЕНЮ", innerX, y + 6, 0.76F, UiPainter.TEXT_MUTED, false);

		String comboText = this.capturingKey ? "Нажмите клавишу…" : ConfigManager.get().openKey().displayName();
		int comboColor = this.capturingKey ? UiPainter.ACCENT_BRIGHT : UiPainter.TEXT;
		float comboScale = Math.max(0.68F, Math.min(1.0F, (innerW * 0.64F) / Math.max(1, this.font.width(comboText))));
		UiPainter.drawScaledText(graphics, this.font, comboText, innerX, y + 17, comboScale, comboColor, true);

		String hint = this.capturingKey ? "отмена" : "изменить";
		float hintScale = 0.78F;
		int hintWidth = Math.round(this.font.width(hint) * hintScale);
		UiPainter.drawScaledText(graphics, this.font, hint, x + w - 8 - hintWidth, y + 18, hintScale, this.capturingKey ? UiPainter.WARNING : UiPainter.ACCENT_BRIGHT, false);

		if (this.capturingKey) {
			String captureHint = "Backspace — сброс на Right Shift";
			float captureScale = Math.max(0.58F, Math.min(0.72F, innerW / (float)Math.max(1, this.font.width(captureHint))));
			UiPainter.drawScaledText(graphics, this.font, captureHint, innerX, y + 31, captureScale, UiPainter.TEXT_MUTED, false);
		} else {
			UiPainter.divider(graphics, innerX, x + w - 8, y + 33, 0x551D3B66);
		}

		int hudY = y + 41;
		int toggleW = l.compact ? 22 : 26;
		int toggleH = l.compact ? 11 : 12;
		int toggleX = x + w - 8 - toggleW;
		int toggleY = hudY + (12 - toggleH) / 2;
		boolean hud = ConfigManager.get().hudEnabled();
		float hudLabelScale = Math.max(0.68F, Math.min(0.86F, (innerW - toggleW - 8) / (float)Math.max(1, this.font.width("HUD-индикатор"))));
		UiPainter.drawScaledText(graphics, this.font, "HUD-индикатор", innerX, hudY + 1, hudLabelScale, UiPainter.TEXT_SOFT, false);
		UiPainter.toggle(graphics, toggleX, toggleY, toggleW, toggleH, hud, 1.0F, true);
	}

	private void drawContent(final GuiGraphicsExtractor graphics) {
		Layout l = this.layout;
		List<Module> modules = ModuleManager.get().modules();
		if (modules.isEmpty()) {
			UiPainter.drawCenteredFitted(graphics, this.font, Component.literal("Нет зарегистрированных модулей"), l.contentX, l.winY, l.contentW, l.winH, UiPainter.TEXT_MUTED, false);
			return;
		}

		this.selectedIndex = Math.clamp(this.selectedIndex, 0, modules.size() - 1);
		Module module = modules.get(this.selectedIndex);

		// Header: module name, description, on/off button.
		int titleAvailable = Math.max(40, l.toggleX - l.titleX - 8);
		float titleScale = Math.max(0.85F, Math.min(l.titleScale, titleAvailable / (float)Math.max(1, this.font.width(module.name()))));
		UiPainter.drawScaledText(graphics, this.font, module.name(), l.titleX, l.titleY, titleScale, UiPainter.TEXT, true);

		float descScale = 0.84F;
		int descY = l.titleY + Math.round(9.0F * titleScale) + (l.compact ? 5 : 7);
		int descWidth = Math.max(60, l.contentW - (l.compact ? 24 : 36));
		int descMaxY = l.winY + l.headerH - 9;
		int descLineHeight = 10;
		List<FormattedCharSequence> descriptionLines = this.font.split(Component.literal(module.description()), Math.max(30, (int)(descWidth / descScale)));
		graphics.pose().pushMatrix();
		graphics.pose().translate(l.titleX, descY);
		graphics.pose().scale(descScale, descScale);
		int descLine = 0;
		for (FormattedCharSequence line : descriptionLines) {
			if (descY + Math.round(descLine * descLineHeight * descScale) + Math.round(9 * descScale) > descMaxY) {
				break;
			}

			graphics.text(this.font, line, 0, descLine * descLineHeight, UiPainter.TEXT_MUTED, false);
			descLine++;
		}
		graphics.pose().popMatrix();

		this.drawActiveToggle(graphics, module.isEnabled());

		// Divider between header and settings.
		int dividerY = l.winY + l.headerH - 6;
		UiPainter.divider(graphics, l.settingsX, l.settingsX + l.settingsW + 8, dividerY, 0x662B5B9E);

		// Settings list.
		List<Setting<?>> settings = module.settings();
		int totalHeight = 0;
		for (Setting<?> setting : settings) {
			totalHeight += this.rowHeight(setting) + SETTING_ROW_GAP;
		}
		this.contentHeight = Math.max(0, totalHeight - SETTING_ROW_GAP);
		int viewHeight = l.settingsH;
		double maxScroll = Math.max(0, this.contentHeight - viewHeight);
		this.settingsScroll = Math.clamp(this.settingsScroll, 0.0, maxScroll);
		int scrollPx = (int)Math.round(this.settingsScroll);

		graphics.enableScissor(l.settingsX - 3, l.settingsY, l.settingsX + l.settingsW + 8, l.settingsY + viewHeight);

		int rowX = l.settingsX;
		int rowW = l.settingsW;
		int cursor = 0;
		for (Setting<?> setting : settings) {
			int rowHeight = this.rowHeight(setting);
			int rowY = l.settingsY + cursor - scrollPx;
			if (rowY + rowHeight >= l.settingsY && rowY <= l.settingsY + viewHeight) {
				this.drawSettingRow(graphics, setting, rowX, rowY, rowW, rowHeight);
			}

			cursor += rowHeight + SETTING_ROW_GAP;
		}

		graphics.disableScissor();

		if (settings.isEmpty()) {
			UiPainter.drawCenteredFitted(graphics, this.font, Component.literal("У модуля пока нет настроек"), l.settingsX, l.settingsY, l.settingsW, Math.min(60, viewHeight), UiPainter.TEXT_MUTED, false);
		}

		if (maxScroll > 0.0) {
			int scrollbarX = l.settingsX + l.settingsW + 4;
			int trackY = l.settingsY + 2;
			int trackH = Math.max(8, viewHeight - 4);
			UiPainter.roundedFill(graphics, scrollbarX, trackY, 3, trackH, 1, 0x441D3B66);
			int thumbH = Math.max(16, Math.round(trackH * (viewHeight / (float)this.contentHeight)));
			int thumbY = trackY + Math.round((trackH - thumbH) * (float)(this.settingsScroll / maxScroll));
			UiPainter.roundedFill(graphics, scrollbarX, thumbY, 3, thumbH, 1, UiPainter.ACCENT);
		} else if (this.contentHeight > 0) {
			int scrollbarX = l.settingsX + l.settingsW + 4;
			UiPainter.roundedFill(graphics, scrollbarX, l.settingsY + 2, 2, Math.max(8, viewHeight - 4), 1, 0x221D3B66);
		}

		this.drawFooter(graphics, l);
	}

	private void drawActiveToggle(final GuiGraphicsExtractor graphics, final boolean enabled) {
		Layout l = this.layout;
		int x = l.toggleX;
		int y = l.toggleY;
		int w = l.toggleW;
		int h = l.toggleH;
		boolean hovered = this.isInside(this.lastMouseX, this.lastMouseY, x - 2, y - 2, w + 4, h + 4);
		int border = enabled ? (hovered ? 0xFFC4E3FF : 0xFF6DB8FF) : (hovered ? 0xFF4F7BB5 : 0xFF2B466E);
		UiPainter.roundedVerticalGradient(graphics, x - 1, y - 1, w + 2, h + 2, h / 2 + 1, border, border);
		if (enabled) {
			UiPainter.roundedVerticalGradient(graphics, x, y, w, h, h / 2, 0xFF3D93FF, 0xFF1B5FD0);
		} else {
			UiPainter.roundedVerticalGradient(graphics, x, y, w, h, h / 2, 0xFF172A44, 0xFF0E1C30);
		}

		UiPainter.drawCenteredFitted(graphics, this.font, enabled ? "ВКЛ" : "ВЫКЛ", x, y, w, h, enabled ? 0xFFFFFFFF : UiPainter.TEXT_SOFT, !enabled, 0.65F);
	}

	private void drawFooter(final GuiGraphicsExtractor graphics, final Layout l) {
		int pad = l.compact ? 10 : 18;
		int y = l.footerY;
		String left = "config/" + MakoVisual.CONFIG_FILE_NAME;
		String right = "mako Visual " + MakoVisual.version();
		float leftScale = 0.82F;
		UiPainter.drawScaledText(graphics, this.font, left, l.contentX + pad, y, leftScale, UiPainter.TEXT_MUTED, false);
		float rightScale = Math.max(0.68F, Math.min(0.82F, (l.contentW * 0.36F) / Math.max(1, this.font.width(right))));
		int rightWidth = Math.round(this.font.width(right) * rightScale);
		UiPainter.drawScaledText(graphics, this.font, right, l.contentX + l.contentW - pad - rightWidth, y, rightScale, UiPainter.TEXT_MUTED, false);
	}

	private int rowHeight(final Setting<?> setting) {
		boolean compact = this.layout.compact;
		if (setting instanceof BooleanSetting || setting instanceof EnumSetting<?> || setting instanceof KeySetting) {
			return compact ? 25 : 29;
		}
		if (setting instanceof NumberSetting || setting instanceof IntSetting) {
			return compact ? 33 : 38;
		}
		if (setting instanceof ColorSetting) {
			return compact ? 56 : 62;
		}
		return compact ? 27 : 31;
	}

	private void drawSettingRow(
		final GuiGraphicsExtractor graphics,
		final Setting<?> setting,
		final int x,
		final int y,
		final int width,
		final int height
	) {
		Layout l = this.layout;
		boolean hovered = this.isInside(this.lastMouseX, this.lastMouseY, x, y, width, height)
			&& this.isInside(this.lastMouseX, this.lastMouseY, l.settingsX, l.settingsY, l.settingsW + 10, l.settingsH);
		UiPainter.roundedFill(graphics, x - 3, y - 1, width + 6, height, 5, hovered ? 0xDD152D4F : 0x99101F37);

		int labelX = x + 5;
		int right = x + width - 6;
		int labelColor = UiPainter.TEXT;

		if (setting instanceof BooleanSetting booleanSetting) {
			int toggleW = l.compact ? 24 : 28;
			int toggleH = l.compact ? 12 : 14;
			int toggleX = right - toggleW;
			int toggleY = y + (height - toggleH) / 2;
			float scale = Math.max(0.68F, Math.min(1.0F, (toggleX - labelX - 8) / (float)Math.max(1, this.font.width(booleanSetting.name()))));
			UiPainter.drawScaledText(graphics, this.font, booleanSetting.name(), labelX, y + (height - 9.0F * scale) / 2.0F, scale, labelColor, false);
			UiPainter.toggle(graphics, toggleX, toggleY, toggleW, toggleH, booleanSetting.value(), 1.0F, true);
			this.controlHits.add(new ControlHit(setting, ControlKind.TOGGLE, 0, toggleX - 5, toggleY - 5, toggleW + 10, toggleH + 10));
			return;
		}

		if (setting instanceof EnumSetting<?> enumSetting) {
			int controlW = l.compact ? 92 : 116;
			int controlH = l.compact ? 15 : 18;
			int controlX = right - controlW;
			int controlY = y + (height - controlH) / 2;
			float labelScale = Math.max(0.66F, Math.min(1.0F, (controlX - labelX - 6) / (float)Math.max(1, this.font.width(enumSetting.name()))));
			UiPainter.drawScaledText(graphics, this.font, enumSetting.name(), labelX, y + (height - 9.0F * labelScale) / 2.0F, labelScale, labelColor, false);

			UiPainter.roundedFill(graphics, controlX, controlY, controlW, controlH, controlH / 2, 0xFF2D5A96);
			UiPainter.roundedFill(graphics, controlX + 1, controlY + 1, controlW - 2, controlH - 2, (controlH - 2) / 2, 0xFF0B1A30);
			UiPainter.drawCenteredFitted(graphics, this.font, enumSetting.displayValue(), controlX + 11, controlY, controlW - 22, controlH, UiPainter.ACCENT_BRIGHT, false, 0.65F);
			int arrowY = controlY + (controlH - 8) / 2;
			graphics.text(this.font, "<", controlX + 4, arrowY, UiPainter.ACCENT, false);
			graphics.text(this.font, ">", controlX + controlW - 9, arrowY, UiPainter.ACCENT, false);

			int hitY = controlY - 3;
			int hitH = controlH + 6;
			this.controlHits.add(new ControlHit(setting, ControlKind.ENUM, -1, controlX, hitY, 14, hitH));
			this.controlHits.add(new ControlHit(setting, ControlKind.ENUM, 0, controlX + 14, hitY, controlW - 28, hitH));
			this.controlHits.add(new ControlHit(setting, ControlKind.ENUM, 1, controlX + controlW - 14, hitY, 14, hitH));
			return;
		}

		if (setting instanceof KeySetting keySetting) {
			int controlW = l.compact ? 92 : 116;
			int controlH = l.compact ? 15 : 18;
			int controlX = right - controlW;
			int controlY = y + (height - controlH) / 2;
			boolean capturing = this.capturingKeySetting == keySetting;
			float labelScale = Math.max(0.66F, Math.min(1.0F, (controlX - labelX - 6) / (float)Math.max(1, this.font.width(keySetting.name()))));
			UiPainter.drawScaledText(graphics, this.font, keySetting.name(), labelX, y + (height - 9.0F * labelScale) / 2.0F, labelScale, labelColor, false);

			int border = capturing ? UiPainter.ACCENT_BRIGHT : 0xFF2D5A96;
			UiPainter.roundedFill(graphics, controlX, controlY, controlW, controlH, controlH / 2, border);
			UiPainter.roundedFill(graphics, controlX + 1, controlY + 1, controlW - 2, controlH - 2, Math.max(0, (controlH - 2) / 2), 0xFF0B1A30);
			String text = capturing ? "Нажмите клавишу…" : keySetting.displayValue();
			UiPainter.drawCenteredFitted(
				graphics,
				this.font,
				text,
				controlX + 4,
				controlY,
				controlW - 8,
				controlH,
				capturing ? UiPainter.WARNING : UiPainter.ACCENT_BRIGHT,
				false,
				0.6F
			);
			this.controlHits.add(new ControlHit(setting, ControlKind.KEY, 0, controlX - 2, controlY - 3, controlW + 4, controlH + 6));
			return;
		}

		if (setting instanceof NumberSetting numberSetting) {
			this.drawNumberRow(graphics, setting, numberSetting.name(), numberSetting.displayValue(), numberSetting.normalized(), x, y, width);
			return;
		}

		if (setting instanceof IntSetting intSetting) {
			this.drawNumberRow(graphics, setting, intSetting.name(), intSetting.displayValue(), intSetting.normalized(), x, y, width);
			return;
		}

		if (setting instanceof ColorSetting colorSetting) {
			this.drawColorRow(graphics, colorSetting, x, y, width);
		}
	}

	private void drawNumberRow(
		final GuiGraphicsExtractor graphics,
		final Setting<?> setting,
		final String label,
		final String valueText,
		final double normalized,
		final int x,
		final int y,
		final int width
	) {
		Layout l = this.layout;
		int labelX = x + 5;
		int right = x + width - 6;
		int valueWidth = Math.max(26, this.font.width(valueText));
		float labelScale = Math.max(0.68F, Math.min(1.0F, (right - valueWidth - 8 - labelX) / (float)Math.max(1, this.font.width(label))));
		UiPainter.drawScaledText(graphics, this.font, label, labelX, y + 5, labelScale, UiPainter.TEXT, false);
		graphics.text(this.font, valueText, right - valueWidth, y + 5, UiPainter.ACCENT_BRIGHT, false);

		int trackX = x + 6;
		int trackW = Math.max(30, width - 12);
		int trackY = y + (l.compact ? 19 : 22);
		int trackH = 6;
		UiPainter.sliderTrack(graphics, trackX, trackY, trackW, trackH, (float)normalized, UiPainter.ACCENT, 1.0F);
		this.controlHits.add(new ControlHit(setting, ControlKind.SLIDER, 0, trackX, trackY - 4, trackW, trackH + 8));
	}

	private void drawColorRow(final GuiGraphicsExtractor graphics, final ColorSetting setting, final int x, final int y, final int width) {
		Layout l = this.layout;
		int labelX = x + 5;
		int right = x + width - 6;
		int swatchW = l.compact ? 20 : 24;
		int swatchH = l.compact ? 9 : 10;
		int swatchX = right - swatchW;
		int swatchY = y + 5;
		UiPainter.roundedFill(graphics, swatchX - 1, swatchY - 1, swatchW + 2, swatchH + 2, 3, 0xFF8FB8E8);
		UiPainter.roundedFill(graphics, swatchX, swatchY, swatchW, swatchH, 2, ARGB.opaque(setting.value()));

		int hexRight = swatchX - 5;
		String hex = setting.hex();
		int hexWidth = this.font.width(hex);
		graphics.text(this.font, hex, hexRight - hexWidth, y + 5, UiPainter.TEXT_SOFT, false);
		float labelScale = Math.max(0.68F, Math.min(1.0F, (hexRight - hexWidth - 6 - labelX) / (float)Math.max(1, this.font.width(setting.name()))));
		UiPainter.drawScaledText(graphics, this.font, setting.name(), labelX, y + 5, labelScale, UiPainter.TEXT, false);

		int trackX = x + 18;
		int trackW = Math.max(24, width - 18 - 6 - 26);
		int trackH = 5;
		int startY = y + (l.compact ? 21 : 24);
		int step = l.compact ? 11 : 13;
		String[] labels = {"R", "G", "B"};
		int[] colors = {0xFFFF6B7A, 0xFF62E39A, 0xFF56A8FF};

		for (int channel = 0; channel < 3; channel++) {
			int value = setting.channel(channel);
			int trackY = startY + channel * step;
			graphics.text(this.font, labels[channel], x + 6, trackY - 1, colors[channel], false);
			UiPainter.sliderTrack(graphics, trackX, trackY, trackW, trackH, value / 255.0F, colors[channel], 1.0F);
			String valueText = Integer.toString(value);
			graphics.text(this.font, valueText, right - this.font.width(valueText), trackY - 1, UiPainter.TEXT_SOFT, false);
			this.controlHits.add(new ControlHit(setting, ControlKind.SLIDER, channel, trackX, trackY - 2, trackW, step - 1));
		}
	}

	// ---------------------------------------------------------------------
	// Input
	// ---------------------------------------------------------------------

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		this.lastMouseX = (int)event.x();
		this.lastMouseY = (int)event.y();
		if (event.button() != 0) {
			return true;
		}

		if (this.capturingKey || this.capturingKeySetting != null) {
			this.capturingKey = false;
			this.capturingKeySetting = null;
			return true;
		}

		Layout l = this.layout;
		double mouseX = event.x();
		double mouseY = event.y();

		if (this.isInside(mouseX, mouseY, l.closeX - 2, l.closeY - 2, l.closeSize + 4, l.closeSize + 4)) {
			this.onClose();
			return true;
		}

		if (this.isInside(mouseX, mouseY, l.keyCardX, l.keyCardY, l.keyCardW, l.keyCardH)) {
			// The bottom row belongs to the HUD indicator toggle, the rest starts key capture.
			if (mouseY >= l.keyCardY + 35) {
				ConfigManager.get().setHudEnabled(!ConfigManager.get().hudEnabled(), ModuleManager.get());
			} else {
				this.capturingKey = true;
			}
			return true;
		}

		if (this.isInside(mouseX, mouseY, l.winX, l.moduleListTop, l.sidebarW, l.moduleListBottom - l.moduleListTop)) {
			for (ModuleHit hit : this.moduleHits) {
				if (this.isInside(mouseX, mouseY, hit.x(), hit.y(), hit.width(), hit.height())) {
					if (mouseX >= hit.toggleX()) {
						hit.module().toggle();
						ConfigManager.get().save(ModuleManager.get());
					} else {
						this.selectModule(ModuleManager.get().modules().indexOf(hit.module()));
					}
					return true;
				}
			}
			return true;
		}

		if (this.isInside(mouseX, mouseY, l.toggleX - 2, l.toggleY - 2, l.toggleW + 4, l.toggleH + 4)) {
			List<Module> modules = ModuleManager.get().modules();
			if (!modules.isEmpty()) {
				modules.get(Math.clamp(this.selectedIndex, 0, modules.size() - 1)).toggle();
				ConfigManager.get().save(ModuleManager.get());
			}
			return true;
		}

		if (this.isInside(mouseX, mouseY, l.settingsX - 3, l.settingsY, l.settingsW + 11, l.settingsH)) {
			for (ControlHit hit : this.controlHits) {
				if (this.isInside(mouseX, mouseY, hit.x(), hit.y(), hit.width(), hit.height())) {
					this.handleControlClick(hit, mouseX);
					return true;
				}
			}
		}

		if (!this.isInside(mouseX, mouseY, l.winX, l.winY, l.winW, l.winH)) {
			this.onClose();
		}

		return true;
	}

	private void handleControlClick(final ControlHit hit, final double mouseX) {
		Setting<?> setting = hit.setting();
		if (hit.kind() == ControlKind.TOGGLE && setting instanceof BooleanSetting booleanSetting) {
			booleanSetting.toggle();
			ConfigManager.get().save(ModuleManager.get());
			return;
		}

		if (hit.kind() == ControlKind.ENUM && setting instanceof EnumSetting<?> enumSetting) {
			enumSetting.cycle(hit.channel() < 0 ? -1 : 1);
			ConfigManager.get().save(ModuleManager.get());
			return;
		}

		if (hit.kind() == ControlKind.KEY && setting instanceof KeySetting keySetting) {
			this.capturingKeySetting = keySetting;
			this.capturingKey = false;
			this.dragTarget = null;
			return;
		}

		if (hit.kind() == ControlKind.SLIDER) {
			this.dragTarget = new DragTarget(setting, hit.channel(), hit.x(), hit.width());
			this.applySliderDrag(mouseX);
		}
	}

	private void applySliderDrag(final double mouseX) {
		DragTarget drag = this.dragTarget;
		if (drag == null) {
			return;
		}

		float normalized = (float)Math.clamp((mouseX - drag.x()) / Math.max(1.0, drag.width()), 0.0, 1.0);
		if (drag.setting() instanceof ColorSetting colorSetting) {
			colorSetting.setChannel(drag.channel(), Math.round(normalized * 255.0F));
		} else if (drag.setting() instanceof NumberSetting numberSetting) {
			numberSetting.setNormalized(normalized);
		} else if (drag.setting() instanceof IntSetting intSetting) {
			intSetting.setNormalized(normalized);
		}
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dragX, final double dragY) {
		if (this.dragTarget != null) {
			this.lastMouseX = (int)event.x();
			this.lastMouseY = (int)event.y();
			this.applySliderDrag(event.x());
			return true;
		}

		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.dragTarget != null) {
			this.applySliderDrag(event.x());
			this.dragTarget = null;
			ConfigManager.get().save(ModuleManager.get());
			return true;
		}

		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		Layout l = this.layout;
		if (mouseX < l.contentX) {
			this.sidebarScroll -= scrollY * 16.0;
		} else {
			this.settingsScroll -= scrollY * (l.compact ? 20.0 : 26.0);
		}

		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.capturingKeySetting != null) {
			if (event.isEscape()) {
				this.capturingKeySetting = null;
				return true;
			}

			if (event.key() == GLFW.GLFW_KEY_BACKSPACE || event.key() == GLFW.GLFW_KEY_DELETE) {
				this.capturingKeySetting.reset();
				ConfigManager.get().save(ModuleManager.get());
				this.capturingKeySetting = null;
				return true;
			}

			if (event.key() < 0 || KeyCombo.isModifierKey(event.key())) {
				return true;
			}

			KeyCombo combo = new KeyCombo(event.key(), KeyCombo.normalizeModifiers(event.key(), event.modifiers()));
			this.capturingKeySetting.setValue(combo);
			ConfigManager.get().save(ModuleManager.get());
			this.capturingKeySetting = null;
			return true;
		}

		if (this.capturingKey) {
			if (event.isEscape()) {
				this.capturingKey = false;
				return true;
			}

			if (event.key() == GLFW.GLFW_KEY_BACKSPACE || event.key() == GLFW.GLFW_KEY_DELETE) {
				ConfigManager.get().setOpenKey(KeyCombo.DEFAULT, ModuleManager.get());
				this.capturingKey = false;
				return true;
			}

			// Wait for a non-modifier key; held modifiers become part of the combo.
			if (event.key() < 0 || KeyCombo.isModifierKey(event.key())) {
				return true;
			}

			KeyCombo combo = new KeyCombo(event.key(), KeyCombo.normalizeModifiers(event.key(), event.modifiers()));
			ConfigManager.get().setOpenKey(combo, ModuleManager.get());
			this.capturingKey = false;
			return true;
		}

		if (ConfigManager.get().openKey().matches(event)) {
			this.onClose();
			return true;
		}

		return super.keyPressed(event);
	}

	private void selectModule(final int index) {
		if (index < 0 || index == this.selectedIndex) {
			return;
		}

		this.selectedIndex = index;
		this.settingsScroll = 0.0;
		this.dragTarget = null;
	}

	private boolean isInside(final double pointX, final double pointY, final int x, final int y, final int width, final int height) {
		return pointX >= x && pointX < x + width && pointY >= y && pointY < y + height;
	}

	private enum ControlKind {
		TOGGLE,
		SLIDER,
		ENUM,
		KEY
	}

	private record ModuleHit(Module module, int x, int y, int width, int height, int toggleX) {
	}

	private record ControlHit(Setting<?> setting, ControlKind kind, int channel, int x, int y, int width, int height) {
	}

	private record DragTarget(Setting<?> setting, int channel, int x, int width) {
	}

	private static final class Layout {
		private int winX;
		private int winY;
		private int winW;
		private int winH;
		private int sidebarW;
		private int closeX;
		private int closeY;
		private int closeSize;
		private int keyCardX;
		private int keyCardY;
		private int keyCardW;
		private int keyCardH;
		private int sectionLabelY;
		private int moduleListTop;
		private int moduleListBottom;
		private int moduleRowH;
		private int moduleGap;
		private int contentX;
		private int contentW;
		private int headerH;
		private int settingsX;
		private int settingsY;
		private int settingsW;
		private int settingsH;
		private int footerY;
		private int titleX;
		private int titleY;
		private float titleScale;
		private int toggleX;
		private int toggleY;
		private int toggleW;
		private int toggleH;
		private boolean compact;
	}
}
