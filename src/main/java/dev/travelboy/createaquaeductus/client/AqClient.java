package dev.travelboy.createaquaeductus.client;

import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class AqClient {
	private AqClient() {}

	public static void init(IEventBus modBus) {
		modBus.addListener(AqClient::renderers);
		modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) ->
			e.register(dev.travelboy.createaquaeductus.book.AqBook.MENU.get(), BookScreen::new));
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(AqBlockEntities.LIFTER_HEAD.get(), LifterRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.NORIA.get(), NoriaRenderer::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CHANNEL.get(), FluidBlockRenderers.Channel::new);
		event.registerBlockEntityRenderer(AqBlockEntities.CISTERN.get(), FluidBlockRenderers.Cistern::new);
	}
}
