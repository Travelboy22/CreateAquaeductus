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
 * Every machine number of the mod. The base values come from the common config ({@link AqConfig}); a datapack (or KubeJS)
 * can override single fields per world with a file {@code data/createaquaeductus/aquaeductus/<name>.json}, where a field left
 * out keeps the config value. The mod ships no such files.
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

	/** The cistern, the stone tank between two lifters. */
	public record Cistern(int capacity) {
		public static Codec<Cistern> codec(Cistern d) {
			return RecordCodecBuilder.create(i -> i.group(
				Codec.intRange(1000, 10_000_000).optionalFieldOf("capacity", d.capacity).forGetter(Cistern::capacity)
			).apply(i, Cistern::new));
		}
	}

	public static final Lifter SCREW_DEFAULT = new Lifter(6, 2.0, 1.0, 2, false);
	public static final Lifter CHAIN_PUMP_DEFAULT = new Lifter(8, 1.25, 1.0, 2, false);
	public static final Lifter BUCKET_CHAIN_DEFAULT = new Lifter(16, 0.5, 1.5, 2, false);
	public static final Noria NORIA_DEFAULT = new Noria(10, 1, 2f, false);
	public static final Cistern CISTERN_DEFAULT = new Cistern(8000);

	private static Lifter screw = SCREW_DEFAULT, chainPump = CHAIN_PUMP_DEFAULT, bucketChain = BUCKET_CHAIN_DEFAULT;
	private static Noria noria = NORIA_DEFAULT;
	private static Cistern cistern = CISTERN_DEFAULT;
	/** The datapack files from the last reload, kept so a config change can be merged with them again. */
	private static Map<ResourceLocation, JsonElement> files = Map.of();

	public static Lifter screw() { return screw; }
	public static Lifter chainPump() { return chainPump; }
	public static Lifter bucketChain() { return bucketChain; }
	public static Noria noria() { return noria; }
	public static Cistern cistern() { return cistern; }

	public static void onAddReloadListeners(AddReloadListenerEvent event) {
		event.addListener(new Loader());
	}

	/** Works the values out again from the config and the last datapack files. Called on reload and on config changes. */
	public static synchronized void rebuild() {
		screw = read("archimedes_screw", Lifter.codec(AqConfig.screw()), AqConfig.screw());
		chainPump = read("chain_pump", Lifter.codec(AqConfig.chainPump()), AqConfig.chainPump());
		bucketChain = read("bucket_chain", Lifter.codec(AqConfig.bucketChain()), AqConfig.bucketChain());
		noria = read("noria", Noria.codec(AqConfig.noria()), AqConfig.noria());
		cistern = read("cistern", Cistern.codec(AqConfig.cistern()), AqConfig.cistern());
		CreateAquaeductus.LOGGER.info("Aquaeductus machine values: screw {}, chain pump {}, bucket chain {}, noria {}, cistern {}",
			screw, chainPump, bucketChain, noria, cistern);
	}

	private static <T> T read(String name, Codec<T> codec, T fallback) {
		JsonElement json = files.get(CreateAquaeductus.id(name));
		if (json == null)
			return fallback;
		return codec.parse(JsonOps.INSTANCE, json)
			.resultOrPartial(err -> CreateAquaeductus.LOGGER.error("Bad aquaeductus/{}.json: {}", name, err))
			.orElse(fallback);
	}

	private static final Gson GSON = new GsonBuilder().create();

	private static final class Loader extends SimpleJsonResourceReloadListener {
		Loader() { super(GSON, "aquaeductus"); }

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> loaded, ResourceManager rm, ProfilerFiller profiler) {
			files = Map.copyOf(loaded);
			rebuild();
		}
	}
}
