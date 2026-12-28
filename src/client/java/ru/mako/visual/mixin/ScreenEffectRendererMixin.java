package ru.mako.visual.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.mako.visual.module.impl.FireModule;

/**
 * Replaces the vanilla first-person fire overlay while Fire is enabled. The
 * overlay is drawn as a thin strip flush with the bottom edge of the screen so
 * the center and crosshair stay clear. When Fire is disabled, the vanilla
 * submitFire path runs unchanged.
 *
 * <p>Mapping note: ScreenEffectRenderer#submitFire(PoseStack,
 * SubmitNodeCollector, TextureAtlasSprite), RenderTypes#fireScreenEffect and
 * SubmitNodeCollector#submitCustomGeometry are confirmed against the
 * Minecraft 26.2 client sources.</p>
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	private static final int MAKO_VISUAL$FIRE_COLOR = -436207617;
	private static final float MAKO_VISUAL$STRIP_HEIGHT = 0.1F;

	@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
	private static void makoVisual$smallFireOverlay(
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final TextureAtlasSprite sprite,
		final CallbackInfo callbackInfo
	) {
		if (!FireModule.isActive()) {
			return;
		}

		submitNodeCollector.submitCustomGeometry(
			poseStack,
			RenderTypes.fireScreenEffect(sprite.atlasLocation()),
			(basePose, builder) -> {
				Matrix4f pose = new Matrix4f();
				pose.set(basePose.pose());
				buildStripQuad(sprite, builder, pose, -1.0F, 0.0F);
				buildStripQuad(sprite, builder, pose, 0.0F, 1.0F);
			}
		);
		callbackInfo.cancel();
	}

	private static void buildStripQuad(
		final TextureAtlasSprite sprite,
		final VertexConsumer builder,
		final Matrix4f pose,
		final float x0,
		final float x1
	) {
		float y0 = -1.0F;
		float y1 = -1.0F + MAKO_VISUAL$STRIP_HEIGHT;
		float z = -0.5F;
		float uLeft = sprite.getU1();
		float uRight = sprite.getU0();
		float vBottom = sprite.getV1();
		float vTop = sprite.getV0();
		builder.addVertex(pose, x0, y0, z).setUv(uLeft, vBottom).setColor(MAKO_VISUAL$FIRE_COLOR);
		builder.addVertex(pose, x1, y0, z).setUv(uRight, vBottom).setColor(MAKO_VISUAL$FIRE_COLOR);
		builder.addVertex(pose, x1, y1, z).setUv(uRight, vTop).setColor(MAKO_VISUAL$FIRE_COLOR);
		builder.addVertex(pose, x0, y1, z).setUv(uLeft, vTop).setColor(MAKO_VISUAL$FIRE_COLOR);
	}
}
