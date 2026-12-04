package dev.travelboy.createaquaeductus.book;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Advancement criterion {@code createaquaeductus:waterworks} with an {@code event} name, fired for players near a
 * machine when it does something for the first time after starting. Used by the tutorials in De Aquaeductu.
 * <p>Events: {@code noria_turning}, {@code water_lifted}, {@code lifted_high} (one lifter, 10 or more blocks),
 * {@code staged_lift} (a lifter drawing from a tank), {@code aqueduct_step} (water pouring down a step),
 * {@code fountain} (an outlet making a water source).
 */
public class WaterworksTrigger extends SimpleCriterionTrigger<WaterworksTrigger.Instance> {
	/** How far from the machine a player may be. */
	private static final double NEARBY = 32;

	public record Instance(Optional<ContextAwarePredicate> player, String event) implements SimpleInstance {
		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
			EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
			Codec.STRING.fieldOf("event").forGetter(Instance::event)
		).apply(i, Instance::new));
	}

	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	public void trigger(ServerPlayer player, String event) {
		trigger(player, inst -> inst.event().equals(event));
	}

	/** Fires {@code event} for every real player near {@code pos}. */
	public static void fireNear(Level level, BlockPos pos, String event) {
		if (!(level instanceof ServerLevel server))
			return;
		for (ServerPlayer p : server.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(NEARBY)))
			if (!(p instanceof FakePlayer))
				AqBook.TRIGGER.get().trigger(p, event);
	}
}
