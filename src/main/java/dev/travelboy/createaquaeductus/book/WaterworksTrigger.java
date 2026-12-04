package dev.travelboy.createaquaeductus.book;

import com.google.gson.JsonObject;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Advancement criterion {@code createaquaeductus:waterworks} with an {@code event} name, fired for players near a
 * machine when it does something for the first time after starting. Used by De Aquaeductu's milestones.
 * <p>Events: {@code noria_turning}, {@code water_lifted}, {@code lifted_high} (one lifter, 10 or more blocks),
 * {@code staged_lift} (a lifter drawing from a tank), {@code aqueduct_step} (water pouring down a step),
 * {@code fountain} (an outlet making a water source).
 */
public class WaterworksTrigger extends SimpleCriterionTrigger<WaterworksTrigger.Instance> {
	public static final ResourceLocation ID = CreateAquaeductus.id("waterworks");
	/** How far from the machine a player may be. */
	private static final double NEARBY = 32;

	public static class Instance extends AbstractCriterionTriggerInstance {
		private final String event;

		public Instance(ContextAwarePredicate player, String event) {
			super(ID, player);
			this.event = event;
		}

		public String event() {
			return event;
		}

		@Override
		public JsonObject serializeToJson(SerializationContext ctx) {
			JsonObject json = super.serializeToJson(ctx);
			json.addProperty("event", event);
			return json;
		}
	}

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@Override
	protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
		return new Instance(player, GsonHelper.getAsString(json, "event"));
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
				AqBook.TRIGGER.trigger(p, event);
	}
}
