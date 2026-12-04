package dev.travelboy.createaquaeductus.registry;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import dev.travelboy.createaquaeductus.aqueduct.ChannelBlockEntity;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Block entity types. Fluid capabilities are exposed by each block entity's getCapability. */
public final class AqBlockEntities {
	private AqBlockEntities() {}

	public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,
		CreateAquaeductus.MOD_ID);

	public static final RegistryObject<BlockEntityType<LifterHeadBlockEntity>> LIFTER_HEAD = TYPES.register("lifter_head",
		() -> BlockEntityType.Builder.<LifterHeadBlockEntity>of((pos, state) -> new LifterHeadBlockEntity(AqBlockEntities.LIFTER_HEAD.get(), pos, state),
			AqBlocks.ARCHIMEDES_SCREW.get(), AqBlocks.CHAIN_PUMP.get(), AqBlocks.BUCKET_CHAIN.get()).build(null));
	public static final RegistryObject<BlockEntityType<ChannelBlockEntity>> CHANNEL = TYPES.register("channel",
		() -> BlockEntityType.Builder.of(ChannelBlockEntity::new, AqBlocks.AQUEDUCT_CHANNEL.get(), AqBlocks.AQUEDUCT_OUTLET.get())
			.build(null));
	public static final RegistryObject<BlockEntityType<CisternBlockEntity>> CISTERN = TYPES.register("cistern",
		() -> BlockEntityType.Builder.of(CisternBlockEntity::new, AqBlocks.CISTERN.get()).build(null));
	public static final RegistryObject<BlockEntityType<NoriaBlockEntity>> NORIA = TYPES.register("noria",
		() -> BlockEntityType.Builder.of(NoriaBlockEntity::new, AqBlocks.NORIA.get()).build(null));
}
