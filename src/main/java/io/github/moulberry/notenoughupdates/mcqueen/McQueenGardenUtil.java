package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenMiningHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class McQueenGardenUtil {

	private static final Pattern FUEL_PATTERN = Pattern.compile("fuel:\\s*([0-9.,]+)(k?)\\s*/\\s*([0-9.,]+)(k?)", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWDER_PATTERN = Pattern.compile("\\+([0-9,]+)\\s+(mithril|gemstone)\\s+powder", Pattern.CASE_INSENSITIVE);
	private static final Pattern PRISTINE_PATTERN = Pattern.compile("pristine!\\s*you\\s+found\\s+.*?flawed\\s+([a-z]+)\\s+gemstone\\s*x(\\d+)", Pattern.CASE_INSENSITIVE);

	private int scanTick = 0;
	private boolean batteryCapApplied = false;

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

	private long gemstoneStartMs = 0L;
	private int pristineProcs = 0;
	private long flawedFromPristine = 0L;
	private long roughGemsPicked = 0L;
	private long flawedGemsPicked = 0L;
	private long fineGemsPicked = 0L;
	private long gemstoneNpcCoins = 0L;
	private final Map<String, Integer> prevGemCounts = new HashMap<String, Integer>();

	private String skyMallBuffLabel = "";
	private long skyMallExpireMs = 0L;

	public McQueenGardenUtil() {}

	private McQueenMiningHudConfig mhCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud : null;
	}

	public String getSkyMallHudLine() {
		if (skyMallBuffLabel == null || skyMallBuffLabel.isEmpty()) return "";
		long remMs = skyMallExpireMs - System.currentTimeMillis();
		if (remMs <= 0L) {
			skyMallBuffLabel = "";
			return "";
		}
		long sec = remMs / 1000L;
		String timer = String.format(Locale.US, "%d:%02d", sec / 60L, sec % 60L);
		return EnumChatFormatting.AQUA + "Sky Mall: " + EnumChatFormatting.GREEN + skyMallBuffLabel
			+ EnumChatFormatting.GRAY + " (" + EnumChatFormatting.YELLOW + timer + EnumChatFormatting.GRAY + ")";
	}

	private McQueenQolConfig qCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
	}

	public boolean isBatterySaverActive() {
		return qCfg() != null && qCfg().batterySaverEnabled;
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
		prevGemCounts.clear();
	}

	public void onClientTick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		long now = System.currentTimeMillis();
		scanTick++;

		applyBatterySaverState(mc);

		if (scanTick % 10 == 0) {
			updateDrillFuel(mc);
			if (!miningReadyPinged && miningAbilityReadyAtMs > 0L && now >= miningAbilityReadyAtMs) {
				miningReadyPinged = true;
				mc.thePlayer.playSound("random.orb", 0.85F, 1.35F);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + (activeMiningAbility.isEmpty() ? "Mining Ability" : activeMiningAbility) + " is READY!");
			}
		}

		if (scanTick % 20 == 0) {
			McQueenCrystalTracker tr = McQueenManager.getInstance().getTracker();
			if (tr != null && tr.isInCrystalHollows()) {
				scanInventoryGemstonePickups(mc, now);
			} else {
				prevGemCounts.clear();
			}
		}
	}

	private void scanInventoryGemstonePickups(Minecraft mc, long now) {
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		Map<String, Integer> cur = new HashMap<String, Integer>();
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null || st.stackSize <= 0) continue;
			String clean = McQueenCrystalTracker.stripClean(st.getDisplayName());
			if (!clean.contains("gemstone")) continue;
			if (clean.startsWith("rough ") || clean.startsWith("flawed ") || clean.startsWith("fine ")) {
				Integer p = cur.get(clean);
				cur.put(clean, (p == null ? 0 : p) + st.stackSize);
			}
		}
		if (!prevGemCounts.isEmpty()) {
			for (Map.Entry<String, Integer> e : cur.entrySet()) {
				String k = e.getKey();
				int prev = prevGemCounts.containsKey(k) ? prevGemCounts.get(k) : 0;
				int diff = e.getValue() - prev;
				if (diff <= 0 || diff > 512) continue;
				if (gemstoneStartMs == 0L) gemstoneStartMs = now;
				if (k.startsWith("rough ")) {
					roughGemsPicked += diff;
					gemstoneNpcCoins += diff * 3L;
				} else if (k.startsWith("flawed ")) {
					flawedGemsPicked += diff;
					if (flawedFromPristine > 0L) {
						long overlap = Math.min(diff, flawedFromPristine);
						flawedFromPristine -= overlap;
						long extra = diff - overlap;
						if (extra > 0L) gemstoneNpcCoins += extra * 240L;
					} else {
						gemstoneNpcCoins += diff * 240L;
					}
				} else if (k.startsWith("fine ")) {
					fineGemsPicked += diff;
					gemstoneNpcCoins += diff * 19200L;
				}
			}
		}
		prevGemCounts.clear();
		prevGemCounts.putAll(cur);
	}

	private static int parseFuelNumber(String numStr, String kSuffix) {
		double val = Double.parseDouble(numStr.replace(",", ""));
		if (kSuffix != null && kSuffix.equalsIgnoreCase("k")) val *= 1000.0;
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

	public boolean hasGemstoneProfitData() { return pristineProcs > 0 || gemstoneNpcCoins > 0L; }
	public int getPristineProcs() { return pristineProcs; }
	public long getGemstoneNpcCoins() { return gemstoneNpcCoins; }

	public long getGemstoneCoinsPerHour() {
		if (gemstoneStartMs <= 0L || gemstoneNpcCoins <= 0L) return 0L;
		long elapsed = Math.max(10000L, System.currentTimeMillis() - gemstoneStartMs);
		return Math.round((gemstoneNpcCoins * 3600000.0) / (double) elapsed);
	}

	public void resetGemstoneProfitSession() {
		gemstoneStartMs = 0L;
		pristineProcs = 0;
		flawedFromPristine = 0L;
		roughGemsPicked = 0L;
		flawedGemsPicked = 0L;
		fineGemsPicked = 0L;
		gemstoneNpcCoins = 0L;
		prevGemCounts.clear();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Reset Gemstone Profit & Pristine tracker.");
	}

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		String clean = McQueenCrystalTracker.stripClean(raw);
		if (McQueenAssistant.isPlayerChatMessage(McQueenEconomyTracker.stripVisualJunk(raw), clean)) return;
		long now = System.currentTimeMillis();

		// Sky Mall Buff Detection (Hypixel & Fakepixel chat formats)
		if (clean.contains("new buff:") || clean.contains("sky mall")) {
			String detectedBuff = null;
			if (clean.contains("+15%") && clean.contains("powder")) detectedBuff = "+15% Powder";
			else if (clean.contains("20%") && (clean.contains("cooldown") || clean.contains("pickaxe ability"))) detectedBuff = "-20% Ability CD";
			else if (clean.contains("100") && clean.contains("mining speed")) detectedBuff = "+100 Speed";
			else if (clean.contains("50") && clean.contains("mining fortune")) detectedBuff = "+50 Fortune";
			else if (clean.contains("10x") && clean.contains("goblin")) detectedBuff = "10x Goblins";
			else if (clean.contains("5x") && clean.contains("titanium")) detectedBuff = "5x Titanium";
			else if (clean.contains("10x") && clean.contains("titanium")) detectedBuff = "10x Titanium";
			if (detectedBuff != null) {
				skyMallBuffLabel = detectedBuff;
				skyMallExpireMs = now + (20L * 60L * 1000L);
				McQueenMiningHudConfig mh = mhCfg();
				if (mh == null || mh.skyMallRollAlert) {
					Minecraft mc = Minecraft.getMinecraft();
					if (mc != null && mc.thePlayer != null) {
						boolean highVal = detectedBuff.contains("Powder") || detectedBuff.contains("Ability") || detectedBuff.contains("Fortune");
						mc.thePlayer.playSound(highVal ? "random.levelup" : "note.pling", 0.85F, highVal ? 1.35F : 1.5F);
					}
					McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Sky Mall Rolled: "
						+ EnumChatFormatting.GREEN + "" + EnumChatFormatting.BOLD + detectedBuff
						+ EnumChatFormatting.GRAY + " (20:00)");
				}
			}
		}

		Matcher pm = PRISTINE_PATTERN.matcher(clean);
		if (pm.find()) {
			try {
				int qty = Integer.parseInt(pm.group(2));
				if (qty > 0 && qty <= 256) {
					if (gemstoneStartMs == 0L) gemstoneStartMs = now;
					pristineProcs++;
					flawedFromPristine += qty;
					gemstoneNpcCoins += qty * 240L;
				}
			} catch (NumberFormatException ignored) {}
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
				if (isMithril) totalMithrilPowder += amt;
				else totalGemstonePowder += amt;
				McQueenQolUtil qol = McQueenManager.getInstance().getQol();
				if (qol != null) {
					qol.pushPickupEntry((isMithril ? EnumChatFormatting.DARK_GREEN : EnumChatFormatting.LIGHT_PURPLE)
						+ "+" + amt + (isMithril ? " Mithril Powder" : " Gemstone Powder"));
				}
			} catch (NumberFormatException ignored) {}
		}
	}
}
