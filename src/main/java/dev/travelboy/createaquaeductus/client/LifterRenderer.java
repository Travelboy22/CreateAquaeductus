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
 * Draws the moving parts of a lifter along its whole body: the screw with its bevel gears, the chain pump's trough, chains
 * and paddles, the bucket chain's buckets, the drive shafts, and the water.
 * <p>
 * Every lifter is driven by a shaft across the head. Create turns that shaft by {@code alpha} degrees about the positive
 * end of its axis; all moving parts here are driven from that same angle, so they turn with the shaft, the right way.
 */
public class LifterRenderer implements BlockEntityRenderer<LifterHeadBlockEntity> {
	private static final int WHITE = 0xFFFFFFFF;
	private static final float SQRT2 = (float) Math.sqrt(2);
	/** The chain pump's slope: one block down for two back. */
	private static final float CHAIN_PITCH = (float) Math.toDegrees(Math.atan(0.5));

	public LifterRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(LifterHeadBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		if (be.getLevel() == null)
			return;
		BlockState state = be.getBlockState();
		LifterKind kind = be.kind();
		Direction facing = be.facing();

		// drive shafts, coming in from both sides of the head
		VertexConsumer solid = buffers.getBuffer(RenderType.solid());
		for (Direction d : Direction.values())
			if (kind.hasShaftTowards(facing, d)) {
				SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, d);
				KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light).renderInto(ms, solid);
			}

		// The shaft's angle as Create draws it, continuous (not wrapped), turned into the renderer's cross axis: after
		// turning to look down the body, +X is the shaft's positive end for some facings and its negative end for others.
		float time = AnimationTickHolder.getRenderTime(be.getLevel());
		float alpha = time * be.getSpeed() * 0.3f;
		float cross = be.chainSign() * alpha;
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		List<BlockPos> body = be.body();

		switch (kind) {
			case ARCHIMEDES_SCREW -> renderScrew(be, ms, vc, buffers, facing, body, cross, light);
			case CHAIN_PUMP -> renderChainPump(be, ms, vc, buffers, facing, body, cross);
			case BUCKET_CHAIN -> renderBucketChain(be, ms, vc, buffers, facing, body, cross);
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

	// ------------------------------------------------------------------ Archimedes screw

	/** Radius of the two bevel gears where the cross shaft meets the screw. */
	private static final float BEVEL_R = 0.24f;

	private void renderScrew(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers, Direction facing,
			List<BlockPos> body, float cross, int headLight) {
		TextureAtlasSprite wood = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite blade = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite gearTex = Draw.sprite("minecraft:block/stripped_oak_log");
		TextureAtlasSprite teethTex = Draw.sprite("minecraft:block/spruce_log");
		int n = body.size();
		// The screw runs from the gear in the head to the middle of its lowest section and a little beyond: no further, or
		// the tube would reach into the ground below the bottom section.
		float length = n * SQRT2 + 0.25f;
		int light = lightAt(be, body.isEmpty() ? be.getBlockPos() : body.get(n / 2));
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		alongBody(ms, facing, 45);

		// The cross shaft (local X) and the screw (local Z) meet in the middle of the head at right angles, joined by two
		// bevel gears: one on the shaft at +X, one on the screw at +Z. Where they mesh, at (R, 0, R), their rims move together,
		// which makes the screw turn by minus the shaft's angle. A half tooth's offset makes the teeth mesh.
		float spin = -cross;
		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(90));
		ms.mulPose(Axis.ZP.rotationDegrees(cross));
		bevelGear(ms, vc, gearTex, teethTex, BEVEL_R, headLight);
		ms.popPose();
		ms.pushPose();
		ms.mulPose(Axis.ZP.rotationDegrees(spin + 15));
		bevelGear(ms, vc, gearTex, teethTex, BEVEL_R, headLight);
		ms.popPose();

		// A flight at angle hand * z * 360 turning by +spin moves towards the head (up) when hand has the sign of the
		// spin's rate, so the flights are wound to suit the way the shaft turns and the screw always lifts.
		float hand = be.chainSign() * be.getSpeed() > 0 ? -1f : 1f;
		float flightsFrom = 0.62f;
		if (carrying(be)) {
			// Each turn of a flight traps a pocket of water in the bottom of the trough, resting on the flight below it. The
			// pockets don't turn with the screw: they slide up the trough as the flights wind past, half a block per half turn.
			FluidStack fluid = be.shownFluid();
			VertexConsumer water = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			TextureAtlasSprite still = Draw.still(fluid);
			int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
			// where a flight crosses the bottom of the trough (angle -90): hand * z * 360 + spin = -90 (mod 180)
			float first = (-90f - spin) / (360f * hand);
			first = ((first % 0.5f) + 0.5f) % 0.5f;
			for (float z = first; z < length; z += 0.5f)
				if (z > 0.38f) {
					// The trough's floor is at -0.375, its walls stand 0.375 either side of the axis and reach 0.19 below it.
					// Each pocket fills its chamber up to the axis, well over the walls, so it shows from the side too. The
					// top one empties over the trough's upper end onto the chute as it arrives there.
					float depth = 0.37f * Math.min(1, (z - 0.38f) / 0.3f);
					Draw.pocket(ms, water, still, 0.36f, -0.37f, z - 0.02f, depth, 1f, z - 0.48f, tint, light);
				}
		}
		// the trough from the head down to the first section's own trough: the screw's top end lies in it, and the water
		// spills over its upper end onto the chute in the head
		Draw.box(ms, vc, blade, -0.375f, -0.44f, 0.25f, 0.375f, -0.375f, 0.75f, WHITE, headLight);
		for (float x : new float[] { -0.44f, 0.375f })
			Draw.box(ms, vc, blade, x, -0.44f, 0.25f, x + 0.065f, -0.19f, 0.75f, WHITE, headLight);
		ms.mulPose(Axis.ZP.rotationDegrees(spin));
		Draw.bar(ms, vc, wood, 0.09f, 0.09f, BEVEL_R - 0.05f, length, WHITE, light);
		// two flights, one turn per block of length: thin smooth helical plates, like the boards of a real screw
		PoseStack.Pose pose = ms.last();
		float r0 = 0.09f, r1 = 0.44f, half = 0.018f;
		int perBlock = 32;
		int from = (int) (flightsFrom * perBlock);
		int steps = (int) ((length - 0.08f) * perBlock);
		for (int flight = 0; flight < 2; flight++)
			for (int i = from; i < steps; i++) {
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

	/**
	 * A wooden bevel gear on the local +Z axis, its pitch circle (radius {@code r}) at z = r: the cone's tip is at the origin,
	 * where it meets its partner at right angles. Twelve teeth lie along the cone.
	 */
	private static void bevelGear(PoseStack ms, VertexConsumer vc, TextureAtlasSprite body, TextureAtlasSprite teeth, float r, int light) {
		// the gear's body: a stepped disc, wider at the back like a cone
		for (int k = 0; k < 6; k++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(k * 30f));
			float w = r * 0.27f;
			Draw.box(ms, vc, body, -w, -(r - 0.04f), r - 0.02f, w, r - 0.04f, r + 0.05f, WHITE, light);
			Draw.box(ms, vc, body, -w * 0.8f, -(r - 0.1f), r - 0.07f, w * 0.8f, r - 0.1f, r - 0.02f, WHITE, light);
			ms.popPose();
		}
		// the hub on the axle
		Draw.box(ms, vc, body, -0.07f, -0.07f, r - 0.1f, 0.07f, 0.07f, r + 0.08f, WHITE, light);
		// teeth: little blocks on the rim, tilted 45 degrees to lie along the cone
		for (int k = 0; k < 12; k++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(k * 30f));
			ms.translate(0, r - 0.02f, r - 0.01f);
			ms.mulPose(Axis.XP.rotationDegrees(-45));
			Draw.box(ms, vc, teeth, -0.035f, -0.03f, -0.06f, 0.035f, 0.04f, 0.06f, WHITE, light);
			ms.popPose();
		}
	}

	// ------------------------------------------------------------------ chain pump

	/** Chain wheel radius: the carrying run lies this far below the line through the head's middle. */
	private static final float CHAIN_R = 0.25f;

	/**
	 * The square-pallet chain pump: a closed loop of two chains with wooden paddles between them. The paddles climb up inside
	 * a sloping wooden trough (the carrying run), each pushing a pocket of water in front of it, go over the chain wheel in
	 * the head, and come back down above the trough. The two chains keep every paddle square across the trough.
	 * <p>
	 * Frame: +Z down the trough, +Y up from its floor, +X across. The loop runs along y = -R (carrying, in the trough) and
	 * y = +R (return), round the chain wheel at z = 0 (on the shaft, in the middle of the head) and an idler at z = L.
	 */
	private void renderChainPump(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers, Direction facing,
			List<BlockPos> body, float cross) {
		TextureAtlasSprite board = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite trough = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite iron = Draw.sprite("minecraft:block/iron_block");
		TextureAtlasSprite hub = Draw.sprite("minecraft:block/stripped_dark_oak_log");
		TextureAtlasSprite post = Draw.sprite("minecraft:block/stripped_spruce_log");
		int n = body.size();
		int light = lightAt(be, body.isEmpty() ? be.getBlockPos() : body.get(n / 2));
		int headLight = lightAt(be, be.getBlockPos());
		float R = CHAIN_R;
		float L = Math.max(0.5f, (n - 0.25f) * (float) Math.sqrt(5) / 2f);
		float perimeter = 2 * L + 2 * (float) Math.PI * R;
		// how far the chain has moved: the wheel's angle (radians) times its radius
		float travel = (float) Math.toRadians(cross) * R;

		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		// Trestles under the trough, in a level frame (+z back, +y up, origin the head's middle). The trough's underside lies
		// TROUGH_UNDER below the line that falls 1 in 2 from the head's middle; wherever a section's floor is clearly below
		// it, two posts stand on the floor and carry a crossbeam right under the trough.
		float under = (R + 0.19f) / (float) Math.cos(Math.toRadians(CHAIN_PITCH));
		BlockPos headPos = be.getBlockPos();
		for (BlockPos p : body) {
			float back = Math.abs(p.getX() - headPos.getX()) + Math.abs(p.getZ() - headPos.getZ());
			float floorY = p.getY() - headPos.getY() - 0.5f;
			float top = -back / 2f - under;
			if (top - floorY < 0.08f)
				continue;
			int l = lightAt(be, p);
			for (float x : new float[] { -0.36f, 0.28f })
				Draw.box(ms, vc, post, x, floorY, back - 0.04f, x + 0.08f, top, back + 0.04f, WHITE, l);
			Draw.box(ms, vc, post, -0.42f, top - 0.08f, back - 0.07f, 0.42f, top, back + 0.07f, WHITE, l);
		}
		ms.mulPose(Axis.XP.rotationDegrees(CHAIN_PITCH));

		// the trough: a floor and two walls, open at the bottom end where the water comes in
		float floor = -R - 0.15f, wallTop = -R + 0.17f, half = 0.39f;
		Draw.box(ms, vc, trough, -half, floor - 0.04f, -0.05f, half, floor, L + 0.3f, WHITE, light);
		for (float x : new float[] { -half, half - 0.04f })
			Draw.box(ms, vc, trough, x, floor - 0.04f, 0.12f, x + 0.04f, wallTop, L + 0.3f, WHITE, light);

		// the chain wheel on the shaft and the idler at the bottom, both turning with the chain
		for (float zc : new float[] { 0, L }) {
			ms.pushPose();
			ms.translate(0, 0, zc);
			ms.mulPose(Axis.XP.rotationDegrees(cross));
			Draw.box(ms, vc, hub, -0.3f, -0.1f, -0.1f, 0.3f, 0.1f, 0.1f, WHITE, zc == 0 ? headLight : light);
			for (int k = 0; k < 6; k++) {
				ms.mulPose(Axis.XP.rotationDegrees(30));
				for (float x : new float[] { -0.2f, 0.2f })
					Draw.box(ms, vc, hub, x - 0.03f, -R + 0.02f, -0.035f, x + 0.03f, R - 0.02f, 0.035f, WHITE, zc == 0 ? headLight : light);
			}
			ms.popPose();
		}

		// paddles, evenly spaced round the loop
		int paddles = Math.max(4, Math.round(perimeter / 0.5f));
		float spacing = perimeter / paddles;
		boolean wet = carrying(be);
		VertexConsumer water = wet ? buffers.getBuffer(Sheets.translucentCullBlockSheet()) : null;
		FluidStack fluid = be.shownFluid();
		for (int i = 0; i < paddles; i++) {
			float s = wrap(i * spacing + travel, perimeter);
			float[] p = chainPoint(s, L, R);
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			// turn the paddle square to the chain: its face's normal along the direction of travel
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(-p[2], p[3]))));
			Draw.box(ms, vc, board, -0.33f, -0.12f, -0.025f, 0.33f, 0.12f, 0.025f, WHITE, light);
			ms.popPose();
			// on the carrying run each paddle pushes a pocket of water up the trough in front of it (towards -z)
			if (water != null && s < L && p[1] > 0.35f) {
				int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
				float depth = 0.24f * Math.min(1, (p[1] - 0.35f) / 0.3f);
				Draw.pocket(ms, water, Draw.still(fluid), 0.34f, floor, p[1] - 0.03f, depth, 0.5f, p[1] - spacing + 0.04f, tint, light);
			}
		}
		// The two chains: solid wrought iron strands round the whole loop, with link plates on them that move with the paddles.
		int dark = 0xFF5A5A62;
		int strandSteps = Math.max(8, Math.round(perimeter / 0.06f));
		float strandStep = perimeter / strandSteps;
		for (int j = 0; j < strandSteps; j++) {
			float[] p = chainPoint(j * strandStep + strandStep / 2, L, R);
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(-p[2], p[3]))));
			for (float x : new float[] { -0.2f, 0.2f })
				Draw.box(ms, vc, iron, x - 0.015f, -0.015f, -strandStep * 0.6f, x + 0.015f, 0.015f, strandStep * 0.6f, dark, light);
			ms.popPose();
		}
		int links = Math.round(perimeter / 0.125f);
		float linkStep = perimeter / links;
		for (int j = 0; j < links; j++) {
			float s = wrap(j * linkStep + travel, perimeter);
			float[] p = chainPoint(s, L, R);
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(-p[2], p[3]))));
			for (float x : new float[] { -0.2f, 0.2f })
				Draw.box(ms, vc, iron, x - 0.03f, -0.025f, -0.035f, x + 0.03f, 0.025f, 0.035f, dark, light);
			ms.popPose();
		}
		ms.popPose();
	}

	/**
	 * A point on the chain pump's loop at distance {@code s} along it, measured the way the chain moves when it lifts:
	 * {y, z, dy, dz} (position, then unit direction of travel).
	 */
	private static float[] chainPoint(float s, float L, float R) {
		float arc = (float) Math.PI * R;
		if (s < L) // carrying run, climbing towards the head
			return new float[] { -R, L - s, 0, -1 };
		s -= L;
		if (s < arc) { // over the chain wheel, round the front of it
			float t = s / R;
			return new float[] { -R * (float) Math.cos(t), -R * (float) Math.sin(t), (float) Math.sin(t), -(float) Math.cos(t) };
		}
		s -= arc;
		if (s < L) // return run, back down above the trough
			return new float[] { R, s, 0, 1 };
		s -= L;
		float t = Math.min(s / R, (float) Math.PI); // round the idler at the bottom
		return new float[] { R * (float) Math.cos(t), L + R * (float) Math.sin(t), -(float) Math.sin(t), (float) Math.cos(t) };
	}

	private static float wrap(float v, float m) {
		return ((v % m) + m) % m;
	}

	// ------------------------------------------------------------------ bucket chain

	/** Drum radius. With the buckets hung 0.12 outside the chain they stay inside the head and the shaft column. */
	private static final float DRUM_R = 0.24f;

	/**
	 * Buckets on two chains, running round a drum on the shaft in the head and an idler at the bottom of the shaft. Each
	 * bucket is fixed to the chain, mouth up on the rising side: over the top it tips smoothly with the chain and empties into
	 * the head's catch trough, comes down upside down, and turns upright again round the bottom, scooping as it goes.
	 * <p>
	 * Frame: +Y up, -Z the front (the outlet), +X across. The rising run is at the front when the drum turns one way and at
	 * the back the other way; either way works.
	 */
	private void renderBucketChain(LifterHeadBlockEntity be, PoseStack ms, VertexConsumer vc, MultiBufferSource buffers,
			Direction facing, List<BlockPos> body, float cross) {
		TextureAtlasSprite iron = Draw.sprite("minecraft:block/iron_block");
		TextureAtlasSprite drum = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite bucketSide = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite hoop = Draw.sprite("minecraft:block/iron_block");
		int n = body.size();
		int light = lightAt(be, be.getBlockPos());
		float R = DRUM_R;
		// from the drum's centre down to the idler's: the buckets turn inside the bottom section (higher in a cistern or well,
		// above its floor)
		boolean sump = n > 0 && dev.travelboy.createaquaeductus.lifter.Intake.isSump(be.getLevel().getBlockState(body.get(n - 1)));
		float H = n - (sump ? 0.3f : 0.1f);
		float perimeter = 2 * H + 2 * (float) Math.PI * R;
		float travel = (float) Math.toRadians(cross) * R;
		float dir = Math.signum(be.getSpeed() * be.chainSign());
		if (dir == 0)
			dir = 1;

		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		// a sprocket wheel for each chain on the shaft, and the same at the bottom, on a thin axle
		for (float yc : new float[] { 0, -H }) {
			ms.pushPose();
			ms.translate(0, yc, 0);
			ms.mulPose(Axis.XP.rotationDegrees(cross));
			Draw.box(ms, vc, drum, -0.3f, -0.05f, -0.05f, 0.3f, 0.05f, 0.05f, WHITE, light);
			for (int k = 0; k < 6; k++) {
				ms.mulPose(Axis.XP.rotationDegrees(30));
				for (float x : new float[] { -CHAIN_X, CHAIN_X })
					Draw.box(ms, vc, drum, x - 0.025f, -R + 0.03f, -0.035f, x + 0.025f, R - 0.03f, 0.035f, WHITE, light);
			}
			ms.popPose();
		}
		// the two chains: solid strands round the whole loop, with links that move with the buckets
		int dark = 0xFF5A5A62;
		int strandSteps = Math.max(8, Math.round(perimeter / 0.06f));
		float strandStep = perimeter / strandSteps;
		for (int j = 0; j < strandSteps; j++) {
			float[] p = bucketPoint(j * strandStep + strandStep / 2, H, R);
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(p[3], p[2]))));
			for (float x : new float[] { -CHAIN_X, CHAIN_X })
				Draw.box(ms, vc, iron, x - 0.015f, -strandStep * 0.6f, -0.015f, x + 0.015f, strandStep * 0.6f, 0.015f, dark, light);
			ms.popPose();
		}
		int links = Math.round(perimeter / 0.125f);
		float linkStep = perimeter / links;
		for (int j = 0; j < links; j++) {
			float[] p = bucketPoint(wrap(j * linkStep + travel, perimeter), H, R);
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(p[3], p[2]))));
			for (float x : new float[] { -CHAIN_X, CHAIN_X })
				Draw.box(ms, vc, iron, x - 0.03f, -0.035f, -0.025f, x + 0.03f, 0.035f, 0.025f, dark, light);
			ms.popPose();
		}

		boolean full = carrying(be);
		VertexConsumer water = full ? buffers.getBuffer(Sheets.translucentCullBlockSheet()) : null;
		FluidStack fluid = be.shownFluid();
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		int buckets = Math.max(4, Math.round(perimeter / 1f));
		float spacing = perimeter / buckets;
		for (int i = 0; i < buckets; i++) {
			float s = wrap(i * spacing + travel, perimeter);
			float[] p = bucketPoint(s, H, R);
			// Each bucket sits between the two chains, pinned to them at its sides. Its mouth points the way the chain moves
			// while it rises, so it turns with the chain round the sprockets: over the top it tips forward and empties.
			float uy = dir * p[2], uz = dir * p[3];
			ms.pushPose();
			ms.translate(0, p[0], p[1]);
			ms.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(uz, uy))));
			bucket(ms, vc, bucketSide, hoop, light);
			for (float x : new float[] { -1, 1 })
				Draw.box(ms, vc, iron, x > 0 ? 0.16f : -CHAIN_X, -0.02f, -0.02f, x > 0 ? CHAIN_X : -0.16f, 0.02f, 0.02f, dark, light);
			// mouth up: it scooped its water at the bottom and carries it brim-full until it tips over the top
			boolean tipping = water != null && p[0] > -0.1f && uy < 0.6f && uy > -0.7f && uz < 0;
			if (water != null && uy > 0.25f)
				Draw.surface(ms, water, Draw.still(fluid), -0.15f, -0.12f, 0.15f, 0.12f, 0.09f - (tipping ? 0.06f : 0), tint, light);
			// tipping over the front of the drum: the water runs over its lower lip (local +y at the forward wall, -z here)
			if (tipping)
				Draw.flow(ms, water, Draw.flowing(fluid), 0.13f, 0.02f, 0.06f, -0.17f, 0.12f, tint, light);
			ms.popPose();
			// and falls in a stream from the lip down onto the chute
			if (tipping) {
				float c = (float) Math.cos(Math.atan2(uz, uy)), sn = (float) Math.sin(Math.atan2(uz, uy));
				// the lip's position: local (y 0.12, z -0.17) turned by the bucket's angle about x
				float lipY = p[0] + 0.12f * c + 0.17f * sn, lipZ = p[1] + 0.12f * sn - 0.17f * c;
				if (lipY > CHUTE_BUCKET + 0.02f)
					Draw.box(ms, water, Draw.flowing(fluid), -0.11f, CHUTE_BUCKET + 0.01f, lipZ - 0.05f, 0.11f, lipY, lipZ + 0.03f, tint, light);
			}
		}
		ms.popPose();
	}

	/** Where the bucket chain's two chains run, either side of the buckets. */
	private static final float CHAIN_X = 0.21f;

	/**
	 * A point on the bucket chain's loop at distance {@code s}: {y, z, dy, dz}. The loop starts at the bottom of the front run
	 * and goes up the front, over the drum to the back, down the back and round the idler.
	 */
	private static float[] bucketPoint(float s, float H, float R) {
		float arc = (float) Math.PI * R;
		if (s < H) // up the front
			return new float[] { -H + s, -R, 1, 0 };
		s -= H;
		if (s < arc) { // over the top
			float t = s / R;
			return new float[] { R * (float) Math.sin(t), -R * (float) Math.cos(t), (float) Math.cos(t), (float) Math.sin(t) };
		}
		s -= arc;
		if (s < H) // down the back
			return new float[] { -s, R, -1, 0 };
		s -= H;
		float t = Math.min(s / R, (float) Math.PI); // round the bottom
		return new float[] { -H - R * (float) Math.sin(t), R * (float) Math.cos(t), -(float) Math.cos(t), -(float) Math.sin(t) };
	}

	private static void bucket(PoseStack ms, VertexConsumer vc, TextureAtlasSprite side, TextureAtlasSprite hoop, int light) {
		// open at the top, so the water inside shows
		Draw.vessel(ms, vc, side, -0.16f, -0.13f, -0.13f, 0.16f, 0.11f, 0.13f, true, WHITE, light);
		Draw.vessel(ms, vc, hoop, -0.17f, 0.02f, -0.14f, 0.17f, 0.06f, 0.14f, false, WHITE, light);
	}

	// ------------------------------------------------------------------ pouring out of the head

	/** The top of the chute in each head (relative to its middle): on the floor, or at mid height for the bucket chain. */
	private static final float CHUTE_FLOOR = -0.4375f, CHUTE_BUCKET = -0.0625f;

	/**
	 * The water running down the head's chute and falling off its end into the aqueduct (or tank) in front and one down,
	 * whose water lies in the top of its block.
	 */
	private void renderPour(LifterHeadBlockEntity be, PoseStack ms, MultiBufferSource buffers, Direction facing, int light) {
		FluidStack fluid = be.shownFluid();
		VertexConsumer vc = buffers.getBuffer(Sheets.translucentCullBlockSheet());
		TextureAtlasSprite flow = Draw.flowing(fluid);
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		LifterKind kind = be.kind();
		float top = (kind == LifterKind.BUCKET_CHAIN ? CHUTE_BUCKET : CHUTE_FLOOR) + 0.02f;
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
		// The water reaches the chute (front = -z) and runs out along it, away from the machine, then over its lip and down.
		float start = switch (kind) {
			case ARCHIMEDES_SCREW -> {
				// from the top pocket of the screw, over the upper end of its trough, down onto the chute
				Draw.flow(ms, vc, flow, 0.3f, 0.26f, -0.3f, -0.04f, top, tint, light);
				yield -0.04f;
			}
			case CHAIN_PUMP -> {
				// off the top end of the trough, under the chain wheel, down onto the chute
				Draw.flow(ms, vc, flow, 0.3f, -0.12f, -0.33f, -0.3f, top, tint, light);
				yield -0.3f;
			}
			case BUCKET_CHAIN -> -0.44f;
		};
		Draw.flow(ms, vc, flow, 0.18f, start, top, -0.87f, top - 0.01f, tint, light);
		Draw.box(ms, vc, flow, -0.16f, -0.66f, -0.93f, 0.16f, top, -0.85f, tint, light);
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
