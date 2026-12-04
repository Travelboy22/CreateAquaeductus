package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.travelboy.createaquaeductus.aqueduct.ChannelBlock;
import dev.travelboy.createaquaeductus.aqueduct.ChannelBlockEntity;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Water surfaces in channels and cisterns, little cascades between channel steps, and the outlet's falling stream. */
public final class FluidBlockRenderers {
	private FluidBlockRenderers() {}

	public static class Channel implements BlockEntityRenderer<ChannelBlockEntity> {
		public Channel(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(ChannelBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
			FluidStack fluid = be.renderFluid();
			float level = be.renderLevel(partial);
			if (fluid.isEmpty() || level < 0.01f)
				return;
			Level world = be.getLevel();
			BlockPos pos = be.getBlockPos();
			BlockState state = be.getBlockState();
			VertexConsumer vc = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			TextureAtlasSprite still = Draw.still(fluid);
			TextureAtlasSprite flow = Draw.flowing(fluid);
			int tint = Draw.tint(fluid, world, pos);
			float y = (4 + 9.5f * level) / 16f;
			boolean n = open(state, Direction.NORTH), s = open(state, Direction.SOUTH), w = open(state, Direction.WEST),
				e = open(state, Direction.EAST);
			float x0 = w ? 0 : 3 / 16f, x1 = e ? 1 : 13 / 16f, z0 = n ? 0 : 3 / 16f, z1 = s ? 1 : 13 / 16f;
			// a cross-shaped surface: the middle plus each open arm
			Draw.surface(ms, vc, still, 3 / 16f, 3 / 16f, 13 / 16f, 13 / 16f, y, tint, light);
			if (w) Draw.surface(ms, vc, still, x0, 3 / 16f, 3 / 16f, 13 / 16f, y, tint, light);
			if (e) Draw.surface(ms, vc, still, 13 / 16f, 3 / 16f, x1, 13 / 16f, y, tint, light);
			if (n) Draw.surface(ms, vc, still, 3 / 16f, z0, 13 / 16f, 3 / 16f, y, tint, light);
			if (s) Draw.surface(ms, vc, still, 3 / 16f, 13 / 16f, 13 / 16f, z1, y, tint, light);

			if (world != null) {
				for (Direction d : Direction.Plane.HORIZONTAL) {
					if (!open(state, d) || world.getBlockEntity(pos.relative(d)) != null
							|| !(world.getBlockEntity(pos.relative(d).below()) instanceof ChannelBlockEntity))
						continue;
					// cascade over the edge into the lower channel
					float ex = d.getStepX(), ez = d.getStepZ();
					float cx = 0.5f + ex * 0.55f, cz = 0.5f + ez * 0.55f;
					float hx = ex != 0 ? 0.06f : 0.3f, hz = ez != 0 ? 0.06f : 0.3f;
					Draw.box(ms, vc, flow, cx - hx, -0.55f, cz - hz, cx + hx, y, cz + hz, tint, light);
				}
				if (be.isOutlet()) {
					BlockPos below = pos.below();
					boolean openBelow = world.getBlockState(below).getCollisionShape(world, below).isEmpty();
					float bottom = openBelow ? -0.9f : -0.05f;
					Draw.box(ms, vc, flow, 0.4f, bottom, 0.4f, 0.6f, 0.05f, 0.6f, tint, light);
				}
			}
		}

		private static boolean open(BlockState state, Direction d) {
			return state.getValue(ChannelBlock.SIDES.get(d));
		}
	}

	public static class Cistern implements BlockEntityRenderer<CisternBlockEntity> {
		public Cistern(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(CisternBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
			FluidStack fluid = be.fluid();
			float level = be.renderLevel(partial);
			if (fluid.isEmpty() || level < 0.005f)
				return;
			VertexConsumer vc = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			float y = (2 + 13.5f * level) / 16f;
			Draw.surface(ms, vc, Draw.still(fluid), 2 / 16f, 2 / 16f, 14 / 16f, 14 / 16f, y, Draw.tint(fluid, be.getLevel(), be.getBlockPos()),
				light);
		}
	}
}
