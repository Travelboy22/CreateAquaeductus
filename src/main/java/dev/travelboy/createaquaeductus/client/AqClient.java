package dev.travelboy.createaquaeductus.client;

import dev.travelboy.createaquaeductus.ponder.AqPonderPlugin;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class AqClient {
	private AqClient() {}

	public static void init(IEventBus modBus) {
		modBus.addListener(AqClient::renderers);
		modBus.addListener((FMLClientSetupEvent e) -> PonderIndex.addPlugin(new AqPonderPlugin()));
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(AqBlockEntities.LIFTER_HEAD.get(), LifterRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.NORIA.get(), NoriaRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CHANNEL.get(), FluidBlockRenderers.Channel::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CISTERN.get(), FluidBlockRenderers.Cistern::new);
	}
}
