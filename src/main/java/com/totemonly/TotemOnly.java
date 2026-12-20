package com.totemonly;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class TotemOnly {
	// ----- toggles -----
	public static boolean enabled = false;   // F in inventory = totem only
	public static boolean noDrop = false;    // no item drops while inventory is open
	public static boolean keyWasDown = false;

	// ----- hotbar layout (null = not set) -----
	public static final Item[] layout = new Item[9];

	// ----- freecam state -----
	public static boolean freecam = false;
	public static double fx, fy, fz, pfx, pfy, pfz;
	public static float fyaw, fpitch;

	static {
		load();
	}

	// ---------- config ----------

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("totemonly.properties");
	}

	public static void load() {
		try {
			Path p = file();
			if (!Files.exists(p)) return;
			Properties pr = new Properties();
			try (var in = Files.newInputStream(p)) {
				pr.load(in);
			}
			enabled = Boolean.parseBoolean(pr.getProperty("totem", "false"));
			noDrop = Boolean.parseBoolean(pr.getProperty("nodrop", "false"));
			for (int i = 0; i < 9; i++) {
				String s = pr.getProperty("slot" + i);
				if (s == null || s.isEmpty()) continue;
				Identifier id = Identifier.tryParse(s);
				if (id == null) continue;
				Item it = Registries.ITEM.get(id);
				if (it != Items.AIR) layout[i] = it;
			}
		} catch (Exception ignored) {
		}
	}

	public static void save() {
		try {
			Properties pr = new Properties();
			pr.setProperty("totem", String.valueOf(enabled));
			pr.setProperty("nodrop", String.valueOf(noDrop));
			for (int i = 0; i < 9; i++) {
				if (layout[i] != null) pr.setProperty("slot" + i, Registries.ITEM.getId(layout[i]).toString());
			}
			try (var out = Files.newOutputStream(file())) {
				pr.store(out, "Totem Only - made by DrLogical");
			}
		} catch (Exception ignored) {
		}
	}

	// ---------- hotbar layout ----------

	/** Moves the wanted item into hotbar slot idx (0-8). Returns true if it is there afterwards. */
	public static boolean arrange(MinecraftClient mc, int idx) {
		Item want = layout[idx];
		if (want == null || mc.player == null || mc.interactionManager == null) return false;
		PlayerInventory inv = mc.player.getInventory();
		if (inv.getStack(idx).isOf(want)) return true;

		int src = -1;
		// main inventory first (inventory index 9..35 = screen slot 9..35)
		for (int i = 9; i < 36 && src < 0; i++) {
			if (inv.getStack(i).isOf(want)) src = i;
		}
		// then other hotbar slots that have no wish of their own (screen slot 36..44)
		if (src < 0) {
			for (int i = 0; i < 9 && src < 0; i++) {
				if (i != idx && layout[i] == null && inv.getStack(i).isOf(want)) src = 36 + i;
			}
		}
		if (src < 0) return false;

		mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, src, idx, SlotActionType.SWAP, mc.player);
		return true;
	}

	public static void arrangeAll(MinecraftClient mc) {
		for (int i = 0; i < 9; i++) {
			if (layout[i] != null) arrange(mc, i);
		}
	}

	// ---------- freecam ----------

	public static void freecamToggle(MinecraftClient mc) {
		if (freecam) {
			freecam = false;
			return;
		}
		if (mc.player == null) return;
		Vec3d p = mc.player.getEyePos();
		fx = pfx = p.x;
		fy = pfy = p.y;
		fz = pfz = p.z;
		fyaw = mc.player.getYaw();
		fpitch = mc.player.getPitch();
		freecam = true;
	}

	public static void freecamTick(MinecraftClient mc) {
		if (!freecam) return;
		if (mc.player == null) {
			freecam = false;
			return;
		}
		pfx = fx;
		pfy = fy;
		pfz = fz;
		if (mc.currentScreen != null) return;

		var o = mc.options;
		double speed = o.sprintKey.isPressed() ? 1.2 : 0.5;
		double yaw = Math.toRadians(fyaw), pitch = Math.toRadians(fpitch);
		double fwdX = -Math.sin(yaw) * Math.cos(pitch);
		double fwdY = -Math.sin(pitch);
		double fwdZ = Math.cos(yaw) * Math.cos(pitch);
		double rX = -Math.cos(yaw), rZ = -Math.sin(yaw);

		double mx = 0, my = 0, mz = 0;
		if (o.forwardKey.isPressed()) { mx += fwdX; my += fwdY; mz += fwdZ; }
		if (o.backKey.isPressed())    { mx -= fwdX; my -= fwdY; mz -= fwdZ; }
		if (o.rightKey.isPressed())   { mx += rX; mz += rZ; }
		if (o.leftKey.isPressed())    { mx -= rX; mz -= rZ; }
		if (o.jumpKey.isPressed())    { my += 1; }
		if (o.sneakKey.isPressed())   { my -= 1; }

		double len = Math.sqrt(mx * mx + my * my + mz * mz);
		if (len > 1.0) { mx /= len; my /= len; mz /= len; }
		fx += mx * speed;
		fy += my * speed;
		fz += mz * speed;
	}
}
