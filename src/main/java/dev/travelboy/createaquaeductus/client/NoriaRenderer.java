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

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The noria wheel: spokes, a double rim and slanted bamboo pots, turning about the hub's axle the way the river pushes it. */
public class NoriaRenderer implements BlockEntityRenderer<NoriaBlockEntity> {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int SPOKES = 8;
	private static final int POTS = 16;
	private static final int RIM_PIECES = 24;

	public NoriaRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(NoriaBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		TextureAtlasSprite wood = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite plank = Draw.sprite("minecraft:block/spruce_planks");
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
		TextureAtlasSprite falling = Draw.flowing(fluid);
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		TextureAtlasSprite cane = Draw.sprite("minecraft:block/bamboo_block");
		TextureAtlasSprite node = Draw.sprite("minecraft:block/bamboo_block_top");
		TextureAtlasSprite inner = Draw.sprite("minecraft:block/stripped_bamboo_block");
		float wheel = be.renderAngle(partial);
		int w = be.wheelSign();
		// which way along the axle (local z) the pots lean and pour: towards the outlet
		float side = be.outletSide() != 0 ? be.outletSide() : 1;
		// world up, seen from the turning wheel
		double wr = Math.toRadians(wheel);
		Vector3f up = new Vector3f((float) Math.sin(wr), (float) Math.cos(wr), 0);
		for (int i = 0; i < POTS; i++) {
			float at = i * 360f / POTS + 7.5f;
			double ar = Math.toRadians(at);
			Vector3f radial = new Vector3f((float) Math.cos(ar), (float) Math.sin(ar), 0);
			Vector3f tangent = new Vector3f(-radial.y * w, radial.x * w, 0); // the way this pot is moving
			// A bamboo tube lashed to the rim at a slant, like the pots of a Chinese noria: its mouth leads the way it moves,
			// leans in towards the axle and out to the outlet's side. It fills as it sweeps through the river, climbs mouth
			// up, and at the top its mouth tips down and sideways, so the water pours out beside the wheel.
			Vector3f mouth = new Vector3f(tangent).mul(POT_LEAD).sub(new Vector3f(radial).mul(POT_IN)).mul(POT_FLAT)
				.add(0, 0, side * POT_SIDE).normalize();
			ms.pushPose();
			ms.translate(radial.x * (r + 0.12f), radial.y * (r + 0.12f), side * 0.12f);
			ms.mulPose(new Quaternionf().rotationTo(0, 1, 0, mouth.x, mouth.y, mouth.z));
			tube(ms, vc, cane, node, inner, light);
			// how far round from the bottom of the turn this pot has come, the way the wheel turns
			float a = ((at + wheel) % 360f + 360f) % 360f; // 270 = bottom, 90 = top
			float travelled = (((a - 270f) * w) % 360f + 360f) % 360f;
			float upright = mouth.dot(up);
			if (water != null && travelled > 15f && travelled < 200f && upright > 0.2f)
				Draw.surface(ms, water, still, -0.11f, -0.11f, 0.11f, 0.11f, 0.2f + 0.15f * Math.min(1, upright), tint, light);
			ms.popPose();
			// tipping at the top: a stream from its mouth, falling straight down
			if (water != null && travelled > 130f && travelled < 230f && upright < 0.3f) {
				float mx = radial.x * (r + 0.12f) + mouth.x * TUBE_LEN, my = radial.y * (r + 0.12f) + mouth.y * TUBE_LEN,
					mz = side * 0.12f + mouth.z * TUBE_LEN;
				ms.pushPose();
				ms.translate(mx, my, mz);
				ms.mulPose(new Quaternionf().rotationTo(0, 1, 0, -up.x, -up.y, -up.z));
				Draw.box(ms, water, falling, -0.06f, 0, -0.06f, 0.06f, 0.7f, 0.06f, tint, light);
				ms.popPose();
			}
			// fresh out of the river, the lower pots still run with water
			if (water != null && travelled > 5f && travelled < 60f) {
				ms.pushPose();
				ms.translate(radial.x * (r + 0.12f), radial.y * (r + 0.12f), side * 0.12f);
				ms.mulPose(new Quaternionf().rotationTo(0, 1, 0, -up.x, -up.y, -up.z));
				Draw.box(ms, water, falling, -0.02f, 0.1f, -0.02f, 0.02f, 0.5f, 0.02f, tint, light);
				ms.popPose();
			}
		}
		ms.popPose();

		// the water from the top pots running into the aqueduct or tank beside the wheel
		if (water != null && be.outletSide() != 0) {
			ms.pushPose();
			ms.translate(0.5, 0.5, 0.5);
			if (be.axis() == Direction.Axis.X)
				ms.mulPose(Axis.YP.rotationDegrees(90));
			float dir = be.outletSide();
			float z0 = dir > 0 ? 0.25f : -0.75f, z1 = dir > 0 ? 0.75f : -0.25f;
			Draw.box(ms, water, falling, -0.12f, NoriaBlock.RADIUS - 0.15f, z0, 0.12f, NoriaBlock.RADIUS + 0.12f, z1, tint, light);
			ms.popPose();
		}
	}

	private static final float POT_LEAD = 0.87f, POT_IN = 0.5f, POT_FLAT = 0.82f, POT_SIDE = 0.57f;

	/** A bamboo tube along local +Y, 0.84 long: closed at the bottom by a node, open at the top so the water inside shows. */
	private static void tube(PoseStack ms, VertexConsumer vc, TextureAtlasSprite cane, TextureAtlasSprite node, TextureAtlasSprite inner,
			int light) {
		float h = TUBE_HALF;
		Draw.vessel(ms, vc, cane, -h, -TUBE_LEN, -h, h, TUBE_LEN, h, false, WHITE, light);
		Draw.box(ms, vc, node, -h - 0.005f, -TUBE_LEN, -h - 0.005f, h + 0.005f, -TUBE_LEN + 0.05f, h + 0.005f, WHITE, light);
		// a node part way up, and two rings of binding cord where it is lashed to the rim
		Draw.vessel(ms, vc, node, -h - 0.008f, 0.02f, -h - 0.008f, h + 0.008f, 0.05f, h + 0.008f, false, WHITE, light);
		for (float y : new float[] { -0.24f, -0.06f })
			Draw.vessel(ms, vc, inner, -h - 0.015f, y, -h - 0.015f, h + 0.015f, y + 0.05f, h + 0.015f, false, WHITE, light);
	}

	private static final float TUBE_HALF = 0.13f, TUBE_LEN = 0.42f;

	@Override
	public boolean shouldRenderOffScreen(NoriaBlockEntity be) {
		return true;
	}

	@Override
	public AABB getRenderBoundingBox(NoriaBlockEntity be) {
		return new AABB(be.getBlockPos()).inflate(NoriaBlock.RADIUS + 1);
	}
}
