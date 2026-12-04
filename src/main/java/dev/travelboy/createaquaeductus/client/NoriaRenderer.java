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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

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
		boolean turning = be.isTurning();
		FluidStack fluid = be.shownFluid();
		VertexConsumer water = turning ? buffers.getBuffer(Sheets.translucentCullBlockSheet()) : null;
		TextureAtlasSprite still = Draw.still(fluid);
		TextureAtlasSprite dripping = Draw.flowing(fluid);
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		float wheel = be.renderAngle(partial);
		for (int i = 0; i < POTS; i++) {
			float at = i * 360f / POTS + 7.5f;
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(at));
			ms.translate(r + 0.05f, 0, 0);
			// keep each pot hanging upright: undo the wheel's turn for the pot itself
			ms.mulPose(Axis.ZP.rotationDegrees(-at - wheel));
			Draw.vessel(ms, vc, pot, -0.15f, -0.22f, -0.15f, 0.15f, 0.12f, 0.15f, true, WHITE, light);
			// The wheel turns anticlockwise here, so pots rise on the +x side. They scoop water at the bottom of the turn and
			// carry it up until they tip it out at the top, where the pour below takes over.
			if (water != null) {
				float a = ((at + wheel) % 360f + 360f) % 360f;
				if (a > 285f || a < 80f)
					Draw.surface(ms, water, still, -0.13f, -0.13f, 0.13f, 0.13f, 0.08f, tint, light);
				// fresh out of the river, the lower pots still run with water
				if (a > 285f || a < 40f)
					Draw.box(ms, water, dripping, 0.06f, -0.7f, -0.02f, 0.1f, -0.22f, 0.02f, tint, light);
			}
			ms.popPose();
		}
		ms.popPose();

		// the stream from the top pots into the channel or tank beside the wheel
		if (water != null) {
			ms.pushPose();
			ms.translate(0.5, 0.5, 0.5);
			if (be.axis() == Direction.Axis.X)
				ms.mulPose(Axis.YP.rotationDegrees(90));
			TextureAtlasSprite flow = Draw.flowing(fluid);
			BlockPos hub = be.getBlockPos();
			for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
				Direction side = Direction.fromAxisAndDirection(be.axis(), ad);
				if (be.getLevel() == null || be.getLevel().getBlockEntity(hub.above(NoriaBlock.RADIUS).relative(side)) == null)
					continue;
				float dir = ad == Direction.AxisDirection.POSITIVE ? 1 : -1;
				// a spout of water leaving the pot at the top of the turn and falling sideways into the outlet
				float z0 = dir > 0 ? 0.05f : -0.75f, z1 = dir > 0 ? 0.75f : -0.05f;
				Draw.box(ms, water, flow, -0.12f, NoriaBlock.RADIUS + 0.02f, z0, 0.12f, NoriaBlock.RADIUS + 0.28f, z1, tint, light);
				break;
			}
			ms.popPose();
		}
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
