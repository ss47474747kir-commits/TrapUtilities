package dev.traputils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class MenuScreen extends Screen {
	private static final int[] RADII = {16, 32, 48, 64};
	private static final String[] DIRECTION_NAMES = {"север", "восток", "юг", "запад"};

	private int row;

	public MenuScreen() {
		super(Component.literal("TrapUtilities"));
	}

	@Override
	protected void init() {
		row = 0;
		Config c = Config.get();
		option(() -> "Подсветка кривых блоков: " + onOff(c.enabled), () -> c.enabled = !c.enabled);
		option(() -> "Брёвна и древесина: " + onOff(c.logs), () -> c.logs = !c.logs);
		option(() -> "Сланец, базальт и др.: " + onOff(c.pillars), () -> c.pillars = !c.pillars);
		option(() -> "Глазурованная керамика: " + onOff(c.terracotta), () -> c.terracotta = !c.terracotta);
		option(() -> "Верный поворот керамики: " + DIRECTION_NAMES[Math.floorMod(c.terracottaDirection, 4)],
				() -> c.terracottaDirection = (c.terracottaDirection + 1) % 4);
		option(() -> "Урон на капельниках: " + onOff(c.damageLabels), () -> c.damageLabels = !c.damageLabels);
		option(() -> "Радиус: " + c.radius, () -> c.radius = nextRadius(c.radius));
		option(() -> "Цвет: " + Highlighter.COLOR_NAMES[Math.floorMod(c.color, Highlighter.COLOR_NAMES.length)],
				() -> c.color = (c.color + 1) % Highlighter.COLOR_NAMES.length);
		option(() -> "Броня цели: " + armorName(c.targetArmor), () -> c.targetArmor = (c.targetArmor + 1) % 3);
		option(() -> "Здоровье цели: " + c.targetHealth, () -> c.targetHealth = c.targetHealth >= 20 ? 2 : c.targetHealth + 2);
		option(() -> "Поглощение: " + c.targetAbsorption, () -> c.targetAbsorption = c.targetAbsorption >= 16 ? 0 : c.targetAbsorption + 2);
		option(() -> "Тотем: " + onOff(c.targetTotem), () -> c.targetTotem = !c.targetTotem);

		addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
				.bounds(width / 2 - 112, top() + row * 22 + 40, 224, 19).build());
	}

	private void option(Supplier<String> label, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			action.run();
			Config.save();
			Highlighter.reset();
			button.setMessage(Component.literal(label.get()));
		}).bounds(width / 2 - 112, top() + row++ * 22 + 40, 224, 19).build());
	}

	private static String armorName(int value) {
		return switch (Math.floorMod(value, 3)) {
			case 1 -> "Невесомость IV";
			case 2 -> "полный комплект";
			default -> "без защиты";
		};
	}

	private int top() {
		return Math.max(18, height / 2 - 145);
	}

	private static String onOff(boolean value) {
		return value ? "вкл" : "выкл";
	}

	private static int nextRadius(int current) {
		for (int radius : RADII) {
			if (radius > current) return radius;
		}
		return RADII[0];
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, width, height, 0xB9101420);
		int panelWidth = 270;
		int panelHeight = 350;
		int left = (width - panelWidth) / 2;
		int top = (height - panelHeight) / 2;
		graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF34445A);
		graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFF171F2D);
		graphics.fill(left, top, left + panelWidth, top + 3, 0xFF55B6C8);
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, "TRAP UTILITIES", width / 2, top + 10, 0xFFF2F6FC);
		graphics.drawCenteredString(font, "Настройки и расчёт урона", width / 2, top + 23, 0xFF9BAFC4);
		graphics.drawCenteredString(font, "Найдено меток: " + Highlighter.count(), width / 2, top + panelHeight - 15, 0xFF9BAFC4);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (TrapUtilities.menuKey.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
