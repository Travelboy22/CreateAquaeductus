package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.neoforge.fluids.FluidStack;

/** The water surface in a cistern, and in an aqueduct well while its aqueduct feeds it. */
public final class FluidBlockRenderers {
	private FluidBlockRenderers() {}

	public static class Well implements BlockEntityRenderer<dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlockEntity> {
		public Well(BlockEntityRendererProvider.Context ctx) {}

		@Override
		public void render(dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlockEntity be, float partial, PoseStack ms,
				MultiBufferSource buffers, int light, int overlay) {
			var state = be.getBlockState();
			if (be.getLevel() == null || !state.getValue(dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.FED))
				return;
			var fluidType = dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.feedingFluid(be.getLevel(), be.getBlockPos(), state);
			FluidStack fluid = new FluidStack(fluidType == null ? net.minecraft.world.level.material.Fluids.WATER : fluidType, 1000);
			VertexConsumer vc = buffers.getBuffer(Sheets.translucentCullBlockSheet());
			boolean x = state.getValue(dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock.AXIS) == net.minecraft.core.Direction.Axis.X;
			// level with the water in the aqueduct beside it
			float y = 14 / 16f;
			if (x)
				Draw.surface(ms, vc, Draw.still(fluid), 0, 2 / 16f, 1, 14 / 16f, y, Draw.tint(fluid, be.getLevel(), be.getBlockPos()), light);
			else
				Draw.surface(ms, vc, Draw.still(fluid), 2 / 16f, 0, 14 / 16f, 1, y, Draw.tint(fluid, be.getLevel(), be.getBlockPos()), light);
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
