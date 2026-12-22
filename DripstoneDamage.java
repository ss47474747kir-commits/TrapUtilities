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
	public record Label(BlockPos pos, String text, int color) {}
	private static final int MAX_HEIGHT = 64;
	private DripstoneDamage() {}

	public static boolean isTip(BlockState state) {
		if (!state.is(Blocks.POINTED_DRIPSTONE)) return false;
		DripstoneThickness thickness = state.getValue(BlockStateProperties.DRIPSTONE_THICKNESS);
		return thickness == DripstoneThickness.TIP || thickness == DripstoneThickness.TIP_MERGE;
	}

	public static Label label(ClientLevel level, BlockPos tip, BlockState state) {
		return state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.UP
				? stalagmite(level, tip, state) : stalactite(level, tip);
	}

	private static Label stalagmite(ClientLevel level, BlockPos tip, BlockState state) {
		int height = 0;
		boolean softened = !state.getFluidState().isEmpty();
		for (BlockPos pos = tip.above(); height < MAX_HEIGHT && !level.isOutsideBuildHeight(pos); pos = pos.above()) {
			BlockState inside = level.getBlockState(pos);
			if (!inside.getCollisionShape(level, pos).isEmpty()) {
				if (softensFall(inside)) softened = true;
				else break;
			}
			if (!inside.getFluidState().isEmpty()) softened = true;
			height++;
		}
		if (height == 0) return null;
		int rawDamage = softened ? 0 : 2 * height - 1;
		return make(tip, height, applyTarget(rawDamage), rawDamage);
	}

	private static Label stalactite(ClientLevel level, BlockPos tip) {
		int height = 0;
		boolean softened = false;
		for (BlockPos pos = tip.below(); height < MAX_HEIGHT && !level.isOutsideBuildHeight(pos); pos = pos.below()) {
			BlockState inside = level.getBlockState(pos);
			if (!inside.getCollisionShape(level, pos).isEmpty()) {
				if (softensFall(inside)) { softened = true; height++; continue; }
				break;
			}
			if (!inside.getFluidState().isEmpty()) softened = true;
			height++;
		}
		if (height == 0) return null;
		int length = 1;
		for (BlockPos pos = tip.above(); length < MAX_HEIGHT && isHanging(level.getBlockState(pos)); pos = pos.above()) length++;
		int rawDamage = softened ? 0 : Math.min(40, (height - 1) * Math.max(length, 6));
		return make(tip, height, applyTarget(rawDamage), rawDamage);
	}

	private static boolean softensFall(BlockState state) {
		return state.is(Blocks.WATER) || state.is(Blocks.COBWEB) || state.is(Blocks.LADDER)
				|| state.is(Blocks.VINE) || state.is(Blocks.SWEET_BERRY_BUSH)
				|| state.is(Blocks.POWDER_SNOW);
	}

	private static int applyTarget(int damage) {
		Config c = Config.get();
		double reduced = damage;
		if (c.targetArmor == 2) {
			// Полный комплект алмазной/незеритовой брони: 20 брони и 8 toughness.
			double effectiveArmor = Math.max(4.0, Math.min(20.0, 20.0 - damage / 4.0));
			reduced *= 1.0 - effectiveArmor / 25.0;
		} else if (c.targetArmor == 1) {
			// Невесомость IV: 12 очков защиты от падения (48%).
			reduced *= 0.52;
		}
		return Math.max(0, (int)Math.ceil(reduced));
	}

	private static int blocksUntilLethal(int rawDamage, int effectiveHealth) {
		for (int extra = 1; extra <= MAX_HEIGHT; extra++) {
			if (applyTarget(rawDamage + extra * 2) >= effectiveHealth) return extra;
		}
		return -1;
	}

	private static Label make(BlockPos tip, int height, int damage, int rawDamage) {
		Config c = Config.get();
		int available = Math.max(1, c.targetHealth + c.targetAbsorption);
		boolean lethal = damage >= available && damage > 0;
		boolean savedByTotem = lethal && c.targetTotem;
		int missing = lethal ? 0 : blocksUntilLethal(rawDamage, available);
		int color = lethal && !savedByTotem ? 0xFFFF5555 : damage > 0 ? 0xFFFFD166 : 0xFF75D6A0;
		String result = lethal && !savedByTotem ? "УБЬЁТ" : "НЕ УБЬЁТ";
		String text = damage + " | " + result;
		if (savedByTotem) text += " (тотем)";
		if (missing > 0) text += " | не хватает " + missing + " бл.";
		return new Label(tip, text, color);
	}

	private static boolean isHanging(BlockState state) {
		return state.is(Blocks.POINTED_DRIPSTONE)
				&& state.getValue(BlockStateProperties.VERTICAL_DIRECTION) == Direction.DOWN;
	}
}
