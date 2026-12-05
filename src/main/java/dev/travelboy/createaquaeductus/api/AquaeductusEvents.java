package dev.travelboy.createaquaeductus.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;

/**
 * Plain Java hooks into the machines, for other mods and for the KubeJS integration (which registers a listener here only when
 * KubeJS is installed). All hooks run on the server thread.
 * <p>
 * Machine names are {@code archimedes_screw}, {@code chain_pump}, {@code bucket_chain} and {@code noria}.
 */
public final class AquaeductusEvents {
	private AquaeductusEvents() {}

	public interface Listener {
		/**
		 * A machine is about to take {@code amount} mB of {@code fluid} in this tick. Return the amount it should take instead
		 * (0 stops it for this tick). Called every tick a machine works, so keep it cheap.
		 */
		default int lifting(ServerLevel level, BlockPos pos, String machine, Fluid fluid, int amount) {
			return amount;
		}

		/** A machine's status changed, for example from {@code no_rotation} to {@code working}. Names are lower case. */
		default void statusChanged(ServerLevel level, BlockPos pos, String machine, String oldStatus, String newStatus) {}

		/** A machine started keeping the TerraFirmaCraft aqueduct at {@code aqueduct} full of {@code fluid}. */
		default void aqueductFed(ServerLevel level, BlockPos pos, String machine, BlockPos aqueduct, Fluid fluid) {}
	}

	private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

	public static void register(Listener listener) {
		LISTENERS.add(listener);
	}

	public static boolean hasListeners() {
		return !LISTENERS.isEmpty();
	}

	// ------------------------------------------------------------------ called by the machines

	public static int lifting(ServerLevel level, BlockPos pos, String machine, Fluid fluid, int amount) {
		for (Listener l : LISTENERS)
			amount = Math.max(0, l.lifting(level, pos, machine, fluid, amount));
		return amount;
	}

	public static void statusChanged(ServerLevel level, BlockPos pos, String machine, Enum<?> oldStatus, Enum<?> newStatus) {
		if (LISTENERS.isEmpty() || oldStatus == newStatus)
			return;
		String from = oldStatus.name().toLowerCase(java.util.Locale.ROOT), to = newStatus.name().toLowerCase(java.util.Locale.ROOT);
		for (Listener l : LISTENERS)
			l.statusChanged(level, pos, machine, from, to);
	}

	public static void aqueductFed(ServerLevel level, BlockPos pos, String machine, BlockPos aqueduct, Fluid fluid) {
		for (Listener l : LISTENERS)
			l.aqueductFed(level, pos, machine, aqueduct, fluid);
	}
}
