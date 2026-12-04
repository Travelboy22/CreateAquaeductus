package dev.travelboy.createaquaeductus.book;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for De Aquaeductu, the mod's in-game guide (Cyclops Core infobook). */
public final class AqBook {
	private AqBook() {}

	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateAquaeductus.MOD_ID);
	public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CreateAquaeductus.MOD_ID);
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,
		CreateAquaeductus.MOD_ID);
	public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE,
		CreateAquaeductus.MOD_ID);

	public static final DeferredItem<BookItem> DE_AQUAEDUCTU = ITEMS.register("de_aquaeductu",
		() -> new BookItem(new Item.Properties().stacksTo(1)));
	public static final DeferredHolder<MenuType<?>, MenuType<BookMenu>> MENU = MENUS.register("de_aquaeductu",
		() -> IMenuTypeExtension.create(BookMenu::new));
	public static final DeferredHolder<RecipeSerializer<?>, KeepCatalystRecipe.Serializer> KEEP_CATALYST_SERIALIZER =
		SERIALIZERS.register("crafting_shapeless_keep_catalyst", KeepCatalystRecipe.Serializer::new);
	public static final DeferredHolder<CriterionTrigger<?>, WaterworksTrigger> TRIGGER = TRIGGERS.register("waterworks",
		WaterworksTrigger::new);

	public static void register(IEventBus modBus) {
		ITEMS.register(modBus);
		MENUS.register(modBus);
		SERIALIZERS.register(modBus);
		TRIGGERS.register(modBus);
		new BookMod(modBus);
	}
}
