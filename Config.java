package dev.traputils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Настройки, хранятся в config/traputilities.json */
public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("traputilities.json");
	private static Config instance = new Config();

	public boolean enabled = false;
	public boolean logs = true;
	public boolean pillars = true;
	public boolean terracotta = false;
	/** Правильное направление глазурованной керамики: 0..3 */
	public int terracottaDirection = 0;
	public boolean damageLabels = true;
	public int radius = 32;
	public int color = 0;
	/** 0 — без защиты, 1 — Невесомость IV, 2 — полный комплект. */
	public int targetArmor = 0;
	/** Запас здоровья цели с учётом обычного здоровья. */
	public int targetHealth = 20;
	/** Поглощение от золотых яблок и других эффектов. */
	public int targetAbsorption = 0;
	/** Тотем позволяет пережить один смертельный удар. */
	public boolean targetTotem = false;

	public static Config get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			Config loaded = GSON.fromJson(Files.readString(FILE), Config.class);
			if (loaded != null) instance = loaded;
		} catch (IOException | RuntimeException e) {
			System.err.println("[TrapUtilities] Не удалось прочитать настройки: " + e);
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			System.err.println("[TrapUtilities] Не удалось сохранить настройки: " + e);
		}
	}
}
