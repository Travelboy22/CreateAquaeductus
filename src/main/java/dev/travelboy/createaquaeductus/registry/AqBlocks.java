package dev.travelboy.createaquaeductus.registry;

import java.util.function.Supplier;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import dev.travelboy.createaquaeductus.aqueduct.AqueductWellBlock;
import dev.travelboy.createaquaeductus.aqueduct.CisternBlock;
import dev.travelboy.createaquaeductus.lifter.LifterHeadBlock;
import dev.travelboy.createaquaeductus.lifter.LifterKind;
import dev.travelboy.createaquaeductus.lifter.LifterSegmentBlock;
import dev.travelboy.createaquaeductus.lifter.LifterSegmentItem;
import dev.travelboy.createaquaeductus.noria.NoriaBlock;
import net.minecraft.world.item.BlockItem;
import dev.travelboy.createaquaeductus.noria.AqueductStopperBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every block and block item of the mod. */
public final class AqBlocks {
	private AqBlocks() {}

	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, CreateAquaeductus.MOD_ID);
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CreateAquaeductus.MOD_ID);

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2f).sound(SoundType.WOOD).noOcclusion()
			.pushReaction(PushReaction.BLOCK);
	}

	private static BlockBehaviour.Properties stone() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2f, 6f).sound(SoundType.STONE)
			.requiresCorrectToolForDrops().noOcclusion();
	}

	public static final RegistryObject<LifterHeadBlock> ARCHIMEDES_SCREW = block("archimedes_screw",
		() -> new LifterHeadBlock(LifterKind.ARCHIMEDES_SCREW, wood()));
	public static final RegistryObject<LifterSegmentBlock> ARCHIMEDES_SCREW_SEGMENT = segment("archimedes_screw_segment",
		LifterKind.ARCHIMEDES_SCREW);
	public static final RegistryObject<LifterHeadBlock> CHAIN_PUMP = block("chain_pump",
		() -> new LifterHeadBlock(LifterKind.CHAIN_PUMP, wood()));
	public static final RegistryObject<LifterSegmentBlock> CHAIN_PUMP_SEGMENT = segment("chain_pump_segment", LifterKind.CHAIN_PUMP);
	public static final RegistryObject<LifterHeadBlock> BUCKET_CHAIN = block("bucket_chain",
		() -> new LifterHeadBlock(LifterKind.BUCKET_CHAIN, wood()));
	public static final RegistryObject<LifterSegmentBlock> BUCKET_CHAIN_SEGMENT = segment("bucket_chain_segment",
		LifterKind.BUCKET_CHAIN);
	public static final RegistryObject<NoriaBlock> NORIA = BLOCKS.register("noria", () -> new NoriaBlock(wood()));
	static {
		ITEMS.register("noria", () -> new dev.travelboy.createaquaeductus.noria.NoriaItem(NORIA.get(), new Item.Properties()));
	}

	/** No item: placed by a machine in front of the open end of the aqueduct it feeds (see AqueductStopperBlock). */
	public static final RegistryObject<AqueductStopperBlock> AQUEDUCT_STOPPER = BLOCKS.register("aqueduct_stopper",
		() -> new AqueductStopperBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable().instabreak()
			.pushReaction(PushReaction.DESTROY)));

	public static final RegistryObject<CisternBlock> CISTERN = block("cistern", () -> new CisternBlock(stone()));
	public static final RegistryObject<AqueductWellBlock> AQUEDUCT_WELL = block("aqueduct_well", () -> new AqueductWellBlock(stone()));

	private static <B extends Block> RegistryObject<B> block(String name, Supplier<B> factory) {
		RegistryObject<B> b = BLOCKS.register(name, factory);
		ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
		return b;
	}

	private static RegistryObject<LifterSegmentBlock> segment(String name, LifterKind kind) {
		RegistryObject<LifterSegmentBlock> b = BLOCKS.register(name, () -> new LifterSegmentBlock(kind, wood()));
		ITEMS.register(name, () -> new LifterSegmentItem(b.get(), new Item.Properties()));
		return b;
	}
}
