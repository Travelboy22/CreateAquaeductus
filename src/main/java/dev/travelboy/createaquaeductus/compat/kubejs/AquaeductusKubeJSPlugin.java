package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.travelboy.createaquaeductus.api.AquaeductusAPI;
import dev.travelboy.createaquaeductus.api.AquaeductusEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;

/**
 * KubeJS integration, loaded by KubeJS through {@code kubejs.plugins.txt} and only when KubeJS is installed; nothing else in
 * the mod touches KubeJS classes.
 * <ul>
 * <li>Server events {@code AquaeductusEvents.lifting / statusChanged / aqueductFed} (see {@link AquaeductusJSEvents}).</li>
 * <li>Binding {@code Aquaeductus}: {@link AquaeductusAPI}.</li>
 * <li>Recipe schema for {@code event.recipes.createaquaeductus.crafting_shapeless_keep_catalyst(result, ingredients, catalyst)},
 * with {@code .book(id)} to make the result a Patchouli book (see {@link #registerRecipeSchemas}).</li>
 * </ul>
 */
public class AquaeductusKubeJSPlugin extends KubeJSPlugin {
	private static boolean listenerRegistered;

	@Override
	public void init() {
		if (listenerRegistered)
			return;
		listenerRegistered = true;
		AquaeductusEvents.register(new AquaeductusEvents.Listener() {
			@Override
			public int lifting(ServerLevel level, BlockPos pos, String machine, Fluid fluid, int amount) {
				if (!AquaeductusJSEvents.LIFTING.hasListeners())
					return amount;
				LiftingKubeEvent e = new LiftingKubeEvent(level, pos, machine, fluid, amount);
				EventResult result = AquaeductusJSEvents.LIFTING.post(ScriptType.SERVER, e);
				return result.interruptFalse() ? 0 : e.getAmount();
			}

			@Override
			public void statusChanged(ServerLevel level, BlockPos pos, String machine, String oldStatus, String newStatus) {
				if (AquaeductusJSEvents.STATUS_CHANGED.hasListeners())
					AquaeductusJSEvents.STATUS_CHANGED.post(ScriptType.SERVER, new StatusChangedKubeEvent(level, pos, machine, oldStatus, newStatus));
			}

			@Override
			public void aqueductFed(ServerLevel level, BlockPos pos, String machine, BlockPos aqueduct, Fluid fluid) {
				if (AquaeductusJSEvents.AQUEDUCT_FED.hasListeners())
					AquaeductusJSEvents.AQUEDUCT_FED.post(ScriptType.SERVER, new AqueductFedKubeEvent(level, pos, machine, aqueduct, fluid));
			}
		});
	}

	@Override
	public void registerEvents() {
		AquaeductusJSEvents.GROUP.register();
	}

	@Override
	public void registerBindings(BindingsEvent event) {
		event.add("Aquaeductus", AquaeductusAPI.class);
	}

	/** The guide book's recipe type: result, ingredients, catalyst, and an optional Patchouli book id. */
	@Override
	public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
		RecipeKey<dev.latvian.mods.kubejs.item.OutputItem> result = ItemComponents.OUTPUT.key("result");
		RecipeKey<dev.latvian.mods.kubejs.item.InputItem[]> ingredients = ItemComponents.INPUT_ARRAY.key("ingredients");
		RecipeKey<dev.latvian.mods.kubejs.item.InputItem> catalyst = ItemComponents.INPUT.key("catalyst");
		RecipeKey<String> book = StringComponent.ID.key("book").defaultOptional();
		event.namespace("createaquaeductus")
			.register("crafting_shapeless_keep_catalyst", new RecipeSchema(result, ingredients, catalyst, book));
	}
}
