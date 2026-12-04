package dev.travelboy.createaquaeductus.book;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for De Aquaeductu, the mod's Patchouli guide book: its recipe type and its advancement criterion. */
public final class AqBook {
	private AqBook() {}

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,
		CreateAquaeductus.MOD_ID);
	public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE,
		CreateAquaeductus.MOD_ID);

	/** The Patchouli book id (data/createaquaeductus/patchouli_books/de_aquaeductu). */
	public static final String BOOK_ID = CreateAquaeductus.MOD_ID + ":de_aquaeductu";
	public static final DeferredHolder<RecipeSerializer<?>, KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final DeferredHolder<CriterionTrigger<?>, WaterworksTrigger> TRIGGER = TRIGGERS.register("waterworks",
		WaterworksTrigger::new);

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
		TRIGGERS.register(modBus);
	}
}
