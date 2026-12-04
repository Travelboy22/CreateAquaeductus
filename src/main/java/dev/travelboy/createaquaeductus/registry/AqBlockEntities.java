package dev.travelboy.createaquaeductus.registry;

import java.util.function.Supplier;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import dev.travelboy.createaquaeductus.aqueduct.ChannelBlockEntity;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlockEntity;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlockEntity;
import dev.travelboy.createaquaeductus.noria.NoriaBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AqBlockEntities {
	private AqBlockEntities() {}

	public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,
		CreateAquaeductus.MOD_ID);

	public static final Supplier<BlockEntityType<LifterHeadBlockEntity>> LIFTER_HEAD = TYPES.register("lifter_head",
		() -> BlockEntityType.Builder.<LifterHeadBlockEntity>of((pos, state) -> new LifterHeadBlockEntity(AqBlockEntities.LIFTER_HEAD.get(), pos, state),
			AqBlocks.ARCHIMEDES_SCREW.get(), AqBlocks.CHAIN_PUMP.get(), AqBlocks.BUCKET_CHAIN.get()).build(null));
	public static final Supplier<BlockEntityType<ChannelBlockEntity>> CHANNEL = TYPES.register("channel",
		() -> BlockEntityType.Builder.of(ChannelBlockEntity::new, AqBlocks.AQUEDUCT_CHANNEL.get(), AqBlocks.AQUEDUCT_OUTLET.get())
			.build(null));
	public static final Supplier<BlockEntityType<CisternBlockEntity>> CISTERN = TYPES.register("cistern",
		() -> BlockEntityType.Builder.of(CisternBlockEntity::new, AqBlocks.CISTERN.get()).build(null));
	public static final Supplier<BlockEntityType<NoriaBlockEntity>> NORIA = TYPES.register("noria",
		() -> BlockEntityType.Builder.of(NoriaBlockEntity::new, AqBlocks.NORIA.get()).build(null));

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, LIFTER_HEAD.get(), LifterHeadBlockEntity::capability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CHANNEL.get(), (be, side) -> be.handler());
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CISTERN.get(), (be, side) -> be.tank());
	}
}
