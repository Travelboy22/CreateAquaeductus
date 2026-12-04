package dev.travelboy.createaquaeductus.data;

import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Every machine number of the mod, loaded from datapacks so packs and KubeJS can change them.
 * Files live at {@code data/createaquaeductus/aquaeductus/<name>.json}; a field left out keeps its default.
 * The values are read on the server only. Block entities send what the client needs (stress, flow) in their sync data.
 */
public final class AqStats {
	private AqStats() {}

	/** A Create-powered lifter (screw, chain pump, bucket chain). */
	public record Lifter(int maxLift, double flowPerRpm, double stressPerBlock, int minWaterBlocks, boolean drainWorldWater) {
		public static Codec<Lifter> codec(Lifter d) {
			return RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(1, 256).optionalFieldOf("max_lift", d.maxLift).forGetter(Lifter::maxLift),
				Codec.doubleRange(0, 10000).optionalFieldOf("flow_per_rpm", d.flowPerRpm).forGetter(Lifter::flowPerRpm),
				Codec.doubleRange(0, 10000).optionalFieldOf("stress_per_block", d.stressPerBlock).forGetter(Lifter::stressPerBlock),
				Codec.intRange(1, 18).optionalFieldOf("min_water_blocks", d.minWaterBlocks).forGetter(Lifter::minWaterBlocks),
				Codec.BOOL.optionalFieldOf("drain_world_water", d.drainWorldWater).forGetter(Lifter::drainWorldWater)
			).apply(i, Lifter::new));
		}
	}

	/** The river-driven noria. */
	public record Noria(double flow, int minCurrentBlocks, float rpm, boolean drainWorldWater) {
		public static Codec<Noria> codec(Noria d) {
			return RecordCodecBuilder.create(i -> i.group(
				Codec.doubleRange(0, 10000).optionalFieldOf("flow", d.flow).forGetter(Noria::flow),
				Codec.intRange(1, 9).optionalFieldOf("min_current_blocks", d.minCurrentBlocks).forGetter(Noria::minCurrentBlocks),
				Codec.floatRange(0, 256).optionalFieldOf("rpm", d.rpm).forGetter(Noria::rpm),
				Codec.BOOL.optionalFieldOf("drain_world_water", d.drainWorldWater).forGetter(Noria::drainWorldWater)
			).apply(i, Noria::new));
		}
	}

	/** Channels, outlets and cisterns. */
	public record Aqueduct(int maxLevelRun, int channelCapacity, int transferRate, int outletPourRate, boolean outletPlacesSources,
			int cisternCapacity) {
		public static Codec<Aqueduct> codec(Aqueduct d) {
			return RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(0, 4096).optionalFieldOf("max_level_run", d.maxLevelRun).forGetter(Aqueduct::maxLevelRun),
				Codec.intRange(10, 1_000_000).optionalFieldOf("channel_capacity", d.channelCapacity).forGetter(Aqueduct::channelCapacity),
				Codec.intRange(1, 1_000_000).optionalFieldOf("transfer_rate", d.transferRate).forGetter(Aqueduct::transferRate),
				Codec.intRange(1, 1_000_000).optionalFieldOf("outlet_pour_rate", d.outletPourRate).forGetter(Aqueduct::outletPourRate),
				Codec.BOOL.optionalFieldOf("outlet_places_sources", d.outletPlacesSources).forGetter(Aqueduct::outletPlacesSources),
				Codec.intRange(1000, 10_000_000).optionalFieldOf("cistern_capacity", d.cisternCapacity).forGetter(Aqueduct::cisternCapacity)
			).apply(i, Aqueduct::new));
		}
	}

	public static final Lifter SCREW_DEFAULT = new Lifter(6, 2.0, 1.0, 2, false);
	public static final Lifter CHAIN_PUMP_DEFAULT = new Lifter(8, 1.25, 1.0, 2, false);
	public static final Lifter BUCKET_CHAIN_DEFAULT = new Lifter(16, 0.5, 1.5, 2, false);
	public static final Noria NORIA_DEFAULT = new Noria(10, 1, 2f, false);
	public static final Aqueduct AQUEDUCT_DEFAULT = new Aqueduct(32, 1000, 100, 100, true, 8000);

	private static Lifter screw = SCREW_DEFAULT, chainPump = CHAIN_PUMP_DEFAULT, bucketChain = BUCKET_CHAIN_DEFAULT;
	private static Noria noria = NORIA_DEFAULT;
	private static Aqueduct aqueduct = AQUEDUCT_DEFAULT;

	public static Lifter screw() { return screw; }
	public static Lifter chainPump() { return chainPump; }
	public static Lifter bucketChain() { return bucketChain; }
	public static Noria noria() { return noria; }
	public static Aqueduct aqueduct() { return aqueduct; }

	/** For GameTests: replace the aqueduct values for a moment. */
	public static void setAqueductForTest(Aqueduct a) { aqueduct = a; }

	public static void onAddReloadListeners(AddReloadListenerEvent event) {
		event.addListener(new Loader());
	}

	private static final Gson GSON = new GsonBuilder().create();

	private static final class Loader extends SimpleJsonResourceReloadListener {
		Loader() { super(GSON, "aquaeductus"); }

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
			screw = read(files, "archimedes_screw", Lifter.codec(SCREW_DEFAULT), SCREW_DEFAULT);
			chainPump = read(files, "chain_pump", Lifter.codec(CHAIN_PUMP_DEFAULT), CHAIN_PUMP_DEFAULT);
			bucketChain = read(files, "bucket_chain", Lifter.codec(BUCKET_CHAIN_DEFAULT), BUCKET_CHAIN_DEFAULT);
			noria = read(files, "noria", Noria.codec(NORIA_DEFAULT), NORIA_DEFAULT);
			aqueduct = read(files, "aqueduct", Aqueduct.codec(AQUEDUCT_DEFAULT), AQUEDUCT_DEFAULT);
			CreateAquaeductus.LOGGER.info("Loaded Aquaeductus machine values: screw {}, chain pump {}, bucket chain {}, noria {}, aqueduct {}",
				screw, chainPump, bucketChain, noria, aqueduct);
		}

		private static <T> T read(Map<ResourceLocation, JsonElement> files, String name, Codec<T> codec, T fallback) {
			JsonElement json = files.get(CreateAquaeductus.id(name));
			if (json == null)
				return fallback;
			return codec.parse(JsonOps.INSTANCE, json)
				.resultOrPartial(err -> CreateAquaeductus.LOGGER.error("Bad aquaeductus/{}.json: {}", name, err))
				.orElse(fallback);
		}
	}
}
