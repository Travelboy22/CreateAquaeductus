package dev.travelboy.createaquaeductus.client;

import dev.travelboy.createaquaeductus.ponder.AqPonderPlugin;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import dev.travelboy.createaquaeductus.registry.AqBlocks;

/** Client-only set-up: block entity renderers, the noria's item renderer, the config screen and the Ponder scenes. */
public final class AqClient {
	private AqClient() {}

	public static void init(IEventBus modBus, net.neoforged.fml.ModContainer container) {
		// the Mods list's Config button opens NeoForge's screen for both config files
		container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
			net.neoforged.neoforge.client.gui.ConfigurationScreen::new);
		modBus.addListener(AqClient::renderers);
		modBus.addListener(AqClient::itemRenderers);
		modBus.addListener((FMLClientSetupEvent e) -> PonderIndex.addPlugin(new AqPonderPlugin()));
	}

	private static void itemRenderers(RegisterClientExtensionsEvent event) {
		NoriaItemRenderer[] renderer = new NoriaItemRenderer[1];
		event.registerItem(new IClientItemExtensions() {
			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer() {
				if (renderer[0] == null)
					renderer[0] = NoriaItemRenderer.create();
				return renderer[0];
			}
		}, AqBlocks.NORIA.get().asItem());
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(AqBlockEntities.LIFTER_HEAD.get(), LifterRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.NORIA.get(), NoriaRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CISTERN.get(), FluidBlockRenderers.Cistern::new);
		event.registerBlockEntityRenderer(AqBlockEntities.AQUEDUCT_WELL.get(), FluidBlockRenderers.Well::new);
	}
}
