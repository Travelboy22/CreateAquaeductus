package dev.travelboy.createaquaeductus.client;

import dev.travelboy.createaquaeductus.data.AqConfig;

import org.joml.Quaternionf;
import org.joml.Vector3f;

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
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The noria wheel: spokes, a double rim and slanted bamboo tubes, turning about the hub's axle the way the river pushes
 * it, and the funnel that catches what the tubes pour out at the top. {@link #drawWheel} also draws the item.
 */
public class NoriaRenderer implements BlockEntityRenderer<NoriaBlockEntity> {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int SPOKES = 8;
	private static final int POTS = 16;
	private static final int RIM_PIECES = 24;
	/** Radius of the rim. */
	public static final float RIM = NoriaBlock.RADIUS + 0.35f;
	private static final float POT_LEAD = 0.87f, POT_IN = 0.5f, POT_FLAT = 0.82f, POT_SIDE = 0.57f;
	/** A square ring round the tube, {@code r} out from its middle and 0.025 thick. */
	private static void ring(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float r, float y0, float y1, int light) {
		float t = 0.025f;
		Draw.box(ms, vc, s, -r, y0, -r, r, y1, -r + t, WHITE, light);
		Draw.box(ms, vc, s, -r, y0, r - t, r, y1, r, WHITE, light);
		Draw.box(ms, vc, s, -r, y0, -r + t, -r + t, y1, r - t, WHITE, light);
		Draw.box(ms, vc, s, r - t, y0, -r + t, r, y1, r - t, WHITE, light);
	}

	private static final float TUBE_HALF = 0.13f, TUBE_LEN = 0.42f;

	public NoriaRenderer(BlockEntityRendererProvider.Context ctx) {}

	@Override
	public void render(NoriaBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		boolean turning = be.isTurning();
		// the client config can turn the water off: the wheel then turns with dry pots and an empty funnel
		FluidStack fluid = AqConfig.waterEffects() ? be.shownFluid() : FluidStack.EMPTY;
		int tint = Draw.tint(fluid, be.getLevel(), be.getBlockPos());
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		// local frame: the axle runs along z, the wheel turns in the x/y plane
		if (be.axis() == Direction.Axis.X)
			ms.mulPose(Axis.YP.rotationDegrees(90));
		drawWheel(ms, buffers, light, be.renderAngle(partial), be.wheelSign(), be.outletSide(), turning ? fluid : FluidStack.EMPTY, tint);
		if (be.outletSide() != 0) {
			drawFunnel(ms, buffers, light, be.outletSide(), turning ? fluid : FluidStack.EMPTY, tint);
			Direction sideDir = Direction.fromAxisAndDirection(be.axis(),
				be.outletSide() > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
			if (be.getLevel() != null && dev.travelboy.createaquaeductus.data.AqAqueducts.isAqueduct(
					be.getLevel().getBlockState(be.getBlockPos().above(NoriaBlock.OUTLET_HEIGHT).relative(sideDir))))
				drawEndBoard(ms, buffers, light, be.outletSide());
		}
		ms.popPose();
	}

	/**
	 * The wheel, centred on the origin, axle along z, turned by {@code wheel} degrees. {@code w} is the way it turns (+1 or
	 * -1), {@code side} the way along the axle the tubes lean and pour (+1, -1, or 0 for no outlet). With a fluid, the tubes
	 * carry it and pour it out at the top.
	 */
	public static void drawWheel(PoseStack ms, MultiBufferSource buffers, int light, float wheel, int w, int side, FluidStack fluid, int tint) {
		TextureAtlasSprite wood = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite plank = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite cane = Draw.sprite("minecraft:block/bamboo_block");
		TextureAtlasSprite node = Draw.sprite("minecraft:block/bamboo_block_top");
		TextureAtlasSprite cord = Draw.sprite("minecraft:block/stripped_bamboo_block");
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		float r = RIM;
		ms.pushPose();
		ms.mulPose(Axis.ZP.rotationDegrees(wheel));

		// the axle and the hub (it carries the spokes)
		Draw.bar(ms, vc, wood, 0.2f, 0.2f, -0.52f, 0.52f, WHITE, light);
		Draw.box(ms, vc, Draw.sprite("minecraft:block/stripped_dark_oak_log"), -0.32f, -0.32f, -0.13f, 0.32f, 0.32f, 0.13f, WHITE, light);
		for (int i = 0; i < SPOKES; i++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(i * 360f / SPOKES));
			for (float s : new float[] { -0.3f, 0.3f })
				Draw.box(ms, vc, wood, 0.15f, -0.06f, s - 0.06f, r, 0.06f, s + 0.06f, WHITE, light);
			ms.popPose();
		}
		float chord = (float) (2 * r * Math.sin(Math.PI / RIM_PIECES)) / 2f + 0.02f;
		for (int i = 0; i < RIM_PIECES; i++) {
			ms.pushPose();
			ms.mulPose(Axis.ZP.rotationDegrees(i * 360f / RIM_PIECES));
			for (float s : new float[] { -0.3f, 0.3f })
				Draw.box(ms, vc, plank, r - 0.08f, -chord, s - 0.07f, r + 0.08f, chord, s + 0.07f, WHITE, light);
			ms.popPose();
		}

		VertexConsumer water = fluid.isEmpty() ? null : buffers.getBuffer(Sheets.translucentCullBlockSheet());
		boolean drips = AqConfig.noriaDrips();
		TextureAtlasSprite still = water == null ? null : Draw.still(fluid);
		TextureAtlasSprite falling = water == null ? null : Draw.flowing(fluid);
		float lean = side != 0 ? side : 1;
		// world up, seen from the turning wheel
		double wr = Math.toRadians(wheel);
		Vector3f up = new Vector3f((float) Math.sin(wr), (float) Math.cos(wr), 0);
		// the tubes are lashed to the outside of the rim on the outlet's side, so their mouths reach out over the funnel
		float pr = r + 0.06f, pz = lean * 0.5f;
		java.util.List<float[]> gushes = new java.util.ArrayList<>();
		float cw = (float) Math.cos(wr), sw = (float) Math.sin(wr);
		for (int i = 0; i < POTS; i++) {
			float at = i * 360f / POTS + 7.5f;
			double ar = Math.toRadians(at);
			Vector3f radial = new Vector3f((float) Math.cos(ar), (float) Math.sin(ar), 0);
			Vector3f tangent = new Vector3f(-radial.y * w, radial.x * w, 0); // the way this tube is moving
			// A bamboo tube lashed to the rim at a slant, like those of a Chinese noria: its mouth leads the way it moves,
			// leans in towards the axle and out to the outlet's side. It fills as it sweeps through the river, climbs mouth
			// up, and at the top its mouth tips down and sideways, so it empties beside the wheel, into the funnel.
			Vector3f mouth = new Vector3f(tangent).mul(POT_LEAD).sub(new Vector3f(radial).mul(POT_IN)).mul(POT_FLAT)
				.add(0, 0, lean * POT_SIDE).normalize();
			ms.pushPose();
			ms.translate(radial.x * pr, radial.y * pr, pz);
			ms.mulPose(new Quaternionf().rotationTo(0, 1, 0, mouth.x, mouth.y, mouth.z));
			tube(ms, vc, cane, node, cord, light);
			// how far round from the bottom of the turn this tube has come, the way the wheel turns
			float a = ((at + wheel) % 360f + 360f) % 360f; // 270 = bottom, 90 = top
			float travelled = (((a - 270f) * w) % 360f + 360f) % 360f;
			float upright = mouth.dot(up);
			if (water != null && travelled > 15f && travelled < 168f && upright > 0.15f)
				Draw.surface(ms, water, still, -0.093f, -0.093f, 0.093f, 0.093f, 0.2f + 0.15f * Math.min(1, upright), tint, light);
			ms.popPose();
			// At the top it dumps all at once, but only once its mouth is over the funnel: a thick gush straight down into it.
			if (water != null && side != 0 && travelled > 150f && travelled < 205f) {
				float mx = radial.x * pr + mouth.x * TUBE_LEN, my = radial.y * pr + mouth.y * TUBE_LEN, mz = pz + mouth.z * TUBE_LEN;
				// the mouth seen from outside the wheel (not turning)
				float wx = mx * cw - my * sw, wy = mx * sw + my * cw;
				// only while the whole gush lands inside the funnel's top course (inner half 0.41, the gush 0.08 either side)
				float inner = FUNNEL_TOP_HALF - 0.07f - 0.1f;
				if (Math.abs(wx) < inner && wy > FUNNEL_TOP && Math.abs(mz - side * FUNNEL_Z) < inner)
					gushes.add(new float[] { wx, wy, mz });
			}
			// Fresh out of the river, water spills from the lowest point of each tube's slanted lip: a stream that runs
			// strong at first, then thins and shortens until it stops.
			if (water != null && drips && travelled > 5f && travelled < 70f) {
				float f = 1 - (travelled - 5f) / 65f;
				Vector3f down = new Vector3f(up).negate();
				// the lip's lowest point: from the middle of the mouth, out across it the way that points most downwards
				Vector3f across = new Vector3f(down).sub(new Vector3f(mouth).mul(down.dot(mouth)));
				if (across.lengthSquared() > 1e-4f)
					across.normalize().mul(TUBE_HALF - 0.01f);
				float lx = radial.x * pr + mouth.x * TUBE_LEN + across.x, ly = radial.y * pr + mouth.y * TUBE_LEN + across.y,
					lz = pz + mouth.z * TUBE_LEN + across.z;
				float dw = 0.012f + 0.035f * f, len = 0.08f + 0.5f * f;
				ms.pushPose();
				ms.translate(lx, ly, lz);
				// (local +y up, so the flowing texture runs downwards)
				ms.mulPose(new Quaternionf().rotationTo(0, 1, 0, up.x, up.y, up.z));
				Draw.box(ms, water, falling, -dw, -len, -dw, dw, 0, dw, tint, light);
				ms.popPose();
			}
		}
		ms.popPose();
		for (float[] g : gushes)
			Draw.box(ms, water, falling, g[0] - 0.08f, FUNNEL_WATER, g[2] - 0.08f, g[0] + 0.08f, g[1], g[2] + 0.08f, tint, light);
	}

	/** The funnel, in the wheel's frame: centred over the outlet block beside the wheel, standing on its top. */
	private static final float FUNNEL_Z = 1.0f, FUNNEL_BOTTOM = NoriaBlock.OUTLET_HEIGHT + 0.5f, FUNNEL_TOP = FUNNEL_BOTTOM + 0.7f,
		FUNNEL_TOP_HALF = 0.48f, FUNNEL_WATER = FUNNEL_BOTTOM + 0.49f;

	/**
	 * A wooden funnel beside the top of the wheel, standing on the aqueduct (or tank) one block below the top: the tubes pour
	 * into its wide mouth, and it runs the water down into the aqueduct. In the wheel's frame (axle along z).
	 */
	private static void drawFunnel(PoseStack ms, MultiBufferSource buffers, int light, int side, FluidStack fluid, int tint) {
		TextureAtlasSprite plank = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite post = Draw.sprite("minecraft:block/stripped_spruce_log");
		TextureAtlasSprite iron = Draw.sprite("minecraft:block/iron_block");
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		ms.pushPose();
		ms.translate(0, 0, side * FUNNEL_Z);
		// A square hopper of thick boards in five courses, each wider than the one below, so it has real walls. It stands
		// on four posts set on the corners of the aqueduct below, and its spout runs down into the aqueduct's channel.
		int courses = 5;
		float h = (FUNNEL_TOP - FUNNEL_BOTTOM) / courses, t = 0.07f;
		for (int c = 0; c < courses; c++) {
			float y0 = FUNNEL_BOTTOM + c * h, y1 = y0 + h;
			float half = 0.16f + (FUNNEL_TOP_HALF - 0.16f) * (c + 1) / courses;
			Draw.box(ms, vc, plank, -half, y0, -half, half, y1, -half + t, WHITE, light);
			Draw.box(ms, vc, plank, -half, y0, half - t, half, y1, half, WHITE, light);
			Draw.box(ms, vc, plank, -half, y0, -half + t, -half + t, y1, half - t, WHITE, light);
			Draw.box(ms, vc, plank, half - t, y0, -half + t, half, y1, half - t, WHITE, light);
			// the floor of each course, a ledge stepping in to the next one down
			float inner = 0.16f + (FUNNEL_TOP_HALF - 0.16f) * c / courses;
			if (c > 0)
				for (int k = 0; k < 4; k++) {
					ms.pushPose();
					ms.mulPose(Axis.YP.rotationDegrees(k * 90));
					Draw.box(ms, vc, plank, -half + t, y0, -half + t, half - t, y0 + 0.03f, -inner + t, WHITE, light);
					ms.popPose();
				}
		}
		// an iron band round the top
		// (standing clear of the boards, so it doesn't flicker against them)
		Draw.box(ms, vc, iron, -FUNNEL_TOP_HALF - 0.03f, FUNNEL_TOP - 0.065f, -FUNNEL_TOP_HALF - 0.03f, FUNNEL_TOP_HALF + 0.03f,
			FUNNEL_TOP - 0.025f, -FUNNEL_TOP_HALF + 0.005f, 0xFF8A8A90, light);
		Draw.box(ms, vc, iron, -FUNNEL_TOP_HALF - 0.03f, FUNNEL_TOP - 0.065f, FUNNEL_TOP_HALF - 0.005f, FUNNEL_TOP_HALF + 0.03f,
			FUNNEL_TOP - 0.025f, FUNNEL_TOP_HALF + 0.03f, 0xFF8A8A90, light);
		Draw.box(ms, vc, iron, -FUNNEL_TOP_HALF - 0.03f, FUNNEL_TOP - 0.065f, -FUNNEL_TOP_HALF + 0.005f, -FUNNEL_TOP_HALF + 0.005f,
			FUNNEL_TOP - 0.025f, FUNNEL_TOP_HALF - 0.005f, 0xFF8A8A90, light);
		Draw.box(ms, vc, iron, FUNNEL_TOP_HALF - 0.005f, FUNNEL_TOP - 0.065f, -FUNNEL_TOP_HALF + 0.005f, FUNNEL_TOP_HALF + 0.03f,
			FUNNEL_TOP - 0.025f, FUNNEL_TOP_HALF - 0.005f, 0xFF8A8A90, light);
		// the spout: a short square pipe into the aqueduct's channel
		Draw.vessel(ms, vc, plank, -0.16f, FUNNEL_BOTTOM - 0.2f, -0.16f, 0.16f, FUNNEL_BOTTOM, 0.16f, false, WHITE, light);
		// four posts from the top course down to the corners of the aqueduct (its corner pillars come up to its top)
		float pc = FUNNEL_TOP_HALF - 0.04f;
		for (float x : new float[] { -pc, pc })
			for (float z : new float[] { -pc, pc })
				Draw.box(ms, vc, post, x - 0.05f, FUNNEL_BOTTOM, z - 0.05f, x + 0.05f, FUNNEL_TOP - 0.02f, z + 0.05f, WHITE, light);
		if (!fluid.isEmpty()) {
			VertexConsumer water = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			// right up to the inner face of the course the water stands in
			int course = (int) ((FUNNEL_WATER - FUNNEL_BOTTOM) / h);
			float wl = 0.16f + (FUNNEL_TOP_HALF - 0.16f) * (course + 1) / courses - t - 0.002f;
			// one water level: the spout below it runs straight into the aqueduct's water, so no stream shows
			Draw.surface(ms, water, Draw.still(fluid), -wl, -wl, wl, wl, FUNNEL_WATER, tint, light);
		}
		ms.popPose();
	}

	/**
	 * The aqueduct under the funnel is open at its end towards the wheel; a wooden board with battens closes it, so the
	 * water stands against something instead of hanging in the air at the wheel's side. In the wheel's frame.
	 */
	private static void drawEndBoard(PoseStack ms, MultiBufferSource buffers, int light, int side) {
		TextureAtlasSprite plank = Draw.sprite("minecraft:block/spruce_planks");
		TextureAtlasSprite post = Draw.sprite("minecraft:block/stripped_spruce_log");
		VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
		float y0 = NoriaBlock.OUTLET_HEIGHT - 0.42f, y1 = NoriaBlock.OUTLET_HEIGHT + 0.5f;
		float z0 = side > 0 ? 0.445f : -0.5f, z1 = side > 0 ? 0.5f : -0.445f;
		Draw.box(ms, vc, plank, -0.32f, y0, z0, 0.32f, y1, z1, WHITE, light);
		float b0 = side > 0 ? 0.415f : -0.445f, b1 = side > 0 ? 0.445f : -0.415f;
		for (float y : new float[] { y0 + 0.1f, y1 - 0.2f })
			Draw.box(ms, vc, post, -0.3f, y, b0, 0.3f, y + 0.07f, b1, WHITE, light);
	}

	/** A bamboo tube along local +Y: closed at the bottom by a node, open at the top so the water inside shows. */
	private static void tube(PoseStack ms, VertexConsumer vc, TextureAtlasSprite cane, TextureAtlasSprite node, TextureAtlasSprite cord,
			int light) {
		float h = TUBE_HALF, t = 0.035f;
		// four walls with real thickness, so the tube is solid all round and hollow inside
		Draw.box(ms, vc, cane, -h, -TUBE_LEN, -h, h, TUBE_LEN, -h + t, WHITE, light);
		Draw.box(ms, vc, cane, -h, -TUBE_LEN, h - t, h, TUBE_LEN, h, WHITE, light);
		Draw.box(ms, vc, cane, -h, -TUBE_LEN, -h + t, -h + t, TUBE_LEN, h - t, WHITE, light);
		Draw.box(ms, vc, cane, h - t, -TUBE_LEN, -h + t, h, TUBE_LEN, h - t, WHITE, light);
		Draw.box(ms, vc, node, -h + t, -TUBE_LEN, -h + t, h - t, -TUBE_LEN + 0.05f, h - t, WHITE, light);
		// a node part way up, and two rings of binding cord where it is lashed to the rim
		// a node ring part way up, and two bands of binding cord where it is lashed to the rim (solid rings round the wall)
		ring(ms, vc, node, h + 0.012f, 0.02f, 0.05f, light);
		for (float y : new float[] { -0.24f, -0.06f })
			ring(ms, vc, cord, h + 0.02f, y, y + 0.05f, light);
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
