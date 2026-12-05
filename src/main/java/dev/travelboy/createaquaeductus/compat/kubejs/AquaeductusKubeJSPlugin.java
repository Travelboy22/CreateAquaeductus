package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;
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
 * <li>Recipe schema for {@code event.recipes.createaquaeductus.crafting_shapeless_keep_catalyst(...)}: a data file,
 * {@code data/createaquaeductus/kubejs/recipe_schema/crafting_shapeless_keep_catalyst.json}.</li>
 * </ul>
 */
public class AquaeductusKubeJSPlugin implements KubeJSPlugin {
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
	public void registerEvents(EventGroupRegistry registry) {
		registry.register(AquaeductusJSEvents.GROUP);
	}

	@Override
	public void registerBindings(BindingRegistry bindings) {
		bindings.add("Aquaeductus", AquaeductusAPI.class);
	}
}
