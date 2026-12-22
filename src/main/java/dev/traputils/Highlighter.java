package dev.traputils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ищет криво поставленные блоки (понемногу каждый тик) и рисует рамки. */
public final class Highlighter {
	public static final String[] COLOR_NAMES = {"Красный", "Зелёный", "Голубой", "Жёлтый", "Фиолетовый"};
	private static final int[] COLORS = {0xFF3030, 0x30FF30, 0x30D0FF, 0xFFE030, 0xD040FF};
	public static final Direction[] DIRECTIONS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	private static final int SECTIONS_PER_TICK = 8;
	private static final int MAX_BOXES = 3000;
	private static final double LABEL_RANGE = 24;

	private static final List<SectionPos> queue = new ArrayList<>();
	private static final List<BlockPos> scanning = new ArrayList<>();
	private static List<BlockPos> found = List.of();
	private static final List<DripstoneDamage.Label> scanningLabels = new ArrayList<>();
	private static List<DripstoneDamage.Label> labels = List.of();
	private static ClientLevel lastLevel;
	private static int cursor;
	private static BlockPos center = BlockPos.ZERO;

	private Highlighter() {
	}

	public static int count() {
		return found.size();
	}

	/** Сбросить результаты, например после смены настроек. */
	public static void reset() {
		queue.clear();
		scanning.clear();
		found = List.of();
		scanningLabels.clear();
		labels = List.of();
		cursor = 0;
	}

	public static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level != lastLevel) {
			lastLevel = level;
			reset();
		}
		Config config = Config.get();
		if (level == null || client.player == null || (!config.enabled && !config.damageLabels)) {
			reset();
			return;
		}

		if (cursor >= queue.size()) {
			// проход закончен: показываем результат и начинаем новый
			if (!queue.isEmpty()) publish();
			startPass(client, level, config.radius);
		}

		int scanned = 0;
		while (cursor < queue.size() && scanned < SECTIONS_PER_TICK) {
			if (scanSection(level, queue.get(cursor++), config)) scanned++;
		}
	}

	private static void publish() {
		List<BlockPos> result = new ArrayList<>(scanning);
		if (result.size() > MAX_BOXES) {
			result.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
			result = new ArrayList<>(result.subList(0, MAX_BOXES));
		}
		found = result;
		labels = new ArrayList<>(scanningLabels);
	}

	private static void startPass(Minecraft client, ClientLevel level, int radius) {
		queue.clear();
		scanning.clear();
		scanningLabels.clear();
		cursor = 0;
		center = client.player.blockPosition();

		int minY = Math.max(level.getMinSectionY(), SectionPos.blockToSectionCoord(center.getY() - radius));
		int maxY = Math.min(level.getMaxSectionY(), SectionPos.blockToSectionCoord(center.getY() + radius));
		for (int x = SectionPos.blockToSectionCoord(center.getX() - radius); x <= SectionPos.blockToSectionCoord(center.getX() + radius); x++) {
			for (int z = SectionPos.blockToSectionCoord(center.getZ() - radius); z <= SectionPos.blockToSectionCoord(center.getZ() + radius); z++) {
				for (int y = minY; y <= maxY; y++) {
					queue.add(SectionPos.of(x, y, z));
				}
			}
		}
		if (queue.isEmpty()) {
			found = List.of();
			labels = List.of();
		}
	}

	/** @return true, если секцию пришлось перебирать по блокам */
	private static boolean scanSection(ClientLevel level, SectionPos pos, Config config) {
		ChunkAccess chunk = level.getChunkSource().getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false);
		if (chunk == null) return false;

		LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(pos.y()));
		if (section.hasOnlyAir() || !section.maybeHas(state -> isWanted(state, config))) return false;

		int radiusSq = config.radius * config.radius;
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					BlockState state = section.getBlockState(x, y, z);
					if (!isWanted(state, config)) continue;
					BlockPos block = new BlockPos(pos.minBlockX() + x, pos.minBlockY() + y, pos.minBlockZ() + z);
					if (block.distSqr(center) > radiusSq) continue;
					if (config.enabled && isCrooked(state, config)) scanning.add(block);
					if (config.damageLabels && DripstoneDamage.isTip(state)) {
						DripstoneDamage.Label label = DripstoneDamage.label(level, block, state);
						if (label != null) scanningLabels.add(label);
					}
				}
			}
		}
		return true;
	}

	private static boolean isWanted(BlockState state, Config config) {
		return (config.enabled && isCrooked(state, config))
				|| (config.damageLabels && DripstoneDamage.isTip(state));
	}

	/** Главное правило: у каких блоков поворот считается кривым. */
	static boolean isCrooked(BlockState state, Config config) {
		if (state.getBlock() instanceof GlazedTerracottaBlock) {
			return config.terracotta
					&& state.getValue(BlockStateProperties.HORIZONTAL_FACING) != DIRECTIONS[Math.floorMod(config.terracottaDirection, 4)];
		}
		// Незерак, камень и т.п. не имеют оси, поэтому не подсвечиваются никогда
		if (!state.hasProperty(BlockStateProperties.AXIS)) return false;
		if (state.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y) return false;
		return state.is(BlockTags.LOGS) ? config.logs : config.pillars;
	}

	public static void render() {
		Config config = Config.get();
		if (config.enabled) renderBoxes(config);
		if (config.damageLabels) renderLabels();
	}

	// Рамки и надписи проверяются по глубине: за стенами их не видно
	private static void renderBoxes(Config config) {
		int rgb = COLORS[Math.floorMod(config.color, COLORS.length)];
		GizmoStyle style = GizmoStyle.strokeAndFill(0xFF000000 | rgb, 2.0f, 0x40000000 | rgb);
		for (BlockPos pos : found) {
			// чуть больше блока, чтобы грани не мерцали
			Gizmos.cuboid(new AABB(pos).inflate(0.002), style);
		}
	}

	private static void renderLabels() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) return;
		Vec3 eye = client.player.getEyePosition();
		for (DripstoneDamage.Label label : labels) {
			Vec3 middle = Vec3.atCenterOf(label.pos());
			if (middle.distanceToSqr(eye) > LABEL_RANGE * LABEL_RANGE) continue;
			// сдвигаем надпись к игроку, чтобы её не перекрывала модель капельника
			Vec3 toEye = new Vec3(eye.x - middle.x, 0, eye.z - middle.z).normalize().scale(0.45);
			Gizmos.billboardText(label.text(), middle.add(toEye),
					TextGizmo.Style.forColorAndCentered(label.color()).withScale(0.24f));
		}
	}
}
