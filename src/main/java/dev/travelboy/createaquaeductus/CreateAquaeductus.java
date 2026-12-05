package dev.travelboy.createaquaeductus;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.travelboy.createaquaeductus.client.AqClient;
import dev.travelboy.createaquaeductus.data.AqConfig;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import dev.travelboy.createaquaeductus.registry.AqBlocks;
import dev.travelboy.createaquaeductus.registry.AqCreativeTab;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Create: Aquaeductus, by Travelboy22. Ancient ways to lift water (Archimedes screw, chain pump, bucket chain, noria) and to
 * store it (cistern, Aqueduct Well), built to work with Create and with TerraFirmaCraft's aqueducts. TerraFirmaCraft is
 * optional and has no code dependency: its aqueducts are recognized by class name and block state properties.
 * <p>
 * This class registers the blocks, block entities, creative tab, guide book, config files and the machine-value loader.
 */
@Mod(CreateAquaeductus.MOD_ID)
public class CreateAquaeductus {
	public static final String MOD_ID = "createaquaeductus";
	public static final Logger LOGGER = LogUtils.getLogger();

	public CreateAquaeductus(IEventBus modBus, ModContainer container) {
		AqConfig.register(modBus, container);
		AqBlocks.BLOCKS.register(modBus);
		AqBlocks.ITEMS.register(modBus);
		AqBlockEntities.TYPES.register(modBus);
		AqCreativeTab.TABS.register(modBus);
		dev.travelboy.createaquaeductus.book.AqBook.register(modBus);
		modBus.addListener(AqBlockEntities::registerCapabilities);
		modBus.addListener(FMLCommonSetupEvent.class, e -> e.enqueueWork(CreateAquaeductus::registerStress));
		NeoForge.EVENT_BUS.addListener(AqStats::onAddReloadListeners);

		if (FMLEnvironment.dist.isClient())
			AqClient.init(modBus, container);
	}

	/** Base stress (per RPM) shown in Create's item tooltips; the real impact grows with the lift height. */
	private static void registerStress() {
		BlockStressValues.IMPACTS.register(AqBlocks.ARCHIMEDES_SCREW.get(), () -> AqStats.screw().stressPerBlock());
		BlockStressValues.IMPACTS.register(AqBlocks.CHAIN_PUMP.get(), () -> AqStats.chainPump().stressPerBlock());
		BlockStressValues.IMPACTS.register(AqBlocks.BUCKET_CHAIN.get(), () -> AqStats.bucketChain().stressPerBlock());
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
