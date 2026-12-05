package dev.travelboy.createaquaeductus.aqueduct;

import dev.travelboy.createaquaeductus.registry.AqBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing: it is only there so the well's water surface can be drawn. */
public class AqueductWellBlockEntity extends BlockEntity {
	public AqueductWellBlockEntity(BlockPos pos, BlockState state) {
		super(AqBlockEntities.AQUEDUCT_WELL.get(), pos, state);
	}
}
