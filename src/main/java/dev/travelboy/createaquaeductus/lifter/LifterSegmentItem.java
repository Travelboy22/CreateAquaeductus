package dev.travelboy.createaquaeductus.lifter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Right-click a lifter head or one of its segments with a segment to add the next segment at the bottom end, in the right
 * diagonal spot. Anywhere else it places like a normal block, facing the way you look.
 */
public class LifterSegmentItem extends BlockItem {
	private final LifterSegmentBlock segment;

	public LifterSegmentItem(LifterSegmentBlock block, Properties props) {
		super(block, props);
		this.segment = block;
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		Level level = ctx.getLevel();
		BlockPos clicked = ctx.getClickedPos();
		BlockState state = level.getBlockState(clicked);
		Player player = ctx.getPlayer();
		if (player != null && player.isShiftKeyDown())
			return super.useOn(ctx);

		Direction facing;
		boolean upper;
		if (state.getBlock() instanceof LifterHeadBlock head && head.kind == segment.kind) {
			facing = state.getValue(LifterHeadBlock.HORIZONTAL_FACING);
			upper = head.kind.headUpper();
		} else if (state.getBlock() instanceof LifterSegmentBlock seg && seg.kind == segment.kind) {
			facing = state.getValue(LifterSegmentBlock.FACING);
			upper = state.getValue(LifterSegmentBlock.UPPER);
		} else {
			return super.useOn(ctx);
		}

		LifterKind kind = segment.kind;
		BlockPos pos = clicked;
		for (int i = 0; i < 512; i++) {
			BlockPos next = kind.next(pos, facing, upper);
			boolean nextUpper = kind.nextUpper(upper);
			BlockState there = level.getBlockState(next);
			if (there.getBlock() == segment && there.getValue(LifterSegmentBlock.FACING) == facing) {
				pos = next;
				upper = nextUpper;
				continue;
			}
			if (!level.isInWorldBounds(next) || !(there.isAir() || there.canBeReplaced()))
				return InteractionResult.FAIL;
			if (!level.isClientSide) {
				BlockState placed = com.simibubi.create.foundation.block.ProperWaterloggedBlock.withWater(level,
					LifterSegmentBlock.with(segment.defaultBlockState(), facing, nextUpper), next);
				level.setBlock(next, placed, 3);
				SoundType sound = placed.getSoundType(level, next, player);
				level.playSound(null, next, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2f, sound.getPitch() * 0.8f);
				level.gameEvent(GameEvent.BLOCK_PLACE, next, GameEvent.Context.of(player, placed));
				ItemStack stack = ctx.getItemInHand();
				if (player == null || !player.getAbilities().instabuild)
					stack.shrink(1);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		return InteractionResult.FAIL;
	}
}
