package com.totemonly;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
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

	// ----- extras -----
	public static boolean fullBright = false;
	public static boolean zoomEnabled = false;
	public static boolean autoSprint = false;
	public static boolean toggleSneak = false;
	public static boolean noViewBob = false;
	public static boolean hideNametags = false;
	public static boolean infoHud = false;
	public static boolean reduceLag = false;
	public static boolean clockHud = false;
	public static boolean potionHud = false;

	private static boolean zooming = false;
	private static Integer prevFov = null;
	private static boolean brightApplied = false;
	private static Double prevGamma = null;
	private static boolean bobApplied = false;
	private static Boolean prevBob = null;
	private static boolean lagApplied = false;
	private static ParticlesMode prevParticles = null;
	private static Double prevEntityDist = null;

	// ----- cps counter -----
	private static boolean leftWasDown = false;
	private static final java.util.ArrayDeque<Long> CLICK_TIMES = new java.util.ArrayDeque<>();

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
			fullBright = Boolean.parseBoolean(pr.getProperty("fullBright", "false"));
			zoomEnabled = Boolean.parseBoolean(pr.getProperty("zoomEnabled", "false"));
			autoSprint = Boolean.parseBoolean(pr.getProperty("autoSprint", "false"));
			toggleSneak = Boolean.parseBoolean(pr.getProperty("toggleSneak", "false"));
			noViewBob = Boolean.parseBoolean(pr.getProperty("noViewBob", "false"));
			hideNametags = Boolean.parseBoolean(pr.getProperty("hideNametags", "false"));
			infoHud = Boolean.parseBoolean(pr.getProperty("infoHud", "false"));
			reduceLag = Boolean.parseBoolean(pr.getProperty("reduceLag", "false"));
			clockHud = Boolean.parseBoolean(pr.getProperty("clockHud", "false"));
			potionHud = Boolean.parseBoolean(pr.getProperty("potionHud", "false"));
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
			pr.setProperty("fullBright", String.valueOf(fullBright));
			pr.setProperty("zoomEnabled", String.valueOf(zoomEnabled));
			pr.setProperty("autoSprint", String.valueOf(autoSprint));
			pr.setProperty("toggleSneak", String.valueOf(toggleSneak));
			pr.setProperty("noViewBob", String.valueOf(noViewBob));
			pr.setProperty("hideNametags", String.valueOf(hideNametags));
			pr.setProperty("infoHud", String.valueOf(infoHud));
			pr.setProperty("reduceLag", String.valueOf(reduceLag));
			pr.setProperty("clockHud", String.valueOf(clockHud));
			pr.setProperty("potionHud", String.valueOf(potionHud));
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

	/** Throws every stack of this item out of the player's inventory. */
	public static void dropAllOfItem(MinecraftClient mc, Item item) {
		if (item == null || mc.player == null || mc.interactionManager == null) return;
		int syncId = mc.player.playerScreenHandler.syncId;
		for (Slot slot : mc.player.playerScreenHandler.slots) {
			if (slot.getStack().isOf(item)) {
				mc.interactionManager.clickSlot(syncId, slot.id, 1, SlotActionType.THROW, mc.player);
			}
		}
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
		// Re-trigger on every hit: a single tick of release is enough for the
		// knockback-reduction tech and lets rapid combo hits keep moving in between.
		if (wTap) wTapTicks = 1;
	}

	/** Call once per input tick, before the vanilla key states are read.
	 *  Uses the raw physical W key (not the rebindable KeyBinding) so the
	 *  forward key is forced off only for the tap itself and otherwise always
	 *  tracks what the player is actually holding - this is what lets combo
	 *  hits keep moving instead of getting stuck with forward stuck off. */
	public static void movementGate(MinecraftClient mc) {
		long window = mc.getWindow().getHandle();
		boolean rawW = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS;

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
		} else if (wTap) {
			// Only while the feature is on: keep the KeyBinding in sync with the
			// real key, so a hit landing between two held-W ticks doesn't leave
			// forward stuck off and block the next hit in a combo.
			mc.options.forwardKey.setPressed(rawW);
		}
	}


	// ---------- cps / totem counter ----------

	public static void clickTick(MinecraftClient mc) {
		long window = mc.getWindow().getHandle();
		boolean leftDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (leftDown && !leftWasDown) {
			CLICK_TIMES.addLast(System.currentTimeMillis());
		}
		leftWasDown = leftDown;
		long cutoff = System.currentTimeMillis() - 1000;
		while (!CLICK_TIMES.isEmpty() && CLICK_TIMES.peekFirst() < cutoff) {
			CLICK_TIMES.pollFirst();
		}
	}

	public static int getCps() {
		return CLICK_TIMES.size();
	}

	public static int getTotemCount(MinecraftClient mc) {
		if (mc.player == null) return 0;
		int count = 0;
		PlayerInventory inv = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack st = inv.getStack(i);
			if (st.isOf(Items.TOTEM_OF_UNDYING)) count += st.getCount();
		}
		ItemStack off = mc.player.getOffHandStack();
		if (off.isOf(Items.TOTEM_OF_UNDYING)) count += off.getCount();
		return count;
	}

	// ---------- extras ----------

	@SuppressWarnings("unchecked")
	public static void extrasTick(MinecraftClient mc) {
		if (mc.player == null) return;

		// full bright
		SimpleOption<Double> gamma = (SimpleOption<Double>) (Object) mc.options.getGamma();
		if (fullBright && !brightApplied) {
			prevGamma = gamma.getValue();
			gamma.setValue(100.0);
			brightApplied = true;
		} else if (!fullBright && brightApplied) {
			gamma.setValue(prevGamma != null ? prevGamma : 0.5);
			brightApplied = false;
		}

		// no view bobbing
		SimpleOption<Boolean> bob = (SimpleOption<Boolean>) (Object) mc.options.getBobView();
		if (noViewBob && !bobApplied) {
			prevBob = bob.getValue();
			bob.setValue(false);
			bobApplied = true;
		} else if (!noViewBob && bobApplied) {
			bob.setValue(prevBob != null ? prevBob : true);
			bobApplied = false;
		}

		// zoom (hold C)
		SimpleOption<Integer> fov = (SimpleOption<Integer>) (Object) mc.options.getFov();
		long window = mc.getWindow().getHandle();
		boolean cHeld = zoomEnabled && mc.currentScreen == null
			&& GLFW.glfwGetKey(window, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
		if (cHeld && !zooming) {
			prevFov = fov.getValue();
			fov.setValue(20);
			zooming = true;
		} else if (!cHeld && zooming) {
			fov.setValue(prevFov != null ? prevFov : 70);
			zooming = false;
		}

		// auto sprint (forward = run, no key needed)
		if (autoSprint && mc.currentScreen == null) {
			boolean fwd = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS;
			if (fwd && !mc.options.sneakKey.isPressed()) {
				mc.options.sprintKey.setPressed(true);
			}
		}

		// toggle sneak (held on until turned off in the menu)
		if (toggleSneak && mc.currentScreen == null) {
			mc.options.sneakKey.setPressed(true);
		}

		// reduce lag: fewer particles, shorter entity render distance
		SimpleOption<ParticlesMode> particles = (SimpleOption<ParticlesMode>) (Object) mc.options.getParticles();
		SimpleOption<Double> entityDist = (SimpleOption<Double>) (Object) mc.options.getEntityDistanceScaling();
		if (reduceLag && !lagApplied) {
			prevParticles = particles.getValue();
			prevEntityDist = entityDist.getValue();
			particles.setValue(ParticlesMode.MINIMAL);
			entityDist.setValue(0.5);
			lagApplied = true;
		} else if (!reduceLag && lagApplied) {
			particles.setValue(prevParticles != null ? prevParticles : ParticlesMode.ALL);
			entityDist.setValue(prevEntityDist != null ? prevEntityDist : 1.0);
			lagApplied = false;
		}
	}

	/** Lines for the Info HUD overlay (clock/potions show even if Info HUD itself is off). */
	public static java.util.List<String> infoHudLines(MinecraftClient mc) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		if (mc.player == null) return lines;

		if (clockHud && mc.world != null) {
			long t = mc.world.getTimeOfDay() % 24000L;
			long hour = ((t / 1000L) + 6) % 24;
			long minute = (t % 1000L) * 60 / 1000;
			lines.add(String.format("Time: %02d:%02d", hour, minute));
		}
		if (potionHud) {
			for (var effect : mc.player.getStatusEffects()) {
				int seconds = effect.getDuration() / 20;
				lines.add(effect.getEffectType().value().getName().getString()
					+ " " + (effect.getAmplifier() + 1) + " (" + seconds + "s)");
			}
		}
		if (!infoHud) return lines;

		lines.add(String.format("XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
		lines.add("FPS: " + mc.getCurrentFps());
		lines.add(String.format("HP: %.0f / %.0f", mc.player.getHealth(), mc.player.getMaxHealth()));
		lines.add("Food: " + mc.player.getHungerManager().getFoodLevel() + " / 20");

		int head = armorPct(mc.player, EquipmentSlot.HEAD);
		int chest = armorPct(mc.player, EquipmentSlot.CHEST);
		int legs = armorPct(mc.player, EquipmentSlot.LEGS);
		int feet = armorPct(mc.player, EquipmentSlot.FEET);
		lines.add("Armor: H" + head + "% C" + chest + "% L" + legs + "% B" + feet + "%");

		float yaw = mc.player.getYaw() % 360f;
		if (yaw < 0) yaw += 360f;
		String dir;
		if (yaw < 22.5 || yaw >= 337.5) dir = "S";
		else if (yaw < 67.5) dir = "SW";
		else if (yaw < 112.5) dir = "W";
		else if (yaw < 157.5) dir = "NW";
		else if (yaw < 202.5) dir = "N";
		else if (yaw < 247.5) dir = "NE";
		else if (yaw < 292.5) dir = "E";
		else dir = "SE";
		lines.add(String.format("Facing: %s (%.0f deg)", dir, yaw));

		HitResult hit = mc.crosshairTarget;
		if (hit instanceof BlockHitResult bhr && mc.world != null) {
			BlockPos pos = bhr.getBlockPos();
			lines.add("Light here: " + mc.world.getLightLevel(pos));
		}

		return lines;
	}

	private static int armorPct(LivingEntity e, EquipmentSlot slot) {
		var stack = e.getEquippedStack(slot);
		if (stack.isEmpty() || !stack.isDamageable()) return 100;
		int max = stack.getMaxDamage();
		if (max <= 0) return 100;
		return Math.round(100f * (max - stack.getDamage()) / max);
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
