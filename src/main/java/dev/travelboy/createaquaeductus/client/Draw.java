package dev.travelboy.createaquaeductus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/** Small immediate-mode helpers: textured boxes and fluid quads, in the current pose (units = blocks). */
public final class Draw {
	private Draw() {}

	public static TextureAtlasSprite sprite(ResourceLocation id) {
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
	}

	public static TextureAtlasSprite sprite(String id) {
		return sprite(new ResourceLocation(id));
	}

	/** An axis-aligned box from (x0,y0,z0) to (x1,y1,z1), all six faces. */
	public static void box(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1,
			float z1, int argb, int light) {
		PoseStack.Pose p = ms.last();
		float dx = Math.min(1, x1 - x0), dy = Math.min(1, y1 - y0), dz = Math.min(1, z1 - z0);
		// -Y / +Y
		quad(p, vc, s, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, dx, dz, argb, light);
		quad(p, vc, s, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, dx, dz, argb, light);
		// -Z / +Z
		quad(p, vc, s, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, dx, dy, argb, light);
		quad(p, vc, s, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, dx, dy, argb, light);
		// -X / +X
		quad(p, vc, s, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, dz, dy, argb, light);
		quad(p, vc, s, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, dz, dy, argb, light);
	}

	/** A box centred on the origin in x and y, running along z. */
	public static void bar(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float halfX, float halfY, float z0, float z1, int argb,
			int light) {
		box(ms, vc, s, -halfX, -halfY, z0, halfX, halfY, z1, argb, light);
	}

	/** Quad with corners in counter-clockwise order seen from outside; uv spans (0..du, 0..dv) of the sprite. */
	public static void quad(PoseStack.Pose p, VertexConsumer vc, TextureAtlasSprite s, float x1, float y1, float z1, float x2, float y2,
			float z2, float x3, float y3, float z3, float x4, float y4, float z4, float nx, float ny, float nz, float du, float dv,
			int argb, int light) {
		float u0 = s.getU(0), u1 = s.getU(du * 16), v0 = s.getV(0), v1 = s.getV(dv * 16);
		vertex(p, vc, x1, y1, z1, u0, v1, nx, ny, nz, argb, light);
		vertex(p, vc, x2, y2, z2, u1, v1, nx, ny, nz, argb, light);
		vertex(p, vc, x3, y3, z3, u1, v0, nx, ny, nz, argb, light);
		vertex(p, vc, x4, y4, z4, u0, v0, nx, ny, nz, argb, light);
	}

	private static void vertex(PoseStack.Pose p, VertexConsumer vc, float x, float y, float z, float u, float v, float nx, float ny,
			float nz, int argb, int light) {
		vc.vertex(p.pose(), x, y, z).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255).uv(u, v)
			.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.normal(), nx, ny, nz).endVertex();
	}

	/** Horizontal fluid surface at height y over the rectangle. */
	public static void surface(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y,
			int argb, int light) {
		PoseStack.Pose p = ms.last();
		float u0 = s.getU(16 * (x0 - (float) Math.floor(x0))), u1 = s.getU(16 * Math.min(1, x1 - (float) Math.floor(x0)));
		float v0 = s.getV(16 * (z0 - (float) Math.floor(z0))), v1 = s.getV(16 * Math.min(1, z1 - (float) Math.floor(z0)));
		vertex(p, vc, x0, y, z0, u0, v0, 0, 1, 0, argb, light);
		vertex(p, vc, x0, y, z1, u0, v1, 0, 1, 0, argb, light);
		vertex(p, vc, x1, y, z1, u1, v1, 0, 1, 0, argb, light);
		vertex(p, vc, x1, y, z0, u1, v0, 0, 1, 0, argb, light);
	}

	public static TextureAtlasSprite still(FluidStack fluid) {
		return sprite(IClientFluidTypeExtensions.of(fluid.getFluid()).getStillTexture(fluid));
	}

	public static TextureAtlasSprite flowing(FluidStack fluid) {
		return sprite(IClientFluidTypeExtensions.of(fluid.getFluid()).getFlowingTexture(fluid));
	}

	/** The fluid's colour at this place (biome water colour for water), fully opaque alpha preserved from the fluid. */
	public static int tint(FluidStack fluid, BlockAndTintGetter level, BlockPos pos) {
		IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
		int c = level == null ? ext.getTintColor(fluid) : ext.getTintColor(fluid.getFluid().defaultFluidState(), level, pos);
		if ((c >>> 24) == 0)
			c |= 0xFF000000;
		return c;
	}
}
