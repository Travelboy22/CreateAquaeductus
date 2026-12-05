package dev.travelboy.createaquaeductus.compat.kubejs;

import dev.latvian.mods.kubejs.level.KubeLevelEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** {@code AquaeductusEvents.aqueductFed}: a machine started keeping a TerraFirmaCraft aqueduct full. */
public class AqueductFedKubeEvent implements KubeLevelEvent {
	private final ServerLevel level;
	private final BlockPos pos, aqueductPos;
	private final String machine;
	private final Fluid fluid;

	public AqueductFedKubeEvent(ServerLevel level, BlockPos pos, String machine, BlockPos aqueductPos, Fluid fluid) {
		this.level = level;
		this.pos = pos;
		this.machine = machine;
		this.aqueductPos = aqueductPos;
		this.fluid = fluid;
	}

	@Override public Level getLevel() { return level; }
	/** The machine doing the feeding. */
	public BlockPos getPos() { return pos; }
	public String getMachine() { return machine; }
	/** The aqueduct block at the machine's outlet. */
	public BlockPos getAqueductPos() { return aqueductPos; }
	public Fluid getFluid() { return fluid; }
}
