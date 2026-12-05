package dev.travelboy.createaquaeductus;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;

import dev.travelboy.createaquaeductus.book.AqBook;
import dev.travelboy.createaquaeductus.client.AqClient;
import dev.travelboy.createaquaeductus.data.AqConfig;
import dev.travelboy.createaquaeductus.data.AqStats;
import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import dev.travelboy.createaquaeductus.registry.AqBlocks;
import dev.travelboy.createaquaeductus.registry.AqCreativeTab;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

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

	public CreateAquaeductus() {
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		AqConfig.register(modBus);
		AqBlocks.BLOCKS.register(modBus);
		AqBlocks.ITEMS.register(modBus);
		AqBlockEntities.TYPES.register(modBus);
		AqCreativeTab.TABS.register(modBus);
		AqBook.register(modBus);
		modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
			registerStress();
			AqBook.registerTrigger();
		}));
		MinecraftForge.EVENT_BUS.addListener(AqStats::onAddReloadListeners);

		if (FMLEnvironment.dist.isClient())
			AqClient.init(modBus);
	}

	/** Base stress (per RPM) shown in Create's item tooltips; the real impact grows with the lift height. */
	private static void registerStress() {
		BlockStressValues.IMPACTS.register(AqBlocks.ARCHIMEDES_SCREW.get(), () -> AqStats.screw().stressPerBlock());
		BlockStressValues.IMPACTS.register(AqBlocks.CHAIN_PUMP.get(), () -> AqStats.chainPump().stressPerBlock());
		BlockStressValues.IMPACTS.register(AqBlocks.BUCKET_CHAIN.get(), () -> AqStats.bucketChain().stressPerBlock());
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}
}
