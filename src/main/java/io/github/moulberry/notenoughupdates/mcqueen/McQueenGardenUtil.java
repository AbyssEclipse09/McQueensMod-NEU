package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGardenConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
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

	private static final Pattern FUEL_PATTERN = Pattern.compile("fuel:\\s*([0-9.,]+)(k?)\\s*/\\s*([0-9.,]+)(k?)", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWDER_PATTERN = Pattern.compile("\\+([0-9,]+)\\s+(mithril|gemstone)\\s+powder", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLOT_PATTERN = Pattern.compile("plot\\s*-?\\s*([a-z0-9_#\\-]+)", Pattern.CASE_INSENSITIVE);

	private boolean inGarden = false;
	private boolean wasInGarden = false;
	private int scanTick = 0;

	private boolean batteryCapApplied = false;

	private final Set<BlockPos> watchedCrops = new LinkedHashSet<BlockPos>();
	private final Deque<Long> recentBreakTimestamps = new ArrayDeque<Long>();
	private long totalCropsBroken = 0L;
	private long farmingActiveMs = 0L;
	private long lastFarmingTickMs = 0L;

	private String activeMiningAbility = "";
	private long miningAbilityActiveUntilMs = 0L;
	private long miningAbilityReadyAtMs = 0L;
	private boolean miningReadyPinged = true;
	private int drillFuelCurrent = -1;
	private int drillFuelMax = -1;
	private int powderChestsOpened = 0;
	private long lastChestUncoverMs = 0L;
	private long totalMithrilPowder = 0L;
	private long totalGemstonePowder = 0L;
	private long powderStartMs = 0L;

	private String activeAlertBanner = "";
	private long alertBannerExpireMs = 0L;
	private int alarmRepeatsLeft = 0;
	private int alarmTickDelay = 0;

	public McQueenGardenUtil() {
	}

	private McQueenGardenConfig gCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenGarden : null;
	}

	private McQueenQolConfig qCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
	}

	public boolean isInGarden() { return inGarden; }

	public boolean isBatterySaverActive() {
		return qCfg() != null && qCfg().batterySaverEnabled;
	}

	public String getActiveGardenAlert() {
		if (System.currentTimeMillis() > alertBannerExpireMs) {
			activeAlertBanner = "";
		}
		return activeAlertBanner;
	}

	public void toggleBatterySaver() {
		McQueenQolConfig qc = qCfg();
		if (qc == null) return;
		qc.batterySaverEnabled = !qc.batterySaverEnabled;
		applyBatterySaverState(Minecraft.getMinecraft());
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Battery Saver (20 FPS Cap): "
			+ (qc.batterySaverEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	}

	private void applyBatterySaverState(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) return;
		McQueenQolConfig qc = qCfg();
		boolean wantCap = qc != null && qc.batterySaverEnabled;
		if (wantCap && !batteryCapApplied) {
			if (mc.gameSettings.limitFramerate > 20) {
				qc.savedOriginalFpsCap = mc.gameSettings.limitFramerate;
				NotEnoughUpdates.INSTANCE.saveConfig();
			}
			mc.gameSettings.limitFramerate = 20;
			batteryCapApplied = true;
		} else if (!wantCap && batteryCapApplied) {
			int restore = (qc != null && qc.savedOriginalFpsCap > 20) ? qc.savedOriginalFpsCap : 120;
			mc.gameSettings.limitFramerate = restore;
			batteryCapApplied = false;
		}
	}

	public void onWorldUnload() {
		watchedCrops.clear();
		inGarden = false;
		wasInGarden = false;
	}

	public void onClientTick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		long now = System.currentTimeMillis();
		scanTick++;

		if (alarmRepeatsLeft > 0) {
			if (alarmTickDelay <= 0) {
				mc.thePlayer.playSound("note.pling", 1.0F, (alarmRepeatsLeft % 2 == 0) ? 1.8F : 1.2F);
				alarmRepeatsLeft--;
				alarmTickDelay = 7;
			} else {
				alarmTickDelay--;
			}
		}

		applyBatterySaverState(mc);

		if (scanTick % 10 == 0) {
			updateGardenLocation(mc);
			updateDrillFuel(mc);
			if (!miningReadyPinged && miningAbilityReadyAtMs > 0L && now >= miningAbilityReadyAtMs) {
				miningReadyPinged = true;
				mc.thePlayer.playSound("random.orb", 0.85F, 1.35F);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + (activeMiningAbility.isEmpty() ? "Mining Ability" : activeMiningAbility) + " is READY!");
			}
		}

		if (inGarden) {
			updateAllCropBreakTracker(mc, now);
		}
	}

	private static boolean isFarmableCropBlock(Block b) {
		return b == Blocks.melon_block
			|| b == Blocks.pumpkin
			|| b == Blocks.wheat
			|| b == Blocks.carrots
			|| b == Blocks.potatoes
			|| b == Blocks.nether_wart
			|| b == Blocks.reeds
			|| b == Blocks.cactus
			|| b == Blocks.cocoa
			|| b == Blocks.brown_mushroom
			|| b == Blocks.red_mushroom;
	}

	private void updateAllCropBreakTracker(Minecraft mc, long now) {
		MovingObjectPosition mop = mc.objectMouseOver;
		if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mop.getBlockPos() != null) {
			BlockPos pos = mop.getBlockPos();
			if (isFarmableCropBlock(mc.theWorld.getBlockState(pos).getBlock())) {
				watchedCrops.add(pos);
				if (watchedCrops.size() > 24) {
					Iterator<BlockPos> it = watchedCrops.iterator();
					if (it.hasNext()) {
						it.next();
						it.remove();
					}
				}
			}
		}

		Iterator<BlockPos> it = watchedCrops.iterator();
		while (it.hasNext()) {
			BlockPos pos = it.next();
			if (mc.theWorld.getBlockState(pos).getBlock() == Blocks.air) {
				it.remove();
				totalCropsBroken++;
				recentBreakTimestamps.addLast(now);
				if (lastFarmingTickMs > 0L && (now - lastFarmingTickMs) <= 5000L) {
					farmingActiveMs += (now - lastFarmingTickMs);
				}
				lastFarmingTickMs = now;
			}
		}

		while (!recentBreakTimestamps.isEmpty() && (now - recentBreakTimestamps.peekFirst()) > 10000L) {
			recentBreakTimestamps.removeFirst();
		}
	}

	public long getCropsBroken() { return totalCropsBroken; }

	public double getCropsPerSecond() {
		long now = System.currentTimeMillis();
		while (!recentBreakTimestamps.isEmpty() && (now - recentBreakTimestamps.peekFirst()) > 10000L) {
			recentBreakTimestamps.removeFirst();
		}
		if (recentBreakTimestamps.isEmpty()) return 0.0;
		long spanMs = Math.max(1000L, now - recentBreakTimestamps.peekFirst());
		return (recentBreakTimestamps.size() * 1000.0) / Math.min(10000.0, (double) spanMs);
	}

	public long getCropsPerHour() {
		double bps = getCropsPerSecond();
		if (bps > 0.05) {
			return Math.round(bps * 3600.0);
		}
		if (farmingActiveMs >= 3000L && totalCropsBroken > 0) {
			return Math.round((totalCropsBroken * 3600000.0) / (double) farmingActiveMs);
		}
		return 0L;
	}

	public long getEstimatedCoinsPerHour() {
		int coinsPerBlock = (gCfg() != null) ? Math.max(10, gCfg().cropNpcCoinsPerBlock) : 150;
		return getCropsPerHour() * coinsPerBlock;
	}

	public void resetFarmingSession() {
		totalCropsBroken = 0L;
		farmingActiveMs = 0L;
		lastFarmingTickMs = 0L;
		recentBreakTimestamps.clear();
		watchedCrops.clear();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Reset Farming Session tracker.");
	}

	private static int parseFuelNumber(String numStr, String kSuffix) {
		double val = Double.parseDouble(numStr.replace(",", ""));
		if (kSuffix != null && kSuffix.equalsIgnoreCase("k")) {
			val *= 1000.0;
		}
		return (int) Math.round(val);
	}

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
					drillFuelCurrent = parseFuelNumber(m.group(1), m.group(2));
					drillFuelMax = parseFuelNumber(m.group(3), m.group(4));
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

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		String clean = McQueenCrystalTracker.stripClean(raw);
		if (McQueenAssistant.isPlayerChatMessage(McQueenEconomyTracker.stripVisualJunk(raw), clean)) return;
		long now = System.currentTimeMillis();

		boolean alertsOn = (gCfg() == null) || gCfg().gardenAlertsEnabled;

		if (alertsOn && inGarden && (clean.contains("pest") && (clean.contains("appeared") || clean.contains("spawned") || clean.contains("infested")))) {
			String plot = "";
			Matcher pm = PLOT_PATTERN.matcher(clean);
			if (pm.find()) plot = " (Plot " + pm.group(1) + ")";
			triggerAlert(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "PEST SPAWNED" + plot + "!", 3);
		}

		if (alertsOn && inGarden && ((clean.contains("visitor") && clean.contains("arrived")) || clean.contains("has arrived on your garden"))) {
			triggerAlert(EnumChatFormatting.GREEN + "" + EnumChatFormatting.BOLD + "GARDEN VISITOR ARRIVED!", 2);
		}

		if (alertsOn && (wasInGarden || inGarden)
			&& (clean.contains("you were spawned in limbo") || clean.contains("evacuating to hub")
			|| clean.contains("server reboot") || clean.contains("restarting soon")
			|| clean.contains("use - /login") || clean.contains("spooked into the lobby"))) {
			triggerAlert(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "KICKED / LIMBO ALERT!", 4);
		}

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

		if (clean.contains("you have successfully picked the lock") || (clean.contains("you received") && clean.contains("from the treasure chest"))) {
			if (powderStartMs == 0L) powderStartMs = now;
			if (now - lastChestUncoverMs > 800L) {
				powderChestsOpened++;
				lastChestUncoverMs = now;
			}
		}

		Matcher pow = POWDER_PATTERN.matcher(clean);
		if (pow.find()) {
			try {
				long amt = Long.parseLong(pow.group(1).replace(",", ""));
				if (powderStartMs == 0L) powderStartMs = now;
				boolean isMithril = "mithril".equalsIgnoreCase(pow.group(2));
				if (isMithril) {
					totalMithrilPowder += amt;
				} else {
					totalGemstonePowder += amt;
				}
				McQueenQolUtil qol = McQueenManager.getInstance().getQol();
				if (qol != null) {
					qol.pushPickupEntry((isMithril ? EnumChatFormatting.DARK_GREEN : EnumChatFormatting.LIGHT_PURPLE)
						+ "+" + amt + (isMithril ? " Mithril Powder" : " Gemstone Powder"));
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
}
