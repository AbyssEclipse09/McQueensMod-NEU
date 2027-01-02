package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NEUManager;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.recipes.Ingredient;
import io.github.moulberry.notenoughupdates.recipes.NeuRecipe;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenAlertsConfig;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * McQueen v1.0 Non-NEF Progression & Mobile QoL Extras:
 * 1. Crystal Nucleus Run Counter & Avg/Best Timer
 * 2. Mining Speed Tick Breakpoint Helper (/mq ticks)
 * 3. Custom Chat Keyword Pings (/mq ping)
 * 4. Per-Profile Craft & Upgrade Goal Tracker (/mq goal)
 * 5. Per-Profile Personal RNG Drop Journal (/mq rng)
 */
public class McQueenExtrasUtil {

	public static class GoalItem {
		public String name;
		public int targetQty;
		public int currentQty;

		public GoalItem(String name, int targetQty) {
			this.name = name;
			this.targetQty = Math.max(1, targetQty);
			this.currentQty = 0;
		}
	}

	public static class CraftGoal {
		public String title;
		public final List<GoalItem> items = new ArrayList<GoalItem>();

		public CraftGoal(String title) {
			this.title = title;
		}
	}

	public static class RngDropEntry {
		public String itemName;
		public String source;
		public String profile;
		public String date;
		public int count;

		public RngDropEntry(String itemName, String source, String profile, String date, int count) {
			this.itemName = itemName;
			this.source = source;
			this.profile = profile;
			this.date = date;
			this.count = count;
		}
	}

	private static class BlockStrengthDef {
		final String name;
		final int strength;
		BlockStrengthDef(String name, int strength) {
			this.name = name;
			this.strength = strength;
		}
	}

	private static final BlockStrengthDef[] MINING_BLOCKS = {
		new BlockStrengthDef("Hard Stone", 50),
		new BlockStrengthDef("Gray Mithril", 500),
		new BlockStrengthDef("Prismarine Mithril", 800),
		new BlockStrengthDef("Titanium", 2000),
		new BlockStrengthDef("Ruby", 2300),
		new BlockStrengthDef("Amber/Jade/Amethyst/Sapphire", 3000),
		new BlockStrengthDef("Topaz", 3800),
		new BlockStrengthDef("Jasper", 4800)
	};

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern TAB_MINING_SPEED = Pattern.compile("mining speed:\\s*([0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern LORE_MINING_SPEED = Pattern.compile("mining speed:\\s*\\+([0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern RNG_EXTRACT_PATTERN = Pattern.compile("^(?:crazy\\s+rare\\s+drop|very\\s+rare\\s+drop|insane\\s+drop|pray\\s+to\\s+rngesus(?:\\s+drop)?|rngesus\\s+incarnate(?:\\s+drop)?|rare\\s+drop|pet\\s+drop|rng\\s+meter)[!:\\s]+\\(?([^()\\n]{2,48})\\)?", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLAYER_LEVEL_PREFIX = Pattern.compile("^\\[\\d+\\]\\s*");
	private static final Pattern PLAYER_RANK_PREFIX = Pattern.compile("^\\[(?:vip|mvp|yt|youtube|admin|mod|helper|gm|owner|staff|pig|builder|minister)[^\\]]*\\]", Pattern.CASE_INSENSITIVE);
	private static final String[] TRASH_RNG_BLACKLIST = {
		"poisonous potato", "potato", "carrot", "rotten flesh", "bone", "string",
		"spider eye", "ender pearl", "obsidian", "foul flesh", "hamster wheel",
		"arrow poison", "undead catalyst", "beheaded horror", "rune",
		"red claw egg", "grizzly bait", "fly swatter", "golden powder",
		"sludge juice", "yoggie", "hard stone", "wheat", "seeds", "sugar cane",
		"enchanted bone", "enchanted rotten flesh", "enchanted ender pearl",
		"enchanted iron", "enchanted gold", "enchanted coal", "enchanted diamond",
		"enchanted lapis", "enchanted redstone", "enchanted emerald", "enchanted string"
	};
	private static final String[] KNOWN_RNG_KEYWORDS = {
		"divan's alloy", "divans alloy", "quick claw", "jaderald", "precious pearl", "pickonimbus",
		"scatha", "judgement core", "warden heart", "overflux capacitor", "digested mosquito",
		"necron's handle", "necrons handle", "implosion", "wither shield", "shadow warp",
		"giant's sword", "giants sword", "shadow fury", "dark claymore", "phoenix pet",
		"overgrown grass", "burrowing spores", "radioactive vial", "shattered locket"
	};

	private final File goalsFile;
	private final File rngFile;
	private final File nucPbFile;

	// 1. Nucleus Run Counter, Splits & Persisted Personal Best
	private int lobbyNucleusRuns = 0;
	private long currentRunStartMs = 0L;
	private long bestRunMs = Long.MAX_VALUE;
	private long allTimePbMs = Long.MAX_VALUE;
	private long totalRunsMs = 0L;
	private boolean wasInCh = false;
	private final Map<String, Long> crystalSplitMs = new LinkedHashMap<String, Long>();

	// 2. Mining Speed Tick Helper
	private int liveMiningSpeed = 0;

	// 3. Custom Keyword Pings
	private final Map<String, Long> keywordCooldowns = new HashMap<String, Long>();
	private String activePingBanner = "";
	private long pingBannerExpireMs = 0L;

	// 4. Per-Profile Multi-Goal Queue (Up to 3 Pinned Recipe Goals, Inv + Sack + E-Chest Sync)
	private static final int MAX_PINNED_GOALS = 3;
	private final Map<String, List<CraftGoal>> goalQueueByProfile = new HashMap<String, List<CraftGoal>>();
	private final Map<String, Integer> activeGoalIdxByProfile = new HashMap<String, Integer>();

	// 5. Personal RNG Drop Journal
	private final List<RngDropEntry> rngDrops = new ArrayList<RngDropEntry>();

	private int tickCounter = 0;

	public McQueenExtrasUtil(File neuDir) {
		this.goalsFile = (neuDir != null) ? new File(neuDir, "mcqueen_goals.json") : null;
		this.rngFile = (neuDir != null) ? new File(neuDir, "mcqueen_rng_journal.json") : null;
		this.nucPbFile = (neuDir != null) ? new File(neuDir, "mcqueen_nuc_pb.json") : null;
		loadGoals();
		loadRngJournal();
		loadNucleusPb();
	}

	private McQueenAlertsConfig aCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenQol != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol.alerts : null;
	}

	public String getActiveProfileKey() {
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		if (ai != null && ai.getCurrentProfileName() != null && !ai.getCurrentProfileName().isEmpty()) {
			return ai.getCurrentProfileName();
		}
		String sb = (SBInfo.getInstance() != null) ? SBInfo.getInstance().currentProfile : null;
		return (sb != null && !sb.trim().isEmpty()) ? sb.trim() : "Default";
	}

	// --- 1. Nucleus Run Counter & Avg Timer ---

	public void onCrystalSplitObtained(String crystalName) {
		if (crystalName == null || crystalName.isEmpty()) return;
		long now = System.currentTimeMillis();
		if (currentRunStartMs <= 0L) currentRunStartMs = now;
		if (!crystalSplitMs.containsKey(crystalName)) {
			crystalSplitMs.put(crystalName, Math.max(0L, now - currentRunStartMs));
		}
	}

	public void onNucleusRunCompleted() {
		long now = System.currentTimeMillis();
		if (currentRunStartMs > 0L) {
			long dur = Math.max(5000L, now - currentRunStartMs);
			lobbyNucleusRuns++;
			totalRunsMs += dur;
			if (dur < bestRunMs) bestRunMs = dur;
			boolean newPb = dur >= 15000L && dur < allTimePbMs;
			if (newPb) {
				allTimePbMs = dur;
				saveNucleusPb();
			}
			long avg = totalRunsMs / Math.max(1, lobbyNucleusRuns);
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "Nucleus Run #" + lobbyNucleusRuns + " finished in "
				+ EnumChatFormatting.GREEN + formatTimer(dur)
				+ (newPb ? (EnumChatFormatting.LIGHT_PURPLE + " [NEW PB!]") : "")
				+ EnumChatFormatting.GRAY + " (Avg: " + EnumChatFormatting.AQUA + formatTimer(avg)
				+ EnumChatFormatting.GRAY + " | PB: " + EnumChatFormatting.YELLOW + formatTimer(allTimePbMs < Long.MAX_VALUE ? allTimePbMs : bestRunMs) + EnumChatFormatting.GRAY + ")");
		} else {
			lobbyNucleusRuns++;
		}
		crystalSplitMs.clear();
		currentRunStartMs = now;
	}

	public List<String> getNucleusSplitsHudLines() {
		List<String> out = new ArrayList<String>();
		long curMs = (currentRunStartMs > 0L) ? Math.max(0L, System.currentTimeMillis() - currentRunStartMs) : 0L;
		String pbStr = (allTimePbMs < Long.MAX_VALUE) ? formatTimer(allTimePbMs) : "--:--";
		out.add(EnumChatFormatting.LIGHT_PURPLE + "Nuc Split " + EnumChatFormatting.WHITE + formatTimer(curMs)
			+ EnumChatFormatting.GRAY + " | PB: " + EnumChatFormatting.YELLOW + pbStr);
		if (!crystalSplitMs.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			int i = 0;
			for (Map.Entry<String, Long> e : crystalSplitMs.entrySet()) {
				if (i++ > 0) sb.append(EnumChatFormatting.GRAY).append(" | ");
				sb.append(EnumChatFormatting.AQUA).append(e.getKey()).append(" ").append(EnumChatFormatting.GREEN).append(formatTimer(e.getValue()));
			}
			out.add(sb.toString());
		}
		return out;
	}

	public int getLobbyNucleusRuns() { return lobbyNucleusRuns; }

	public String getNucleusTimerHudLine() {
		long now = System.currentTimeMillis();
		long elapsed = (currentRunStartMs > 0L) ? (now - currentRunStartMs) : 0L;
		StringBuilder sb = new StringBuilder();
		sb.append(EnumChatFormatting.LIGHT_PURPLE).append("Nuc Runs: ").append(EnumChatFormatting.WHITE).append(lobbyNucleusRuns);
		sb.append(EnumChatFormatting.GRAY).append(" | ").append(EnumChatFormatting.AQUA).append(formatTimer(elapsed));
		if (lobbyNucleusRuns > 0) {
			long avg = totalRunsMs / lobbyNucleusRuns;
			sb.append(EnumChatFormatting.GRAY).append(" (Avg ").append(EnumChatFormatting.YELLOW).append(formatTimer(avg)).append(EnumChatFormatting.GRAY).append(")");
		}
		return sb.toString();
	}

	public static String formatTimer(long ms) {
		long sec = Math.max(0L, ms / 1000L);
		long m = sec / 60L;
		long s = sec % 60L;
		return String.format(Locale.US, "%d:%02d", m, s);
	}

	// --- 2. Mining Speed Tick Breakpoint Helper ---

	public int getLiveMiningSpeed() { return liveMiningSpeed; }

	public static int calcMiningTicks(int blockStrength, int miningSpeed) {
		if (miningSpeed <= 0) return 999;
		if (miningSpeed >= blockStrength * 60) return 1; // Instant break
		int ticks = (int) Math.round((30.0 * blockStrength) / (double) miningSpeed);
		if (ticks < 4) ticks = 4; // SkyBlock soft-cap between 4 ticks and instant break
		return ticks;
	}

	public static int speedNeededForNextTick(int blockStrength, int miningSpeed) {
		int cur = calcMiningTicks(blockStrength, miningSpeed);
		if (cur <= 1) return 0;
		if (cur <= 4) {
			return Math.max(0, (blockStrength * 60) - miningSpeed);
		}
		int targetTick = cur - 1;
		int required = (int) Math.ceil((30.0 * blockStrength) / (targetTick + 0.5));
		return Math.max(0, required - miningSpeed);
	}

	public String getCompactMiningTickHudLine() {
		if (liveMiningSpeed <= 0) return "";
		int rubyTicks = calcMiningTicks(2300, liveMiningSpeed);
		int rubyNext = speedNeededForNextTick(2300, liveMiningSpeed);
		int topazTicks = calcMiningTicks(3800, liveMiningSpeed);
		return EnumChatFormatting.DARK_AQUA + "MS " + EnumChatFormatting.WHITE + liveMiningSpeed
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.RED + "Ruby " + rubyTicks + "t"
			+ (rubyNext > 0 ? (EnumChatFormatting.GRAY + " (+" + rubyNext + ")") : (EnumChatFormatting.GREEN + " MAX"))
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.YELLOW + "Topaz " + topazTicks + "t";
	}

	public void printMiningTickTableToChat() {
		int ms = liveMiningSpeed;
		if (ms <= 0) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Mining Speed not detected yet! Hold your drill or look at Tab stats inside Dwarven/CH.");
			return;
		}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "--- Mining Speed Tick Breakpoints (" + EnumChatFormatting.AQUA + ms + " MS" + EnumChatFormatting.GOLD + ") ---");
		for (BlockStrengthDef def : MINING_BLOCKS) {
			int cur = calcMiningTicks(def.strength, ms);
			int need = speedNeededForNextTick(def.strength, ms);
			String nextStr = (cur <= 1)
				? (EnumChatFormatting.GREEN + "INSTANT!")
				: (EnumChatFormatting.YELLOW + "+" + need + " MS" + EnumChatFormatting.GRAY + " -> " + (cur <= 4 ? "Instant" : ((cur - 1) + "t")));
			McQueenCrystalTracker.sendChat(EnumChatFormatting.WHITE + def.name + EnumChatFormatting.GRAY + ": "
				+ EnumChatFormatting.AQUA + cur + "t " + EnumChatFormatting.GRAY + "| Next: " + nextStr);
		}
	}

	// --- 3. Custom Chat Keyword Pings ---

	public String getActivePingBanner() {
		if (System.currentTimeMillis() > pingBannerExpireMs) {
			activePingBanner = "";
		}
		return activePingBanner;
	}

	public void addPingKeyword(String word) {
		McQueenAlertsConfig q = aCfg();
		if (q == null || word == null || word.trim().isEmpty()) return;
		String clean = word.trim().toLowerCase(Locale.US).replace(",", "");
		List<String> list = parseKeywords(q.pingKeywords);
		if (!list.contains(clean)) {
			list.add(clean);
			q.pingKeywords = joinComma(list);
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Added chat ping keyword: " + EnumChatFormatting.AQUA + clean);
	}

	public void removePingKeyword(String word) {
		McQueenAlertsConfig q = aCfg();
		if (q == null || word == null || word.trim().isEmpty()) return;
		String clean = word.trim().toLowerCase(Locale.US);
		List<String> list = parseKeywords(q.pingKeywords);
		if (list.remove(clean)) {
			q.pingKeywords = joinComma(list);
			NotEnoughUpdates.INSTANCE.saveConfig();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Removed chat ping keyword: " + EnumChatFormatting.AQUA + clean);
		} else {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Keyword '" + clean + "' was not in your ping list.");
		}
	}

	public void listPingKeywords() {
		McQueenAlertsConfig q = aCfg();
		String cur = (q != null && q.pingKeywords != null && !q.pingKeywords.trim().isEmpty()) ? q.pingKeywords : "(none)";
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Chat Ping Keywords (" + (q != null && q.keywordPingsEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF")
			+ EnumChatFormatting.AQUA + "): " + EnumChatFormatting.WHITE + cur);
	}

	private static List<String> parseKeywords(String csv) {
		List<String> out = new ArrayList<String>();
		if (csv == null) return out;
		for (String p : csv.split(",")) {
			String s = p.trim().toLowerCase(Locale.US);
			if (!s.isEmpty() && !out.contains(s)) out.add(s);
		}
		return out;
	}

	private static String joinComma(List<String> list) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(",");
			sb.append(list.get(i));
		}
		return sb.toString();
	}

	// --- 4. Per-Profile Multi-Goal Queue (Up to 3) + Recipe Link + Inv/Sack/E-Chest Sync ---

	private List<CraftGoal> getGoalQueueForProfile() {
		String key = getActiveProfileKey();
		List<CraftGoal> q = goalQueueByProfile.get(key);
		if (q == null) {
			q = new ArrayList<CraftGoal>();
			goalQueueByProfile.put(key, q);
		}
		return q;
	}

	public int getGoalQueueSize() { return getGoalQueueForProfile().size(); }

	public int getActiveGoalIndex() {
		List<CraftGoal> q = getGoalQueueForProfile();
		if (q.isEmpty()) return 0;
		Integer idx = activeGoalIdxByProfile.get(getActiveProfileKey());
		int i = (idx != null) ? idx : 0;
		if (i < 0 || i >= q.size()) i = 0;
		return i;
	}

	public CraftGoal getActiveGoal() {
		List<CraftGoal> q = getGoalQueueForProfile();
		if (q.isEmpty()) return null;
		return q.get(getActiveGoalIndex());
	}

	private void pushGoalToQueue(CraftGoal g) {
		if (g == null || g.items.isEmpty()) return;
		List<CraftGoal> q = getGoalQueueForProfile();
		for (int i = 0; i < q.size(); i++) {
			if (q.get(i).title != null && q.get(i).title.equalsIgnoreCase(g.title)) {
				q.set(i, g);
				activeGoalIdxByProfile.put(getActiveProfileKey(), i);
				saveGoals();
				return;
			}
		}
		if (q.size() >= MAX_PINNED_GOALS) q.remove(0);
		q.add(g);
		activeGoalIdxByProfile.put(getActiveProfileKey(), q.size() - 1);
		saveGoals();
	}

	public void cycleNextGoal() {
		List<CraftGoal> q = getGoalQueueForProfile();
		if (q.size() <= 1) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + (q.isEmpty()
				? "No pinned goals yet. Open any recipe in the Item List and tap [Pin Goal]!"
				: "Only 1 goal pinned (" + q.get(0).title + "). Pin up to 3 recipes!"));
			return;
		}
		int next = (getActiveGoalIndex() + 1) % q.size();
		activeGoalIdxByProfile.put(getActiveProfileKey(), next);
		saveGoals();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Active Goal (" + (next + 1) + "/" + q.size() + "): "
			+ EnumChatFormatting.GOLD + q.get(next).title);
	}

	/**
	 * Strips Minecraft color codes and SkyBlock Unicode stat/gem icons (❤, ❈, ✦, ✎, ☘, etc.)
	 * so recipe titles and material matchers stay crisp and match Inventory/Sacks/E-Chest cleanly.
	 */
	public static String stripSkyblockSymbols(String raw) {
		if (raw == null) return "";
		return raw.replaceAll("(?i)\u00a7.", "")
			.replaceAll("[^\\x20-\\x7E]", " ")
			.replaceAll("\\s+", " ")
			.trim();
	}

	private static String normalizeItemMatchKey(String raw) {
		String s = stripSkyblockSymbols(raw).toLowerCase(Locale.US);
		if (s.endsWith("gemstones")) s = s.substring(0, s.length() - 1);
		return s;
	}

	public boolean pinRecipeGoal(NeuRecipe recipe, String fallbackTitle) {
		if (recipe == null) return false;
		String title = stripSkyblockSymbols(fallbackTitle);
		if (title.isEmpty()) {
			Set<Ingredient> outs = recipe.getOutputs();
			if (outs != null) {
				for (Ingredient o : outs) {
					if (o != null && !o.isCoins() && o.getItemStack() != null) {
						title = stripSkyblockSymbols(o.getItemStack().getDisplayName());
						break;
					}
				}
			}
		}
		if (title.isEmpty()) title = "Pinned Recipe";

		Set<Ingredient> rawIngs = recipe.getIngredients();
		if (rawIngs == null || rawIngs.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "This recipe has no craftable ingredients to pin.");
			return false;
		}
		Set<Ingredient> merged = Ingredient.mergeIngredients(rawIngs);
		CraftGoal g = new CraftGoal(title);
		for (Ingredient ing : merged) {
			if (ing == null || ing.isCoins()) continue;
			int qty = Math.max(1, (int) Math.ceil(ing.getCount()));
			String matName = "";
			try {
				ItemStack st = ing.getItemStack();
				if (st != null && st.getDisplayName() != null) {
					matName = stripSkyblockSymbols(st.getDisplayName());
				}
			} catch (Throwable ignored) {}
			if (matName.isEmpty() && ing.getInternalItemId() != null) {
				matName = ing.getInternalItemId().replace('_', ' ');
			}
			if (!matName.isEmpty()) g.items.add(new GoalItem(matName, qty));
		}
		if (g.items.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No trackable item ingredients found in this recipe.");
			return false;
		}
		pushGoalToQueue(g);
		refreshGoalInventoryCounts(Minecraft.getMinecraft());
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Pinned recipe goal (" + (getActiveGoalIndex() + 1) + "/" + getGoalQueueSize() + "): "
			+ EnumChatFormatting.AQUA + g.title + EnumChatFormatting.GRAY + " (" + g.items.size() + " mats — Inv+Sack+EC)");
		return true;
	}

	public boolean pinGoalByRepoQuery(String query) {
		if (query == null || query.trim().isEmpty()) return false;
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.manager == null) return false;
		NEUManager mgr = NotEnoughUpdates.INSTANCE.manager;
		String qLow = query.trim().toLowerCase(Locale.US);
		String bestInternal = null;
		String bestTitle = "";
		int bestScore = -1;

		for (Map.Entry<String, JsonObject> e : mgr.getItemInformation().entrySet()) {
			JsonObject obj = e.getValue();
			if (obj == null || !obj.has("displayname")) continue;
			String rawDisp = stripSkyblockSymbols(obj.get("displayname").getAsString());
			String dispLow = rawDisp.toLowerCase(Locale.US);
			int score = -1;
			if (dispLow.equals(qLow)) score = 100;
			else if (dispLow.startsWith(qLow)) score = 70;
			else if (dispLow.contains(qLow)) score = 40 - Math.min(25, Math.abs(dispLow.length() - qLow.length()));
			if (score > bestScore) {
				List<NeuRecipe> recs = mgr.getAvailableRecipesFor(e.getKey());
				if (recs != null && !recs.isEmpty()) {
					bestScore = score;
					bestInternal = e.getKey();
					bestTitle = rawDisp;
					if (score == 100) break;
				}
			}
		}
		if (bestInternal == null) return false;
		List<NeuRecipe> recs = mgr.getAvailableRecipesFor(bestInternal);
		if (recs == null || recs.isEmpty()) return false;
		NeuRecipe chosen = recs.get(0);
		for (NeuRecipe r : recs) {
			if (r != null && r.getIngredients() != null && !r.getIngredients().isEmpty()) {
				chosen = r;
				String t = r.getType() != null ? r.getType().name().toUpperCase(Locale.US) : "";
				if (t.contains("CRAFT") || t.contains("FORGE")) break;
			}
		}
		return pinRecipeGoal(chosen, bestTitle);
	}

	public void setGoalPreset(String presetKey) {
		String k = (presetKey == null) ? "" : presetKey.trim().toLowerCase(Locale.US);
		CraftGoal g = null;
		if (k.equals("divan")) {
			g = new CraftGoal("Divan Armor (1pc)");
			g.items.add(new GoalItem("Divan Fragment", 6));
			g.items.add(new GoalItem("Flawless Ruby Gemstone", 1));
			g.items.add(new GoalItem("Gemstone Mixture", 10));
		} else if (k.equals("655") || k.equals("x655")) {
			g = new CraftGoal("Titanium Drill DR-X655");
			g.items.add(new GoalItem("Corleonite", 30));
			g.items.add(new GoalItem("Refined Diamond", 5));
			g.items.add(new GoalItem("Refined Titanium", 16));
			g.items.add(new GoalItem("Gemstone Mixture", 16));
		} else if (k.equals("gauntlet")) {
			g = new CraftGoal("Gemstone Gauntlet");
			g.items.add(new GoalItem("Flawless Ruby Gemstone", 8));
			g.items.add(new GoalItem("Enchanted Gold Block", 16));
		} else if (k.equals("juju")) {
			g = new CraftGoal("Juju Shortbow");
			g.items.add(new GoalItem("Enchanted Quartz Block", 32));
			g.items.add(new GoalItem("Null Ovoid", 32));
			g.items.add(new GoalItem("Braided Griffin Feather", 1));
		} else if (k.equals("term")) {
			g = new CraftGoal("Terminator");
			g.items.add(new GoalItem("Judgement Core", 1));
			g.items.add(new GoalItem("Null Blade", 3));
			g.items.add(new GoalItem("Tessellated Ender Pearl", 8));
			g.items.add(new GoalItem("Tarantula Silk", 128));
		}
		if (g == null) {
			if (pinGoalByRepoQuery(presetKey)) return;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Type any SkyBlock item (/mq goal Divan's Drill), tap [Pin Goal] in any Recipe, or presets: divan, 655, gauntlet, juju, term.");
			return;
		}
		pushGoalToQueue(g);
		refreshGoalInventoryCounts(Minecraft.getMinecraft());
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Pinned craft goal (" + (getActiveGoalIndex() + 1) + "/" + getGoalQueueSize() + "): "
			+ EnumChatFormatting.AQUA + g.title + EnumChatFormatting.GRAY + " (" + g.items.size() + " mats)");
	}

	public void setCustomGoal(String rawSpec) {
		if (rawSpec == null || !rawSpec.contains("|")) {
			if (pinGoalByRepoQuery(rawSpec)) return;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Format: /mq goal <Item Name> OR /mq goal set <Name> | <Item1>:<Qty>, <Item2>:<Qty>");
			return;
		}
		String[] split = rawSpec.split("\\|", 2);
		String title = split[0].trim();
		String matsRaw = split[1].trim();
		if (title.isEmpty() || matsRaw.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Goal name and materials cannot be empty.");
			return;
		}
		CraftGoal g = new CraftGoal(title);
		for (String part : matsRaw.split(",")) {
			String p = part.trim();
			if (p.isEmpty()) continue;
			String[] kv = p.split(":");
			String matName = kv[0].trim();
			int qty = 1;
			if (kv.length >= 2) {
				try { qty = Math.max(1, Integer.parseInt(kv[1].trim())); } catch (NumberFormatException ignored) {}
			}
			if (!matName.isEmpty()) g.items.add(new GoalItem(matName, qty));
		}
		if (g.items.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No valid materials parsed.");
			return;
		}
		pushGoalToQueue(g);
		refreshGoalInventoryCounts(Minecraft.getMinecraft());
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Pinned custom goal: " + EnumChatFormatting.AQUA + g.title);
	}

	public void clearGoal() {
		List<CraftGoal> q = getGoalQueueForProfile();
		if (q.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "No active craft goal on this profile.");
			return;
		}
		int idx = getActiveGoalIndex();
		CraftGoal removed = q.remove(idx);
		activeGoalIdxByProfile.put(getActiveProfileKey(), Math.max(0, Math.min(idx, q.size() - 1)));
		saveGoals();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Removed goal: " + EnumChatFormatting.WHITE + removed.title
			+ (q.isEmpty() ? "" : (EnumChatFormatting.GRAY + " (" + q.size() + " left)")));
	}

	public void clearAllGoals() {
		goalQueueByProfile.remove(getActiveProfileKey());
		activeGoalIdxByProfile.remove(getActiveProfileKey());
		saveGoals();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Cleared all pinned craft goals.");
	}

	private static int parseCompactCountFromText(String raw) {
		if (raw == null || raw.isEmpty()) return 0;
		String s = raw.trim().toLowerCase(Locale.US);
		int slash = s.indexOf('/');
		if (slash > 0) s = s.substring(0, slash).trim();
		s = s.replace(",", "").trim();
		try {
			double mult = 1.0;
			if (s.endsWith("k")) { mult = 1000.0; s = s.substring(0, s.length() - 1); }
			else if (s.endsWith("m")) { mult = 1000000.0; s = s.substring(0, s.length() - 1); }
			return (int) Math.round(Double.parseDouble(s.replaceAll("[^0-9.]", "")) * mult);
		} catch (Exception ignored) {
			return 0;
		}
	}

	private void refreshGoalInventoryCounts(Minecraft mc) {
		CraftGoal g = getActiveGoal();
		if (g == null || g.items.isEmpty() || mc == null || mc.thePlayer == null) return;
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		McQueenAssistant.ProfileSnapshot snap = (ai != null) ? ai.getCurrentSnapshot() : null;

		for (GoalItem gi : g.items) {
			String needle = normalizeItemMatchKey(gi.name);
			if (needle.isEmpty()) continue;
			int count = 0;
			for (int i = 0; i < inv.length; i++) {
				ItemStack st = inv[i];
				if (st == null || st.stackSize <= 0) continue;
				String invName = normalizeItemMatchKey(st.getDisplayName());
				if (invName.contains(needle)) {
					count += st.stackSize;
				}
			}
			if (snap != null) {
				if (snap.sacks != null) {
					for (Map.Entry<String, String> e : snap.sacks.entrySet()) {
						if (e.getKey() == null) continue;
						String sackKey = normalizeItemMatchKey(e.getKey());
						if (sackKey.equals(needle) || sackKey.contains(needle)) {
							count += parseCompactCountFromText(e.getValue());
						}
					}
				}
				if (snap.enderChestPages != null) {
					for (List<String> page : snap.enderChestPages.values()) {
						if (page == null) continue;
						for (String entry : page) {
							if (entry == null) continue;
							String low = normalizeItemMatchKey(entry);
							if (!low.contains(needle)) continue;
							int xIdx = low.lastIndexOf(" x");
							if (xIdx > 0) {
								int q = parseCompactCountFromText(low.substring(xIdx + 2));
								count += (q > 0 ? q : 1);
							} else {
								count += 1;
							}
						}
					}
				}
			}
			gi.currentQty = count;
		}
	}

	// --- 5. Personal RNG Drop Journal (/mq rng) ---

	public List<RngDropEntry> getRngDrops(boolean onlyCurrentProfile) {
		if (!onlyCurrentProfile) return new ArrayList<RngDropEntry>(rngDrops);
		String cur = getActiveProfileKey();
		List<RngDropEntry> out = new ArrayList<RngDropEntry>();
		for (RngDropEntry e : rngDrops) {
			if (cur.equalsIgnoreCase(e.profile)) out.add(e);
		}
		return out;
	}

	public void logRngDrop(String itemName, String source) {
		if (itemName == null || itemName.trim().isEmpty()) return;
		String cleanName = itemName.replaceAll("(?i)\u00a7.", "").trim();
		String profile = getActiveProfileKey();
		String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

		for (RngDropEntry e : rngDrops) {
			if (e.itemName.equalsIgnoreCase(cleanName) && e.profile.equalsIgnoreCase(profile)) {
				e.count++;
				e.date = today;
				saveRngJournal();
				McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "RNG Logged: "
					+ EnumChatFormatting.GOLD + cleanName + EnumChatFormatting.GRAY + " (x" + e.count + " on " + profile + ")");
				return;
			}
		}
		rngDrops.add(0, new RngDropEntry(cleanName, source, profile, today, 1));
		saveRngJournal();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "New RNG Drop Logged: "
			+ EnumChatFormatting.GOLD + cleanName + EnumChatFormatting.GRAY + " [" + source + "]");
	}

	public void clearRngJournal() {
		rngDrops.clear();
		saveRngJournal();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Cleared Personal RNG Drop Journal.");
	}

	// --- Tick & Chat Events ---

	public void onWorldUnload() {
		lobbyNucleusRuns = 0;
		currentRunStartMs = 0L;
		bestRunMs = Long.MAX_VALUE;
		totalRunsMs = 0L;
		wasInCh = false;
		crystalSplitMs.clear();
	}

	public void onClientTick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		tickCounter++;

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		boolean inCH = tracker != null && tracker.isInCrystalHollows();
		if (inCH && !wasInCh) {
			currentRunStartMs = System.currentTimeMillis();
		}
		wasInCh = inCH;

		if (tickCounter % 20 == 0) {
			updateLiveMiningSpeed(mc);
			refreshGoalInventoryCounts(mc);
		}
	}

	private void updateLiveMiningSpeed(Minecraft mc) {
		int found = 0;
		if (mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> infos = mc.getNetHandler().getPlayerInfoMap();
			if (infos != null) {
				for (NetworkPlayerInfo info : infos) {
					if (info == null) continue;
					String raw = (info.getDisplayName() != null)
						? info.getDisplayName().getUnformattedText()
						: (info.getGameProfile() != null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName()) : null);
					if (raw == null) continue;
					Matcher m = TAB_MINING_SPEED.matcher(McQueenCrystalTracker.stripClean(raw));
					if (m.find()) {
						try {
							found = Integer.parseInt(m.group(1).replace(",", ""));
							break;
						} catch (NumberFormatException ignored) {}
					}
				}
			}
		}

		// Fallback: read Mining Speed stat from held Drill / Pickaxe lore if Tab widget is hidden
		if (found <= 0 && mc.thePlayer != null && mc.thePlayer.getHeldItem() != null) {
			ItemStack held = mc.thePlayer.getHeldItem();
			if (held.hasTagCompound() && held.getTagCompound().hasKey("display", 10)) {
				NBTTagCompound disp = held.getTagCompound().getCompoundTag("display");
				if (disp.hasKey("Lore", 9)) {
					NBTTagList lore = disp.getTagList("Lore", 8);
					for (int i = 0; i < lore.tagCount(); i++) {
						Matcher m = LORE_MINING_SPEED.matcher(McQueenCrystalTracker.stripClean(lore.getStringTagAt(i)));
						if (m.find()) {
							try {
								found = Integer.parseInt(m.group(1).replace(",", ""));
								break;
							} catch (NumberFormatException ignored) {}
						}
					}
				}
			}
		}
		if (found > 0) {
			liveMiningSpeed = found;
		}
	}

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		if (raw.contains("[McQueen]")) return;
		String clean = McQueenCrystalTracker.stripClean(raw);
		if (clean.isEmpty()) return;

		McQueenAlertsConfig q = aCfg();
		Minecraft mc = Minecraft.getMinecraft();

		// 1. Custom Chat Keyword Pings
		if (q != null && q.keywordPingsEnabled && q.pingKeywords != null && !q.pingKeywords.trim().isEmpty()) {
			long now = System.currentTimeMillis();
			for (String kw : parseKeywords(q.pingKeywords)) {
				if (clean.contains(kw)) {
					Long last = keywordCooldowns.get(kw);
					if (last == null || (now - last) > 4000L) {
						keywordCooldowns.put(kw, now);
						activePingBanner = EnumChatFormatting.YELLOW + "" + EnumChatFormatting.BOLD + "PING: " + EnumChatFormatting.AQUA + kw.toUpperCase(Locale.US);
						pingBannerExpireMs = now + 3200L;
						if (mc != null && mc.thePlayer != null) {
							mc.thePlayer.playSound("note.pling", 0.85F, 1.6F);
						}
					}
					break;
				}
			}
		}

		// 2. Personal RNG Drop Auto-Logger (Strictly Server Drops Only — Blocks Player Chat, Companion Echo & Junk!)
		if (q != null && q.rngJournalEnabled) {
			String strippedRaw = stripVisualAscii(raw);
			if (isPlayerOrModChat(strippedRaw, clean)) {
				return;
			}
			Matcher rm = RNG_EXTRACT_PATTERN.matcher(strippedRaw);
			if (rm.find()) {
				String drop = rm.group(1).replaceAll("\\s*\\+\\d+%.*$", "").trim();
				String dropLow = drop.toLowerCase(Locale.US);
				if (drop.length() >= 3 && !isTrashRngDrop(dropLow)) {
					logRngDrop(drop, guessRngSource(clean));
					return;
				}
				return;
			}
			// Nucleus / Pet / Known High-Value RNG drops without "CRAZY RARE DROP!" prefix (anchored to server messages)
			if (clean.startsWith("you found") || clean.startsWith("crystal nucleus") || clean.startsWith("reward") || clean.startsWith("pet drop")) {
				for (String known : KNOWN_RNG_KEYWORDS) {
					if (clean.contains(known)) {
						logRngDrop(capitalizeWords(known), guessRngSource(clean));
						return;
					}
				}
			}
		}
	}

	private static String stripVisualAscii(String s) {
		if (s == null) return "";
		return s.replaceAll("(?i)\u00a7.", "").replaceAll("[^\\x20-\\x7E]", " ").replaceAll("\\s+", " ").trim();
	}

	private static boolean isPlayerOrModChat(String strippedRaw, String clean) {
		if (strippedRaw == null || strippedRaw.isEmpty() || clean == null || clean.isEmpty()) return true;
		// Ignore companion's own dynamic chat prefix (e.g. [Aria] or custom name) so reactions never double-log!
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		if (ai != null) {
			String aiPrefix = "[" + ai.getAiName().toLowerCase(Locale.US) + "]";
			if (clean.startsWith(aiPrefix)) return true;
		}
		if (PLAYER_LEVEL_PREFIX.matcher(strippedRaw).find()) return true;
		if (PLAYER_RANK_PREFIX.matcher(strippedRaw).find()) return true;
		if (clean.startsWith("party >") || clean.startsWith("guild >") || clean.startsWith("co-op >")
			|| clean.startsWith("coop >") || clean.startsWith("officer >") || clean.startsWith("from ")
			|| clean.startsWith("to ") || clean.startsWith("[all]") || clean.startsWith("[shout]")
			|| clean.startsWith("[npc]")) {
			return true;
		}
		int colonIdx = strippedRaw.indexOf(':');
		if (colonIdx > 0 && colonIdx < 36) {
			String before = strippedRaw.substring(0, colonIdx).toLowerCase(Locale.US).trim();
			if (!before.startsWith("rare drop") && !before.startsWith("very rare drop")
				&& !before.startsWith("crazy rare drop") && !before.startsWith("insane drop")
				&& !before.startsWith("pray to rngesus") && !before.startsWith("rngesus incarnate")
				&& !before.startsWith("pet drop") && !before.startsWith("rng meter")) {
				return true;
			}
		}
		return false;
	}

	private static boolean isTrashRngDrop(String dropLow) {
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		if (ai != null) {
			if (ai.isLiveUsefulDrop(dropLow)) return false;
			if (ai.isLiveTrashDrop(dropLow)) return true;
		}
		for (String junk : TRASH_RNG_BLACKLIST) {
			if (dropLow.equals(junk) || dropLow.startsWith(junk + " ") || dropLow.endsWith(" " + junk)
				|| dropLow.contains(" " + junk + " ")) {
				return true;
			}
		}
		return false;
	}

	private static String guessRngSource(String clean) {
		if (clean.contains("alloy") || clean.contains("jaderald") || clean.contains("claw") || clean.contains("nucleus") || clean.contains("pickonimbus")) return "Nucleus";
		if (clean.contains("scatha")) return "Scatha";
		if (clean.contains("handle") || clean.contains("scroll") || clean.contains("implosion") || clean.contains("shadow") || clean.contains("giant") || clean.contains("claymore")) return "Dungeons";
		if (clean.contains("core") || clean.contains("warden") || clean.contains("overflux") || clean.contains("mosquito") || clean.contains("slayer")) return "Slayer";
		return "RNG Drop";
	}

	private static String capitalizeWords(String s) {
		String[] parts = s.split(" ");
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			if (i > 0) sb.append(" ");
			if (!parts[i].isEmpty()) {
				sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
			}
		}
		return sb.toString();
	}

	// --- Disk Persistence ---

	private void saveGoals() {
		if (goalsFile == null) return;
		BufferedWriter bw = null;
		try {
			JsonObject root = new JsonObject();
			for (Map.Entry<String, List<CraftGoal>> e : goalQueueByProfile.entrySet()) {
				JsonArray arr = new JsonArray();
				for (CraftGoal g : e.getValue()) {
					JsonObject go = new JsonObject();
					go.addProperty("title", g.title);
					JsonArray items = new JsonArray();
					for (GoalItem gi : g.items) {
						JsonObject io = new JsonObject();
						io.addProperty("name", gi.name);
						io.addProperty("target", gi.targetQty);
						items.add(io);
					}
					go.add("items", items);
					arr.add(go);
				}
				JsonObject pObj = new JsonObject();
				pObj.addProperty("activeIdx", activeGoalIdxByProfile.containsKey(e.getKey()) ? activeGoalIdxByProfile.get(e.getKey()) : 0);
				pObj.add("queue", arr);
				root.add(e.getKey(), pObj);
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(goalsFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(root));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void loadGoals() {
		goalQueueByProfile.clear();
		activeGoalIdxByProfile.clear();
		if (goalsFile == null || !goalsFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(goalsFile), StandardCharsets.UTF_8));
			JsonObject root = GSON.fromJson(br, JsonObject.class);
			if (root == null) return;
			for (Map.Entry<String, JsonElement> e : root.entrySet()) {
				if (!e.getValue().isJsonObject()) continue;
				JsonObject go = e.getValue().getAsJsonObject();
				List<CraftGoal> list = new ArrayList<CraftGoal>();
				if (go.has("queue") && go.get("queue").isJsonArray()) {
					for (JsonElement qe : go.getAsJsonArray("queue")) {
						if (!qe.isJsonObject()) continue;
						CraftGoal cg = parseCraftGoalObj(qe.getAsJsonObject());
						if (cg != null && !cg.items.isEmpty()) list.add(cg);
					}
					int actIdx = go.has("activeIdx") ? go.get("activeIdx").getAsInt() : 0;
					activeGoalIdxByProfile.put(e.getKey(), Math.max(0, Math.min(actIdx, Math.max(0, list.size() - 1))));
				} else {
					CraftGoal cg = parseCraftGoalObj(go);
					if (cg != null && !cg.items.isEmpty()) list.add(cg);
					activeGoalIdxByProfile.put(e.getKey(), 0);
				}
				if (!list.isEmpty()) goalQueueByProfile.put(e.getKey(), list);
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	private static CraftGoal parseCraftGoalObj(JsonObject go) {
		if (go == null) return null;
		String title = stripSkyblockSymbols(go.has("title") ? go.get("title").getAsString() : "Goal");
		if (title.isEmpty()) title = "Goal";
		CraftGoal g = new CraftGoal(title);
		if (go.has("items") && go.get("items").isJsonArray()) {
			for (JsonElement ie : go.getAsJsonArray("items")) {
				if (!ie.isJsonObject()) continue;
				JsonObject io = ie.getAsJsonObject();
				String n = stripSkyblockSymbols(io.has("name") ? io.get("name").getAsString() : "");
				int t = io.has("target") ? io.get("target").getAsInt() : 1;
				if (!n.isEmpty()) g.items.add(new GoalItem(n, Math.max(1, t)));
			}
		}
		return g;
	}

	private void saveNucleusPb() {
		if (nucPbFile == null || allTimePbMs >= Long.MAX_VALUE) return;
		BufferedWriter bw = null;
		try {
			JsonObject o = new JsonObject();
			o.addProperty("pbMs", allTimePbMs);
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(nucPbFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(o));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void loadNucleusPb() {
		if (nucPbFile == null || !nucPbFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(nucPbFile), StandardCharsets.UTF_8));
			JsonObject o = GSON.fromJson(br, JsonObject.class);
			if (o != null && o.has("pbMs")) {
				long pb = o.get("pbMs").getAsLong();
				if (pb >= 15000L) allTimePbMs = pb;
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	private void saveRngJournal() {
		if (rngFile == null) return;
		BufferedWriter bw = null;
		try {
			JsonArray arr = new JsonArray();
			for (RngDropEntry e : rngDrops) {
				JsonObject o = new JsonObject();
				o.addProperty("item", e.itemName);
				o.addProperty("source", e.source);
				o.addProperty("profile", e.profile);
				o.addProperty("date", e.date);
				o.addProperty("count", e.count);
				arr.add(o);
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(rngFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(arr));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void loadRngJournal() {
		rngDrops.clear();
		if (rngFile == null || !rngFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(rngFile), StandardCharsets.UTF_8));
			JsonArray arr = GSON.fromJson(br, JsonArray.class);
			if (arr == null) return;
			for (JsonElement el : arr) {
				if (el == null || !el.isJsonObject()) continue;
				JsonObject o = el.getAsJsonObject();
				rngDrops.add(new RngDropEntry(
					o.has("item") ? o.get("item").getAsString() : "Unknown",
					o.has("source") ? o.get("source").getAsString() : "RNG",
					o.has("profile") ? o.get("profile").getAsString() : "Default",
					o.has("date") ? o.get("date").getAsString() : "",
					o.has("count") ? o.get("count").getAsInt() : 1
				));
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}
}
