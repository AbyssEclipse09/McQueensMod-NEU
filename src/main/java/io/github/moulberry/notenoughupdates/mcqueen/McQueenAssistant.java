package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.miscgui.AccessoryBagOverlay;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenAssistantConfig;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * McQueen v10 Stable Hybrid Personal Assistant for Fakepixel SkyBlock:
 * - 100% dynamic custom name everywhere via getAiName() + Vibe + English/Hinglish.
 * - 100% passive, zero extra packets, ~0 FPS: ordered Tab, raw server NBT items (ignores customizer renames),
 *   fixed HotM tier/powder, 4-source Pet, full Garden Desk + Composter, passive Forge timer alerts,
 *   live Dwarven/CH/Jacob events, Wardrobe, E-Chest, Backpacks, Equipment, Vault, Sacks, Accessory Bag/MP,
 *   Bestiary, SB Level, Unlocked Recipes, Skills, Slayers, Cata, Bank, Mayor, Commissions, Essence, Museum, Rep.
 * - Strict anti-player-chat RNG filter + curated Useful Rare Drop whitelist & Trash Drop blacklist.
 * - Persistent non-repeating join suggestions saved to disk across disconnects + GUI-aware daily checklist.
 * - Instant zero-API commands (/mq ask status, find, dupes, price, compare, clear) + 5-turn chat memory.
 * - Java 8 Android TLS 1.2 fix + 503/429 automatic failover across Gemini Helium, 4 Hydrogen, 3.5 Flash-Lite, 3.6 Flash.
 */
public class McQueenAssistant {

	public static class ForgeJob {
		public String itemName = "";
		public long finishAtMs = 0L;
		public boolean notified = false;
	}

	public static class ProfileSnapshot {
		public String profileName = "Default";
		public boolean ironman = false;
		public String purse = "0";
		public String bank = "Unknown";
		public String bits = "0";
		public String activePet = "None";
		public String currentZone = "";
		public int magicalPower = 0;
		public int hotmTier = 0;
		public int catacombsLevel = 0;
		public String mithrilPowder = "0";
		public String gemstonePowder = "0";
		public String mayorName = "Unknown";
		public String mayorPerks = "";
		public final Map<String, Integer> skills = new LinkedHashMap<String, Integer>();
		public final Map<String, Integer> slayers = new LinkedHashMap<String, Integer>();
		public final Map<String, String> collections = new LinkedHashMap<String, String>();
		public final List<String> equippedArmor = new ArrayList<String>();
		public final List<String> notableItems = new ArrayList<String>();
		public long lastUpdatedMs = 0L;

		// Extended profile & Garden Desk & Forge & persistent greeting memory
		public int skyblockLevel = 0;
		public String glacitePowder = "0";
		public String powerStone = "";
		public int bestiaryMilestone = 0;
		public String unlockedRecipesSummary = "";
		public int fairySouls = 0;
		public String minionSummary = "";
		public String gardenSummary = "";
		public int gardenLevel = 0;
		public String gardenCopper = "";
		public String gardenPlots = "";
		public String gardenVisitors = "";
		public String museumSummary = "";
		public String factionRep = "";
		public String stashSummary = "";
		public String dailyResetDate = "";
		public String activeEvent = "";

		// Persistent non-repeating join suggestion state (survives disconnects!)
		public long lastGreetTimestampMs = 0L;
		public String lastSuggestionText = "";
		public int suggestionRotation = 0;

		public Set<String> dailiesDone = new LinkedHashSet<String>();
		public List<String> fullInventory = new ArrayList<String>();
		public List<String> equipment = new ArrayList<String>();
		public Map<String, String> wardrobeSets = new LinkedHashMap<String, String>();
		public Map<String, List<String>> enderChestPages = new LinkedHashMap<String, List<String>>();
		public Map<String, List<String>> backpacks = new LinkedHashMap<String, List<String>>();
		public List<String> personalVault = new ArrayList<String>();
		public List<String> allPets = new ArrayList<String>();
		public Map<String, List<String>> accessoryPages = new LinkedHashMap<String, List<String>>();
		public Map<String, String> sacks = new LinkedHashMap<String, String>();
		public Map<String, Integer> bestiaryMobs = new LinkedHashMap<String, Integer>();
		public Set<String> unlockedRecipes = new LinkedHashSet<String>();
		public Map<String, String> essence = new LinkedHashMap<String, String>();
		public List<String> activeCommissions = new ArrayList<String>();
		public Map<String, String> gardenCropUpgrades = new LinkedHashMap<String, String>();
		public Map<String, String> gardenCropMilestones = new LinkedHashMap<String, String>();
		public Map<String, String> composterUpgrades = new LinkedHashMap<String, String>();
		public Map<String, ForgeJob> forgeSlots = new LinkedHashMap<String, ForgeJob>();

		public void ensureInitialized() {
			if (dailiesDone == null) dailiesDone = new LinkedHashSet<String>();
			if (fullInventory == null) fullInventory = new ArrayList<String>();
			if (equipment == null) equipment = new ArrayList<String>();
			if (wardrobeSets == null) wardrobeSets = new LinkedHashMap<String, String>();
			if (enderChestPages == null) enderChestPages = new LinkedHashMap<String, List<String>>();
			if (backpacks == null) backpacks = new LinkedHashMap<String, List<String>>();
			if (personalVault == null) personalVault = new ArrayList<String>();
			if (allPets == null) allPets = new ArrayList<String>();
			if (accessoryPages == null) accessoryPages = new LinkedHashMap<String, List<String>>();
			if (sacks == null) sacks = new LinkedHashMap<String, String>();
			if (bestiaryMobs == null) bestiaryMobs = new LinkedHashMap<String, Integer>();
			if (unlockedRecipes == null) unlockedRecipes = new LinkedHashSet<String>();
			if (essence == null) essence = new LinkedHashMap<String, String>();
			if (activeCommissions == null) activeCommissions = new ArrayList<String>();
			if (gardenCropUpgrades == null) gardenCropUpgrades = new LinkedHashMap<String, String>();
			if (gardenCropMilestones == null) gardenCropMilestones = new LinkedHashMap<String, String>();
			if (composterUpgrades == null) composterUpgrades = new LinkedHashMap<String, String>();
			if (forgeSlots == null) forgeSlots = new LinkedHashMap<String, ForgeJob>();
			if (glacitePowder == null) glacitePowder = "0";
			if (powerStone == null) powerStone = "";
			if (unlockedRecipesSummary == null) unlockedRecipesSummary = "";
			if (minionSummary == null) minionSummary = "";
			if (gardenSummary == null) gardenSummary = "";
			if (gardenCopper == null) gardenCopper = "";
			if (gardenPlots == null) gardenPlots = "";
			if (gardenVisitors == null) gardenVisitors = "";
			if (museumSummary == null) museumSummary = "";
			if (factionRep == null) factionRep = "";
			if (stashSummary == null) stashSummary = "";
			if (dailyResetDate == null) dailyResetDate = "";
			if (activeEvent == null) activeEvent = "";
			if (lastSuggestionText == null) lastSuggestionText = "";
		}
	}

	private static class ChatTurn {
		final String userQuestion;
		final String assistantReply;
		ChatTurn(String q, String a) { this.userQuestion = q; this.assistantReply = a; }
	}

	private static class GeminiCallResult {
		final String text;
		final String errorReason;
		final int httpCode;
		GeminiCallResult(String t, String e, int c) { this.text = t; this.errorReason = e; this.httpCode = c; }
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final long JOIN_GREET_COOLDOWN_MS = 45L * 60L * 1000L; // 45 min persistent cooldown across reconnects
	private static final String[] FAILOVER_MODELS = new String[]{
		"gemini-helium",
		"gemini-4-hydrogen",
		"gemini-3.5-flash-lite",
		"gemini-3.6-flash",
		"gemini-3.1-flash-lite"
	};

	private static final Pattern PURSE_PATTERN = Pattern.compile("(?:purse|piggy):\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BITS_PATTERN = Pattern.compile("bits:\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BANK_PATTERN = Pattern.compile("bank(?:\\s+account)?(?:\\s+balance)?:?\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_PROFILE_PATTERN = Pattern.compile("profile:\\s*([a-z]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_PET_PATTERN = Pattern.compile("^pet:\\s*(.+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern PET_LVL_LINE_PATTERN = Pattern.compile("^\\[lvl\\s*\\d+\\]\\s*.+", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_MP_PATTERN = Pattern.compile("magical power:\\s*([0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern SB_LEVEL_PATTERN = Pattern.compile("(?:skyblock|sb)\\s*level[:\\s]+\\[?(\\d+)\\]?", Pattern.CASE_INSENSITIVE);
	private static final Pattern SKILL_TITLE_PATTERN = Pattern.compile("^(farming|mining|combat|foraging|fishing|enchanting|alchemy|taming|carpentry|runecrafting)\\s+([ivxlcdm]+|\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern SLAYER_TITLE_PATTERN = Pattern.compile("^(revenant|tarantula|sven|voidgloom|inferno|zombie|spider|wolf|enderman|blaze).*?lvl\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CATA_PATTERN = Pattern.compile("catacombs\\s+([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern HOTM_TIER_PATTERN = Pattern.compile("(?:heart of the mountain|hotm|current tier|tier)\\s*(?:tier|lvl|level|:)?\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern MAYOR_PATTERN = Pattern.compile("mayor\\s+(cole|aatrox|paul|diana|marina|derpy|jerry|finn?egan|foxy|diaz|barry|scorpius)", Pattern.CASE_INSENSITIVE);
	private static final Pattern COLLECTION_PATTERN = Pattern.compile("^([a-z][a-z\\s]{2,24})\\s+([ivxlcdm]+|\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern PAGE_NUM_PATTERN = Pattern.compile("\\((\\d+)\\s*/\\s*\\d+\\)");
	private static final Pattern SLOT_NUM_PATTERN = Pattern.compile("slot\\s*#?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BESTIARY_MILESTONE_PATTERN = Pattern.compile("bestiary\\s*milestone\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern FAIRY_SOULS_PATTERN = Pattern.compile("fairy\\s*souls?[:\\s]+(\\d+)\\s*/\\s*\\d+", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWER_STONE_PATTERN = Pattern.compile("selected\\s*power[:\\s]+([a-z\\s]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern GARDEN_LVL_PATTERN = Pattern.compile("garden\\s*(?:level|lvl)?\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern COPPER_PATTERN = Pattern.compile("copper[:\\s]+([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern FORGE_TIME_PATTERN = Pattern.compile("(?:(\\d+)\\s*d)?\\s*(?:(\\d+)\\s*h)?\\s*(?:(\\d+)\\s*m)?\\s*(?:(\\d+)\\s*s)?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SUMMON_PET = Pattern.compile("^you\\s+summoned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_DESPAWN_PET = Pattern.compile("^you\\s+despawned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_AUTOPET = Pattern.compile("^autopet\\s+equipped\\s+your\\s+(.+?)(?:!|\\s+view\\s+rule)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_RECIPE_UNLOCK = Pattern.compile("^you\\s+unlocked\\s+(?:the\\s+)?(.+?)\\s+recipe!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SB_LVLUP = Pattern.compile("skyblock\\s+level\\s+up.*?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SKILL_LVLUP = Pattern.compile("skill\\s+level\\s+up\\s+([a-z]+).*?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLAYER_LEVEL_PREFIX = Pattern.compile("^\\[\\d+\\]\\s*");
	private static final Pattern PLAYER_RANK_PREFIX = Pattern.compile("^\\[(?:vip|mvp|yt|youtube|admin|mod|helper|gm|owner|staff|pig|builder|minister)[^\\]]*\\]", Pattern.CASE_INSENSITIVE);
	private static final Pattern DROP_BANNER_START = Pattern.compile("^(?:crazy\\s+rare\\s+drop|very\\s+rare\\s+drop|insane\\s+drop|pray\\s+to\\s+rngesus|rngesus\\s+incarnate|rare\\s+drop|pet\\s+drop|rng\\s+meter)[!:\\s]+(.+)", Pattern.CASE_INSENSITIVE);

	// Tier 1: Mega / Ultra-Rare RNGs (always react, bypass short cooldown!)
	private static final String[] MEGA_RNG_KEYWORDS = new String[]{
		"shadow fury", "giant's sword", "giants sword", "necron's handle", "necrons handle",
		"implosion", "wither shield", "shadow warp", "warden heart", "judgement core",
		"divan's alloy", "divans alloy", "shattered locket", "overflux capacitor",
		"scatha", "quick claw", "phoenix", "ender dragon", "dark claymore",
		"chimera", "fatal tempo", "duplex", "enrager", "overgrown grass",
		"radioactive vial", "master star", "auto recombobulator", "recombobulator 3000",
		"high class archfiend dice", "subzero inverter", "clover core",
		"dedication iv", "dedication 4", "snipe iv", "snipe 4", "first strike v",
		"sharpness vii", "growth vii", "protection vii", "power vii", "giant killer vii",
		"critical vii", "ender slayer vii", "looting v", "vicious v", "smite vii", "smite 7"
	};

	// Tier 2: Useful / Notable Rare Drops (encourages/teases on real useful drops, never junk!)
	private static final String[] USEFUL_DROP_KEYWORDS = new String[]{
		"glacite jewel", "sorrow", "plasma", "volta", "goblin egg", "bal", "jaderald",
		"pickonimbus", "prehistoric egg", "livid dagger", "spirit wing", "spirit bone",
		"spirit sceptre", "spirit bow", "shadow assassin", "wither cloak", "necromancer",
		"summoning ring", "precursor eye", "fel skull", "scythe blade", "shard of the shredded",
		"digested mosquito", "pocket espresso", "handy blood chalice", "ender artifact",
		"transmission tuner", "etherwarp", "burrowing spores", "green bandana",
		"cropie", "squash", "fermento", "flowering bouquet", "atmospheric filter",
		"summoning eye", "daedalus stick", "minos relic", "crown of greed",
		"antique remedies", "dwarf turtle shelmet", "crochet tiger plushie",
		"deep sea orb", "baby yeti", "megalodon", "flying fish", "squid", "slug",
		"thunder", "magma lord", "kuudra", "wither blood", "giant tooth", "sadans brooch"
	};

	// Junk RARE DROP! spam to ALWAYS ignore (e.g. zombie potatoes/carrots/flesh/runes)
	private static final String[] TRASH_DROP_BLACKLIST = new String[]{
		"poisonous potato", "potato", "carrot", "rotten flesh", "bone", "string",
		"spider eye", "ender pearl", "obsidian", "foul flesh", "hamster wheel",
		"arrow poison", "undead catalyst", "beheaded horror", "snake rune",
		"pestilence rune", "bite rune", "spirit rune", "couture rune", "rune",
		"red claw egg", "grizzly bait", "fly swatter", "golden powder",
		"sludge juice", "yoggie", "hard stone", "wheat", "seeds", "sugar cane",
		"enchanted bone", "enchanted rotten flesh", "enchanted ender pearl",
		"enchanted iron", "enchanted gold", "enchanted coal", "enchanted diamond",
		"enchanted lapis", "enchanted redstone", "enchanted emerald", "enchanted string"
	};

	private final File profilesFile;
	private final McQueenEconomyTracker economyTracker;
	private final Map<String, ProfileSnapshot> profiles = new HashMap<String, ProfileSnapshot>();
	private final List<ChatTurn> chatHistory = new ArrayList<ChatTurn>();
	private final ExecutorService aiExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r, "McQueen-AI-Assistant");
			t.setDaemon(true);
			return t;
		}
	});
	private final AtomicBoolean askingBusy = new AtomicBoolean(false);

	private String currentProfileName = "Default";
	private String lastAlertedEvent = "";
	private long worldJoinedMs = 0L;
	private long lastReactionTimeMs = 0L;
	private boolean pendingJoinGreet = false;
	private boolean dirty = false;
	private int tickCounter = 0;
	private String lastGuiFingerprint = "";

	private volatile String lastQuestion = "";
	private volatile String lastReply = "";
	private volatile boolean thinking = false;

	private static volatile SSLSocketFactory cachedTlsFallbackFactory = null;

	public McQueenAssistant(File neuDir) {
		this.profilesFile = (neuDir != null) ? new File(neuDir, "mcqueen_assistant_profiles.json") : null;
		this.economyTracker = new McQueenEconomyTracker(neuDir);
		loadProfiles();
	}

	public McQueenEconomyTracker getEconomyTracker() { return economyTracker; }

	private McQueenAssistantConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenAssistant : null;
	}

	// --- 100% Dynamic Name Control ---

	public String getAiName() {
		McQueenAssistantConfig c = cfg();
		if (c == null || c.assistantName == null || c.assistantName.trim().isEmpty()) return "Aria";
		return c.assistantName.trim();
	}

	public void setAiName(String newName) {
		McQueenAssistantConfig c = cfg();
		if (c == null) return;
		String clean = (newName == null) ? "" : newName.replaceAll("(?i)\u00a7.", "").trim();
		if (clean.isEmpty()) {
			sendAiChat(isHinglish()
				? "Arre, naam toh batao! Example: /mq ai name Luna"
				: "Tell me what you want to call me! Example: /mq ai name Luna");
			return;
		}
		if (clean.length() > 20) clean = clean.substring(0, 20);
		c.assistantName = clean;
		NotEnoughUpdates.INSTANCE.saveConfig();
		sendAiChat(isHinglish()
			? ("Yay! Ab se tum mujhe " + EnumChatFormatting.LIGHT_PURPLE + clean + EnumChatFormatting.WHITE + " bula sakte ho~ Ready to grind?")
			: ("Ooh, I love it! Call me " + EnumChatFormatting.LIGHT_PURPLE + clean + EnumChatFormatting.WHITE + " from now on~ Ready to grind?"));
	}

	public boolean isHinglish() {
		McQueenAssistantConfig c = cfg();
		return c != null && c.languageIndex == 1;
	}

	public int getVibeIndex() {
		McQueenAssistantConfig c = cfg();
		return (c != null) ? c.vibeIndex : 0;
	}

	public String getCurrentProfileName() { return currentProfileName; }
	public String getLastQuestion() { return lastQuestion; }
	public String getLastReply() { return lastReply; }
	public boolean isThinking() { return thinking; }

	public synchronized void clearChatMemory() { chatHistory.clear(); }

	public ProfileSnapshot getCurrentSnapshot() {
		ProfileSnapshot snap = profiles.get(currentProfileName);
		if (snap == null) {
			snap = new ProfileSnapshot();
			snap.profileName = currentProfileName;
			profiles.put(currentProfileName, snap);
		}
		snap.ensureInitialized();
		checkDailyReset(snap);
		return snap;
	}

	private static String todayUtc() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
		sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
		return sdf.format(new Date());
	}

	private void checkDailyReset(ProfileSnapshot snap) {
		String today = todayUtc();
		if (!today.equals(snap.dailyResetDate)) {
			snap.dailyResetDate = today;
			snap.dailiesDone.clear();
			snap.lastSuggestionText = ""; // allow fresh daily greeting on a brand-new UTC day
			dirty = true;
		}
	}

	public void resetCurrentProfileSnapshot() {
		ProfileSnapshot fresh = new ProfileSnapshot();
		fresh.profileName = currentProfileName;
		fresh.dailyResetDate = todayUtc();
		profiles.put(currentProfileName, fresh);
		clearChatMemory();
		saveProfiles();
		sendAiChat(isHinglish()
			? "Done! " + currentProfileName + " ka purana snapshot clear kar diya—ab menus kholte hi fresh data save kar lungi!"
			: "Cleared the saved snapshot for " + currentProfileName + "! I'll learn fresh stats as you open your menus.");
	}

	public void onWorldUnload() {
		if (dirty) { saveProfiles(); dirty = false; }
		if (economyTracker != null && economyTracker.isDirty()) economyTracker.save();
		worldJoinedMs = 0L;
		pendingJoinGreet = false;
		lastGuiFingerprint = "";
	}

	public void onClientTick(Minecraft mc) {
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled || mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		tickCounter++;

		if (worldJoinedMs == 0L) {
			worldJoinedMs = System.currentTimeMillis();
			pendingJoinGreet = true;
		}

		// Every 10 ticks (~0.5s): Fingerprinted chest scanner (~0 FPS)
		if (tickCounter % 10 == 0) {
			scanOpenedMenus(mc);
		}

		// Every 20 ticks (~1s): Live scoreboard, ordered Tab, raw-NBT inventory/armor
		if (tickCounter % 20 == 0) {
			scanLiveTabAndScoreboard(mc);
			scanLiveInventoryAndArmor(mc);
		}

		// Every 100 ticks (~5s): Passive Forge timer check (0 FPS, survives disconnects!)
		if (tickCounter % 100 == 0) {
			checkReadyForgeJobs();
		}

		// Persistent non-repeating join suggestion (~4.5s after joining SkyBlock so profile/stats load first)
		if (pendingJoinGreet && c.autoGreetOnJoin && (System.currentTimeMillis() - worldJoinedMs) >= 4500L) {
			pendingJoinGreet = false;
			if (NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) {
				trySendSmartJoinSuggestion();
			}
		}

		// Periodic disk flush (~15s)
		if (tickCounter % 300 == 0) {
			if (dirty) { saveProfiles(); dirty = false; }
			if (economyTracker != null && economyTracker.isDirty()) economyTracker.save();
		}
	}

	private void trySendSmartJoinSuggestion() {
		ProfileSnapshot snap = getCurrentSnapshot();
		long now = System.currentTimeMillis();

		// Respect persistent cooldown stored on disk so disconnects/reconnects NEVER repeat spam!
		boolean cooldownOver = (now - snap.lastGreetTimestampMs) >= JOIN_GREET_COOLDOWN_MS;
		boolean hasReadyForge = hasAnyReadyForge(snap, now);
		if (!cooldownOver && !hasReadyForge) return;

		// Wait until we actually know meaningful info about this profile (avoid repeating generic starter tips on reconnect)
		boolean hasLearnedProfile = !snap.skills.isEmpty() || snap.hotmTier > 0 || snap.catacombsLevel > 0
			|| snap.gardenLevel > 0 || !snap.wardrobeSets.isEmpty() || !snap.allPets.isEmpty() || hasReadyForge;

		if (!hasLearnedProfile) {
			// Only give the friendly one-time "open menus once so I can learn you" hint if we haven't already said it!
			String introKey = "INTRO_LEARN_" + snap.profileName;
			if (introKey.equals(snap.lastSuggestionText)) return;
			snap.lastGreetTimestampMs = now;
			snap.lastSuggestionText = introKey;
			dirty = true;
			saveProfiles();
			sendAiChat(isHinglish()
				? ("Hey! Main " + snap.profileName + " (" + (snap.ironman ? "Ironman" : "Main") + ") seekh rahi hoon~ Ek baar /skills, /hotm, /pets, /desk aur Wardrobe khol do taaki main tumhe smart personal advice de sakoon!")
				: ("Hey! I'm still learning your " + snap.profileName + " (" + (snap.ironman ? "Ironman" : "Main") + ") profile~ Open /skills, /hotm, /pets, /desk & Wardrobe once so I can give tailored suggestions!"));
			return;
		}

		// Pick a non-repeating priority from the rotated list
		sendSuggestionToChat(false);
	}

	private boolean hasAnyReadyForge(ProfileSnapshot snap, long now) {
		for (ForgeJob j : snap.forgeSlots.values()) {
			if (j != null && j.finishAtMs > 0L && now >= j.finishAtMs && !j.notified) return true;
		}
		return false;
	}

	private void checkReadyForgeJobs() {
		if (!NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) return;
		ProfileSnapshot snap = getCurrentSnapshot();
		if (snap.forgeSlots.isEmpty()) return;
		long now = System.currentTimeMillis();
		List<String> readyItems = new ArrayList<String>();
		for (ForgeJob job : snap.forgeSlots.values()) {
			if (job != null && job.finishAtMs > 0L && !job.notified && now >= job.finishAtMs) {
				job.notified = true;
				readyItems.add(job.itemName.isEmpty() ? "Forge item" : job.itemName);
				dirty = true;
			}
		}
		if (!readyItems.isEmpty()) {
			String items = joinList(readyItems, ", ");
			boolean hi = isHinglish();
			int vibe = getVibeIndex();
			String msg;
			if (hi) {
				if (vibe == 1) msg = "Forge ready ho gaya! (" + items + ") — jaake claim karo warna slot waste ho raha hai~";
				else if (vibe == 2) msg = "Forge complete: " + items + ". Claim and start your next craft.";
				else msg = "Hey! Tumhara Forge ready hai: " + items + "~ Claim karke naya craft start kar lo!";
			} else {
				if (vibe == 1) msg = "Your Forge is done (" + items + ")! Go claim it before you waste Forge time~";
				else if (vibe == 2) msg = "Forge ready to claim: " + items + ". Queue your next Forge slot.";
				else msg = "Hey! Your Forge finished: " + items + "~ Go grab it and start the next craft!";
			}
			sendAiChat(msg);
		}
	}

	// --- Passive Account Scanners (Zero Extra Packets, Raw Server NBT!) ---

	private void scanLiveTabAndScoreboard(Minecraft mc) {
		if (!NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) return;

		String detectedProfile = (SBInfo.getInstance() != null && SBInfo.getInstance().currentProfile != null)
			? SBInfo.getInstance().currentProfile.trim() : "";

		boolean ironmanSeen = false;
		String purseSeen = null;
		String bitsSeen = null;
		String bankSeen = null;
		String petSeen = null;
		String mayorSeen = null;
		String eventSeen = "";
		int tabMp = 0;
		int sbLvlSeen = 0;
		int tabHotm = 0;
		String tabMithril = null;
		String tabGem = null;
		String tabGlacite = null;

		Scoreboard sb = mc.theWorld.getScoreboard();
		if (sb != null) {
			ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
			if (obj != null) {
				Collection<Score> scores = sb.getSortedScores(obj);
				boolean inJacob = false;
				for (Score sc : scores) {
					if (sc == null || sc.getPlayerName() == null || sc.getPlayerName().startsWith("#")) continue;
					ScorePlayerTeam team = sb.getPlayersTeam(sc.getPlayerName());
					String line = ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName());
					String stripped = McQueenEconomyTracker.stripVisualJunk(line);
					String clean = McQueenCrystalTracker.stripClean(line);

					if (clean.contains("ironman")) ironmanSeen = true;

					Matcher pm = PURSE_PATTERN.matcher(clean);
					if (pm.find()) purseSeen = pm.group(1);

					Matcher bm = BITS_PATTERN.matcher(clean);
					if (bm.find()) bitsSeen = bm.group(1);

					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));

					// Live Dwarven / CH / Jacob Events from Scoreboard!
					if (clean.startsWith("event:")) {
						eventSeen = stripped.replaceFirst("(?i)^event:\\s*", "").trim();
					} else if (clean.contains("2x powder")) {
						eventSeen = "2x Powder";
					} else if (clean.contains("gone with the wind")) {
						eventSeen = "Gone with the Wind";
					} else if (clean.contains("better together")) {
						eventSeen = "Better Together";
					} else if (clean.contains("mithril gourmand")) {
						eventSeen = "Mithril Gourmand";
					} else if (clean.contains("jacob's contest") || clean.contains("jacobs contest")) {
						inJacob = true;
						if (eventSeen.isEmpty()) eventSeen = "Jacob's Contest";
					} else if (inJacob && eventSeen.equals("Jacob's Contest") && !clean.contains("remaining") && stripped.length() > 2 && stripped.length() < 28) {
						eventSeen = "Jacob's Contest (" + stripped + ")";
						inJacob = false;
					}
				}
			}
		}

		// Ordered Tab Scan (Fixes 2-Line Pet Widget + Reads Powders/HotM/MP/SB Level)
		if (mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> rawInfos = mc.getNetHandler().getPlayerInfoMap();
			if (rawInfos != null && !rawInfos.isEmpty()) {
				List<NetworkPlayerInfo> sorted = new ArrayList<NetworkPlayerInfo>(rawInfos);
				Collections.sort(sorted, new Comparator<NetworkPlayerInfo>() {
					@Override
					public int compare(NetworkPlayerInfo a, NetworkPlayerInfo b) {
						String ta = (a != null && a.getPlayerTeam() != null && a.getPlayerTeam().getRegisteredName() != null)
							? a.getPlayerTeam().getRegisteredName() : "";
						String tb = (b != null && b.getPlayerTeam() != null && b.getPlayerTeam().getRegisteredName() != null)
							? b.getPlayerTeam().getRegisteredName() : "";
						int cmp = ta.compareToIgnoreCase(tb);
						if (cmp != 0) return cmp;
						String na = (a != null && a.getGameProfile() != null && a.getGameProfile().getName() != null)
							? a.getGameProfile().getName() : "";
						String nb = (b != null && b.getGameProfile() != null && b.getGameProfile().getName() != null)
							? b.getGameProfile().getName() : "";
						return na.compareToIgnoreCase(nb);
					}
				});

				boolean expectPetNextLine = false;
				for (NetworkPlayerInfo info : sorted) {
					if (info == null) continue;
					String raw = (info.getDisplayName() != null)
						? info.getDisplayName().getUnformattedText()
						: (info.getGameProfile() != null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName()) : null);
					if (raw == null) continue;
					String stripped = McQueenEconomyTracker.stripVisualJunk(raw);
					String clean = McQueenCrystalTracker.stripClean(raw);

					if (clean.contains("ironman")) ironmanSeen = true;

					if (expectPetNextLine) {
						expectPetNextLine = false;
						if (!stripped.isEmpty() && !clean.equals("none") && !clean.startsWith("no pet") && !clean.contains(":")) {
							petSeen = stripped;
						}
					}

					if (clean.equals("pet:") || clean.equals("active pet:")) {
						expectPetNextLine = true;
					} else {
						Matcher petm = TAB_PET_PATTERN.matcher(stripped);
						if (petm.find()) {
							String cand = petm.group(1).trim();
							if (!cand.isEmpty() && !cand.equalsIgnoreCase("none") && !cand.equalsIgnoreCase("no pet")) petSeen = cand;
							else if (cand.isEmpty()) expectPetNextLine = true;
						} else if (petSeen == null && PET_LVL_LINE_PATTERN.matcher(stripped).matches()) {
							petSeen = stripped;
						}
					}

					Matcher prm = TAB_PROFILE_PATTERN.matcher(clean);
					if (prm.find() && detectedProfile.isEmpty()) detectedProfile = capitalize(prm.group(1));

					Matcher bkm = BANK_PATTERN.matcher(clean);
					if (bkm.find()) bankSeen = bkm.group(1);

					Matcher mpm = TAB_MP_PATTERN.matcher(clean);
					if (mpm.find()) {
						try { tabMp = Integer.parseInt(mpm.group(1).replace(",", "")); } catch (NumberFormatException ignored) {}
					}

					Matcher sbm = SB_LEVEL_PATTERN.matcher(clean);
					if (sbm.find()) {
						try { sbLvlSeen = Math.max(sbLvlSeen, Integer.parseInt(sbm.group(1))); } catch (NumberFormatException ignored) {}
					}

					if (clean.contains("hotm") || clean.contains("heart of the mountain")) {
						Matcher hm = HOTM_TIER_PATTERN.matcher(clean);
						if (hm.find()) {
							int t = parseRomanOrInt(hm.group(1));
							if (t >= 1 && t <= 15) tabHotm = Math.max(tabHotm, t);
						}
					}
					if (clean.contains("mithril powder:")) tabMithril = clean.replace("mithril powder:", "").trim();
					else if (clean.contains("gemstone powder:")) tabGem = clean.replace("gemstone powder:", "").trim();
					else if (clean.contains("glacite powder:")) tabGlacite = clean.replace("glacite powder:", "").trim();

					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));
				}
			}
		}

		if (!detectedProfile.isEmpty() && !detectedProfile.equalsIgnoreCase(currentProfileName)) {
			currentProfileName = detectedProfile;
			clearChatMemory();
			pendingJoinGreet = true;
			worldJoinedMs = System.currentTimeMillis() - 1000L;
		}

		ProfileSnapshot snap = getCurrentSnapshot();
		snap.profileName = currentProfileName;
		if (ironmanSeen && !snap.ironman) { snap.ironman = true; dirty = true; }
		if (purseSeen != null) snap.purse = purseSeen;
		if (bitsSeen != null) snap.bits = bitsSeen;
		if (bankSeen != null && !bankSeen.equals(snap.bank)) { snap.bank = bankSeen; dirty = true; }
		if (petSeen != null && !petSeen.isEmpty() && !petSeen.equals(snap.activePet)) { snap.activePet = petSeen; dirty = true; }
		if (mayorSeen != null && !mayorSeen.isEmpty() && !mayorSeen.equals(snap.mayorName)) { snap.mayorName = mayorSeen; dirty = true; }
		if (sbLvlSeen > 0 && sbLvlSeen != snap.skyblockLevel) { snap.skyblockLevel = sbLvlSeen; dirty = true; }
		if (tabHotm > snap.hotmTier) { snap.hotmTier = tabHotm; dirty = true; }
		if (tabMithril != null && !tabMithril.isEmpty()) snap.mithrilPowder = tabMithril;
		if (tabGem != null && !tabGem.isEmpty()) snap.gemstonePowder = tabGem;
		if (tabGlacite != null && !tabGlacite.isEmpty()) snap.glacitePowder = tabGlacite;

		snap.activeEvent = eventSeen;
		if ("2x Powder".equalsIgnoreCase(eventSeen) && !"2x Powder".equalsIgnoreCase(lastAlertedEvent)) {
			lastAlertedEvent = "2x Powder";
			sendAiChat(isHinglish()
				? "2x Powder Event active hai! Abhi chests/Mithril grind best rahega~"
				: "2x Powder Event just went active! Great time to grind chests or Mithril for double powder~");
		} else if (eventSeen.isEmpty()) {
			lastAlertedEvent = "";
		}

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		if (tracker != null && !tracker.getCurrentZone().isEmpty()) {
			snap.currentZone = tracker.getCurrentZone();
		} else if (SBInfo.getInstance() != null && SBInfo.getInstance().getLocation() != null) {
			snap.currentZone = SBInfo.getInstance().getLocation();
		}

		int bagMp = AccessoryBagOverlay.getLastComputedMagicalPower();
		int bestMp = Math.max(tabMp, bagMp);
		if (bestMp > 0 && bestMp != snap.magicalPower) { snap.magicalPower = bestMp; dirty = true; }
		snap.lastUpdatedMs = System.currentTimeMillis();
	}

	private void scanLiveInventoryAndArmor(Minecraft mc) {
		if (mc.thePlayer == null) return;
		ProfileSnapshot snap = getCurrentSnapshot();

		List<String> armor = new ArrayList<String>();
		ItemStack[] arm = mc.thePlayer.inventory.armorInventory;
		for (int i = arm.length - 1; i >= 0; i--) {
			if (arm[i] != null) {
				String real = McQueenEconomyTracker.getRealDisplayName(arm[i]);
				if (!real.isEmpty()) armor.add(real);
			}
		}
		if (!armor.isEmpty() && !armor.equals(snap.equippedArmor)) {
			snap.equippedArmor.clear();
			snap.equippedArmor.addAll(armor);
			dirty = true;
		}

		List<String> hotbar = new ArrayList<String>();
		Map<String, Integer> invCounts = new LinkedHashMap<String, Integer>();
		ItemStack[] main = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < main.length; i++) {
			ItemStack st = main[i];
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			if (real.isEmpty() || real.toLowerCase(Locale.US).contains("skyblock menu")) continue;
			if (i < 9) hotbar.add(real);
			Integer prev = invCounts.get(real);
			invCounts.put(real, (prev == null ? 0 : prev) + Math.max(1, st.stackSize));
		}
		if (!hotbar.isEmpty()) { snap.notableItems.clear(); snap.notableItems.addAll(hotbar); }
		List<String> compactInv = formatItemCounts(invCounts, 36);
		if (!compactInv.equals(snap.fullInventory)) { snap.fullInventory.clear(); snap.fullInventory.addAll(compactInv); }
	}

	// --- Universal Passive Chest Menu Scanner (Fingerprinted -> 0 FPS!) ---

	private void scanOpenedMenus(Minecraft mc) {
		if (!(mc.currentScreen instanceof GuiChest)) {
			lastGuiFingerprint = "";
			return;
		}
		try {
			ContainerChest cc = (ContainerChest) ((GuiChest) mc.currentScreen).inventorySlots;
			IInventory inv = cc.getLowerChestInventory();
			if (inv == null || inv.getDisplayName() == null) return;
			String rawTitle = McQueenEconomyTracker.stripVisualJunk(inv.getDisplayName().getUnformattedText());
			String title = McQueenCrystalTracker.stripClean(inv.getDisplayName().getUnformattedText());
			if (title.isEmpty()) return;

			int sz = inv.getSizeInventory();
			String fp = buildGuiFingerprint(title, inv, sz);
			if (fp.equals(lastGuiFingerprint)) return;
			lastGuiFingerprint = fp;

			if (economyTracker != null) economyTracker.scanContainer(title, inv, this);

			ProfileSnapshot snap = getCurrentSnapshot();

			// 1. SkyBlock Menu
			if (title.equals("skyblock menu")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenEconomyTracker.getRealDisplayName(st).toLowerCase(Locale.US);
					List<String> loreClean = McQueenEconomyTracker.readRawLoreClean(st);
					List<String> loreRaw = McQueenEconomyTracker.readRawLoreStripped(st);
					for (int li = 0; li < loreClean.size(); li++) {
						String lc = loreClean.get(li);
						if (disp.contains("pets") && lc.startsWith("selected pet:")) {
							String p = loreRaw.get(li).replaceFirst("(?i)selected\\s*pet:\\s*", "").trim();
							if (!p.isEmpty() && !p.equalsIgnoreCase("none")) { snap.activePet = p; dirty = true; }
						}
						Matcher sbm = SB_LEVEL_PATTERN.matcher(lc);
						if (sbm.find()) {
							try { int lvl = Integer.parseInt(sbm.group(1)); if (lvl > snap.skyblockLevel) { snap.skyblockLevel = lvl; dirty = true; } } catch (NumberFormatException ignored) {}
						}
						Matcher fm = FAIRY_SOULS_PATTERN.matcher(lc);
						if (fm.find()) {
							try { int fs = Integer.parseInt(fm.group(1)); if (fs > snap.fairySouls) { snap.fairySouls = fs; dirty = true; } } catch (NumberFormatException ignored) {}
						}
					}
				}
			}

			// 2. SkyBlock Leveling
			if (title.contains("skyblock leveling") || title.contains("skyblock level")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher sbm = SB_LEVEL_PATTERN.matcher(lc);
						if (sbm.find()) {
							try { int lvl = Integer.parseInt(sbm.group(1)); if (lvl > snap.skyblockLevel) { snap.skyblockLevel = lvl; dirty = true; } } catch (NumberFormatException ignored) {}
						}
					}
				}
			}

			// 3. Pets Menu (Full Pet Collection + Active Pet)
			if (title.equals("pets") || title.startsWith("pets (")) {
				Set<String> seenPets = new LinkedHashSet<String>(snap.allPets);
				for (int i = 10; i < Math.min(sz, 44); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					if (!PET_LVL_LINE_PATTERN.matcher(real).matches() && !McQueenEconomyTracker.getSkyblockId(st).startsWith("PET")) continue;
					List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);
					String rarity = extractRarityTag(lore);
					seenPets.add(rarity.isEmpty() ? real : (real + " (" + rarity + ")"));
					for (String l : lore) {
						if (l.contains("click to despawn") || l.contains("currently active") || l.contains("currently equipped")) {
							snap.activePet = real;
							dirty = true;
							break;
						}
					}
				}
				if (!seenPets.isEmpty()) { snap.allPets.clear(); snap.allPets.addAll(seenPets); dirty = true; }
			}

			// 4. Heart of the Mountain Menu (FIXED: "unlocked" vs "locked" bug + 1.8.9 tile.thinStainedGlass!)
			if (title.contains("heart of the mountain")) {
				int maxUnlockedTier = 0;
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String dispRaw = McQueenEconomyTracker.getRealDisplayName(st);
					String dispClean = McQueenCrystalTracker.stripClean(dispRaw);
					List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);

					// A) Bottom Heart of the Mountain summary item (or any item naming Heart of the Mountain)
					if (dispClean.contains("heart of the mountain")) {
						Matcher dm = HOTM_TIER_PATTERN.matcher(dispClean);
						if (dm.find()) {
							int t = parseRomanOrInt(dm.group(1));
							if (t >= 1 && t <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, t);
						}
						for (String line : lore) {
							if (line.contains("next tier") || line.contains("to reach tier")) continue;
							Matcher hm = HOTM_TIER_PATTERN.matcher(line);
							if (hm.find()) {
								int t = parseRomanOrInt(hm.group(1));
								if (t >= 1 && t <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, t);
							}
						}
					}

					// B) Side Tier glass panes ("Tier 1", "Tier 2", ..., "Tier 10")
					if (dispClean.matches("^tier\\s+([ivxlcdm]+|\\d+)$")) {
						int meta = st.getItemDamage();
						boolean isGlass = McQueenEconomyTracker.isStainedGlassItem(st);
						boolean explicitlyUnlocked = false;
						boolean explicitlyLocked = false;
						for (String line : lore) {
							if (line.contains("not unlocked") || line.contains("tier locked") || line.equals("locked")
								|| (line.contains("locked") && !line.contains("unlocked"))
								|| line.contains("requires ") || line.contains("xp to unlock")) {
								explicitlyLocked = true;
							} else if (line.contains("unlocked") || line.contains("tier reached")) {
								explicitlyUnlocked = true;
							}
						}
						// In 1.8.9 SkyBlock HotM GUI: Lime (5) or Green (13) glass = unlocked; Red (14) / Gray (7,8) = locked
						if (isGlass && (meta == 5 || meta == 13)) explicitlyUnlocked = true;
						if (isGlass && (meta == 14 || meta == 7 || meta == 8 || meta == 15)) explicitlyLocked = true;

						if (explicitlyUnlocked && !explicitlyLocked) {
							String numPart = dispClean.replaceFirst("^tier\\s+", "").trim();
							int t = parseRomanOrInt(numPart);
							if (t >= 1 && t <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, t);
						}
					}

					// C) Powders (Mithril / Gemstone / Glacite)
					for (String line : lore) {
						if (line.contains("mithril powder:")) { snap.mithrilPowder = line.replace("mithril powder:", "").trim(); dirty = true; }
						else if (line.contains("gemstone powder:")) { snap.gemstonePowder = line.replace("gemstone powder:", "").trim(); dirty = true; }
						else if (line.contains("glacite powder:")) { snap.glacitePowder = line.replace("glacite powder:", "").trim(); dirty = true; }
					}
				}
				if (maxUnlockedTier > 0 && maxUnlockedTier != snap.hotmTier) {
					snap.hotmTier = maxUnlockedTier;
					dirty = true;
				}
			}

			// 5. Full Garden Desk (/desk) + Crop Upgrades + Crop Milestones + Plots + Composter + Visitors!
			if (title.equals("desk") || title.contains("garden") || title.contains("crop upgrade")
				|| title.contains("crop milestone") || title.contains("configure plots")
				|| title.contains("composter") || title.contains("visitor") || title.contains("skymart")) {
				scanGardenDeskMenus(title, inv, sz, snap);
			}

			// 6. The Forge (Passive Forge Timer Tracking!)
			if (title.equals("the forge") || title.startsWith("forge")) {
				scanForgeMenu(inv, sz, snap);
			}

			// 7. Experimentation Table GUI (Marks Daily Done Automatically!)
			if (title.contains("experimentation table") || title.contains("superpairs") || title.contains("chronomatron") || title.contains("ultrasequencer")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("on cooldown") || l.contains("experiments remaining: 0") || l.contains("next experiment in")) {
							if (snap.dailiesDone.add("Experimentation Table")) dirty = true;
							break;
						}
					}
				}
			}

			// 8. Wardrobe Menu
			if (title.startsWith("wardrobe")) {
				int page = extractPageNumber(rawTitle);
				int baseSlot = (page - 1) * 9;
				for (int col = 0; col < 9; col++) {
					if (col + 36 >= sz) break;
					List<String> pieces = new ArrayList<String>();
					for (int row = 0; row < 4; row++) {
						ItemStack st = inv.getStackInSlot(row * 9 + col);
						if (st == null) continue;
						String real = McQueenEconomyTracker.getRealDisplayName(st);
						if (McQueenEconomyTracker.isMenuFiller(st, real) || real.toLowerCase(Locale.US).contains("empty slot")) continue;
						pieces.add(real);
					}
					if (!pieces.isEmpty()) {
						ItemStack btn = inv.getStackInSlot(36 + col);
						boolean equipped = btn != null && McQueenEconomyTracker.getRealDisplayName(btn).toLowerCase(Locale.US).contains("equipped");
						snap.wardrobeSets.put("Slot " + (baseSlot + col + 1), joinList(pieces, ", ") + (equipped ? " [EQUIPPED]" : ""));
						dirty = true;
					}
				}
			}

			// 9. Ender Chest, Backpacks, Vault, Equipment
			if (title.contains("ender chest")) {
				snap.enderChestPages.put("Page " + extractPageNumber(rawTitle), formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 54)), 45));
				dirty = true;
			}
			if (title.contains("backpack")) {
				Matcher sm = SLOT_NUM_PATTERN.matcher(rawTitle);
				snap.backpacks.put(sm.find() ? ("Backpack #" + sm.group(1)) : rawTitle, formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 54)), 45));
				dirty = true;
			}
			if (title.contains("personal vault")) {
				snap.personalVault.clear();
				snap.personalVault.addAll(formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 45)), 45));
				dirty = true;
			}
			if (title.contains("your equipment") || title.equals("equipment")) {
				List<String> eq = new ArrayList<String>();
				for (int slot : new int[]{10, 19, 28, 37}) {
					if (slot >= sz) continue;
					ItemStack st = inv.getStackInSlot(slot);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (!McQueenEconomyTracker.isMenuFiller(st, real) && !real.toLowerCase(Locale.US).contains("empty equipment")) eq.add(real);
				}
				if (!eq.isEmpty()) { snap.equipment.clear(); snap.equipment.addAll(eq); dirty = true; }
			}

			// 10. Accessory Bag & Thaumaturgy
			if (title.contains("accessory bag") || title.contains("thaumaturgy")) {
				if (title.contains("thaumaturgy")) {
					for (int i = 0; i < sz; i++) {
						ItemStack st = inv.getStackInSlot(i);
						if (st == null) continue;
						for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
							Matcher mpm = TAB_MP_PATTERN.matcher(lc);
							if (mpm.find()) {
								try { int mp = Integer.parseInt(mpm.group(1).replace(",", "")); if (mp > 0) { snap.magicalPower = mp; dirty = true; } } catch (NumberFormatException ignored) {}
							}
							Matcher psm = POWER_STONE_PATTERN.matcher(lc);
							if (psm.find()) { snap.powerStone = capitalizeWords(psm.group(1).trim()); dirty = true; }
						}
					}
				} else {
					List<String> accList = new ArrayList<String>();
					for (int i = 0; i < Math.min(sz, 45); i++) {
						ItemStack st = inv.getStackInSlot(i);
						if (st == null) continue;
						String real = McQueenEconomyTracker.getRealDisplayName(st);
						if (!McQueenEconomyTracker.isMenuFiller(st, real)) accList.add(real);
					}
					if (!accList.isEmpty()) { snap.accessoryPages.put("Page " + extractPageNumber(rawTitle), accList); dirty = true; }
				}
			}

			// 11. Sacks
			if (title.contains("sack")) {
				for (int i = 9; i < Math.min(sz, 45); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (lc.startsWith("stored:")) {
							String amt = lc.replace("stored:", "").trim();
							if (!amt.startsWith("0/") && !amt.equals("0")) { snap.sacks.put(real, amt); dirty = true; }
							break;
						}
					}
				}
			}

			// 12. Bestiary
			if (title.contains("bestiary")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					String dispClean = McQueenCrystalTracker.stripClean(real);
					Matcher bm = BESTIARY_MILESTONE_PATTERN.matcher(dispClean);
					if (bm.find()) { int ms = parseRomanOrInt(bm.group(1)); if (ms > snap.bestiaryMilestone) { snap.bestiaryMilestone = ms; dirty = true; } }
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher lbm = BESTIARY_MILESTONE_PATTERN.matcher(l);
						if (lbm.find()) { int ms = parseRomanOrInt(lbm.group(1)); if (ms > snap.bestiaryMilestone) { snap.bestiaryMilestone = ms; dirty = true; } }
					}
					if (!McQueenEconomyTracker.isMenuFiller(st, real) && !dispClean.contains("bestiary")) {
						Matcher cm = COLLECTION_PATTERN.matcher(dispClean);
						if (cm.matches()) { int t = parseRomanOrInt(cm.group(2)); if (t > 0) { snap.bestiaryMobs.put(capitalizeWords(cm.group(1).trim()), t); dirty = true; } }
					}
				}
			}

			// 13. Recipe Book & Unlocked Recipes
			if (title.contains("recipe book") || title.contains("recipes")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					String low = real.toLowerCase(Locale.US);
					if (low.contains("recipe book")) {
						for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
							if (l.contains("unlocked:") || l.contains("recipes unlocked")) { snap.unlockedRecipesSummary = l; dirty = true; }
						}
						continue;
					}
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					String unloc = (st.getItem() != null) ? st.getUnlocalizedName().toLowerCase(Locale.US) : "";
					if (unloc.contains("dye") && st.getItemDamage() == 8) continue;
					boolean locked = false;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("not unlocked") || (l.contains("requires ") && l.contains("collection"))) { locked = true; break; }
					}
					if (!locked && !low.contains("recipes") && i >= 9 && i < 45) {
						snap.unlockedRecipes.add(real);
						if (snap.unlockedRecipes.size() > 300) break;
						dirty = true;
					}
				}
			}

			// 14. Skills, Bank, Slayers, Catacombs, Mayor, Collections, Commissions, Minions, Essence, Museum, Rep
			if (title.contains("your skills")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher m = SKILL_TITLE_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
					if (m.matches()) { int lvl = parseRomanOrInt(m.group(2)); if (lvl > 0) { snap.skills.put(capitalize(m.group(1)), lvl); dirty = true; } }
				}
			}
			if (title.contains("bank") || title.contains("personal bank")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher m = BANK_PATTERN.matcher(line);
						if (m.find()) { snap.bank = m.group(1); dirty = true; break; }
						if (line.contains("current balance:")) { String v = line.replace("current balance:", "").trim(); if (!v.isEmpty()) { snap.bank = v; dirty = true; } }
					}
				}
			}
			if (title.contains("slayer")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher m = SLAYER_TITLE_PATTERN.matcher(disp + " " + line);
						if (m.find()) { int lvl = parseRomanOrInt(m.group(2)); if (lvl > 0) { snap.slayers.put(capitalize(m.group(1)), lvl); dirty = true; } }
					}
				}
			}
			if (title.contains("catacombs") || title.contains("dungeoneering")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher m = CATA_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
					if (m.find()) { int lvl = parseRomanOrInt(m.group(1)); if (lvl > 0) { snap.catacombsLevel = lvl; dirty = true; } }
				}
			}
			if (title.contains("mayor") || title.contains("election") || title.contains("calendar")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher mm = MAYOR_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
					if (mm.find()) {
						snap.mayorName = capitalize(mm.group(1));
						StringBuilder perks = new StringBuilder();
						for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
							if (l.contains("perk") || l.contains("fiesta") || l.contains("wisdom") || l.contains("cheaper") || l.contains("double") || l.contains("slayer") || l.contains("dungeon")) {
								if (perks.length() > 0) perks.append("; ");
								perks.append(l);
								if (perks.length() > 140) break;
							}
						}
						if (perks.length() > 0) snap.mayorPerks = perks.toString();
						dirty = true;
					}
				}
			}
			if (title.contains("collection")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher cm = COLLECTION_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
					if (cm.matches()) {
						String colName = capitalizeWords(cm.group(1).trim());
						if (!colName.equalsIgnoreCase("Go Back") && !colName.equalsIgnoreCase("Close")) {
							snap.collections.put(colName, cm.group(2).toUpperCase(Locale.US));
							dirty = true;
						}
					}
				}
			}
			if (title.contains("commission")) {
				List<String> comms = new ArrayList<String>();
				for (int i = 9; i < Math.min(sz, 36); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (real.toLowerCase(Locale.US).contains("commission")) {
						StringBuilder line = new StringBuilder(real);
						for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
							if (l.contains("%") || l.contains("done") || l.contains("completed")) { line.append(" (").append(l).append(")"); break; }
							if (l.contains("0 daily bonus") || l.contains("daily bonus: 4/4") || l.contains("all daily bonuses claimed")) {
								if (snap.dailiesDone.add("Daily Commissions")) dirty = true;
							}
						}
						comms.add(line.toString());
					}
				}
				if (!comms.isEmpty()) { snap.activeCommissions.clear(); snap.activeCommissions.addAll(comms); dirty = true; }
			}
			if (title.contains("crafted minions") || title.contains("minion")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("minion slots") || l.contains("unique minions")) { snap.minionSummary = l; dirty = true; break; }
					}
				}
			}
			if (title.contains("essence")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (real.toLowerCase(Locale.US).contains("essence")) {
						for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
							if (l.contains("you currently have") || l.contains("owned:") || l.contains("amount:")) { snap.essence.put(real, l); dirty = true; break; }
						}
					}
				}
			}
			if (title.contains("museum")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("museum value") || l.contains("items donated")) { snap.museumSummary = l; dirty = true; break; }
					}
				}
			}
			if (title.contains("faction") || title.contains("reputation")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("reputation:") || l.contains("mage faction") || l.contains("barbarian faction")) { snap.factionRep = l; dirty = true; break; }
					}
				}
			}
		} catch (Exception ignored) {
		}
	}

	private void scanGardenDeskMenus(String title, IInventory inv, int sz, ProfileSnapshot snap) {
		int unlockedPlots = 0;
		int totalPlots = 0;
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			String low = real.toLowerCase(Locale.US);
			List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);

			// Garden Level & Copper from Desk / Garden Level / SkyMart
			if (low.contains("garden level") || low.contains("desk")) {
				Matcher gl = GARDEN_LVL_PATTERN.matcher(low);
				if (gl.find()) {
					int lv = parseRomanOrInt(gl.group(1));
					if (lv > 0 && lv <= 50) { snap.gardenLevel = Math.max(snap.gardenLevel, lv); dirty = true; }
				}
				for (String l : lore) {
					Matcher lgl = GARDEN_LVL_PATTERN.matcher(l);
					if (lgl.find()) {
						int lv = parseRomanOrInt(lgl.group(1));
						if (lv > 0 && lv <= 50) { snap.gardenLevel = Math.max(snap.gardenLevel, lv); dirty = true; }
					}
				}
			}
			for (String l : lore) {
				Matcher cp = COPPER_PATTERN.matcher(l);
				if (cp.find() && (low.contains("copper") || low.contains("skymart") || low.contains("visitor") || title.equals("desk"))) {
					snap.gardenCopper = cp.group(1);
					dirty = true;
				}
				if ((low.contains("visitor") || title.contains("visitor")) && (l.contains("unique visitors") || l.contains("offers accepted"))) {
					snap.gardenVisitors = l;
					dirty = true;
				}
			}

			// Crop Upgrades menu
			if (title.contains("crop upgrade") && !McQueenEconomyTracker.isMenuFiller(st, real)) {
				for (String l : lore) {
					if (l.contains("current tier:") || l.contains("tier ") || l.contains("maxed")) {
						snap.gardenCropUpgrades.put(real, l.replace("current tier:", "").trim());
						dirty = true;
						break;
					}
				}
			}

			// Crop Milestones menu
			if (title.contains("crop milestone") && !McQueenEconomyTracker.isMenuFiller(st, real)) {
				Matcher cm = COLLECTION_PATTERN.matcher(McQueenCrystalTracker.stripClean(real));
				if (cm.matches()) {
					snap.gardenCropMilestones.put(capitalizeWords(cm.group(1).trim()), cm.group(2).toUpperCase(Locale.US));
					dirty = true;
				}
			}

			// Composter Upgrades menu
			if (title.contains("composter") && !McQueenEconomyTracker.isMenuFiller(st, real)) {
				if (low.contains("speed") || low.contains("multi drop") || low.contains("fuel") || low.contains("organic matter") || low.contains("cost reduction")) {
					for (String l : lore) {
						if (l.contains("current level:") || l.contains("tier:") || l.contains("level ") || l.contains("maxed")) {
							snap.composterUpgrades.put(real, l.replace("current level:", "").trim());
							dirty = true;
							break;
						}
					}
				}
			}

			// Configure Plots menu
			if (title.contains("configure plots") && low.contains("plot")) {
				totalPlots++;
				boolean locked = false;
				for (String l : lore) {
					if (l.contains("click to unlock") || l.contains("locked") && !l.contains("unlocked")) { locked = true; break; }
				}
				if (!locked) unlockedPlots++;
			}
		}

		if (totalPlots > 0) {
			snap.gardenPlots = unlockedPlots + "/" + totalPlots + " plots unlocked";
			dirty = true;
		}
		StringBuilder gs = new StringBuilder();
		if (snap.gardenLevel > 0) gs.append("Lv ").append(snap.gardenLevel);
		if (!snap.gardenCopper.isEmpty()) gs.append(gs.length() > 0 ? " | " : "").append("Copper ").append(snap.gardenCopper);
		if (!snap.gardenPlots.isEmpty()) gs.append(gs.length() > 0 ? " | " : "").append(snap.gardenPlots);
		if (!snap.gardenVisitors.isEmpty()) gs.append(gs.length() > 0 ? " | " : "").append(snap.gardenVisitors);
		if (gs.length() > 0) { snap.gardenSummary = gs.toString(); dirty = true; }
	}

	private void scanForgeMenu(IInventory inv, int sz, ProfileSnapshot snap) {
		long now = System.currentTimeMillis();
		Map<String, ForgeJob> updated = new LinkedHashMap<String, ForgeJob>();
		for (int i = 9; i < Math.min(sz, 36); i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
			String low = real.toLowerCase(Locale.US);
			if (low.contains("empty") || low.contains("locked") || low.contains("start new")) continue;

			String slotKey = "Slot " + i;
			for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
				if (l.contains("ready!") || l.contains("click to collect")) {
					ForgeJob job = new ForgeJob();
					job.itemName = real.replaceFirst("(?i)^slot\\s*#?\\d+[:\\s-]*", "").trim();
					job.finishAtMs = now;
					job.notified = true; // already viewing it right now
					updated.put(slotKey, job);
					break;
				}
				if (l.contains("time remaining:")) {
					String rem = l.replace("time remaining:", "").trim();
					long remMs = parseDurationMs(rem);
					if (remMs > 0L) {
						ForgeJob job = new ForgeJob();
						job.itemName = real.replaceFirst("(?i)^slot\\s*#?\\d+[:\\s-]*", "").trim();
						job.finishAtMs = now + remMs;
						job.notified = false;
						updated.put(slotKey, job);
					}
					break;
				}
			}
		}
		snap.forgeSlots.clear();
		snap.forgeSlots.putAll(updated);
		dirty = true;
	}

	private static long parseDurationMs(String text) {
		if (text == null || text.trim().isEmpty()) return 0L;
		Matcher m = FORGE_TIME_PATTERN.matcher(text.trim());
		if (!m.find()) return 0L;
		long totalSec = 0L;
		try {
			if (m.group(1) != null) totalSec += Long.parseLong(m.group(1)) * 86400L;
			if (m.group(2) != null) totalSec += Long.parseLong(m.group(2)) * 3600L;
			if (m.group(3) != null) totalSec += Long.parseLong(m.group(3)) * 60L;
			if (m.group(4) != null) totalSec += Long.parseLong(m.group(4));
		} catch (NumberFormatException ignored) {}
		return totalSec * 1000L;
	}

	private static String buildGuiFingerprint(String title, IInventory inv, int sz) {
		int hash = title.hashCode() * 31 + sz;
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st != null) {
				hash = hash * 31 + i;
				hash = hash * 31 + st.stackSize;
				hash = hash * 31 + st.getItemDamage();
				if (st.getItem() != null) hash = hash * 31 + st.getItem().hashCode();
			}
		}
		return title + "#" + hash;
	}

	private static Map<String, Integer> scanStorageSlots(IInventory inv, int start, int end) {
		Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
		for (int i = start; i < end; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
			Integer prev = counts.get(real);
			counts.put(real, (prev == null ? 0 : prev) + Math.max(1, st.stackSize));
		}
		return counts;
	}

	private static List<String> formatItemCounts(Map<String, Integer> counts, int maxItems) {
		List<String> out = new ArrayList<String>();
		for (Map.Entry<String, Integer> e : counts.entrySet()) {
			out.add(e.getValue() > 1 ? (e.getKey() + " x" + e.getValue()) : e.getKey());
			if (out.size() >= maxItems) break;
		}
		return out;
	}

	// --- Strict Anti-Player-Chat Filter (Blocks Fake RNG / Level / Price Chat Messages!) ---

	private static boolean isPlayerChatMessage(String rawStripped, String clean) {
		if (clean == null || clean.isEmpty()) return true;
		if (PLAYER_LEVEL_PREFIX.matcher(rawStripped).find()) return true;
		if (PLAYER_RANK_PREFIX.matcher(rawStripped).find()) return true;
		if (clean.startsWith("party >") || clean.startsWith("guild >") || clean.startsWith("co-op >")
			|| clean.startsWith("coop >") || clean.startsWith("officer >") || clean.startsWith("from ")
			|| clean.startsWith("to ") || clean.startsWith("[all]") || clean.startsWith("[shout]")
			|| clean.startsWith("[npc]")) {
			return true;
		}
		// Any "<username>: <text>" line where ":" is NOT an official system prefix like "[Bazaar]" or "RARE DROP!"
		int colonIdx = rawStripped.indexOf(':');
		if (colonIdx > 0 && colonIdx < 36) {
			String before = rawStripped.substring(0, colonIdx).toLowerCase(Locale.US).trim();
			if (!before.startsWith("rare drop") && !before.startsWith("very rare drop")
				&& !before.startsWith("crazy rare drop") && !before.startsWith("insane drop")
				&& !before.startsWith("pray to rngesus") && !before.startsWith("pet drop")
				&& !before.startsWith("rng meter") && !before.startsWith("[bazaar]")
				&& !before.startsWith("bazaar") && !before.startsWith("mayor")
				&& !before.startsWith("you ")) {
				return true;
			}
		}
		return false;
	}

	// --- Chat Listener: Pet, Recipes, Dailies, Fakepixel Economy & Curated Rare-Drop Reactions ---

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled) return;

		String rawStripped = McQueenEconomyTracker.stripVisualJunk(event.message.getUnformattedText());
		String clean = McQueenCrystalTracker.stripClean(event.message.getUnformattedText());
		if (clean.isEmpty()) return;

		// Ignore ALL player/guild/party/NPC chat so other players can NEVER fake drops, prices, or events!
		if (isPlayerChatMessage(rawStripped, clean)) return;

		if (economyTracker != null) economyTracker.onChatClean(clean);

		ProfileSnapshot snap = getCurrentSnapshot();

		// 1. Live Pet Detection from Server Chat
		Matcher sum = CHAT_SUMMON_PET.matcher(rawStripped);
		if (sum.find()) { snap.activePet = sum.group(1).trim(); dirty = true; }
		else {
			Matcher auto = CHAT_AUTOPET.matcher(rawStripped);
			if (auto.find()) { snap.activePet = auto.group(1).trim(); dirty = true; }
			else if (CHAT_DESPAWN_PET.matcher(clean).find()) { snap.activePet = "None"; dirty = true; }
		}

		// 2. Mayor & Recipe Unlocks & Stash
		Matcher mm = MAYOR_PATTERN.matcher(clean);
		if (mm.find() && (clean.contains("elected") || clean.contains("current mayor") || clean.contains("is mayor"))) {
			snap.mayorName = capitalize(mm.group(1));
			dirty = true;
		}
		Matcher rec = CHAT_RECIPE_UNLOCK.matcher(rawStripped);
		if (rec.find()) {
			String rName = rec.group(1).trim();
			if (!rName.isEmpty()) { snap.unlockedRecipes.add(rName); dirty = true; }
		}
		if (clean.contains("items stashed away") || clean.contains("materials stashed away")) {
			snap.stashSummary = rawStripped;
			dirty = true;
		}

		// 3. Passive Daily Checklist Tracking
		if (clean.contains("experimentation table") && (clean.contains("finished") || clean.contains("claimed") || clean.contains("superpairs"))) {
			if (snap.dailiesDone.add("Experimentation Table")) dirty = true;
		}
		if (clean.contains("daily bonus") && clean.contains("commission") && clean.contains("4/4")) {
			if (snap.dailiesDone.add("Daily Commissions")) {
				dirty = true;
				triggerReaction("milestone", "4/4 Daily Commissions", false);
			}
		}
		if (clean.contains("heavy pearl") && (clean.contains("claimed") || clean.contains("received"))) {
			if (snap.dailiesDone.add("Heavy Pearls")) dirty = true;
		}
		if ((clean.contains("fetchur") || clean.contains("puzzler")) && (clean.contains("reward") || clean.contains("coins") || clean.contains("mithril powder"))) {
			if (snap.dailiesDone.add("Fetchur/Puzzler")) dirty = true;
		}

		// 4. HotM Tier Up from Server Chat
		if (clean.contains("heart of the mountain") && clean.contains("tier") && (clean.contains("unlocked") || clean.contains("reached") || clean.contains("upgraded"))) {
			Matcher hm = HOTM_TIER_PATTERN.matcher(clean);
			if (hm.find()) {
				int tier = parseRomanOrInt(hm.group(1));
				if (tier > snap.hotmTier) {
					snap.hotmTier = tier;
					dirty = true;
					triggerReaction("milestone", "HotM Tier " + tier, true);
				}
			}
		}

		// 5. Real Server-Only Rare Drop Reactions (Whitelist Useful Drops + Blacklist Junk Like Potatoes!)
		Matcher dropM = DROP_BANNER_START.matcher(rawStripped);
		if (dropM.find()) {
			String payloadRaw = dropM.group(1).replaceAll("\\(.*?\\)", "").trim();
			String payloadClean = payloadRaw.toLowerCase(Locale.US);
			boolean isUltraBanner = clean.startsWith("crazy rare drop") || clean.startsWith("insane drop")
				|| clean.startsWith("pray to rngesus") || clean.startsWith("rngesus incarnate");
			boolean isPetBanner = clean.startsWith("pet drop");

			String megaHit = matchKeyword(payloadClean, MEGA_RNG_KEYWORDS);
			if (megaHit != null) {
				triggerReaction("mega_rng", capitalizeWords(megaHit), true);
				return;
			}
			if (isTrashDrop(payloadClean)) return;

			String usefulHit = matchKeyword(payloadClean, USEFUL_DROP_KEYWORDS);
			if (usefulHit != null) {
				triggerReaction("useful_rng", capitalizeWords(usefulHit), false);
				return;
			}
			if (isPetBanner && !payloadRaw.isEmpty()) {
				triggerReaction("useful_rng", payloadRaw + " Pet", false);
				return;
			}
			if (isUltraBanner && !payloadRaw.isEmpty()) {
				triggerReaction("mega_rng", payloadRaw, true);
				return;
			}
			return;
		}

		// 6. SkyBlock Level / Skill / Cata / Slayer / Bestiary / Nucleus Milestones
		Matcher sbUp = CHAT_SB_LVLUP.matcher(clean);
		if (sbUp.find()) {
			try {
				int newLvl = Integer.parseInt(sbUp.group(1));
				if (newLvl > snap.skyblockLevel) { snap.skyblockLevel = newLvl; dirty = true; }
				triggerReaction("sblvl", "SkyBlock Level " + newLvl, newLvl % 10 == 0);
				return;
			} catch (NumberFormatException ignored) {}
		}

		Matcher skUp = CHAT_SKILL_LVLUP.matcher(clean);
		if (skUp.find()) {
			String sk = capitalize(skUp.group(1));
			try {
				int lvl = Integer.parseInt(skUp.group(2));
				snap.skills.put(sk, lvl);
				dirty = true;
				if ((lvl >= 20 && lvl % 5 == 0) || lvl >= 30) {
					triggerReaction("milestone", sk + " " + lvl, lvl == 50 || lvl == 60);
				}
				return;
			} catch (NumberFormatException ignored) {}
		}

		if (clean.contains("catacombs level up") || (clean.contains("slayer") && clean.contains("lvl up"))) {
			triggerReaction("milestone", clean.contains("catacombs") ? "Catacombs Level Up" : "Slayer Level Up", false);
		} else if (clean.contains("bestiary milestone")) {
			triggerReaction("milestone", "Bestiary Milestone", false);
		} else if (clean.contains("collection maxed")) {
			triggerReaction("milestone", "Maxed Collection", false);
		} else if (clean.contains("crystal nucleus") && (clean.contains("loot bundle") || clean.contains("completed"))) {
			triggerReaction("nucleus", "Crystal Nucleus Run", false);
		}
	}

	private static String matchKeyword(String text, String[] list) {
		for (String kw : list) { if (text.contains(kw)) return kw; }
		return null;
	}

	private static boolean isTrashDrop(String payloadClean) {
		for (String junk : TRASH_DROP_BLACKLIST) {
			if (payloadClean.equals(junk) || payloadClean.startsWith(junk + " ") || payloadClean.endsWith(" " + junk)
				|| payloadClean.contains(" " + junk + " ")) {
				return true;
			}
		}
		return false;
	}

	private void triggerReaction(String type, String detail, boolean bypassCooldown) {
		long now = System.currentTimeMillis();
		if (!bypassCooldown && (now - lastReactionTimeMs) < 12000L) return;
		lastReactionTimeMs = now;

		boolean hi = isHinglish();
		int vibe = getVibeIndex();
		String msg;

		if ("mega_rng".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "WHOA!! " + detail + " drop ho gaya?! Itna insane RNG kahan se chura ke laaye ho~ jaldi slot lock kar lo!";
				else if (vibe == 2) msg = "Massive RNG hit: " + detail + ". Lock it with /mq slotlock and plan keeping vs selling cleanly.";
				else msg = "OHH HUGE GG!! Tumne " + detail + " drop kar liya!! So proud of your grind—is RNG ko celebrate karo~";
			} else {
				if (vibe == 1) msg = "NO WAY—you actually dropped " + detail + "?! Save some RNG for the rest of us, grinder~";
				else if (vibe == 2) msg = "Major RNG drop: " + detail + ". Lock the slot immediately and evaluate keeping vs selling.";
				else msg = "HUGE GG!! You just dropped " + detail + "!! All that grinding finally paid off—so happy for you~";
			}
		} else if ("useful_rng".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "Oho! " + detail + " drop~ Nice luck! Aise hi grind karte raho toh jaldi rich ban jaoge~";
				else if (vibe == 2) msg = "Solid drop: " + detail + ". Useful for Forge/progression or quick coins.";
				else msg = "Nice drop!! " + detail + " mil gaya—bahut kaam ka drop hai, GG~";
			} else {
				if (vibe == 1) msg = "Ooh, a " + detail + " drop~ Look at that luck waking up! Keep farming~";
				else if (vibe == 2) msg = "Useful drop logged: " + detail + ". Great progression material.";
				else msg = "Nice GG!! You got a " + detail + "—super useful drop, keep it up~";
			}
		} else if ("sblvl".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = detail + " unlocked~ Nice! Ab aise hi aage badho, warna main taunt maarna shuru kar dungi!";
				else if (vibe == 2) msg = detail + " reached. Solid permanent Health & Strength gain.";
				else msg = "Yay! Congrats on hitting " + detail + "~ Tumhara profile har din stronger ho raha hai!";
			} else {
				if (vibe == 1) msg = "Look at you hitting " + detail + "~ Keep that pace up before I tease you for slacking~";
				else if (vibe == 2) msg = detail + " achieved. Clean permanent stat upgrade.";
				else msg = "Woohoo! Congrats on " + detail + "!! Your profile is glowing up so fast~";
			}
		} else if ("nucleus".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "Nucleus run done~ Alloy mila ya phir bas Ruby se kaam chalana pada? Next run mein pakka luck chamkega!";
				else if (vibe == 2) msg = "Crystal Nucleus run complete. Check loot and chain your next run.";
				else msg = "Nice Crystal Nucleus clear! Har run tumhe Divan's Alloy ke aur paas le jata hai~";
			} else {
				if (vibe == 1) msg = "Nucleus run cleared~ Did you snag an Alloy or did RNG troll you again?";
				else if (vibe == 2) msg = "Crystal Nucleus run completed. Good rhythm—keep chaining runs.";
				else msg = "Awesome Nucleus clear! Every run gets you closer to that dream drop~";
			}
		} else {
			if (hi) {
				if (vibe == 1) msg = "Oho, " + detail + "! Finally progress dikh raha hai—chalo ab agle milestone pe attack karo~";
				else if (vibe == 2) msg = detail + " completed. Clean milestone—stay focused on your next upgrade.";
				else msg = "GG on " + detail + "! Bahut badhiya grind chal raha hai, aise hi lage raho~";
			} else {
				if (vibe == 1) msg = "Ooh, " + detail + "! Look who's actually locking in today—don't stop now~";
				else if (vibe == 2) msg = detail + " achieved. Strong milestone—keep stacking upgrades.";
				else msg = "GG on " + detail + "!! You're crushing it today—keep that momentum going~";
			}
		}
		sendAiChat(msg);
	}

	// --- Personalized, Non-Repeating Ranked Priority Engine ---

	public List<String> buildRankedPriorities() {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> tasks = new ArrayList<String>();
		boolean hi = isHinglish();
		long now = System.currentTimeMillis();

		// 1. Ready Forge Items (Top Priority!)
		List<String> readyForge = new ArrayList<String>();
		for (ForgeJob j : snap.forgeSlots.values()) {
			if (j != null && j.finishAtMs > 0L && now >= j.finishAtMs) readyForge.add(j.itemName);
		}
		if (!readyForge.isEmpty()) {
			tasks.add(hi
				? ("Forge Ready (" + joinList(readyForge, ", ") + ") — claim karke naya Forge craft start karo!")
				: ("Forge Ready (" + joinList(readyForge, ", ") + ") — claim it and queue your next craft!"));
		}

		// 2. Live Active Server Event (2x Powder / Jacob's Contest)
		if (snap.activeEvent != null && !snap.activeEvent.isEmpty()) {
			String evLow = snap.activeEvent.toLowerCase(Locale.US);
			if (evLow.contains("2x powder")) {
				tasks.add(hi
					? "Abhi 2x Powder chal raha hai! Jaldi CH chests ya Mithril grind karo!"
					: "2x Powder is live right now! Prioritize CH chests or Mithril mining for double powder!");
			} else if (evLow.contains("jacob")) {
				tasks.add(hi
					? (snap.activeEvent + " live hai — Garden mein medal + Jacob's Tickets grab kar lo!")
					: (snap.activeEvent + " is live — hop into Garden for medals & Jacob's Tickets!"));
			}
		}

		// 3. Pinned Craft / Upgrade Goal
		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) {
			McQueenExtrasUtil.CraftGoal g = ex.getActiveGoal();
			int done = 0;
			for (McQueenExtrasUtil.GoalItem gi : g.items) { if (gi.currentQty >= gi.targetQty) done++; }
			tasks.add(hi
				? ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — isko finish karo!")
				: ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — keep pushing this!"));
		}

		// 4. Mayor-Specific Priority
		String mayor = (snap.mayorName != null) ? snap.mayorName.toLowerCase(Locale.US) : "";
		if (mayor.contains("cole")) {
			tasks.add(hi ? "Mayor Cole active hai! Commissions + Gemstone/Powder grinding karo (Mining Fiesta = 2x drops!)."
				: "Mayor Cole is active! Push Commissions, Powder grinding, and Mining Fiestas.");
		} else if (mayor.contains("aatrox")) {
			tasks.add(hi ? "Mayor Aatrox chal raha hai! Saste Slayers + extra XP — Rev/Enderman Slayer push karo."
				: "Mayor Aatrox is active! Take advantage of cheaper Slayers & +25% Slayer XP.");
		} else if (mayor.contains("paul")) {
			tasks.add(hi ? "Mayor Paul active hai! +10 Dungeon score aur 20% sasta chest — Catacombs runs best hain."
				: "Mayor Paul is active! Run Catacombs for easy S+ score and 20% cheaper chests.");
		} else if (mayor.contains("finnegan")) {
			tasks.add(hi ? "Mayor Finnegan active hai! Garden Visitors, Pelts aur Farming contests grind karne ka best time hai."
				: "Mayor Finnegan is active! Great window for Garden Visitors, Pests, and Farming Contests.");
		} else if (mayor.contains("diana")) {
			tasks.add(hi ? "Mayor Diana active hai! Griffin Pet ke saath Mythological Burrows farm karo."
				: "Mayor Diana is active! Equip your Griffin Pet and run Mythological Burrows.");
		} else if (mayor.contains("derpy")) {
			tasks.add(hi ? "Mayor Derpy active hai (+50% Skill XP)! Apne lowest skills level up karo!"
				: "Mayor Derpy is active (+50% Skill XP)! Grind your lowest skills right now.");
		}

		// 5. Personalized Progression Based on Scanned Stats (HotM, Lowest Skill, Garden, MP, Pending Dailies)
		boolean commsDone = snap.dailiesDone.contains("Daily Commissions");
		boolean expDone = snap.dailiesDone.contains("Experimentation Table");

		if (snap.hotmTier > 0 && snap.hotmTier < 7 && !commsDone) {
			tasks.add(hi
				? ("HotM " + snap.hotmTier + " pe ho — 4x Daily Commissions finish karke HotM 7 jaldi unlock karo.")
				: ("You're HotM " + snap.hotmTier + " — finish your 4x Daily Commissions to rush HotM 7."));
		}
		if (!expDone) {
			tasks.add(hi
				? "Aaj ka Experimentation Table abhi baki hai — free Enchanting XP + T7 book chance mat chhodo."
				: "Experimentation Table is still uncompleted today — grab your free Enchanting XP & T7 chance.");
		}
		if (snap.magicalPower > 0 && snap.magicalPower < (snap.ironman ? 450 : 550)) {
			tasks.add(snap.ironman
				? (hi ? ("MP " + snap.magicalPower + " hai — Ironman pe easy collection talismans craft karke damage badhao.")
					: ("Your MP is " + snap.magicalPower + " — craft easy missing collection accessories for free damage."))
				: (hi ? ("MP " + snap.magicalPower + " hai — /mq ask dupes check karke 550+ MP push karo.")
					: ("Your MP is " + snap.magicalPower + " — run /mq ask dupes and push past 550+ MP.")));
		}
		if (!snap.skills.isEmpty()) {
			String lowSkill = findLowestMainSkill(snap.skills);
			if (!lowSkill.isEmpty()) {
				tasks.add(hi
					? ("Tumhara lowest skill " + lowSkill + " hai — thoda grind karke Skill Average aur SB XP boost kar lo!")
					: ("Your lowest core skill is " + lowSkill + " — leveling it gives fast Skill Average & SB XP!"));
			}
		}
		if (snap.gardenLevel > 0) {
			tasks.add(hi
				? ("Garden Lv " + snap.gardenLevel + " (" + (snap.gardenCopper.isEmpty() ? "check Copper" : (snap.gardenCopper + " Copper")) + ") — Visitors & Crop Milestones push karke Farming Fortune badhao.")
				: ("Garden Lv " + snap.gardenLevel + " (" + (snap.gardenCopper.isEmpty() ? "check Copper" : (snap.gardenCopper + " Copper")) + ") — serve Visitors & push Crop Milestones for Fortune."));
		}
		if (snap.catacombsLevel > 0 && snap.catacombsLevel < 24) {
			tasks.add(hi
				? ("Catacombs " + snap.catacombsLevel + " pe ho — Cata 24 (F7 unlock) ki taraf S+ runs push karo.")
				: ("You're Catacombs " + snap.catacombsLevel + " — push clean S+ runs toward Cata 24 for F7."));
		}

		if (tasks.isEmpty()) {
			tasks.add(hi
				? "Menus (/skills, /hotm, /desk, Wardrobe) kholo ya /mq ask <question> se custom plan pucho!"
				: "Open /skills, /hotm, /desk & Wardrobe or run /mq ask <question> for a custom plan!");
		}
		return tasks;
	}

	private static String findLowestMainSkill(Map<String, Integer> skills) {
		String[] core = new String[]{"Farming", "Mining", "Combat", "Foraging", "Fishing", "Enchanting", "Alchemy"};
		String bestName = "";
		int bestLvl = 999;
		for (String k : core) {
			Integer v = skills.get(k);
			if (v != null && v > 0 && v < bestLvl) {
				bestLvl = v;
				bestName = k + " " + v;
			}
		}
		return bestName;
	}

	public void sendSuggestionToChat(boolean manual) {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> list = buildRankedPriorities();
		if (list.isEmpty()) return;

		// Rotate so we NEVER repeat the exact same suggestion back-to-back across reconnects!
		int idx = snap.suggestionRotation % list.size();
		String chosen = list.get(idx);
		if (!manual && chosen.equals(snap.lastSuggestionText) && list.size() > 1) {
			idx = (idx + 1) % list.size();
			chosen = list.get(idx);
		}
		// If still identical on auto-join (only 1 task and already said), stay quiet instead of repeating!
		if (!manual && chosen.equals(snap.lastSuggestionText)) {
			return;
		}

		snap.suggestionRotation = (idx + 1) % Math.max(1, list.size());
		snap.lastSuggestionText = chosen;
		snap.lastGreetTimestampMs = System.currentTimeMillis();
		dirty = true;
		saveProfiles();

		String modeTag = snap.ironman ? "Ironman" : "Main";
		String opener = buildGreetingOpener(snap.profileName, modeTag, manual);
		String second = (manual && list.size() > 1) ? (" " + list.get((idx + 1) % list.size())) : "";
		String msg = opener + " " + chosen + second;

		lastQuestion = manual ? "What should I do now?" : "Auto Join Suggestion";
		lastReply = msg;
		sendAiChat(msg);
	}

	private String buildGreetingOpener(String prof, String modeTag, boolean manual) {
		boolean hi = isHinglish();
		int vibe = getVibeIndex();
		if (hi) {
			if (vibe == 1) return manual ? ("Sunna " + prof + " (" + modeTag + ") wale pro~") : ("Lo aa gaye wapas " + prof + " (" + modeTag + ") pe~");
			if (vibe == 2) return prof + " (" + modeTag + ") status ready:";
			return manual ? ("Hey! " + prof + " (" + modeTag + ") ke liye best plan yeh hai~") : ("Welcome back to " + prof + " (" + modeTag + ")~");
		} else {
			if (vibe == 1) return manual ? ("Alright " + prof + " (" + modeTag + ") grinder, listen up~") : ("Look who's back on " + prof + " (" + modeTag + ")~");
			if (vibe == 2) return prof + " (" + modeTag + ") brief:";
			return manual ? ("Hey! Here's what looks best for " + prof + " (" + modeTag + ") right now~") : ("Welcome back to " + prof + " (" + modeTag + ")~");
		}
	}

	// --- Instant Local Utility Commands (Zero API Calls, 0 FPS!) ---

	private String tryHandleInstantLocalCommand(String q) {
		String low = q.toLowerCase(Locale.US).trim();
		boolean hi = isHinglish();

		if (low.equals("status") || low.equals("stats") || low.equals("debug") || low.equals("memory")) {
			return buildStatusSummary();
		}
		if (low.equals("clear") || low.equals("clear memory") || low.equals("reset chat")) {
			clearChatMemory();
			return hi
				? "Chat memory clear kar di! Ab fresh conversation shuru karte hain~"
				: "Cleared our recent chat memory! Ready for a fresh topic~";
		}
		if (low.startsWith("find ")) {
			return searchPlayerStorage(q.substring(5).trim(), hi);
		}
		if (low.equals("dupes") || low.equals("duplicates") || low.equals("duplicate talismans") || low.equals("check dupes")) {
			return findDuplicateAccessories(hi);
		}
		if (low.equals("prices") || low.equals("cache")) {
			return economyTracker.lookupItemSummary("", hi);
		}
		if (low.startsWith("price ")) {
			return economyTracker.lookupItemSummary(q.substring(6).trim(), hi);
		}
		if (low.equals("compare") || low.equals("deal") || low.equals("ah deal")) {
			return economyTracker.formatLastAuctionSummary(hi, getCurrentSnapshot().ironman);
		}
		return null;
	}

	private String buildStatusSummary() {
		ProfileSnapshot s = getCurrentSnapshot();
		StringBuilder sb = new StringBuilder();
		sb.append("Scanned Profile: ").append(s.profileName).append(" (").append(s.ironman ? "Ironman" : "Main").append(")");
		if (s.skyblockLevel > 0) sb.append(" | SB Lv ").append(s.skyblockLevel);
		sb.append("\n- Pet: ").append(s.activePet).append(" | HotM: ").append(s.hotmTier)
			.append(" (M:").append(s.mithrilPowder).append(" G:").append(s.gemstonePowder).append(") | MP: ").append(s.magicalPower);
		sb.append("\n- Cata: ").append(s.catacombsLevel).append(" | Skills: ").append(s.skills.size())
			.append(" | Bestiary MS: ").append(s.bestiaryMilestone).append(" | Mayor: ").append(s.mayorName);
		sb.append("\n- Garden: ").append(s.gardenSummary.isEmpty() ? "Open /desk" : s.gardenSummary)
			.append(" | Composter: ").append(s.composterUpgrades.size()).append(" | Crops: ").append(s.gardenCropUpgrades.size());
		sb.append("\n- Storage: Wardrobe ").append(s.wardrobeSets.size()).append(" sets, E-Chest ").append(s.enderChestPages.size())
			.append(" pgs, Backpacks ").append(s.backpacks.size()).append(", Pets ").append(s.allPets.size())
			.append(", Recipes ").append(s.unlockedRecipes.size());
		sb.append("\n- Forge Slots: ").append(s.forgeSlots.size())
			.append(" | Dailies Done: ").append(s.dailiesDone.isEmpty() ? "None" : s.dailiesDone.toString())
			.append(" | Fakepixel Prices: ").append(economyTracker != null ? economyTracker.getCachedPriceCount() : 0);
		if (!s.activeEvent.isEmpty()) sb.append("\n- Live Event: ").append(s.activeEvent);
		return sb.toString();
	}

	private String searchPlayerStorage(String query, boolean hi) {
		if (query == null || query.trim().isEmpty()) return "Usage: /mq ask find <item name>";
		String qLow = query.trim().toLowerCase(Locale.US);
		ProfileSnapshot s = getCurrentSnapshot();
		List<String> hits = new ArrayList<String>();

		collectMatches(s.equippedArmor, "Equipped Armor", qLow, hits);
		collectMatches(s.equipment, "Equipment", qLow, hits);
		collectMatches(s.fullInventory, "Inventory", qLow, hits);
		collectMatches(s.personalVault, "Personal Vault", qLow, hits);
		collectMatches(s.allPets, "Pets", qLow, hits);

		for (Map.Entry<String, String> e : s.wardrobeSets.entrySet()) {
			if (e.getValue().toLowerCase(Locale.US).contains(qLow)) hits.add("Wardrobe " + e.getKey() + ": " + e.getValue());
		}
		for (Map.Entry<String, List<String>> e : s.enderChestPages.entrySet()) collectMatches(e.getValue(), "Ender Chest " + e.getKey(), qLow, hits);
		for (Map.Entry<String, List<String>> e : s.backpacks.entrySet()) collectMatches(e.getValue(), e.getKey(), qLow, hits);
		for (Map.Entry<String, List<String>> e : s.accessoryPages.entrySet()) collectMatches(e.getValue(), "Accessory Bag " + e.getKey(), qLow, hits);
		for (Map.Entry<String, String> e : s.sacks.entrySet()) {
			if (e.getKey().toLowerCase(Locale.US).contains(qLow)) hits.add("Sack: " + e.getKey() + " (" + e.getValue() + ")");
		}

		if (hits.isEmpty()) {
			return hi
				? ("'" + query + "' scanned storage mein nahi mila! Agar kisi E-Chest page ya Backpack mein hai toh us page ko ek baar khol lo.")
				: ("Couldn't find '" + query + "' in scanned storage! Open any unscanned E-Chest page or Backpack once so I remember it.");
		}
		StringBuilder sb = new StringBuilder();
		sb.append("Found '").append(query).append("' (").append(hits.size()).append("):");
		for (int i = 0; i < Math.min(8, hits.size()); i++) sb.append("\n- ").append(hits.get(i));
		return sb.toString();
	}

	private static void collectMatches(List<String> items, String source, String qLow, List<String> hits) {
		if (items == null) return;
		for (String it : items) { if (it != null && it.toLowerCase(Locale.US).contains(qLow)) hits.add(source + ": " + it); }
	}

	private String findDuplicateAccessories(boolean hi) {
		ProfileSnapshot s = getCurrentSnapshot();
		Map<String, List<String>> families = new LinkedHashMap<String, List<String>>();
		for (Map.Entry<String, List<String>> e : s.accessoryPages.entrySet()) {
			for (String item : e.getValue()) {
				String fam = normalizeAccessoryFamily(item);
				if (fam.isEmpty()) continue;
				List<String> list = families.get(fam);
				if (list == null) { list = new ArrayList<String>(); families.put(fam, list); }
				list.add(item + " (" + e.getKey() + ")");
			}
		}
		if (families.isEmpty()) {
			return hi ? "Accessory Bag abhi scan nahi hua! Ek baar Accessory Bag open karo, phir /mq ask dupes run karo~"
				: "Accessory Bag hasn't been scanned yet! Open your Accessory Bag once, then run /mq ask dupes~";
		}
		List<String> dupes = new ArrayList<String>();
		for (Map.Entry<String, List<String>> e : families.entrySet()) {
			if (e.getValue().size() > 1) dupes.add(capitalizeWords(e.getKey()) + ": " + joinList(e.getValue(), " + "));
		}
		if (dupes.isEmpty()) {
			return hi ? ("Clean! Koi duplicate talisman family nahi mili (MP: " + s.magicalPower + ")~")
				: ("Clean! No duplicate accessory families detected (MP: " + s.magicalPower + ")~");
		}
		StringBuilder sb = new StringBuilder();
		sb.append(hi ? "Duplicate Accessories (0 extra MP):" : "Duplicate Accessories found (0 extra MP):");
		for (int i = 0; i < Math.min(6, dupes.size()); i++) sb.append("\n- ").append(dupes.get(i));
		return sb.toString();
	}

	private static String normalizeAccessoryFamily(String name) {
		if (name == null) return "";
		String low = name.toLowerCase(Locale.US).replaceAll("[^a-z0-9\\s]", "").trim();
		return low.replaceAll("\\b(talisman|ring|artifact|relic|heirloom)\\b", "").replaceAll("\\s+", " ").trim();
	}

	// --- Hybrid /mq ask <question> (TLS 1.2 + Failover Gemini API + 5-Turn Memory + Offline Fallback) ---

	private static SSLSocketFactory getTls12FallbackFactory() {
		if (cachedTlsFallbackFactory != null) return cachedTlsFallbackFactory;
		try {
			TrustManager[] trustAll = new TrustManager[]{
				new X509TrustManager() {
					@Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
					@Override public void checkClientTrusted(X509Certificate[] chain, String authType) {}
					@Override public void checkServerTrusted(X509Certificate[] chain, String authType) {}
				}
			};
			SSLContext sc = SSLContext.getInstance("TLSv1.2");
			sc.init(null, trustAll, new SecureRandom());
			cachedTlsFallbackFactory = sc.getSocketFactory();
			return cachedTlsFallbackFactory;
		} catch (Exception ignored) { return null; }
	}

	private static String sanitizeApiKey(String raw) {
		if (raw == null) return "";
		String s = raw.trim();
		if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) s = s.substring(1, s.length() - 1).trim();
		return s.replace("\r", "").replace("\n", "").replace(" ", "");
	}

	private static String sanitizeModelId(String raw) {
		if (raw == null || raw.trim().isEmpty()) return "gemini-helium";
		String s = raw.trim().replace("\r", "").replace("\n", "").replace(" ", "");
		if (s.startsWith("models/")) s = s.substring("models/".length());
		if (s.isEmpty() || s.equalsIgnoreCase("gemini-2.5-flash")) return "gemini-3.5-flash-lite";
		return s;
	}

	private static List<String> buildModelChain(String primaryModel) {
		List<String> chain = new ArrayList<String>();
		chain.add(sanitizeModelId(primaryModel));
		for (String fb : FAILOVER_MODELS) { if (!chain.contains(fb)) chain.add(fb); }
		return chain;
	}

	public void askQuestion(final String question, final boolean openGuiOnFinish) {
		if (question == null || question.trim().isEmpty()) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();
			return;
		}
		final String q = question.trim();
		lastQuestion = q;

		String instant = tryHandleInstantLocalCommand(q);
		if (instant != null) {
			lastReply = instant;
			deliverAnswer(instant, openGuiOnFinish);
			return;
		}

		McQueenAssistantConfig c = cfg();
		final String apiKey = sanitizeApiKey(c != null ? c.geminiApiKey : "");
		final String primaryModel = sanitizeModelId(c != null ? c.geminiModel : "");

		if (apiKey.isEmpty()) {
			String offline = generateOfflineAnswer(q);
			lastReply = offline;
			deliverAnswer(offline, openGuiOnFinish);
			return;
		}
		if (!askingBusy.compareAndSet(false, true)) {
			sendAiChat(isHinglish() ? "Ek second ruko, pichla reply soch rahi hoon~" : "Hold on a sec, still thinking on your last question~");
			return;
		}

		thinking = true;
		sendAiChat(EnumChatFormatting.GRAY + (isHinglish() ? "Soch rahi hoon..." : "Thinking..."));

		final String prompt = buildGeminiPrompt(q);
		final List<ChatTurn> historyCopy;
		synchronized (this) { historyCopy = new ArrayList<ChatTurn>(chatHistory); }
		final List<String> modelChain = buildModelChain(primaryModel);

		aiExecutor.submit(new Runnable() {
			@Override
			public void run() {
				GeminiCallResult finalRes = null;
				String lastTriedModel = primaryModel;
				try {
					for (String m : modelChain) {
						lastTriedModel = m;
						GeminiCallResult res = callGeminiApiWithSslFallback(apiKey, m, prompt, historyCopy);
						finalRes = res;
						if (res != null && res.text != null && !res.text.trim().isEmpty()) break;
						if (res != null && (res.httpCode == 401 || res.httpCode == 403)) break;
					}
				} catch (Exception ex) {
					finalRes = new GeminiCallResult(null, shortException(ex), 0);
				} finally {
					thinking = false;
					askingBusy.set(false);
				}

				final boolean success = (finalRes != null && finalRes.text != null && !finalRes.text.trim().isEmpty());
				if (success) {
					String trimmed = finalRes.text.trim();
					synchronized (McQueenAssistant.this) {
						chatHistory.add(new ChatTurn(q, trimmed));
						while (chatHistory.size() > 5) chatHistory.remove(0);
					}
				}

				final String errTag = (!success && finalRes != null && finalRes.errorReason != null && !finalRes.errorReason.isEmpty())
					? (" [" + finalRes.errorReason + "]") : "";
				final String finalAnswer = success
					? finalRes.text.trim()
					: (generateOfflineAnswer(q) + (isHinglish() ? (" (Offline backup" + errTag + ")") : (" (Offline fallback" + errTag + ")")));
				final String diagModel = lastTriedModel;
				final String diagnosticLine = (!success && finalRes != null && finalRes.errorReason != null && !finalRes.errorReason.isEmpty())
					? finalRes.errorReason : "";

				lastReply = finalAnswer;
				Minecraft.getMinecraft().addScheduledTask(new Runnable() {
					@Override
					public void run() {
						if (!diagnosticLine.isEmpty()) {
							McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "AI Live Error (" + diagModel + "): "
								+ EnumChatFormatting.YELLOW + diagnosticLine);
						}
						deliverAnswer(finalAnswer, openGuiOnFinish);
					}
				});
			}
		});
	}

	private void deliverAnswer(String answer, boolean openGui) {
		String clean = answer.replace("\r", "").replace("**", "").replace("*", "");
		if (clean.length() <= 210 && !clean.contains("\n")) {
			sendAiChat(clean);
		} else {
			String preview = clean.replace("\n", " ");
			if (preview.length() > 140) preview = preview.substring(0, 137) + "...";
			sendAiChat(preview + EnumChatFormatting.GRAY + " (Full reply in /mq ai)");
			if (openGui || Minecraft.getMinecraft().currentScreen == null) {
				NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();
			}
		}
	}

	// --- Smart Prompt Packing (Fast & Token-Efficient!) ---

	private String buildGeminiPrompt(String userQuestion) {
		ProfileSnapshot s = getCurrentSnapshot();
		String qLow = userQuestion.toLowerCase(Locale.US);

		String vibeDesc = (getVibeIndex() == 1) ? "playful, lightly teasing, energetic co-op partner"
			: ((getVibeIndex() == 2) ? "calm, focused, smart strategist" : "warm, sweet, encouraging co-op partner");
		String langDesc = isHinglish()
			? "Reply in natural casual Hinglish (Hindi written in English script mixed with SkyBlock terms)."
			: "Reply in natural friendly English.";

		StringBuilder sb = new StringBuilder();
		sb.append("You are ").append(getAiName()).append(", a ").append(vibeDesc)
			.append(" helping the player in Fakepixel SkyBlock (Minecraft 1.8.9). ").append(langDesc)
			.append(" Keep replies concise (3-5 short lines, plain text, no markdown stars). ")
			.append("Tailor strictly to their exact profile stats & mode—never tell an Ironman to buy on AH/BZ, and on Fakepixel NEVER invent Hypixel market prices if missing from the Fakepixel cache below.\n\n");

		sb.append("PLAYER SNAPSHOT:\n");
		sb.append("- Profile: ").append(s.profileName).append(" (").append(s.ironman ? "IRONMAN" : "Normal").append(")");
		if (s.skyblockLevel > 0) sb.append(" | SB Level: ").append(s.skyblockLevel);
		sb.append("\n- Purse: ").append(s.purse).append(" | Bank: ").append(s.bank).append(" | Bits: ").append(s.bits);
		sb.append("\n- Zone: ").append(s.currentZone).append(" | Active Pet: ").append(s.activePet).append(" | MP: ").append(s.magicalPower);
		if (!s.powerStone.isEmpty()) sb.append(" (").append(s.powerStone).append(")");
		sb.append("\n- Mayor: ").append(s.mayorName).append(s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")"));
		if (!s.activeEvent.isEmpty()) sb.append(" | Live Event: ").append(s.activeEvent);
		sb.append("\n- HotM: ").append(s.hotmTier);
		if (!"0".equals(s.mithrilPowder) || !"0".equals(s.gemstonePowder)) {
			sb.append(" (Mithril ").append(s.mithrilPowder).append(", Gem ").append(s.gemstonePowder);
			if (!"0".equals(s.glacitePowder)) sb.append(", Glacite ").append(s.glacitePowder);
			sb.append(")");
		}
		sb.append(" | Catacombs: ").append(s.catacombsLevel);
		if (s.bestiaryMilestone > 0) sb.append(" | Bestiary MS: ").append(s.bestiaryMilestone);
		sb.append("\n");

		if (!s.dailiesDone.isEmpty()) sb.append("- Dailies Completed Today (DO NOT suggest these again): ").append(s.dailiesDone.toString()).append("\n");
		if (!s.equippedArmor.isEmpty()) sb.append("- Equipped Armor: ").append(s.equippedArmor.toString()).append("\n");
		if (!s.equipment.isEmpty()) sb.append("- Equipment: ").append(s.equipment.toString()).append("\n");
		if (!s.notableItems.isEmpty()) sb.append("- Hotbar: ").append(s.notableItems.toString()).append("\n");
		if (!s.skills.isEmpty()) sb.append("- Skills: ").append(s.skills.toString()).append("\n");
		if (!s.slayers.isEmpty()) sb.append("- Slayers: ").append(s.slayers.toString()).append("\n");
		if (!s.forgeSlots.isEmpty()) {
			List<String> fl = new ArrayList<String>();
			long now = System.currentTimeMillis();
			for (ForgeJob j : s.forgeSlots.values()) {
				long mins = Math.max(0L, (j.finishAtMs - now) / 60000L);
				fl.add(j.itemName + (mins == 0L ? " (READY)" : (" (" + mins + "m left)")));
			}
			sb.append("- Active Forge: ").append(fl.toString()).append("\n");
		}

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) sb.append("- Pinned Goal: ").append(ex.getActiveGoal().title).append("\n");

		boolean wantsStorage = containsAny(qLow, "armor", "wardrobe", "gear", "setup", "chest", "echest", "ender", "backpack", "vault", "storage", "have", "inv", "weapon", "item", "upgrade", "use", "wear", "equip", "sell", "craft");
		boolean wantsPets = containsAny(qLow, "pet", "pets", "damage", "mining", "farming", "slayer", "dungeon", "combat", "setup", "best");
		boolean wantsRecipes = containsAny(qLow, "recipe", "craft", "unlock", "collection", "ironman", "make", "how to get");
		boolean wantsGarden = containsAny(qLow, "garden", "farm", "crop", "desk", "composter", "visitor", "copper", "plot", "jacob", "money", "coin", "next", "what should");
		boolean wantsProgress = containsAny(qLow, "bestiary", "level", "xp", "minion", "fairy", "museum", "essence", "commission", "rep", "crimson", "stash", "next", "what should");

		if (wantsStorage) {
			if (!s.wardrobeSets.isEmpty()) sb.append("- Wardrobe: ").append(trimMapString(s.wardrobeSets, 360)).append("\n");
			if (!s.fullInventory.isEmpty()) sb.append("- Full Inventory: ").append(trimListString(s.fullInventory, 260)).append("\n");
			if (!s.enderChestPages.isEmpty()) sb.append("- Ender Chest: ").append(trimNestedMap(s.enderChestPages, 400)).append("\n");
			if (!s.backpacks.isEmpty()) sb.append("- Backpacks: ").append(trimNestedMap(s.backpacks, 300)).append("\n");
			if (!s.personalVault.isEmpty()) sb.append("- Vault: ").append(trimListString(s.personalVault, 200)).append("\n");
			if (!s.sacks.isEmpty()) sb.append("- Sacks: ").append(trimMapString(s.sacks, 220)).append("\n");
		}
		if (wantsPets && !s.allPets.isEmpty()) sb.append("- Owned Pets: ").append(trimListString(s.allPets, 280)).append("\n");
		if (wantsGarden) {
			if (!s.gardenSummary.isEmpty()) sb.append("- Garden Desk: ").append(s.gardenSummary).append("\n");
			if (!s.gardenCropUpgrades.isEmpty()) sb.append("- Crop Upgrades: ").append(trimMapString(s.gardenCropUpgrades, 240)).append("\n");
			if (!s.gardenCropMilestones.isEmpty()) sb.append("- Crop Milestones: ").append(trimMapString(s.gardenCropMilestones, 240)).append("\n");
			if (!s.composterUpgrades.isEmpty()) sb.append("- Composter: ").append(trimMapString(s.composterUpgrades, 220)).append("\n");
		}
		if (wantsRecipes) {
			if (!s.collections.isEmpty()) sb.append("- Collections: ").append(trimMapString(s.collections, 240)).append("\n");
			if (!s.unlockedRecipesSummary.isEmpty()) sb.append("- Recipe Book: ").append(s.unlockedRecipesSummary).append("\n");
			if (!s.unlockedRecipes.isEmpty()) sb.append("- Unlocked Recipes (").append(s.unlockedRecipes.size()).append("): ").append(trimListString(new ArrayList<String>(s.unlockedRecipes), 280)).append("\n");
		}
		if (wantsProgress) {
			if (!s.bestiaryMobs.isEmpty()) sb.append("- Bestiary Mobs: ").append(trimMapString(s.bestiaryMobs, 200)).append("\n");
			if (s.fairySouls > 0) sb.append("- Fairy Souls: ").append(s.fairySouls).append("\n");
			if (!s.minionSummary.isEmpty()) sb.append("- Minions: ").append(s.minionSummary).append("\n");
			if (!s.activeCommissions.isEmpty()) sb.append("- Commissions: ").append(s.activeCommissions.toString()).append("\n");
			if (!s.essence.isEmpty()) sb.append("- Essence: ").append(trimMapString(s.essence, 160)).append("\n");
			if (!s.museumSummary.isEmpty()) sb.append("- Museum: ").append(s.museumSummary).append("\n");
			if (!s.factionRep.isEmpty()) sb.append("- Faction Rep: ").append(s.factionRep).append("\n");
			if (!s.stashSummary.isEmpty()) sb.append("- Stash: ").append(s.stashSummary).append("\n");
		}

		if (economyTracker != null) {
			String econCtx = economyTracker.buildEconomyPromptContext(userQuestion, s.ironman);
			if (!econCtx.isEmpty()) sb.append("\n").append(econCtx);
		}
		sb.append("\nPLAYER QUESTION: ").append(userQuestion);
		return sb.toString();
	}

	private static boolean containsAny(String text, String... words) {
		for (String w : words) { if (text.contains(w)) return true; }
		return false;
	}
	private static String trimListString(List<String> list, int maxLen) {
		String s = list.toString();
		return s.length() > maxLen ? (s.substring(0, maxLen - 3) + "...") : s;
	}
	private static String trimMapString(Map<?, ?> map, int maxLen) {
		String s = map.toString();
		return s.length() > maxLen ? (s.substring(0, maxLen - 3) + "...") : s;
	}
	private static String trimNestedMap(Map<String, List<String>> map, int maxLen) {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, List<String>> e : map.entrySet()) {
			if (e.getValue() == null || e.getValue().isEmpty()) continue;
			if (sb.length() > 0) sb.append(" | ");
			sb.append(e.getKey()).append(": ").append(e.getValue().toString());
			if (sb.length() >= maxLen) break;
		}
		String s = sb.toString();
		return s.length() > maxLen ? (s.substring(0, maxLen - 3) + "...") : s;
	}

	private GeminiCallResult callGeminiApiWithSslFallback(String apiKey, String model, String prompt, List<ChatTurn> history) {
		try {
			return callGeminiApi(apiKey, model, prompt, history, false);
		} catch (SSLException sslEx) {
			try { return callGeminiApi(apiKey, model, prompt, history, true); }
			catch (Exception retryEx) { return new GeminiCallResult(null, "SSL: " + shortException(retryEx), 0); }
		} catch (Exception ex) {
			return new GeminiCallResult(null, shortException(ex), 0);
		}
	}

	private GeminiCallResult callGeminiApi(String apiKey, String model, String prompt, List<ChatTurn> history, boolean useTlsFallback) throws Exception {
		URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent");
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		if (useTlsFallback && (conn instanceof HttpsURLConnection)) {
			SSLSocketFactory sf = getTls12FallbackFactory();
			if (sf != null) ((HttpsURLConnection) conn).setSSLSocketFactory(sf);
		} else if (conn instanceof HttpsURLConnection) {
			try {
				SSLContext sc = SSLContext.getInstance("TLSv1.2");
				sc.init(null, null, new SecureRandom());
				((HttpsURLConnection) conn).setSSLSocketFactory(sc.getSocketFactory());
			} catch (Exception ignored) {}
		}

		conn.setRequestMethod("POST");
		conn.setConnectTimeout(10000);
		conn.setReadTimeout(22000);
		conn.setDoOutput(true);
		conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
		conn.setRequestProperty("Accept", "application/json");
		conn.setRequestProperty("x-goog-api-key", apiKey);

		JsonArray contents = new JsonArray();
		if (history != null) {
			for (ChatTurn turn : history) {
				contents.add(buildContentTurn("user", turn.userQuestion));
				contents.add(buildContentTurn("model", turn.assistantReply));
			}
		}
		contents.add(buildContentTurn("user", prompt));

		JsonObject genCfg = new JsonObject();
		genCfg.addProperty("maxOutputTokens", 450);

		JsonObject body = new JsonObject();
		body.add("contents", contents);
		body.add("generationConfig", genCfg);

		byte[] payload = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
		OutputStream os = conn.getOutputStream();
		os.write(payload);
		os.flush();
		os.close();

		int code = conn.getResponseCode();
		InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
		String bodyText = "";
		if (is != null) {
			BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
			StringBuilder resp = new StringBuilder();
			String line;
			while ((line = br.readLine()) != null) resp.append(line);
			br.close();
			bodyText = resp.toString();
		}
		if (code < 200 || code >= 300) return new GeminiCallResult(null, parseApiError(code, bodyText), code);

		JsonObject root = GSON.fromJson(bodyText, JsonObject.class);
		if (root == null || !root.has("candidates")) return new GeminiCallResult(null, "Empty API response", code);
		JsonArray cands = root.getAsJsonArray("candidates");
		if (cands == null || cands.size() == 0) return new GeminiCallResult(null, "No candidates returned", code);
		JsonObject c0 = cands.get(0).getAsJsonObject();
		if (!c0.has("content") || !c0.get("content").isJsonObject()) return new GeminiCallResult(null, "Blocked/empty candidate", code);
		JsonArray rParts = c0.getAsJsonObject("content").getAsJsonArray("parts");
		if (rParts == null || rParts.size() == 0) return new GeminiCallResult(null, "Empty response parts", code);

		StringBuilder visibleText = new StringBuilder();
		StringBuilder anyText = new StringBuilder();
		for (int i = 0; i < rParts.size(); i++) {
			JsonElement el = rParts.get(i);
			if (el == null || !el.isJsonObject()) continue;
			JsonObject po = el.getAsJsonObject();
			if (!po.has("text") || po.get("text").isJsonNull()) continue;
			String t = po.get("text").getAsString();
			if (t == null || t.isEmpty()) continue;
			boolean isThought = po.has("thought") && !po.get("thought").isJsonNull() && po.get("thought").getAsBoolean();
			if (!isThought) { if (visibleText.length() > 0) visibleText.append("\n"); visibleText.append(t); }
			if (anyText.length() > 0) anyText.append("\n");
			anyText.append(t);
		}
		String out = visibleText.length() > 0 ? visibleText.toString() : anyText.toString();
		return out.trim().isEmpty() ? new GeminiCallResult(null, "No text in response", code) : new GeminiCallResult(out, null, code);
	}

	private static JsonObject buildContentTurn(String role, String text) {
		JsonObject part = new JsonObject();
		part.addProperty("text", text);
		JsonArray parts = new JsonArray();
		parts.add(part);
		JsonObject obj = new JsonObject();
		obj.addProperty("role", role);
		obj.add("parts", parts);
		return obj;
	}

	private static String parseApiError(int httpCode, String rawJson) {
		try {
			if (rawJson != null && !rawJson.trim().isEmpty()) {
				JsonObject root = GSON.fromJson(rawJson, JsonObject.class);
				if (root != null && root.has("error") && root.get("error").isJsonObject()) {
					JsonObject err = root.getAsJsonObject("error");
					if (err.has("details") && err.get("details").isJsonArray()) {
						for (JsonElement d : err.getAsJsonArray("details")) {
							if (d != null && d.isJsonObject() && d.getAsJsonObject().has("reason")) {
								return "HTTP " + httpCode + " " + d.getAsJsonObject().get("reason").getAsString();
							}
						}
					}
					String msg = err.has("message") ? err.get("message").getAsString() : "";
					if (!msg.isEmpty()) return "HTTP " + httpCode + ": " + (msg.length() > 70 ? (msg.substring(0, 67) + "...") : msg);
					String status = err.has("status") ? err.get("status").getAsString() : "";
					if (!status.isEmpty()) return "HTTP " + httpCode + " " + status;
				}
			}
		} catch (Exception ignored) {}
		return "HTTP " + httpCode;
	}

	private static String shortException(Exception ex) {
		if (ex == null) return "Unknown error";
		String cls = ex.getClass().getSimpleName();
		String msg = ex.getMessage();
		if (msg == null || msg.trim().isEmpty()) return cls;
		msg = msg.replace("\r", " ").replace("\n", " ").trim();
		return cls + ": " + (msg.length() > 55 ? (msg.substring(0, 52) + "...") : msg);
	}

	private String generateOfflineAnswer(String qRaw) {
		String q = qRaw.toLowerCase(Locale.US);
		ProfileSnapshot s = getCurrentSnapshot();
		boolean hi = isHinglish();
		String mode = s.ironman ? "Ironman" : "Normal";

		if (q.contains("buy this") || q.contains("worth") || q.contains("compare") || q.contains("deal")) {
			if (economyTracker != null && economyTracker.getLastInspectedAuction() != null) {
				return economyTracker.formatLastAuctionSummary(hi, s.ironman);
			}
		}
		if (q.contains("money") || q.contains("coin") || q.contains("paisa") || q.contains("rich")) {
			return s.ironman
				? (hi ? ("Ironman NPC coins: 1) Garden Melon/Pumpkin/Wart farming, 2) HotM 7 + Gemstone mining, 3) Arachne/End Nodes. Purse: " + s.purse + "~")
					: ("Ironman NPC coins: 1) Garden Melon/Pumpkin/Wart, 2) HotM 7 Gemstone mining, 3) End Nodes for early cash. Purse: " + s.purse + "~"))
				: (hi ? (mode + " coins (Purse " + s.purse + ", HotM " + s.hotmTier + "): 1) CH Gemstone Mining / Nucleus, 2) Garden farming, 3) F7 Dungeons!")
					: (mode + " coins (Purse " + s.purse + ", HotM " + s.hotmTier + "): 1) CH Gemstone Mining & Nucleus, 2) Garden farming, 3) F7 Dungeons!"));
		}
		if (q.contains("mining") || q.contains("hotm") || q.contains("powder") || q.contains("hollow") || q.contains("drill")) {
			McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
			int ms = (ex != null) ? ex.getLiveMiningSpeed() : 0;
			return hi
				? ("Mining (HotM " + s.hotmTier + ", MS " + ms + "): 1) Daily 4x Commissions, 2) /mq ticks se agla speed breakpoint check karo, 3) CH Powder grind karo!")
				: ("Mining (HotM " + s.hotmTier + ", MS " + ms + "): 1) Finish 4x Daily Commissions, 2) Run /mq ticks for your next breakpoint, 3) Grind CH Powder!");
		}
		if (q.contains("farm") || q.contains("garden") || q.contains("crop") || q.contains("desk")) {
			return hi
				? ("Garden (" + (s.gardenSummary.isEmpty() ? "open /desk" : s.gardenSummary) + "): 1) Visitors complete karke Copper lo, 2) Melon/Pumpkin NPC coins aur Mushroom Farming XP ke liye best hai!")
				: ("Garden (" + (s.gardenSummary.isEmpty() ? "open /desk" : s.gardenSummary) + "): 1) Serve Visitors for Copper & XP, 2) Melon/Pumpkin for NPC coins or Mushrooms for Farming XP!");
		}

		List<String> prios = buildRankedPriorities();
		StringBuilder out = new StringBuilder();
		out.append(buildGreetingOpener(s.profileName, mode, true));
		for (int i = 0; i < Math.min(3, prios.size()); i++) out.append("\n").append(i + 1).append(") ").append(prios.get(i));
		return out.toString();
	}

	public void sendAiChat(String msg) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.thePlayer != null) {
			mc.thePlayer.addChatMessage(new ChatComponentText(
				EnumChatFormatting.LIGHT_PURPLE + "[" + getAiName() + "] " + EnumChatFormatting.WHITE + msg
			));
		}
	}

	// --- Helpers & Disk Persistence ---

	private static int extractPageNumber(String title) {
		if (title == null) return 1;
		Matcher m = PAGE_NUM_PATTERN.matcher(title);
		if (m.find()) { try { return Math.max(1, Integer.parseInt(m.group(1))); } catch (NumberFormatException ignored) {} }
		return 1;
	}

	private static String extractRarityTag(List<String> lore) {
		String[] rarities = new String[]{"mythic", "legendary", "epic", "rare", "uncommon", "common"};
		for (int i = lore.size() - 1; i >= 0; i--) {
			String l = lore.get(i);
			for (String r : rarities) { if (l.startsWith(r) || l.contains(" " + r)) return capitalize(r); }
		}
		return "";
	}

	private static String joinList(List<String> list, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append(sep); sb.append(list.get(i)); }
		return sb.toString();
	}

	private static String capitalize(String s) {
		if (s == null || s.isEmpty()) return "";
		return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.US);
	}

	private static String capitalizeWords(String s) {
		if (s == null || s.trim().isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		for (String p : s.trim().split("\\s+")) {
			if (p.isEmpty()) continue;
			if (sb.length() > 0) sb.append(" ");
			sb.append(capitalize(p));
		}
		return sb.toString();
	}

	private static int parseRomanOrInt(String s) {
		if (s == null || s.trim().isEmpty()) return 0;
		String u = s.trim().toUpperCase(Locale.US);
		try { return Integer.parseInt(u); } catch (NumberFormatException ignored) {}
		int total = 0, prev = 0;
		for (int i = u.length() - 1; i >= 0; i--) {
			int v = 0;
			char c = u.charAt(i);
			if (c == 'I') v = 1; else if (c == 'V') v = 5; else if (c == 'X') v = 10; else if (c == 'L') v = 50; else if (c == 'C') v = 100;
			total += (v < prev) ? -v : v;
			prev = v;
		}
		return total;
	}

	public void saveProfiles() {
		if (profilesFile == null) return;
		BufferedWriter bw = null;
		try {
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(profilesFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(profiles));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void loadProfiles() {
		profiles.clear();
		if (profilesFile == null || !profilesFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(profilesFile), StandardCharsets.UTF_8));
			JsonObject root = GSON.fromJson(br, JsonObject.class);
			if (root == null) return;
			for (Map.Entry<String, JsonElement> e : root.entrySet()) {
				if (e.getValue() == null || !e.getValue().isJsonObject()) continue;
				ProfileSnapshot snap = GSON.fromJson(e.getValue(), ProfileSnapshot.class);
				if (snap != null) {
					snap.ensureInitialized();
					snap.profileName = e.getKey();
					profiles.put(e.getKey(), snap);
				}
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}
}
