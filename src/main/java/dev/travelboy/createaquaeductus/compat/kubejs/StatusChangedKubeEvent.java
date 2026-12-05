package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.level.KubeLevelEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * {@code AquaeductusEvents.statusChanged}. Lifter statuses: working, no_rotation, no_body, too_tall, no_water, no_outlet,
 * outlet_full, overstressed, backwards, obstructed. Noria statuses: turning, no_current, no_outlet, blocked.
 */
public class StatusChangedKubeEvent implements KubeLevelEvent {
	private final ServerLevel level;
	private final BlockPos pos;
	private final String machine, oldStatus, newStatus;

	public StatusChangedKubeEvent(ServerLevel level, BlockPos pos, String machine, String oldStatus, String newStatus) {
		this.level = level;
		this.pos = pos;
		this.machine = machine;
		this.oldStatus = oldStatus;
		this.newStatus = newStatus;
	}

	@Override public Level getLevel() { return level; }
	public BlockPos getPos() { return pos; }
	public String getMachine() { return machine; }
	public String getOldStatus() { return oldStatus; }
	public String getNewStatus() { return newStatus; }
}
