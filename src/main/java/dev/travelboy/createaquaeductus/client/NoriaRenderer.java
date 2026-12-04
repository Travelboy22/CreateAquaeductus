package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.travelboy.createaquaeductus.noria.NoriaBlock;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** The noria wheel: spokes, a double rim and clay pots, turning about the hub's axle. */
public class NoriaRenderer implements BlockEntityRenderer<NoriaBlockEntity> {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int SPOKES = 8;
	private static final int POTS = 12;
	private static final int RIM_PIECES = 24;

	public NoriaRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(NoriaBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		TextureAtlasSprite wood = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite plank = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite pot = Draw.sprite("minecraft:block/terracotta");
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		float r = NoriaBlock.RADIUS + 0.35f;

		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		// local frame: the axle runs along z, the wheel turns in the x/y plane
		if (be.axis() == Direction.Axis.X)
			ms.mulPose(Axis.YP.rotationDegrees(90));
		ms.mulPose(Axis.ZP.rotationDegrees(be.renderAngle(partial)));

		Draw.bar(ms, vc, wood, 0.22f, 0.22f, -0.5f, 0.5f, WHITE, light);
		for (int i = 0; i < SPOKES; i++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(i * 360f / SPOKES));
			for (float side : new float[] { -0.3f, 0.3f })
				Draw.box(ms, vc, wood, 0.15f, -0.06f, side - 0.06f, r, 0.06f, side + 0.06f, WHITE, light);
			ms.popPose();
		}
		float chord = (float) (2 * r * Math.sin(Math.PI / RIM_PIECES)) / 2f + 0.02f;
		for (int i = 0; i < RIM_PIECES; i++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(i * 360f / RIM_PIECES));
			for (float side : new float[] { -0.3f, 0.3f })
				Draw.box(ms, vc, plank, r - 0.08f, -chord, side - 0.07f, r + 0.08f, chord, side + 0.07f, WHITE, light);
			ms.popPose();
		}
		for (int i = 0; i < POTS; i++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(i * 360f / POTS + 7.5f));
			ms.translate(r + 0.05f, 0, 0);
			// keep each pot hanging upright: undo the wheel's turn for the pot itself
			ms.mulPose(Axis.ZP.rotationDegrees(-(i * 360f / POTS + 7.5f) - be.renderAngle(partial)));
			Draw.box(ms, vc, pot, -0.15f, -0.22f, -0.15f, 0.15f, 0.12f, 0.15f, WHITE, light);
			ms.popPose();
		}
		ms.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(NoriaBlockEntity be) {
		return true;
	}

	@Override
	public AABB getRenderBoundingBox(NoriaBlockEntity be) {
		return new AABB(be.getBlockPos()).inflate(NoriaBlock.RADIUS + 1);
	}
}
