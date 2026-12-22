package dev.traputils;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;

/** Расчёт урона от сталагмитов и падающих сталактитов. */
public final class DripstoneDamage {
	public record Label(BlockPos pos, String text, int color) {
	}

	private static final int MAX_HEIGHT = 64;
	private static final int FULL_HEALTH = 20;

	private DripstoneDamage() {
	}

	public static boolean isTip(BlockState state) {
		if (!state.is(Blocks.POINTED_DRIPSTONE)) return false;
		DripstoneThickness thickness = state.getValue(BlockStateProperties.DRIPSTONE_THICKNESS);
		return thickness == DripstoneThickness.TIP || thickness == DripstoneThickness.TIP_MERGE;
	}

	/** @return надпись для острия или null, если считать нечего */
	public static Label label(ClientLevel level, BlockPos tip, BlockState state) {
		return state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.UP
				? stalagmite(level, tip, state)
				: stalactite(level, tip);
	}

	private static Label stalagmite(ClientLevel level, BlockPos tip, BlockState state) {
		int height = 0;
		// вода и паутина гасят падение
		boolean softened = !state.getFluidState().isEmpty();
		for (BlockPos pos = tip.above(); height < MAX_HEIGHT && isShaft(level, pos); pos = pos.above()) {
			BlockState inside = level.getBlockState(pos);
			if (!inside.getFluidState().isEmpty() || inside.is(Blocks.COBWEB)) softened = true;
			height++;
		}
		if (height == 0) return null;
		// остриё высотой 11/16: floor(2 * (height + 0.3125) - 1)
		int damage = softened ? 0 : 2 * height - 1;
		return make(tip, height, damage);
	}

	private static Label stalactite(ClientLevel level, BlockPos tip) {
		int height = 0;
		for (BlockPos pos = tip.below(); height < MAX_HEIGHT && !level.isOutsideBuildHeight(pos) && isPassable(level, pos); pos = pos.below()) {
			height++;
		}
		if (height == 0) return null;

		int length = 1;
		for (BlockPos pos = tip.above(); length < MAX_HEIGHT && isHanging(level.getBlockState(pos)); pos = pos.above()) {
			length++;
		}
		int damage = Math.min(40, (height - 1) * Math.max(length, 6));
		return make(tip, height, damage);
	}

	private static Label make(BlockPos tip, int height, int damage) {
		int color = damage >= FULL_HEALTH ? 0xFFFF4040 : damage > 0 ? 0xFFFFE030 : 0xFFAAAAAA;
		String text = damage + " урона (" + height + " бл.)";
		return new Label(tip, text, color);
	}

	private static boolean isHanging(BlockState state) {
		return state.is(Blocks.POINTED_DRIPSTONE)
				&& state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.DOWN;
	}

	private static boolean isPassable(ClientLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Пустая клетка со стенами с четырёх сторон. */
	private static boolean isShaft(ClientLevel level, BlockPos pos) {
		if (level.isOutsideBuildHeight(pos) || !isPassable(level, pos)) return false;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (isPassable(level, pos.relative(side))) return false;
		}
		return true;
	}
}
