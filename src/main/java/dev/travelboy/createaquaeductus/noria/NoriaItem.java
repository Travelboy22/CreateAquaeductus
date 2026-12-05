package dev.travelboy.createaquaeductus.noria;

import java.util.function.Consumer;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** The noria's item: drawn as the whole wheel (standing still) by NoriaItemRenderer. */
public class NoriaItem extends BlockItem {
	public NoriaItem(Block block, Properties props) {
		super(block, props);
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(new IClientItemExtensions() {
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer() {
				if (renderer == null)
					renderer = dev.travelboy.createaquaeductus.client.NoriaItemRenderer.create();
				return renderer;
			}
		});
	}
}
