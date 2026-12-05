package dev.travelboy.createaquaeductus.client;

import dev.travelboy.createaquaeductus.ponder.AqPonderPlugin;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only set-up: block entity renderers and the Ponder scenes (the noria item draws itself through NoriaItem). */
public final class AqClient {
	private AqClient() {}

	public static void init(IEventBus modBus) {
		modBus.addListener(AqClient::renderers);
		modBus.addListener((FMLClientSetupEvent e) -> PonderIndex.addPlugin(new AqPonderPlugin()));
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(AqBlockEntities.LIFTER_HEAD.get(), LifterRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.NORIA.get(), NoriaRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CISTERN.get(), FluidBlockRenderers.Cistern::new);
		event.registerBlockEntityRenderer(AqBlockEntities.AQUEDUCT_WELL.get(), FluidBlockRenderers.Well::new);
	}
}
