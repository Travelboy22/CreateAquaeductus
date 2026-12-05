package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.neoforge.fluids.FluidStack;

/** The water surface in a cistern. */
public final class FluidBlockRenderers {
	private FluidBlockRenderers() {}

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
