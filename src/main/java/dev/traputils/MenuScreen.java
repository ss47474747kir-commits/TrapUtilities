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

		addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
				.bounds(width / 2 - 100, top() + row * 22 + 6, 200, 20).build());
	}

	private void option(Supplier<String> label, Runnable action) {
		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			action.run();
			Config.save();
			Highlighter.reset();
			button.setMessage(Component.literal(label.get()));
		}).bounds(width / 2 - 100, top() + row++ * 22, 200, 20).build());
	}

	private int top() {
		return Math.max(24, height / 2 - 100);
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
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(font, title, width / 2, top() - 14, 0xFFFFFFFF);
		graphics.drawCenteredString(font, "Найдено: " + Highlighter.count(), width / 2, top() + 9 * 22 + 12, 0xFFAAAAAA);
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
