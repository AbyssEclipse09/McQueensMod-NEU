package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class McQueenGardenUtil {

	private static final Pattern FUEL_PATTERN = Pattern.compile("fuel:\\s*([0-9,]+)\\s*/\\s*([0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWDER_PATTERN = Pattern.compile("\\+([0-9,]+)\\s+(mithril|gemstone)\\s+powder", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLOT_PATTERN = Pattern.compile("plot\\s*-?\\s*([a-z0-9_#\\-]+)", Pattern.CASE_INSENSITIVE);

	private final McQueenRoutes routes;

	// Garden detection
	private boolean inGarden = false;
	private boolean wasInGarden = false;
	private int scanTick = 0;

	// Smooth Yaw/Pitch glide + Camera Lock
	private boolean glidingAngle = false;
	private Float glideTargetYaw = null;
	private Float glideTargetPitch = null;
	private float lockedYaw = 0.0F;
	private float lockedPitch = 0.0F;
	private boolean lockInitialized = false;

	// Movement & Attack key state tracking (so we always release cleanly)
	private boolean holdingMoveKeys = false;
	private boolean holdingAttackKey = false;
	private boolean armedInWorld = false;
	private boolean wasCameraLocked = false;
	private long lastSelfWarpMs = 0L;
	private long lastSelfAngleApplyMs = 0L;

	// Safety check baselines
	private double prevTickX = Double.NaN;
	private double prevTickY = Double.NaN;
	private double prevTickZ = Double.NaN;
	private float prevTickYaw = Float.NaN;
	private float prevTickPitch = Float.NaN;
	private long lastMelonBreakMs = 0L;
	private long autoFarmStartMs = 0L;

	// Split-Screen Battery Saver FPS restore
	private int savedOriginalFpsCap = -1;
	private boolean batteryCapApplied = false;

	// Live Melon Farming Tracker (client-side targeted melon block watcher — zero Mixins)
	private final Set<BlockPos> watchedMelons = new LinkedHashSet<BlockPos>();
	private final Deque<Long> recentBreakTimestamps = new ArrayDeque<Long>();
	private long totalMelonsBroken = 0L;
	private long farmingActiveMs = 0L;
	private long lastFarmingTickMs = 0L;

	// Mining Ability, Drill Fuel & Powder Grinding Tracker
	private String activeMiningAbility = "";
	private long miningAbilityActiveUntilMs = 0L;
	private long miningAbilityReadyAtMs = 0L;
	private boolean miningReadyPinged = true;
	private int drillFuelCurrent = -1;
	private int drillFuelMax = -1;
	private int powderChestsOpened = 0;
	private long totalMithrilPowder = 0L;
	private long totalGemstonePowder = 0L;
	private long powderStartMs = 0L;

	// Alert Banner & Alarm Sound
	private String activeAlertBanner = "";
	private long alertBannerExpireMs = 0L;
	private int alarmRepeatsLeft = 0;
	private int alarmTickDelay = 0;

	public McQueenGardenUtil(McQueenRoutes routes) {
		this.routes = routes;
	}

	private McQueenRoutesConfig rCfg() {
		return NotEnoughUpdates.INSTANCE.config.mcqueenRoutes;
	}

	private McQueenHudConfig hCfg() {
		return NotEnoughUpdates.INSTANCE.config.mcqueenHud;
	}

	// --- Public Accessors ---

	public boolean isInGarden() { return inGarden; }

	public boolean isAutoFollowActive() {
		return rCfg() != null && rCfg().gardenAutoFollow;
	}

	public boolean isAutoMelonActive() {
		return rCfg() != null && rCfg().gardenAutoMelon;
	}

	public boolean isCameraLocked() {
		return rCfg() != null && rCfg().cameraAngleLock;
	}

	public float getLockedYaw() { return lockedYaw; }
	public float getLockedPitch() { return lockedPitch; }

	public boolean isBatterySaverActive() {
		return rCfg() != null && rCfg().splitScreenBatterySaver;
	}

	public String getActiveGardenAlert() {
		if (System.currentTimeMillis() > alertBannerExpireMs) {
			activeAlertBanner = "";
		}
		return activeAlertBanner;
	}

	// --- Yaw / Pitch Commands & Camera Lock ---

	public void setTargetAngle(Float yaw, Float pitch, boolean smooth) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		float targetY = (yaw != null) ? normalizeYaw(yaw) : normalizeYaw(mc.thePlayer.rotationYaw);
		float targetP = (pitch != null) ? clampPitch(pitch) : clampPitch(mc.thePlayer.rotationPitch);

		lockedYaw = targetY;
		lockedPitch = targetP;
		lockInitialized = true;

		if (smooth) {
			glideTargetYaw = targetY;
			glideTargetPitch = targetP;
			glidingAngle = true;
		} else {
			applyPlayerAngle(mc, targetY, targetP);
			glidingAngle = false;
		}
	}

	public void toggleCameraLock() {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		setCameraLock(!rc.cameraAngleLock);
	}

	public void setCameraLock(boolean enable) {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		Minecraft mc = Minecraft.getMinecraft();
		rc.cameraAngleLock = enable;
		if (enable && mc.thePlayer != null) {
			if (!glidingAngle) {
				lockedYaw = normalizeYaw(mc.thePlayer.rotationYaw);
				lockedPitch = clampPitch(mc.thePlayer.rotationPitch);
			}
			lockInitialized = true;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Camera Angle LOCKED "
				+ EnumChatFormatting.GRAY + String.format(Locale.US, "(Yaw %.1f, Pitch %.1f)", lockedYaw, lockedPitch));
		} else {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Camera Angle UNLOCKED.");
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	// --- Garden Auto-Follow & Stem-Safe Melon Auto-Farm Toggles ---

	public void toggleGardenAutoFarm() {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		boolean next = !(rc.gardenAutoFollow || rc.gardenAutoMelon);
		if (next) {
			ensureGardenRouteLoaded();
			rc.gardenAutoFollow = true;
			rc.gardenAutoMelon = true;
			autoFarmStartMs = System.currentTimeMillis();
			lastMelonBreakMs = System.currentTimeMillis();
			resetSafetyBaselines();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Garden Auto-Follow + Stem-Safe Melon Farm: ON");
		} else {
			stopAllAutomation("Turned OFF", false);
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	public void toggleAutoFollow() {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		rc.gardenAutoFollow = !rc.gardenAutoFollow;
		if (rc.gardenAutoFollow) {
			ensureGardenRouteLoaded();
			autoFarmStartMs = System.currentTimeMillis();
			resetSafetyBaselines();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Garden Path Auto-Follow: ON");
		} else {
			releaseMoveKeys();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Garden Path Auto-Follow: OFF");
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	public void toggleAutoMelon() {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		rc.gardenAutoMelon = !rc.gardenAutoMelon;
		if (rc.gardenAutoMelon) {
			autoFarmStartMs = System.currentTimeMillis();
			lastMelonBreakMs = System.currentTimeMillis();
			resetSafetyBaselines();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Stem-Safe Melon Auto-Farm: ON");
		} else {
			releaseAttackKey();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Stem-Safe Melon Auto-Farm: OFF");
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	public void startGardenRouteFarm(McQueenRoutes.SavedRoute route) {
		if (route == null) return;
		routes.loadRoute(route);
		McQueenRoutesConfig rc = rCfg();
		if (rc != null) {
			rc.gardenAutoFollow = true;
			rc.gardenAutoMelon = true;
			autoFarmStartMs = System.currentTimeMillis();
			lastMelonBreakMs = System.currentTimeMillis();
			resetSafetyBaselines();
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Auto-Farming Garden Route: " + EnumChatFormatting.AQUA + route.name);
	}

	private void ensureGardenRouteLoaded() {
		McQueenRoutes.SavedRoute active = routes.getActiveRoute();
		if (active == null || active.scope != McQueenRoutes.RouteScope.GARDEN) {
			if (!routes.getGardenRoutes().isEmpty()) {
				routes.loadRoute(routes.getGardenRoutes().get(0));
			} else {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No Garden route saved yet! Record one with /mq r start garden <name>");
			}
		}
	}

	public void stopAllAutomation(String reason, boolean playAlarm) {
		McQueenRoutesConfig rc = rCfg();
		boolean wasRunning = false;
		if (rc != null) {
			wasRunning = rc.gardenAutoFollow || rc.gardenAutoMelon;
			rc.gardenAutoFollow = false;
			rc.gardenAutoMelon = false;
		}
		armedInWorld = false;
		glidingAngle = false;
		releaseAllKeys();

		if (reason != null && !reason.isEmpty()) {
			if (playAlarm) {
				triggerAlert(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "AUTO-STOP: " + reason, 5);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "Safety Auto-Stop: " + EnumChatFormatting.YELLOW + reason);
			} else if (wasRunning) {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Garden Automation stopped (" + reason + ").");
			}
		}
	}

	public void toggleBatterySaver() {
		McQueenRoutesConfig rc = rCfg();
		if (rc == null) return;
		rc.splitScreenBatterySaver = !rc.splitScreenBatterySaver;
		applyBatterySaverState(Minecraft.getMinecraft());
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Split-Screen Battery Saver (20 FPS): "
			+ (rc.splitScreenBatterySaver ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	}

	private void applyBatterySaverState(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) return;
		McQueenRoutesConfig rc = rCfg();
		boolean wantCap = rc != null && rc.splitScreenBatterySaver;
		if (wantCap && !batteryCapApplied) {
			savedOriginalFpsCap = mc.gameSettings.limitFramerate;
			mc.gameSettings.limitFramerate = 20;
			batteryCapApplied = true;
		} else if (!wantCap && batteryCapApplied) {
			if (savedOriginalFpsCap > 20) {
				mc.gameSettings.limitFramerate = savedOriginalFpsCap;
			}
			batteryCapApplied = false;
		}
	}

	// --- World Unload ---

	public void onWorldUnload() {
		if (isAutoFollowActive() || isAutoMelonActive()) {
			stopAllAutomation("World / Lobby Changed", false);
		} else {
			releaseAllKeys();
		}
		armedInWorld = false;
		glidingAngle = false;
		watchedMelons.clear();
		resetSafetyBaselines();
		inGarden = false;
		wasInGarden = false;
	}

	private void resetSafetyBaselines() {
		prevTickX = Double.NaN;
		prevTickY = Double.NaN;
		prevTickZ = Double.NaN;
		prevTickYaw = Float.NaN;
		prevTickPitch = Float.NaN;
	}

	// --- Render Tick (Smooth Camera Lock) ---

	@SubscribeEvent
	public void onRenderTick(TickEvent.RenderTickEvent event) {
		if (event.phase != TickEvent.Phase.START) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.currentScreen != null) return;

		if (isCameraLocked() && lockInitialized && !glidingAngle) {
			mc.thePlayer.rotationYaw = lockedYaw;
			mc.thePlayer.prevRotationYaw = lockedYaw;
			mc.thePlayer.rotationPitch = lockedPitch;
			mc.thePlayer.prevRotationPitch = lockedPitch;
		}
	}

	// --- Client Tick (Driven by McQueenManager) ---

	public void onClientTick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		long now = System.currentTimeMillis();
		scanTick++;

		// 1. Repeat safety / pest / limbo alarm chimes
		if (alarmRepeatsLeft > 0) {
			if (alarmTickDelay <= 0) {
				mc.thePlayer.playSound("note.pling", 1.0F, (alarmRepeatsLeft % 2 == 0) ? 1.8F : 1.2F);
				alarmRepeatsLeft--;
				alarmTickDelay = 7;
			} else {
				alarmTickDelay--;
			}
		}

		// 2. Battery Saver FPS cap sync
		applyBatterySaverState(mc);

		// 3. Periodic Garden / Drill Fuel / Mining Ability check (~0.5s)
		if (scanTick % 10 == 0) {
			updateGardenLocation(mc);
			updateDrillFuel(mc);
			if (!miningReadyPinged && miningAbilityReadyAtMs > 0L && now >= miningAbilityReadyAtMs) {
				miningReadyPinged = true;
				mc.thePlayer.playSound("random.orb", 0.85F, 1.35F);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + (activeMiningAbility.isEmpty() ? "Mining Ability" : activeMiningAbility) + " is READY!");
			}
		}

		// 4. Keep Minecraft unpaused while Split-Screen / Floating Window farming is ON
		boolean automationOn = isAutoFollowActive() || isAutoMelonActive();
		if (automationOn || isBatterySaverActive()) {
			if (mc.gameSettings.pauseOnLostFocus) {
				mc.gameSettings.pauseOnLostFocus = false;
			}
		}

		// 5. Smooth Yaw/Pitch Glide + Rising-Edge Camera Lock Sync (works when toggled via /mq GUI too)
		boolean camLockedNow = isCameraLocked();
		if (camLockedNow && !wasCameraLocked && !glidingAngle) {
			lockedYaw = normalizeYaw(mc.thePlayer.rotationYaw);
			lockedPitch = clampPitch(mc.thePlayer.rotationPitch);
			lockInitialized = true;
		}
		wasCameraLocked = camLockedNow;
		if (glidingAngle && mc.currentScreen == null) {
			stepSmoothAngleGlide(mc);
		} else if (camLockedNow && !lockInitialized) {
			lockedYaw = normalizeYaw(mc.thePlayer.rotationYaw);
			lockedPitch = clampPitch(mc.thePlayer.rotationPitch);
			lockInitialized = true;
		}

		// 6. Client-side Melon Break Watcher (counts melons broken accurately on Fakepixel)
		updateMelonBreakTracker(mc, now);

		// 7. Garden Automation + Safety Checks (waits until /mq GUI closes before arming!)
		if (automationOn) {
			if (!armedInWorld) {
				if (mc.currentScreen != null) {
					releaseAllKeys();
					return;
				}
				// First in-world tick after toggling ON via /mq GUI or command: arm timers & load route cleanly
				armedInWorld = true;
				autoFarmStartMs = now;
				lastMelonBreakMs = now;
				resetSafetyBaselines();
				if (isAutoFollowActive()) {
					ensureGardenRouteLoaded();
				}
			}
			if (runSafetyChecks(mc, now)) {
				return;
			}
			if (isAutoFollowActive()) {
				stepGardenPathFollow(mc, now);
			} else {
				releaseMoveKeys();
			}
			if (isAutoMelonActive()) {
				stepStemSafeMelonBreak(mc);
			} else {
				releaseAttackKey();
			}
		} else {
			armedInWorld = false;
			if (holdingMoveKeys) releaseMoveKeys();
			if (holdingAttackKey) releaseAttackKey();
		}

		// Save baselines for next tick safety checks
		prevTickX = mc.thePlayer.posX;
		prevTickY = mc.thePlayer.posY;
		prevTickZ = mc.thePlayer.posZ;
		prevTickYaw = normalizeYaw(mc.thePlayer.rotationYaw);
		prevTickPitch = clampPitch(mc.thePlayer.rotationPitch);
	}

	private boolean runSafetyChecks(Minecraft mc, long now) {
		McQueenRoutesConfig rc = rCfg();
		boolean safetyOn = (rc == null) || rc.gardenSafetyStop;

		// Always release keys if a GUI/chat/captcha menu is open
		if (mc.currentScreen != null) {
			if (safetyOn) {
				stopAllAutomation("GUI / Menu Opened", false);
			} else {
				releaseAllKeys();
			}
			return true;
		}

		if (!safetyOn) return false;

		// Left Garden while farming
		if (wasInGarden && !inGarden && (now - lastSelfWarpMs > 4500L)) {
			stopAllAutomation("Left Garden / Lobby Switch", true);
			return true;
		}

		// Sudden position teleport jump (> 6.5 blocks in 1 tick while not self-warping)
		if (!Double.isNaN(prevTickX) && (now - lastSelfWarpMs > 4500L)) {
			double jump = McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, prevTickX, prevTickY, prevTickZ);
			if (jump > 6.5) {
				stopAllAutomation("Teleport Detected (" + (int) Math.round(jump) + "m)", true);
				return true;
			}
		}

		// Forced server camera rotation (> 28 deg sudden snap not caused by our smooth glide)
		if (!Float.isNaN(prevTickYaw) && (now - lastSelfAngleApplyMs > 600L) && (now - lastSelfWarpMs > 4500L)) {
			float dyaw = Math.abs(wrapAngle(normalizeYaw(mc.thePlayer.rotationYaw) - prevTickYaw));
			float dpitch = Math.abs(clampPitch(mc.thePlayer.rotationPitch) - prevTickPitch);
			if (dyaw > 28.0F || dpitch > 25.0F) {
				stopAllAutomation("Forced Camera Rotation", true);
				return true;
			}
		}

		// Stall / 0 blocks broken for 6+ seconds while Auto-Melon is running
		if (isAutoMelonActive() && (now - autoFarmStartMs > 6500L) && (now - lastSelfWarpMs > 6500L)) {
			if (now - lastMelonBreakMs > 6500L) {
				stopAllAutomation("Stalled (0 Melons for 6s)", true);
				return true;
			}
		}

		return false;
	}

	private void stepGardenPathFollow(Minecraft mc, long now) {
		McQueenRoutes.SavedRoute route = routes.getActiveRoute();
		if (route == null || route.nodes.isEmpty()) {
			releaseMoveKeys();
			return;
		}

		int idx = routes.getActiveNodeIndex();
		McQueenRoutes.PathNode target = route.nodes.get(idx);
		double dx = target.x - mc.thePlayer.posX;
		double dz = target.z - mc.thePlayer.posZ;
		double horizDist = Math.sqrt(dx * dx + dz * dz);

		// Reached current node -> advance
		if (horizDist <= 1.6) {
			boolean atLastNode = (!routes.isActiveReversed() && idx == route.nodes.size() - 1)
				|| (routes.isActiveReversed() && idx == 0);
			McQueenRoutesConfig rc = rCfg();
			if (atLastNode && rc != null && rc.gardenWarpLoop && (now - lastSelfWarpMs > 4000L)) {
				lastSelfWarpMs = now;
				releaseAllKeys();
				routes.setActiveNodeIndex(0);
				mc.thePlayer.sendChatMessage("/warp garden");
				return;
			}
			routes.advanceActiveNode();
			idx = routes.getActiveNodeIndex();
			target = route.nodes.get(idx);
			dx = target.x - mc.thePlayer.posX;
			dz = target.z - mc.thePlayer.posZ;
			horizDist = Math.sqrt(dx * dx + dz * dz);
		}

		// Automatically align yaw & pitch to saved node angle if enabled
		McQueenRoutesConfig rc = rCfg();
		if (rc != null && rc.gardenAutoAngle && target.hasAngle) {
			float dy = Math.abs(wrapAngle(normalizeYaw(mc.thePlayer.rotationYaw) - normalizeYaw(target.yaw)));
			float dp = Math.abs(clampPitch(mc.thePlayer.rotationPitch) - clampPitch(target.pitch));
			if (dy > 1.2F || dp > 1.2F) {
				setTargetAngle(target.yaw, target.pitch, true);
			}
		}

		if (horizDist < 0.35) {
			releaseMoveKeys();
			return;
		}

		// Compute movement vector relative to player's current facing yaw so W/A/S/D follow the path smoothly
		double worldAngleDeg = Math.toDegrees(Math.atan2(-dx, dz));
		double relRad = Math.toRadians(wrapAngle((float) (worldAngleDeg - mc.thePlayer.rotationYaw)));
		double forwardComp = Math.cos(relRad);
		double strafeComp = -Math.sin(relRad); // Minecraft: positive strafe = Left (A), negative = Right (D)

		boolean fwd = forwardComp > 0.25;
		boolean back = forwardComp < -0.25;
		boolean left = strafeComp > 0.25;
		boolean right = strafeComp < -0.25;

		KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), fwd);
		KeyBinding.setKeyBindState(mc.gameSettings.keyBindBack.getKeyCode(), back);
		KeyBinding.setKeyBindState(mc.gameSettings.keyBindLeft.getKeyCode(), left);
		KeyBinding.setKeyBindState(mc.gameSettings.keyBindRight.getKeyCode(), right);
		holdingMoveKeys = true;
	}

	private void stepStemSafeMelonBreak(Minecraft mc) {
		boolean lookingAtMelon = false;
		MovingObjectPosition mop = mc.objectMouseOver;
		if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mop.getBlockPos() != null) {
			Block b = mc.theWorld.getBlockState(mop.getBlockPos()).getBlock();
			// Strictly ONLY break melon blocks (never melon_stem, dirt, farmland, slabs, or walls)
			if (b == Blocks.melon_block) {
				lookingAtMelon = true;
			}
		}
		int atkCode = mc.gameSettings.keyBindAttack.getKeyCode();
		if (lookingAtMelon && !holdingAttackKey) {
			KeyBinding.onTick(atkCode);
		}
		KeyBinding.setKeyBindState(atkCode, lookingAtMelon);
		holdingAttackKey = lookingAtMelon;
	}

	private void stepSmoothAngleGlide(Minecraft mc) {
		float curY = normalizeYaw(mc.thePlayer.rotationYaw);
		float curP = clampPitch(mc.thePlayer.rotationPitch);
		float tgtY = (glideTargetYaw != null) ? glideTargetYaw : curY;
		float tgtP = (glideTargetPitch != null) ? glideTargetPitch : curP;

		float diffY = wrapAngle(tgtY - curY);
		float diffP = tgtP - curP;

		if (Math.abs(diffY) < 0.35F && Math.abs(diffP) < 0.35F) {
			applyPlayerAngle(mc, tgtY, tgtP);
			glidingAngle = false;
			return;
		}

		float stepY = Math.max(-14.0F, Math.min(14.0F, diffY * 0.38F));
		float stepP = Math.max(-10.0F, Math.min(10.0F, diffP * 0.38F));
		applyPlayerAngle(mc, normalizeYaw(curY + stepY), clampPitch(curP + stepP));
	}

	private void applyPlayerAngle(Minecraft mc, float yaw, float pitch) {
		mc.thePlayer.rotationYaw = yaw;
		mc.thePlayer.rotationPitch = pitch;
		lastSelfAngleApplyMs = System.currentTimeMillis();
	}

	private void releaseMoveKeys() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.gameSettings != null) {
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), false);
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindBack.getKeyCode(), false);
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindLeft.getKeyCode(), false);
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindRight.getKeyCode(), false);
		}
		holdingMoveKeys = false;
	}

	private void releaseAttackKey() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.gameSettings != null) {
			KeyBinding.setKeyBindState(mc.gameSettings.keyBindAttack.getKeyCode(), false);
		}
		holdingAttackKey = false;
	}

	private void releaseAllKeys() {
		releaseMoveKeys();
		releaseAttackKey();
	}

	// --- Client-Side Melon Farming Rate Tracker ---

	private void updateMelonBreakTracker(Minecraft mc, long now) {
		MovingObjectPosition mop = mc.objectMouseOver;
		if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mop.getBlockPos() != null) {
			BlockPos pos = mop.getBlockPos();
			if (mc.theWorld.getBlockState(pos).getBlock() == Blocks.melon_block) {
				watchedMelons.add(pos);
				if (watchedMelons.size() > 16) {
					Iterator<BlockPos> it = watchedMelons.iterator();
					if (it.hasNext()) {
						it.next();
						it.remove();
					}
				}
			}
		}

		Iterator<BlockPos> it = watchedMelons.iterator();
		while (it.hasNext()) {
			BlockPos pos = it.next();
			if (mc.theWorld.getBlockState(pos).getBlock() == Blocks.air) {
				it.remove();
				totalMelonsBroken++;
				recentBreakTimestamps.addLast(now);
				lastMelonBreakMs = now;
				if (lastFarmingTickMs > 0L && (now - lastFarmingTickMs) <= 5000L) {
					farmingActiveMs += (now - lastFarmingTickMs);
				}
				lastFarmingTickMs = now;
			}
		}

		// Keep rolling 10-second window for blocks/sec
		while (!recentBreakTimestamps.isEmpty() && (now - recentBreakTimestamps.peekFirst()) > 10000L) {
			recentBreakTimestamps.removeFirst();
		}
	}

	public long getMelonsBroken() { return totalMelonsBroken; }

	public double getMelonsPerSecond() {
		long now = System.currentTimeMillis();
		while (!recentBreakTimestamps.isEmpty() && (now - recentBreakTimestamps.peekFirst()) > 10000L) {
			recentBreakTimestamps.removeFirst();
		}
		if (recentBreakTimestamps.isEmpty()) return 0.0;
		long spanMs = Math.max(1000L, now - recentBreakTimestamps.peekFirst());
		return (recentBreakTimestamps.size() * 1000.0) / Math.min(10000.0, (double) spanMs);
	}

	public long getMelonsPerHour() {
		double bps = getMelonsPerSecond();
		if (bps > 0.05) {
			return Math.round(bps * 3600.0);
		}
		if (farmingActiveMs >= 3000L && totalMelonsBroken > 0) {
			return Math.round((totalMelonsBroken * 3600000.0) / (double) farmingActiveMs);
		}
		return 0L;
	}

	public long getEstimatedCoinsPerHour() {
		int coinsPerBlock = (rCfg() != null) ? Math.max(10, rCfg().melonNpcCoinsPerBlock) : 150;
		return getMelonsPerHour() * coinsPerBlock;
	}

	public long getFarmingSessionSeconds() {
		return farmingActiveMs / 1000L;
	}

	public void resetFarmingSession() {
		totalMelonsBroken = 0L;
		farmingActiveMs = 0L;
		lastFarmingTickMs = 0L;
		recentBreakTimestamps.clear();
		watchedMelons.clear();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Reset Farming Session tracker.");
	}

	// --- Mining Ability, Drill Fuel & Powder Trackers ---

	private void updateDrillFuel(Minecraft mc) {
		drillFuelCurrent = -1;
		drillFuelMax = -1;
		ItemStack held = mc.thePlayer.getHeldItem();
		if (held == null || !held.hasTagCompound()) return;
		NBTTagCompound tag = held.getTagCompound();
		if (!tag.hasKey("display", 10)) return;
		NBTTagCompound disp = tag.getCompoundTag("display");
		if (!disp.hasKey("Lore", 9)) return;
		NBTTagList lore = disp.getTagList("Lore", 8);
		for (int i = 0; i < lore.tagCount(); i++) {
			String clean = McQueenCrystalTracker.stripClean(lore.getStringTagAt(i));
			Matcher m = FUEL_PATTERN.matcher(clean);
			if (m.find()) {
				try {
					drillFuelCurrent = Integer.parseInt(m.group(1).replace(",", ""));
					drillFuelMax = Integer.parseInt(m.group(2).replace(",", ""));
					return;
				} catch (NumberFormatException ignored) {}
			}
		}
	}

	public String getMiningAbilityStatusText() {
		long now = System.currentTimeMillis();
		if (activeMiningAbility.isEmpty()) return "";
		if (now < miningAbilityActiveUntilMs) {
			double left = (miningAbilityActiveUntilMs - now) / 1000.0;
			return EnumChatFormatting.AQUA + activeMiningAbility + ": " + EnumChatFormatting.GREEN + String.format(Locale.US, "ACTIVE %.1fs", left);
		}
		if (now < miningAbilityReadyAtMs) {
			double cd = (miningAbilityReadyAtMs - now) / 1000.0;
			return EnumChatFormatting.AQUA + activeMiningAbility + ": " + EnumChatFormatting.YELLOW + String.format(Locale.US, "%.0fs", cd);
		}
		return EnumChatFormatting.AQUA + activeMiningAbility + ": " + EnumChatFormatting.GREEN + "READY";
	}

	public int getDrillFuelPercent() {
		if (drillFuelCurrent < 0 || drillFuelMax <= 0) return -1;
		return Math.max(0, Math.min(100, (int) Math.round((drillFuelCurrent * 100.0) / drillFuelMax)));
	}

	public String getDrillFuelText() {
		int pct = getDrillFuelPercent();
		if (pct < 0) return "";
		EnumChatFormatting col = pct > 40 ? EnumChatFormatting.GREEN : (pct > 15 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
		return EnumChatFormatting.DARK_AQUA + "Drill Fuel: " + col + pct + "% " + EnumChatFormatting.GRAY + "(" + drillFuelCurrent + "/" + drillFuelMax + ")";
	}

	public int getPowderChestsOpened() { return powderChestsOpened; }
	public long getTotalMithrilPowder() { return totalMithrilPowder; }
	public long getTotalGemstonePowder() { return totalGemstonePowder; }

	public long getMithrilPowderPerHour() {
		if (powderStartMs <= 0L || totalMithrilPowder <= 0L) return 0L;
		long elapsed = Math.max(5000L, System.currentTimeMillis() - powderStartMs);
		return Math.round((totalMithrilPowder * 3600000.0) / (double) elapsed);
	}

	public long getGemstonePowderPerHour() {
		if (powderStartMs <= 0L || totalGemstonePowder <= 0L) return 0L;
		long elapsed = Math.max(5000L, System.currentTimeMillis() - powderStartMs);
		return Math.round((totalGemstonePowder * 3600000.0) / (double) elapsed);
	}

	public void resetPowderSession() {
		powderChestsOpened = 0;
		totalMithrilPowder = 0L;
		totalGemstonePowder = 0L;
		powderStartMs = 0L;
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Reset Powder Grinding tracker.");
	}

	// --- Chat Listeners: Pest, Visitor, Limbo/Kick, Mining Ability, Powder ---

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		String clean = McQueenCrystalTracker.stripClean(raw);
		long now = System.currentTimeMillis();

		boolean alertsOn = (hCfg() == null) || hCfg().gardenAlertsEnabled;

		// 1. Pest Spawn Alert
		if (alertsOn && inGarden && (clean.contains("pest") && (clean.contains("appeared") || clean.contains("spawned") || clean.contains("infested")))) {
			String plot = "";
			Matcher pm = PLOT_PATTERN.matcher(clean);
			if (pm.find()) plot = " (Plot " + pm.group(1) + ")";
			triggerAlert(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "PEST SPAWNED" + plot + "!", 3);
		}

		// 2. Visitor Arrival Alert
		if (alertsOn && inGarden && ((clean.contains("visitor") && clean.contains("arrived")) || clean.contains("has arrived on your garden"))) {
			triggerAlert(EnumChatFormatting.GREEN + "" + EnumChatFormatting.BOLD + "GARDEN VISITOR ARRIVED!", 2);
		}

		// 3. Anti-Kick / Limbo / Auth Lobby / Server Reboot Alarm
		if (alertsOn && (clean.contains("you were spawned in limbo") || clean.contains("evacuating to hub")
			|| clean.contains("server reboot") || clean.contains("restarting soon")
			|| clean.contains("use - /login") || clean.contains("spooked into the lobby"))) {
			if (isAutoFollowActive() || isAutoMelonActive()) {
				stopAllAutomation("Server Kick / Limbo / Reboot", true);
			} else if (wasInGarden || inGarden) {
				triggerAlert(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "KICKED / LIMBO ALERT!", 5);
			}
		}

		// 4. Mining Ability Cooldown Tracker
		if (clean.contains("you used your mining speed boost")) {
			activeMiningAbility = "Speed Boost";
			miningAbilityActiveUntilMs = now + 20000L;
			miningAbilityReadyAtMs = now + 120000L;
			miningReadyPinged = false;
		} else if (clean.contains("you used your pickobulus")) {
			activeMiningAbility = "Pickobulus";
			miningAbilityActiveUntilMs = now + 2000L;
			miningAbilityReadyAtMs = now + 110000L;
			miningReadyPinged = false;
		} else if (clean.contains("mining speed boost is now available") || clean.contains("pickobulus is now available")) {
			miningAbilityReadyAtMs = now;
			miningReadyPinged = true;
			Minecraft mc = Minecraft.getMinecraft();
			if (mc.thePlayer != null) mc.thePlayer.playSound("random.orb", 0.85F, 1.35F);
		}

		// 5. Powder Grinding Session Tracker
		if (clean.contains("you uncovered a treasure chest") || clean.contains("you have successfully picked the lock")) {
			if (powderStartMs == 0L) powderStartMs = now;
			powderChestsOpened++;
		}
		Matcher pow = POWDER_PATTERN.matcher(clean);
		if (pow.find()) {
			try {
				long amt = Long.parseLong(pow.group(1).replace(",", ""));
				if (powderStartMs == 0L) powderStartMs = now;
				if ("mithril".equalsIgnoreCase(pow.group(2))) {
					totalMithrilPowder += amt;
				} else {
					totalGemstonePowder += amt;
				}
			} catch (NumberFormatException ignored) {}
		}
	}

	private void triggerAlert(String banner, int repeats) {
		activeAlertBanner = banner;
		alertBannerExpireMs = System.currentTimeMillis() + 5500L;
		alarmRepeatsLeft = Math.max(alarmRepeatsLeft, repeats);
		alarmTickDelay = 0;
	}

	// --- Garden Detection from Scoreboard & Tab ---

	private void updateGardenLocation(Minecraft mc) {
		wasInGarden = inGarden;
		boolean found = false;

		Scoreboard sb = mc.theWorld.getScoreboard();
		if (sb != null) {
			ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
			if (obj != null) {
				Collection<Score> scores = sb.getSortedScores(obj);
				for (Score sc : scores) {
					if (sc == null || sc.getPlayerName() == null || sc.getPlayerName().startsWith("#")) continue;
					ScorePlayerTeam team = sb.getPlayersTeam(sc.getPlayerName());
					String clean = McQueenCrystalTracker.stripClean(ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName()));
					if (clean.contains("the garden") || clean.contains("plot -") || clean.contains("garden")) {
						found = true;
						break;
					}
				}
			}
		}

		if (!found && mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> infos = mc.getNetHandler().getPlayerInfoMap();
			if (infos != null) {
				for (NetworkPlayerInfo info : infos) {
					if (info == null) continue;
					String raw = (info.getDisplayName() != null)
						? info.getDisplayName().getUnformattedText()
						: (info.getGameProfile() != null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName()) : null);
					if (raw != null && McQueenCrystalTracker.stripClean(raw).contains("area: garden")) {
						found = true;
						break;
					}
				}
			}
		}
		inGarden = found;
	}

	// --- Math Helpers ---

	public static float normalizeYaw(float yaw) {
		float y = yaw % 360.0F;
		if (y >= 180.0F) y -= 360.0F;
		if (y < -180.0F) y += 360.0F;
		return y;
	}

	public static float clampPitch(float pitch) {
		if (pitch > 90.0F) return 90.0F;
		if (pitch < -90.0F) return -90.0F;
		return pitch;
	}

	private static float wrapAngle(float angle) {
		float a = angle % 360.0F;
		if (a >= 180.0F) a -= 360.0F;
		if (a < -180.0F) a += 360.0F;
		return a;
	}
}
