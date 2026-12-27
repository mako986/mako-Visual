package ru.mako.visual.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;
import ru.mako.visual.module.Module;
import ru.mako.visual.module.ModuleCategory;
import ru.mako.visual.module.ModuleManager;
import ru.mako.visual.module.setting.BooleanSetting;
import ru.mako.visual.module.setting.EnumSetting;
import ru.mako.visual.module.setting.NumberSetting;

/**
 * Custom first-person swing animation. ItemInHandRendererMixin applies the pose
 * instead of the vanilla item swing transform while this module is enabled.
 * Other item rendering paths (maps, bows, food, shields, ...) are not touched.
 */
public final class SwingAnimationModule extends Module {
	private final EnumSetting<SwingStyle> style = this.addSetting(
		new EnumSetting<>("style", "Стиль", SwingStyle.SLASH, SwingStyle.class, SwingStyle::label)
	);
	private final NumberSetting speed = this.addSetting(new NumberSetting("speed", "Скорость", 1.4, 0.5, 3.0, 0.05));
	private final NumberSetting scale = this.addSetting(new NumberSetting("scale", "Масштаб", 1.0, 0.5, 2.0, 0.05));
	private final NumberSetting offsetX = this.addSetting(new NumberSetting("offsetX", "Смещение X", 0.0, -0.5, 0.5, 0.01));
	private final NumberSetting offsetY = this.addSetting(new NumberSetting("offsetY", "Смещение Y", 0.0, -0.5, 0.5, 0.01));
	private final NumberSetting offsetZ = this.addSetting(new NumberSetting("offsetZ", "Смещение Z", 0.0, -0.5, 0.5, 0.01));
	private final BooleanSetting keepBaseBob = this.addSetting(
		new BooleanSetting("keepBaseBob", "Сохранять базовое покачивание", true)
	);

	public SwingAnimationModule() {
		super("swing animation", "SwingAnimation", "Кастомная анимация взмаха рукой/предметом от первого лица: стиль, скорость, масштаб, смещение и базовое покачивание.", ModuleCategory.VISUALS);
	}

	public static @Nullable SwingAnimationModule find() {
		for (Module module : ModuleManager.get().modules()) {
			if (module instanceof SwingAnimationModule swingAnimation) {
				return swingAnimation;
			}
		}

		return null;
	}

	public boolean keepBaseBob() {
		return this.keepBaseBob.value();
	}

	/**
	 * Vanilla item attack transform, applied when keepBaseBob is enabled.
	 */
	public void applyBaseBob(final PoseStack poseStack, final HumanoidArm arm, final float attackAnim) {
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		float first = Mth.sin(attackAnim * attackAnim * (float)Math.PI);
		poseStack.mulPose(Axis.YP.rotationDegrees(side * (45.0F + first * -20.0F)));
		float second = Mth.sin(Mth.sqrt(attackAnim) * (float)Math.PI);
		poseStack.mulPose(Axis.ZP.rotationDegrees(side * second * -20.0F));
		poseStack.mulPose(Axis.XP.rotationDegrees(second * -80.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
	}

	/**
	 * Applies the configured transform around the vanilla first-person item pose.
	 * The progress is remapped so 0 and 1 always produce an identity transform.
	 */
	public void applyCustomPose(final PoseStack poseStack, final HumanoidArm arm, final float progress) {
		float clamped = Math.clamp(progress, 0.0F, 1.0F);
		if (clamped <= 0.0F) {
			return;
		}

		float remapped = (float)(1.0 - Math.pow(1.0 - clamped, this.speed.value()));
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		float wave = Mth.sin(remapped * Math.PI);
		float doubleWave = Mth.sin(remapped * Math.PI * 2.0);
		if (Math.abs(wave) < 1.0E-5F) {
			return;
		}

		switch (this.style.value()) {
			case SLASH -> {
				poseStack.translate(side * 0.20F * wave, 0.12F * wave, -0.28F * wave);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * 42.0F * wave));
				poseStack.mulPose(Axis.ZP.rotationDegrees(-side * 30.0F * wave));
				poseStack.mulPose(Axis.XP.rotationDegrees(26.0F * wave));
			}
			case STAB -> {
				poseStack.translate(-side * 0.04F * wave, 0.02F * wave, -0.55F * wave);
				poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F * wave));
				poseStack.mulPose(Axis.YP.rotationDegrees(-side * 10.0F * wave));
			}
			case PUNCH -> {
				poseStack.translate(-side * 0.10F * wave, -0.10F * wave, -0.34F * wave);
				poseStack.mulPose(Axis.XP.rotationDegrees(24.0F * wave));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * 12.0F * wave));
			}
			case SPIN -> {
				poseStack.translate(0.0F, 0.08F * wave, -0.20F * wave);
				poseStack.mulPose(Axis.YP.rotationDegrees(side * 140.0F * wave));
				poseStack.mulPose(Axis.ZP.rotationDegrees(side * -35.0F * doubleWave));
			}
		}

		poseStack.translate(
			this.offsetX.value().floatValue() * wave,
			this.offsetY.value().floatValue() * wave,
			this.offsetZ.value().floatValue() * wave
		);

		float scaleFactor = 1.0F + (this.scale.value().floatValue() - 1.0F) * wave;
		if (Math.abs(scaleFactor - 1.0F) > 1.0E-4F) {
			poseStack.scale(scaleFactor, scaleFactor, scaleFactor);
		}
	}

	public enum SwingStyle {
		SLASH("Росчерк"),
		STAB("Укол"),
		PUNCH("Удар"),
		SPIN("Вращение");

		private final String label;

		SwingStyle(final String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}
}
