package ru.mako.visual.screen;

import com.mojang.authlib.minecraft.BanDetails;
import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.RealmsMainScreen;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import ru.mako.visual.MakoVisual;
import ru.mako.visual.render.BlueButton;
import ru.mako.visual.render.UiPainter;

/**
 * Custom main menu of mako Visual. Blue button stack on the left, the original
 * mako Launcher text block on the right. Both columns adapt to the current
 * GUI scale and window size.
 */
public final class MakoTitleScreen extends Screen {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Component TITLE = Component.literal("mako Visual");
	private static final String DEMO_LEVEL_ID = "Demo_World";
	private static final int INFO_LINE_STEP = 10;
	private static final float INFO_MAX_SCALE = 1.25F;
	private static final float INFO_MIN_SCALE = 0.45F;

	/**
	 * Original mako Launcher text. Wording, punctuation and spelling are kept
	 * exactly as provided, including "что бы", "Хорошого" and "пользоватся".
	 */
	public static final String INFO_TEXT = "mako Launcher - лаунчер который сможет тебя освободить от корпоративных и сомнительных лаунчеров! Этот лаунчер создан с целью что бы показать что лаунчер это система которая не так легка. Но создана легко) Что бы показать насколько это интересный лаунчер мы создали свои ВИЗУАЛЫ. Надеюсь вы поймете что не всегда надо следовать одним путем и пробовать разные! Хорошого настроения пользоватся нашими визуалами";

	private @Nullable Layout layout;
	private @Nullable InfoRender infoRender;

	public MakoTitleScreen() {
		super(TITLE);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	protected void init() {
		boolean demo = this.minecraft.isDemo();
		boolean demoWorldPresent = demo && this.checkDemoWorldPresence();
		List<ButtonSpec> specs = new ArrayList<>();

		if (demo) {
			specs.add(new ButtonSpec(
				Component.translatable("menu.playdemo"),
				() -> {
					if (demoWorldPresent) {
						this.minecraft.createWorldOpenFlows().openWorld(DEMO_LEVEL_ID, () -> this.minecraft.gui.setScreen(this));
					} else {
						this.minecraft
							.createWorldOpenFlows()
							.createFreshLevel(DEMO_LEVEL_ID, MinecraftServer.DEMO_SETTINGS, WorldOptions.DEMO_OPTIONS, WorldPresets::createNormalWorldDimensions, this);
					}
				},
				true,
				null
			));
			specs.add(new ButtonSpec(
				Component.translatable("menu.resetdemo"),
				this::confirmResetDemo,
				demoWorldPresent,
				null
			));
		} else {
			specs.add(new ButtonSpec(
				Component.translatable("menu.singleplayer"),
				() -> this.minecraft.gui.setScreen(new SelectWorldScreen(this)),
				true,
				null
			));

			Component multiplayerDisabledReason = this.getMultiplayerDisabledReason();
			boolean multiplayerAllowed = multiplayerDisabledReason == null;
			Tooltip multiplayerTooltip = multiplayerDisabledReason == null ? null : Tooltip.create(multiplayerDisabledReason);
			specs.add(new ButtonSpec(
				Component.translatable("menu.multiplayer"),
				() -> {
					Screen screen = this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
					this.minecraft.gui.setScreen(screen);
				},
				multiplayerAllowed,
				multiplayerTooltip
			));
			specs.add(new ButtonSpec(
				Component.translatable("menu.online"),
				() -> this.minecraft.gui.setScreen(new RealmsMainScreen(this)),
				multiplayerAllowed,
				multiplayerTooltip
			));
		}

		specs.add(new ButtonSpec(
			Component.translatable("menu.options"),
			() -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, false)),
			true,
			null
		));
		specs.add(new ButtonSpec(
			Component.translatable("menu.quit"),
			() -> this.minecraft.stop(),
			true,
			null
		));

		Layout computed = this.computeLayout(specs.size());
		this.layout = computed;

		for (int i = 0; i < specs.size(); i++) {
			ButtonSpec spec = specs.get(i);
			int buttonY = computed.buttonY() + i * (computed.buttonH() + computed.buttonGap());
			BlueButton button = new BlueButton(computed.buttonX(), buttonY, computed.buttonW(), computed.buttonH(), spec.label(), spec.action());
			button.active = spec.active();
			if (spec.tooltip() != null) {
				button.setTooltip(spec.tooltip());
			}
			this.addRenderableWidget(button);
		}

		BlueButton language = new BlueButton(
			computed.bottomX(),
			computed.bottomY(),
			computed.bottomW(),
			computed.bottomH(),
			Component.translatable("gui.mako-visual.language"),
			() -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())),
			true
		);
		this.addRenderableWidget(language);

		BlueButton accessibility = new BlueButton(
			computed.bottomX(),
			computed.bottomY() + computed.bottomH() + 3,
			computed.bottomW(),
			computed.bottomH(),
			Component.translatable("gui.mako-visual.accessibility"),
			() -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)),
			true
		);
		this.addRenderableWidget(accessibility);

		BlueButton credits = new BlueButton(
			computed.infoInnerX(),
			computed.creditsY(),
			computed.infoInnerW(),
			computed.creditsH(),
			Component.translatable("title.credits"),
			() -> this.minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)),
			true
		);
		this.addRenderableWidget(credits);

		this.infoRender = this.computeInfoRender(computed);
	}

	private Layout computeLayout(final int mainButtonCount) {
		int margin = Mth.clamp(Math.round(Math.min(this.width, this.height) * 0.045F), 6, 28);
		int gap = Mth.clamp(Math.round(this.width * 0.02F), 8, 22);
		int availableWidth = Math.max(120, this.width - margin * 2);
		int availableHeight = Math.max(120, this.height - margin * 2);
		boolean stacked = this.width < 340 && this.height >= 340;

		int leftX;
		int leftY;
		int leftW;
		int leftH;
		int infoX;
		int infoY;
		int infoW;
		int infoH;
		if (stacked) {
			leftX = margin;
			leftY = margin;
			leftW = availableWidth;
			leftH = Math.round((availableHeight - gap) * 0.56F);
			infoX = margin;
			infoY = leftY + leftH + gap;
			infoW = availableWidth;
			infoH = this.height - margin - infoY;
		} else {
			leftX = margin;
			leftY = margin;
			leftW = Mth.clamp(Math.round(this.width * 0.32F), 150, 300);
			leftW = Math.min(leftW, availableWidth - gap - 150);
			leftW = Math.max(leftW, 112);
			leftH = availableHeight;
			infoX = leftX + leftW + gap;
			infoY = margin;
			infoW = Math.max(90, this.width - infoX - margin);
			infoH = availableHeight;
		}

		boolean compact = this.height < 300 || this.width < 520 || leftH < 230;
		int padX = leftW < 150 ? 8 : (compact ? 10 : 14);
		int titleX = leftX + padX;
		float titleWidthBase = Math.max(1, this.font.width("mako Visual"));
		float titleScale = Math.max(0.95F, Math.min(compact ? 1.5F : 1.8F, (leftW - padX * 2.0F) / titleWidthBase));
		int titleY = leftY + (compact ? 8 : 13);
		int subtitleY = titleY + Math.round(9.0F * titleScale) + 2;
		int titleBlockH = compact ? 34 : 46;
		int buttonsTop = leftY + (compact ? 5 : 11) + titleBlockH + (compact ? 4 : 8);

		int bottomH = compact ? 16 : 18;
		int bottomGap = 3;
		int bottomY = leftY + leftH - (compact ? 8 : 13) - (bottomH * 2 + bottomGap);
		int buttonsEnd = bottomY - (compact ? 5 : 8);
		int availableForButtons = Math.max(mainButtonCount * 13, buttonsEnd - buttonsTop);
		int buttonGap = availableForButtons < 110 ? 2 : (compact ? 4 : 5);
		int maxButtonH = compact ? 24 : 26;
		int buttonH = Mth.clamp((availableForButtons - buttonGap * (mainButtonCount - 1)) / mainButtonCount, 13, maxButtonH);
		int stackHeight = mainButtonCount * buttonH + (mainButtonCount - 1) * buttonGap;
		int buttonY = buttonsTop + (availableForButtons - stackHeight) / 2;
		int buttonX = leftX + padX;
		int buttonW = Math.max(60, leftW - padX * 2);
		int bottomX = leftX + padX;
		int bottomW = Math.max(60, leftW - padX * 2);

		int infoPad = compact ? 10 : 16;
		int infoInnerX = infoX + infoPad;
		int infoInnerW = Math.max(40, infoW - infoPad * 2);
		int infoHeaderY = infoY + infoPad;
		int infoBodyY = infoHeaderY + 20;
		int creditsH = compact ? 13 : 14;
		int versionY = infoY + infoH - infoPad - 9;
		int creditsY = versionY - 3 - creditsH;
		int infoBodyH = Math.max(12, creditsY - 6 - infoBodyY);

		return new Layout(
			leftX,
			leftY,
			leftW,
			leftH,
			padX,
			titleX,
			titleY,
			subtitleY,
			titleScale,
			buttonX,
			buttonY,
			buttonW,
			buttonH,
			buttonGap,
			bottomX,
			bottomY,
			bottomW,
			bottomH,
			infoX,
			infoY,
			infoW,
			infoH,
			infoPad,
			infoInnerX,
			infoInnerW,
			infoHeaderY,
			infoBodyY,
			infoBodyH,
			creditsY,
			creditsH,
			versionY
		);
	}

	private InfoRender computeInfoRender(final Layout layout) {
		int textX = layout.infoInnerX() + 7;
		int textWidth = Math.max(30, layout.infoInnerW() - 7);
		float scale = INFO_MAX_SCALE;
		List<FormattedCharSequence> lines;

		while (true) {
			int unscaledWidth = Math.max(40, (int)(textWidth / scale));
			lines = this.font.split(Component.literal(INFO_TEXT), unscaledWidth);
			int neededHeight = lines.size() * INFO_LINE_STEP;
			if (neededHeight * scale <= layout.infoBodyH() || scale <= INFO_MIN_SCALE) {
				break;
			}

			scale = Math.max(INFO_MIN_SCALE, scale - 0.05F);
		}

		return new InfoRender(textX, scale, List.copyOf(lines));
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		this.extractPanorama(graphics, partialTick);
		this.extractBlurredBackground(graphics);
		// Deep blue veil over the panorama, with a lighter glow at the top.
		graphics.fillGradient(0, 0, this.width, this.height, 0xBD081527, 0xE8030A16);
		graphics.fillGradient(0, 0, this.width, Math.max(50, this.height / 3), 0x302B7BFF, 0x002B7BFF);
		graphics.fillGradient(0, this.height - Math.max(60, this.height / 3), this.width, this.height, 0x00163C6B, 0x66163C6B);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		Layout current = this.layout;
		InfoRender info = this.infoRender;
		if (current != null && info != null) {
			this.drawPanels(graphics, current, info);
		}

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		if (current != null) {
			String versionString = "Minecraft " + SharedConstants.getCurrentVersion().name()
				+ (this.minecraft.isDemo() ? " Demo" : "")
				+ (Minecraft.checkModStatus().shouldReportAsModified() ? " " + I18n.get("menu.modded") : "")
				+ "  ·  mako Visual " + MakoVisual.version();
			UiPainter.drawLeftFitted(
				graphics,
				this.font,
				versionString,
				current.infoInnerX(),
				current.versionY(),
				current.infoInnerW(),
				UiPainter.TEXT_MUTED,
				false,
				0.62F
			);
		}
	}

	private void drawPanels(final GuiGraphicsExtractor graphics, final Layout layout, final InfoRender info) {
		// ---- Left column: brand and blue button stack ----
		UiPainter.panel(graphics, layout.leftX(), layout.leftY(), layout.leftW(), layout.leftH(), 7, UiPainter.PANEL, UiPainter.BORDER);
		graphics.fillGradient(
			layout.leftX() + 7,
			layout.leftY() + 1,
			layout.leftX() + layout.leftW() - 7,
			layout.leftY() + Math.min(46, layout.leftH() / 4),
			0x334DA6FF,
			0x004DA6FF
		);
		UiPainter.drawScaledText(graphics, this.font, "mako Visual", layout.titleX(), layout.titleY(), layout.titleScale(), UiPainter.TEXT, true);
		UiPainter.drawScaledText(graphics, this.font, "mako Launcher", layout.titleX(), layout.subtitleY(), 0.8F, UiPainter.ACCENT_BRIGHT, false);
		int accentWidth = Math.min(42, Math.max(20, layout.leftW() - layout.padX() * 2));
		graphics.fill(layout.titleX(), layout.subtitleY() + 9, layout.titleX() + accentWidth, layout.subtitleY() + 10, UiPainter.ACCENT);

		// ---- Right column: mako Launcher information block ----
		UiPainter.panel(graphics, layout.infoX(), layout.infoY(), layout.infoW(), layout.infoH(), 7, UiPainter.PANEL_DEEP, UiPainter.BORDER_SOFT);
		graphics.fillGradient(
			layout.infoX() + 7,
			layout.infoY() + 1,
			layout.infoX() + layout.infoW() - 7,
			layout.infoY() + Math.min(40, layout.infoH() / 4),
			0x264DA6FF,
			0x004DA6FF
		);

		int headerX = layout.infoInnerX();
		int headerY = layout.infoHeaderY();
		UiPainter.roundedFill(graphics, headerX, headerY + 1, 3, 8, 1, UiPainter.ACCENT_BRIGHT);
		UiPainter.drawLeftFitted(graphics, this.font, "mako Launcher", headerX + 7, headerY + 1, layout.infoInnerW() - 7, UiPainter.ACCENT_BRIGHT, true, 0.72F);
		UiPainter.divider(graphics, layout.infoInnerX(), layout.infoInnerX() + layout.infoInnerW(), headerY + 13, 0x662B5B9E);

		// Decorative quote bar next to the information text.
		int quoteHeight = Math.min(layout.infoBodyH() / 2, Math.round(info.lines().size() * INFO_LINE_STEP * info.scale() * 0.55F));
		UiPainter.roundedFill(graphics, layout.infoInnerX(), layout.infoBodyY(), 2, Math.max(10, quoteHeight), 1, UiPainter.ACCENT);

		int bodyBottom = layout.infoBodyY() + layout.infoBodyH();
		graphics.enableScissor(layout.infoInnerX(), layout.infoBodyY(), layout.infoInnerX() + layout.infoInnerW(), bodyBottom);
		graphics.pose().pushMatrix();
		graphics.pose().translate(info.textX(), layout.infoBodyY());
		graphics.pose().scale(info.scale(), info.scale());
		int textY = 0;
		for (FormattedCharSequence line : info.lines()) {
			graphics.text(this.font, line, 0, textY, UiPainter.TEXT, false);
			textY += INFO_LINE_STEP;
		}
		graphics.pose().popMatrix();
		graphics.disableScissor();
	}

	private @Nullable Component getMultiplayerDisabledReason() {
		if (this.minecraft.allowsMultiplayer()) {
			return null;
		} else if (this.minecraft.isNameBanned()) {
			return Component.translatable("title.multiplayer.disabled.banned.name");
		} else {
			BanDetails multiplayerBan = this.minecraft.multiplayerBan();
			if (multiplayerBan != null) {
				return multiplayerBan.expires() != null
					? Component.translatable("title.multiplayer.disabled.banned.temporary")
					: Component.translatable("title.multiplayer.disabled.banned.permanent");
			}
			return Component.translatable("title.multiplayer.disabled");
		}
	}

	private boolean checkDemoWorldPresence() {
		try (LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(DEMO_LEVEL_ID)) {
			return access.hasWorldData();
		} catch (IOException exception) {
			SystemToast.onWorldAccessFailure(this.minecraft, DEMO_LEVEL_ID);
			LOGGER.warn("mako Visual: не удалось проверить демо-мир {}", DEMO_LEVEL_ID, exception);
			return false;
		}
	}

	private void confirmResetDemo() {
		try (LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(DEMO_LEVEL_ID)) {
			if (!access.hasWorldData()) {
				return;
			}
		} catch (IOException exception) {
			SystemToast.onWorldAccessFailure(this.minecraft, DEMO_LEVEL_ID);
			LOGGER.warn("mako Visual: не удалось открыть демо-мир {}", DEMO_LEVEL_ID, exception);
			return;
		}

		this.minecraft.gui.setScreen(new ConfirmScreen(
			this::confirmDemoDeletion,
			Component.translatable("selectWorld.deleteQuestion"),
			Component.translatable("selectWorld.deleteWarning", MinecraftServer.DEMO_SETTINGS.levelName()),
			Component.translatable("selectWorld.deleteButton"),
			CommonComponents.GUI_CANCEL
		));
	}

	private void confirmDemoDeletion(final boolean result) {
		if (result) {
			try (LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(DEMO_LEVEL_ID)) {
				access.deleteLevel();
			} catch (IOException exception) {
				SystemToast.onWorldDeleteFailure(this.minecraft, DEMO_LEVEL_ID);
				LOGGER.warn("mako Visual: не удалось удалить демо-мир {}", DEMO_LEVEL_ID, exception);
			}
		}

		this.minecraft.gui.setScreen(this);
	}

	private record ButtonSpec(Component label, Runnable action, boolean active, @Nullable Tooltip tooltip) {
	}

	private record InfoRender(int textX, float scale, List<FormattedCharSequence> lines) {
	}

	private record Layout(
		int leftX,
		int leftY,
		int leftW,
		int leftH,
		int padX,
		int titleX,
		int titleY,
		int subtitleY,
		float titleScale,
		int buttonX,
		int buttonY,
		int buttonW,
		int buttonH,
		int buttonGap,
		int bottomX,
		int bottomY,
		int bottomW,
		int bottomH,
		int infoX,
		int infoY,
		int infoW,
		int infoH,
		int infoPad,
		int infoInnerX,
		int infoInnerW,
		int infoHeaderY,
		int infoBodyY,
		int infoBodyH,
		int creditsY,
		int creditsH,
		int versionY
	) {
	}
}
