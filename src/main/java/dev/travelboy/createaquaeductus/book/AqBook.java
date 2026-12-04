package dev.travelboy.createaquaeductus.book;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registrations for De Aquaeductu, the mod's Patchouli guide book: its recipe type and its advancement criterion. */
public final class AqBook {
	private AqBook() {}

	/** The Patchouli book id (data/createaquaeductus/patchouli_books/de_aquaeductu). */
	public static final String BOOK_ID = CreateAquaeductus.MOD_ID + ":de_aquaeductu";

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,
		CreateAquaeductus.MOD_ID);
	public static final RegistryObject<KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final WaterworksTrigger TRIGGER = new WaterworksTrigger();

	public static void register(IEventBus modBus) {
		SERIALIZERS.register(modBus);
	}

	/** Called during common setup. */
	public static void registerTrigger() {
		CriteriaTriggers.register(TRIGGER);
	}
}
