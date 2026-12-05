package dev.travelboy.createaquaeductus.data;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * The mod's config files.
 * <ul>
 * <li>{@code config/createaquaeductus-common.toml}: every machine number and the gameplay rules. These are the defaults; a
 * datapack file {@code data/createaquaeductus/aquaeductus/<machine>.json} (or KubeJS) can still override any field per
 * world, see {@link AqStats}.</li>
 * <li>{@code config/createaquaeductus-client.toml}: visuals only.</li>
 * </ul>
 * The common file is read once at start-up and again whenever it is saved while the game runs.
 */
public final class AqConfig {
	private AqConfig() {}

	/** The five numbers of a Create-powered lifter, as config values. */
	public static final class LifterValues {
		public final ForgeConfigSpec.IntValue maxLift;
		public final ForgeConfigSpec.DoubleValue flowPerRpm;
		public final ForgeConfigSpec.DoubleValue stressPerBlock;
		public final ForgeConfigSpec.IntValue minWaterBlocks;
		public final ForgeConfigSpec.BooleanValue drainWorldWater;

		LifterValues(ForgeConfigSpec.Builder b, String name, String what, AqStats.Lifter d) {
			b.comment(what).push(name);
			maxLift = b.comment("Highest lift in blocks (the number of body sections). Default " + d.maxLift() + ".")
				.defineInRange("maxLift", d.maxLift(), 1, 256);
			flowPerRpm = b.comment("Water lifted per tick for each RPM, in millibuckets. At 32 RPM a value of 1.0 lifts 640 mB a second. Default " + d.flowPerRpm() + ".")
				.defineInRange("flowPerRpm", d.flowPerRpm(), 0, 10000);
			stressPerBlock = b.comment("Create stress units per RPM for each block of lift. Default " + d.stressPerBlock() + ".")
				.defineInRange("stressPerBlock", d.stressPerBlock(), 0, 10000);
			minWaterBlocks = b.comment("How many water blocks must be around and below the bottom end before it draws water. Default " + d.minWaterBlocks() + ".")
				.defineInRange("minWaterBlocks", d.minWaterBlocks(), 1, 18);
			drainWorldWater = b.comment("Whether lifting uses up the water it draws from the world: one source block per 1000 mB."
				+ " Default " + d.drainWorldWater() + ".")
				.define("drainWorldWater", d.drainWorldWater());
			b.pop();
		}

		AqStats.Lifter get() {
			return new AqStats.Lifter(maxLift.get(), flowPerRpm.get(), stressPerBlock.get(), minWaterBlocks.get(), drainWorldWater.get());
		}
	}

	// ------------------------------------------------------------------ common

	public static final ForgeConfigSpec COMMON_SPEC;
	public static final LifterValues SCREW, CHAIN_PUMP, BUCKET_CHAIN;
	public static final ForgeConfigSpec.DoubleValue NORIA_FLOW;
	public static final ForgeConfigSpec.IntValue NORIA_MIN_CURRENT;
	public static final ForgeConfigSpec.DoubleValue NORIA_RPM;
	public static final ForgeConfigSpec.BooleanValue NORIA_DRAIN;
	public static final ForgeConfigSpec.IntValue CISTERN_CAPACITY;
	public static final ForgeConfigSpec.BooleanValue SOURCE_BLOCKS_ONLY;
	public static final ForgeConfigSpec.BooleanValue FEED_AQUEDUCTS;
	public static final ForgeConfigSpec.BooleanValue BUCKET_CHAIN_FROM_CISTERNS;
	public static final ForgeConfigSpec.BooleanValue BUCKET_CHAIN_FROM_WELLS;

	// ------------------------------------------------------------------ client

	public static final ForgeConfigSpec CLIENT_SPEC;
	public static final ForgeConfigSpec.BooleanValue WATER_EFFECTS;
	public static final ForgeConfigSpec.BooleanValue NORIA_DRIPS;

	static {
		ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
		b.comment("Machine values. These are the defaults for every world; a datapack file",
			"data/createaquaeductus/aquaeductus/<machine>.json overrides single fields per world (see the README).").push("machines");
		SCREW = new LifterValues(b, "archimedes_screw", "The Archimedes screw: short, fast lifts out of open water.", AqStats.SCREW_DEFAULT);
		CHAIN_PUMP = new LifterValues(b, "chain_pump", "The chain pump: a sloped trough with paddles on two chains.", AqStats.CHAIN_PUMP_DEFAULT);
		BUCKET_CHAIN = new LifterValues(b, "bucket_chain", "The bucket chain: a tall vertical lift, slow but high.", AqStats.BUCKET_CHAIN_DEFAULT);

		AqStats.Noria n = AqStats.NORIA_DEFAULT;
		b.comment("The noria, the river-driven wheel of pots.").push("noria");
		NORIA_FLOW = b.comment("Water lifted per tick while it turns, in millibuckets. Default " + n.flow() + ".")
			.defineInRange("flow", n.flow(), 0, 10000);
		NORIA_MIN_CURRENT = b.comment("How many moving water blocks must touch the bottom of the wheel to turn it. Default " + n.minCurrentBlocks() + ".")
			.defineInRange("minCurrentBlocks", n.minCurrentBlocks(), 1, 9);
		NORIA_RPM = b.comment("How fast the wheel is drawn turning, in RPM (looks only). Default " + n.rpm() + ".")
			.defineInRange("rpm", (double) n.rpm(), 0, 256);
		NORIA_DRAIN = b.comment("Whether the wheel uses up the river water it lifts. Default " + n.drainWorldWater() + ".")
			.define("drainWorldWater", n.drainWorldWater());
		b.pop();

		b.comment("The cistern, the stone tank between two lifts.").push("cistern");
		CISTERN_CAPACITY = b.comment("How much it holds, in millibuckets. Default " + AqStats.CISTERN_DEFAULT.capacity() + ".")
			.defineInRange("capacity", AqStats.CISTERN_DEFAULT.capacity(), 1000, 10_000_000);
		b.pop();
		b.pop();

		b.comment("Gameplay rules.").push("rules");
		SOURCE_BLOCKS_ONLY = b.comment("When true, only source water blocks count towards a lifter's minWaterBlocks; flowing water",
			"no longer feeds it. TerraFirmaCraft river water is made of source blocks and still counts. Default false.")
			.define("intakeSourceBlocksOnly", false);
		FEED_AQUEDUCTS = b.comment("When true, a machine whose outlet is a TerraFirmaCraft aqueduct keeps that aqueduct line full.",
			"When false, machines only pour into fluid tanks and pipes. Default true.")
			.define("feedTfcAqueducts", true);
		BUCKET_CHAIN_FROM_CISTERNS = b.comment("When true, a bucket chain can stand in a cistern and lift its water higher. Default true.")
			.define("bucketChainFromCisterns", true);
		BUCKET_CHAIN_FROM_WELLS = b.comment("When true, a bucket chain can stand in an Aqueduct Well and lift the water of the",
			"aqueduct running into it. Default true.")
			.define("bucketChainFromAqueductWells", true);
		b.pop();
		COMMON_SPEC = b.build();

		ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
		c.comment("Visuals only; nothing here changes how the machines work.").push("visuals");
		WATER_EFFECTS = c.comment("Draw the water moving inside the machines and the streams they pour. Default true.")
			.define("waterEffects", true);
		NORIA_DRIPS = c.comment("Draw the drips falling from the noria's pots as they rise. Default true.")
			.define("noriaDrips", true);
		c.pop();
		CLIENT_SPEC = c.build();
	}

	public static void register(IEventBus modBus) {
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
		ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
		modBus.addListener((ModConfigEvent.Loading e) -> changed(e.getConfig()));
		modBus.addListener((ModConfigEvent.Reloading e) -> changed(e.getConfig()));
	}

	private static void changed(ModConfig config) {
		if (config.getSpec() == COMMON_SPEC) {
			CreateAquaeductus.LOGGER.debug("Aquaeductus common config (re)loaded");
			AqStats.rebuild();
		}
	}

	/** True once the common file has been read; before that the built-in defaults are used. */
	static boolean commonLoaded() {
		return COMMON_SPEC.isLoaded();
	}

	// ------------------------------------------------------------------ safe getters (built-in default before loading)

	public static boolean sourceBlocksOnly() {
		return commonLoaded() ? SOURCE_BLOCKS_ONLY.get() : false;
	}

	public static boolean feedAqueducts() {
		return commonLoaded() ? FEED_AQUEDUCTS.get() : true;
	}

	public static boolean bucketChainFromCisterns() {
		return commonLoaded() ? BUCKET_CHAIN_FROM_CISTERNS.get() : true;
	}

	public static boolean bucketChainFromWells() {
		return commonLoaded() ? BUCKET_CHAIN_FROM_WELLS.get() : true;
	}

	public static boolean waterEffects() {
		return CLIENT_SPEC.isLoaded() ? WATER_EFFECTS.get() : true;
	}

	public static boolean noriaDrips() {
		return CLIENT_SPEC.isLoaded() ? NORIA_DRIPS.get() : true;
	}

	static AqStats.Lifter screw() {
		return commonLoaded() ? SCREW.get() : AqStats.SCREW_DEFAULT;
	}

	static AqStats.Lifter chainPump() {
		return commonLoaded() ? CHAIN_PUMP.get() : AqStats.CHAIN_PUMP_DEFAULT;
	}

	static AqStats.Lifter bucketChain() {
		return commonLoaded() ? BUCKET_CHAIN.get() : AqStats.BUCKET_CHAIN_DEFAULT;
	}

	static AqStats.Noria noria() {
		return commonLoaded() ? new AqStats.Noria(NORIA_FLOW.get(), NORIA_MIN_CURRENT.get(), NORIA_RPM.get().floatValue(), NORIA_DRAIN.get())
			: AqStats.NORIA_DEFAULT;
	}

	static AqStats.Cistern cistern() {
		return commonLoaded() ? new AqStats.Cistern(CISTERN_CAPACITY.get()) : AqStats.CISTERN_DEFAULT;
	}
}
