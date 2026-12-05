package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/** The server events KubeJS scripts can listen to, as {@code AquaeductusEvents.<name>(event => ...)}. */
public interface AquaeductusJSEvents {
	EventGroup GROUP = EventGroup.of("AquaeductusEvents");

	/**
	 * A machine is about to take water this tick. {@code event.amount} can be changed with {@code event.setAmount(n)};
	 * {@code event.cancel()} stops it for this tick. Fires every tick a machine works.
	 */
	EventHandler LIFTING = GROUP.server("lifting", () -> LiftingKubeEvent.class).hasResult();
	/** A machine's status changed ({@code event.oldStatus} to {@code event.newStatus}). */
	EventHandler STATUS_CHANGED = GROUP.server("statusChanged", () -> StatusChangedKubeEvent.class);
	/** A machine started keeping a TerraFirmaCraft aqueduct full ({@code event.aqueductPos}, {@code event.fluid}). */
	EventHandler AQUEDUCT_FED = GROUP.server("aqueductFed", () -> AqueductFedKubeEvent.class);
}
