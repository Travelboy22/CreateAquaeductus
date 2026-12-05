package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The noria item shows the whole wheel, slowly turning, so it is clear that placing the hub puts up a 7-block wheel.
 */
public class NoriaItemRenderer extends BlockEntityWithoutLevelRenderer {
	public NoriaItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
		super(dispatcher, models);
	}

	public static NoriaItemRenderer create() {
		Minecraft mc = Minecraft.getInstance();
		return new NoriaItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
		float time = AnimationTickHolder.getRenderTime();
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		// the wheel is about 8 blocks across with its tubes: shrink it to fit the item's block
		float scale = 0.5f / (NoriaRenderer.RIM + 0.6f);
		ms.scale(scale, scale, scale);
		NoriaRenderer.drawWheel(ms, buffers, light, time * 0.6f, 1, 1, FluidStack.EMPTY, 0xFFFFFFFF);
		ms.popPose();
	}
}
