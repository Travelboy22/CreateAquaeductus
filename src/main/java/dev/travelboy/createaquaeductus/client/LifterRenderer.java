package dev.travelboy.createaquaeductus.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.lifter.LifterKind;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Draws the moving parts of a lifter along its whole body: the screw's blades, the chain pump's paddles, the bucket
 * chain's buckets, the drive shafts, and the water spilling out of the head.
 */
public class LifterRenderer implements BlockEntityRenderer<LifterHeadBlockEntity> {
	private static final int WHITE = 0xFFFFFFFF;
	private static final float SQRT2 = (float) Math.sqrt(2);

	public LifterRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(LifterHeadBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		if (be.getLevel() == null)
			return;
		BlockState state = be.getBlockState();
		LifterKind kind = be.kind();
		Direction facing = be.facing();

		// drive shafts
		VertexConsumer solid = buffers.getBuffer(RenderType.solid());
		for (Direction d : Direction.values())
			if (kind.hasShaftTowards(facing, d)) {
				SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, d);
				KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light).renderInto(ms, solid);
			}

		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		float degrees = time * be.getSpeed() * 0.3f;
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		List<BlockPos> body = be.body();

		switch (kind) {
			case ARCHIMEDES_SCREW -> renderScrew(be, ms, vc, buffers, facing, body, degrees % 360f, be.getSpeed());
			// the chains always run the lifting way, whichever way the shaft turns
			case CHAIN_PUMP -> renderChainPump(be, ms, vc, buffers, facing, body, Math.abs(degrees));
			case BUCKET_CHAIN -> renderBucketChain(be, ms, vc, buffers, facing, body, Math.abs(degrees));
		}

		if (be.isPouring() && !be.shownFluid().isEmpty())
			renderPour(be, ms, buffers, facing, light);
	}

	private static int lightAt(LifterHeadBlockEntity be, BlockPos pos) {
		return LevelRenderer.getLightColor(be.getLevel(), pos);
	}

	/** Rotate so that +Z points from the head down the body: yaw towards the back, then pitch down by {@code pitch}. */
	private static void alongBody(PoseStack ms, Direction facing, float pitchDegrees) {
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		ms.mulPose(Axis.XP.rotationDegrees(pitchDegrees));
	}

	/** Whether the machine is carrying water right now, so the water along its body should be drawn. */
	private static boolean carrying(LifterHeadBlockEntity be) {
		return !be.shownFluid().isEmpty() && be.status() == LifterHeadBlockEntity.Status.WORKING;
	}

	private void renderScrew(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers, Direction facing,
			List<BlockPos> body, float degrees, float speed) {
		TextureAtlasSprite wood = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite blade = Draw.sprite("minecraft:block/spruce_planks");
		int n = body.size();
		float length = (n + 0.5f) * SQRT2;
		int light = lightAt(be, body.isEmpty() ? be.getBlockPos() : body.get(n / 2));
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		alongBody(ms, facing, 45);
		// Create turns the shaft by `degrees` about the positive end of its axis. The screw's own axis (+Z here) points
		// back down the body, so it is the shaft's axis reversed when the head faces a positive direction.
		float spin = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? -degrees : degrees;
		// A flight at angle hand * z * 360 turning by +spin moves towards the head (up) when hand has the sign of the
		// spin's rate, so the flights are wound to suit the shaft's direction and the screw always lifts.
		float hand = (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? -speed : speed) < 0 ? -1f : 1f;
		if (carrying(be)) {
			// Each turn of a flight traps a pocket of water at the bottom of the tube, resting on the flight below it. The
			// pockets don't turn with the screw: they slide up the tube as the flights wind past, half a block per half turn.
			FluidStack fluid = be.shownFluid();
			VertexConsumer water = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			TextureAtlasSprite still = Draw.still(fluid);
			int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
			// where a flight crosses the bottom of the tube (angle -90): hand * z * 360 + spin = -90 (mod 180)
			float first = (-90f - spin) / (360f * hand);
			first = ((first % 0.5f) + 0.5f) % 0.5f;
			for (float z = first; z < length; z += 0.5f)
				if (z > 0.55f)
					// The trough's floor is at -0.375 and its walls stand 0.375 either side of the axis, 0.31 high. Each pocket
					// is filled brim-full, a little proud of the walls, so it shows over them from the side as it rides up.
					Draw.pocket(ms, water, still, 0.37f, -0.37f, z - 0.02f, 0.345f, 1f, z - 0.48f, tint, light);
		}
		ms.mulPose(Axis.ZP.rotationDegrees(spin));
		Draw.bar(ms, vc, wood, 0.1f, 0.1f, -0.35f, length, WHITE, light);
		// two flights, one turn per block of length: thin smooth helical plates, like the boards of a real screw
		PoseStack.Pose pose = ms.last();
		float r0 = 0.09f, r1 = 0.44f, half = 0.018f;
		int perBlock = 32;
		int steps = (int) (length * perBlock);
		for (int flight = 0; flight < 2; flight++)
			for (int i = 0; i < steps; i++) {
				float za = i / (float) perBlock, zb = (i + 1) / (float) perBlock;
				double a = Math.toRadians(hand * za * 360f + flight * 180f), b = Math.toRadians(hand * zb * 360f + flight * 180f);
				float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
				for (int face = -1; face <= 1; face += 2) {
					float d = face * half;
					Draw.both(pose, vc, blade, r0 * ca, r0 * sa, za + d, r1 * ca, r1 * sa, za + d, r1 * cb, r1 * sb, zb + d, r0 * cb,
						r0 * sb, zb + d, 0, 0, face, 0.4f, 0.1f, WHITE, light);
				}
				// the plate's outer edge
				Draw.both(pose, vc, blade, r1 * ca, r1 * sa, za - half, r1 * ca, r1 * sa, za + half, r1 * cb, r1 * sb, zb + half, r1 * cb,
					r1 * sb, zb - half, ca, sa, 0, 0.05f, 0.1f, WHITE, light);
			}
		ms.popPose();
	}

	private void renderChainPump(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers, Direction facing,
			List<BlockPos> body, float degrees) {
		TextureAtlasSprite board = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite chain = Draw.sprite("minecraft:block/stripped_dark_oak_log");
		TextureAtlasSprite hub = Draw.sprite("minecraft:block/stripped_spruce_log");
		int n = body.size();
		int light = lightAt(be, body.isEmpty() ? be.getBlockPos() : body.get(n / 2));
		float pitch = (float) Math.toDegrees(Math.atan(0.5));
		float length = n * (float) Math.sqrt(5) / 2f;
		float sprocketR = 0.3f;
		float travel = (float) Math.toRadians(degrees) * sprocketR;
		float spacing = 0.5f;
		float phase = ((travel % spacing) + spacing) % spacing;

		// sprocket at the head, turning about the cross axis
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		ms.pushPose();
		ms.mulPose(Axis.XP.rotationDegrees(-degrees));
		for (int k = 0; k < 4; k++) {
			ms.mulPose(Axis.XP.rotationDegrees(45));
			Draw.box(ms, vc, hub, -0.2f, -0.05f, -sprocketR, 0.2f, 0.05f, sprocketR, WHITE, light);
		}
		ms.popPose();
		ms.popPose();

		// the trough line starts at the back face of the head, half a block up, and falls 1 in 2
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		alongBody(ms, facing, pitch);
		ms.translate(0, 0, 0.5f);
		// each paddle on the carrying run drags a pocket of water up the trough in front of it
		if (carrying(be)) {
			FluidStack fluid = be.shownFluid();
			VertexConsumer water = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			TextureAtlasSprite still = Draw.still(fluid);
			int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
			for (float z = spacing - phase; z < length; z += spacing)
				if (z > 0.1f)
					Draw.pocket(ms, water, still, 0.34f, 0.24f, z - 0.035f, 0.24f, 0.5f, z - spacing + 0.04f, tint, light);
		}
		// The trough's stepped floor lies about 0.22 above this line, with walls about 0.33 high on it. The carrying run drags
		// its paddles up along that floor (towards -z); the return run comes back down above the walls.
		for (int run = 0; run < 2; run++) {
			float lift = run == 0 ? 0.38f : 0.85f;
			Draw.box(ms, vc, chain, -0.04f, lift - 0.02f, -0.5f, 0.04f, lift + 0.02f, length, WHITE, light);
			for (float z = (run == 0 ? spacing - phase : phase); z < length; z += spacing) {
				float zz = z;
				if (zz < -0.4f)
					continue;
				Draw.box(ms, vc, board, -0.34f, lift - (run == 0 ? 0.14f : 0.1f), zz - 0.03f, 0.34f, lift + (run == 0 ? 0.14f : 0.1f),
					zz + 0.03f, WHITE, light);
			}
		}
		ms.popPose();
	}

	private void renderBucketChain(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers,
			Direction facing, List<BlockPos> body, float degrees) {
		TextureAtlasSprite rope = Draw.sprite("minecraft:block/chain");
		TextureAtlasSprite drum = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite bucketSide = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite hoop = Draw.sprite("minecraft:block/iron_block");
		int n = body.size();
		int light = lightAt(be, be.getBlockPos());
		float drumR = 0.32f;
		float travel = (float) Math.toRadians(degrees) * drumR;
		float spacing = 1f;
		float phase = ((travel % spacing) + spacing) % spacing;
		boolean full = !be.shownFluid().isEmpty() && be.status() == LifterHeadBlockEntity.Status.WORKING;

		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		// now +z = back, -z = front (towards the outlet). Drum about the x axis.
		ms.pushPose();
		ms.mulPose(Axis.XP.rotationDegrees(degrees));
		for (int k = 0; k < 4; k++) {
			ms.mulPose(Axis.XP.rotationDegrees(45));
			Draw.box(ms, vc, drum, -0.3f, -0.08f, -drumR, 0.3f, 0.08f, drumR, WHITE, light);
		}
		ms.popPose();

		float bottom = -(n + 0.2f);
		// chains: front run going up, back run going down
		for (int side = 0; side < 2; side++) {
			float z = side == 0 ? -drumR : drumR;
			for (float x : new float[] { -0.22f, 0.22f })
				Draw.box(ms, vc, rope, x - 0.02f, bottom, z - 0.02f, x + 0.02f, 0, z + 0.02f, WHITE, light);
		}
		VertexConsumer water = full ? buffers.getBuffer(Sheets.translucentCullBlockSheet()) : null;
		FluidStack fluid = be.shownFluid();
		for (float y = -(spacing - phase); y > bottom; y -= spacing) {
			// rising, full buckets in front
			bucket(ms, vc, bucketSide, hoop, 0, y, -drumR - 0.18f, light);
			if (water != null) {
				int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
				Draw.surface(ms, water, Draw.still(fluid), -0.16f, -drumR - 0.34f, 0.16f, -drumR - 0.02f, y + 0.1f, tint, light);
				// a dribble from the bucket's seams
				Draw.box(ms, water, Draw.flowing(fluid), 0.08f, y - 0.6f, -drumR - 0.2f, 0.11f, y - 0.14f, -drumR - 0.17f, tint, light);
			}
		}
		for (float y = -phase; y > bottom; y -= spacing)
			bucket(ms, vc, bucketSide, hoop, 0, y, drumR + 0.18f, light);
		ms.popPose();
	}

	private static void bucket(PoseStack ms, VertexConsumer vc, TextureAtlasSprite side, TextureAtlasSprite hoop, float x, float y,
			float z, int light) {
		// open at the top, so the water inside shows
		Draw.vessel(ms, vc, side, x - 0.18f, y - 0.14f, z - 0.17f, x + 0.18f, y + 0.12f, z + 0.17f, true, WHITE, light);
		Draw.vessel(ms, vc, hoop, x - 0.19f, y + 0.02f, z - 0.18f, x + 0.19f, y + 0.06f, z + 0.18f, false, WHITE, light);
	}

	private void renderPour(LifterHeadBlockEntity be, PoseStack ms, MultiBufferSource buffers, Direction facing, int light) {
		FluidStack fluid = be.shownFluid();
		VertexConsumer vc = buffers.getBuffer(Sheets.translucentCullBlockSheet());
		TextureAtlasSprite flow = Draw.flowing(fluid);
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		// a sheet of water leaving the front spout (front = -z) and falling into the channel
		Draw.box(ms, vc, flow, -0.2f, 0.32f, -0.75f, 0.2f, 0.62f, -0.45f, tint, light);
		ms.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(LifterHeadBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 96;
	}

	@Override
	public AABB getRenderBoundingBox(LifterHeadBlockEntity be) {
		BlockPos pos = be.getBlockPos();
		AABB box = new AABB(pos).inflate(1);
		for (BlockPos p : be.body())
			box = box.minmax(new AABB(p).inflate(1));
		return box;
	}
}
