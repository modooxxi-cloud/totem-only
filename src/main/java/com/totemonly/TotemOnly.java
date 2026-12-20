package com.totemonly;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Random;

public class TotemOnly {
	// ----- toggles -----
	public static boolean enabled = false;    // F in inventory = totem only
	public static boolean noDrop = false;     // no item drops while inventory is open
	public static boolean autoTotem = false;  // auto-refill offhand totem
	public static boolean wTap = false;       // W-tap on sword hit
	public static boolean keyWasDown = false;

	// ----- auto totem timing (ms) -----
	public static int totemDelayMin = 10;
	public static int totemDelayMax = 50;
	private static final Random RNG = new Random();
	private static long totemTriggerAt = 0; // 0 = nothing scheduled

	// ----- w-tap -----
	private static int wTapTicks = 0; // >0: forward key forced released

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
			autoTotem = Boolean.parseBoolean(pr.getProperty("autototem", "false"));
			wTap = Boolean.parseBoolean(pr.getProperty("wtap", "false"));
			try { totemDelayMin = Integer.parseInt(pr.getProperty("totemDelayMin", "10")); } catch (Exception ignored) {}
			try { totemDelayMax = Integer.parseInt(pr.getProperty("totemDelayMax", "50")); } catch (Exception ignored) {}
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
			pr.setProperty("autototem", String.valueOf(autoTotem));
			pr.setProperty("wtap", String.valueOf(wTap));
			pr.setProperty("totemDelayMin", String.valueOf(totemDelayMin));
			pr.setProperty("totemDelayMax", String.valueOf(totemDelayMax));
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
		for (int i = 9; i < 36 && src < 0; i++) {
			if (inv.getStack(i).isOf(want)) src = i;
		}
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

	// ---------- auto totem ----------

	public static void autoTotemTick(MinecraftClient mc) {
		if (!autoTotem || mc.player == null || mc.interactionManager == null) {
			totemTriggerAt = 0;
			return;
		}
		boolean handEmpty = !mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
		if (!handEmpty) {
			totemTriggerAt = 0;
			return;
		}
		long now = System.currentTimeMillis();
		if (totemTriggerAt == 0) {
			int span = Math.max(0, totemDelayMax - totemDelayMin);
			totemTriggerAt = now + totemDelayMin + (span > 0 ? RNG.nextInt(span + 1) : 0);
			return;
		}
		if (now < totemTriggerAt) return;
		totemTriggerAt = 0;

		PlayerInventory inv = mc.player.getInventory();
		int src = -1;
		for (int i = 0; i < 36; i++) {
			if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) { src = i; break; }
		}
		if (src < 0) return;
		mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, src, PlayerScreenHandler.OFFHAND_ID, SlotActionType.SWAP, mc.player);
	}

	// ---------- w-tap ----------

	public static void onSwordHit() {
		if (wTap) wTapTicks = 2; // force the forward key released for 2 input ticks
	}

	/** Call once per input tick, before the vanilla key states are read.
	 *  Uses the raw physical W key (not the rebindable KeyBinding) so the
	 *  forward key can be reliably restored after being forced off. */
	public static void movementGate(MinecraftClient mc) {
		if (freecam) {
			mc.options.forwardKey.setPressed(false);
			mc.options.backKey.setPressed(false);
			mc.options.leftKey.setPressed(false);
			mc.options.rightKey.setPressed(false);
			mc.options.jumpKey.setPressed(false);
			mc.options.sneakKey.setPressed(false);
			return;
		}
		if (wTapTicks > 0) {
			mc.options.forwardKey.setPressed(false);
			wTapTicks--;
			if (wTapTicks == 0) {
				long window = mc.getWindow().getHandle();
				boolean rawW = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS;
				if (rawW) mc.options.forwardKey.setPressed(true);
			}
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

		// Raw physical keys, independent of the (suppressed) KeyBindings.
		long window = mc.getWindow().getHandle();
		boolean fwd = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS;
		boolean bck = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_S) == GLFW.GLFW_PRESS;
		boolean lft = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_A) == GLFW.GLFW_PRESS;
		boolean rgt = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_D) == GLFW.GLFW_PRESS;
		boolean up = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS;
		boolean down = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS;
		boolean fast = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS;

		double speed = fast ? 1.2 : 0.5;
		double yaw = Math.toRadians(fyaw), pitch = Math.toRadians(fpitch);
		double fwdX = -Math.sin(yaw) * Math.cos(pitch);
		double fwdY = -Math.sin(pitch);
		double fwdZ = Math.cos(yaw) * Math.cos(pitch);
		double rX = -Math.cos(yaw), rZ = -Math.sin(yaw);

		double mx = 0, my = 0, mz = 0;
		if (fwd)  { mx += fwdX; my += fwdY; mz += fwdZ; }
		if (bck)  { mx -= fwdX; my -= fwdY; mz -= fwdZ; }
		if (rgt)  { mx += rX; mz += rZ; }
		if (lft)  { mx -= rX; mz -= rZ; }
		if (up)   { my += 1; }
		if (down) { my -= 1; }

		double len = Math.sqrt(mx * mx + my * my + mz * mz);
		if (len > 1.0) { mx /= len; my /= len; mz /= len; }
		fx += mx * speed;
		fy += my * speed;
		fz += mz * speed;
	}
}
