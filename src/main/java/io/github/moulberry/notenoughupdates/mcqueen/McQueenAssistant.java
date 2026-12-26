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
import net.minecraft.entity.boss.BossStatus;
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
 * McQueen v10 Universal Deep-Context Hybrid Companion for Fakepixel SkyBlock:
 * - 100% dynamic custom name via getAiName() + Vibe + English/Hinglish.
 * - Universal Deep Menu Snapshotter: passively captures raw NBT names + key lore/progress lines
 *   for EVERY opened SkyBlock menu (HotM perk tree, Skills XP, Commissions, Garden Desk & Composter,
 *   Core Stats, Forge, Wardrobe, E-Chest, Backpacks, Pets, Bestiary, Recipes, Dungeons, Slayers, etc.).
 * - Full Live HUD Capture: BossBar, throttled ActionBar, Scoreboard (Slayer Quest/Events/Jacob),
 *   and Ordered Tab (2-line Pet, God Pot/Cookie timers, 5 Nucleus Crystals, Dungeon class/secrets).
 * - Strict Anti-Player-Chat Filter + Powder Ghast / Fallen Star / Golden Goblin / Garden Pest /
 *   Useful Rare-Drop (with Trash Blacklist) & Milestone Reactions.
 * - 2.5s Cross-Profile Warp Guard, Persistent Non-Repeating Suggestions, 5-Turn Chat Memory,
 *   Instant Zero-API Commands (/mq ask status, find, dupes, price, compare, clear),
 *   TLS 1.2 Android SSL Fix, and Free Model Failover.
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

		// Extended live HUD, Universal Deep Menu Snapshots, Gear NBT, Garden, Forge & Persistent State
		public int skyblockLevel = 0;
		public String glacitePowder = "0";
		public String powerStone = "";
		public int bestiaryMilestone = 0;
		public int gardenLevel = 0;
		public String gardenCopper = "";
		public String gardenSummary = "";
		public String godPotionTimer = "";
		public String boosterCookieTimer = "";
		public String activeBossBar = "";
		public String activeEvent = "";
		public String activeSlayerQuest = "";
		public String dungeonStatus = "";
		public String liveActionBar = "";
		public String dailyResetDate = "";

		public long lastGreetTimestampMs = 0L;
		public String lastSuggestionText = "";
		public int suggestionRotation = 0;

		public Set<String> dailiesDone = new LinkedHashSet<String>();
		public List<String> equippedArmorDetailed = new ArrayList<String>();
		public List<String> hotbarDetailed = new ArrayList<String>();
		public List<String> fullInventory = new ArrayList<String>();
		public List<String> equipment = new ArrayList<String>();
		public Map<String, String> wardrobeSets = new LinkedHashMap<String, String>();
		public Map<String, List<String>> enderChestPages = new LinkedHashMap<String, List<String>>();
		public Map<String, List<String>> backpacks = new LinkedHashMap<String, List<String>>();
		public List<String> personalVault = new ArrayList<String>();
		public List<String> allPets = new ArrayList<String>();
		public Map<String, List<String>> accessoryPages = new LinkedHashMap<String, List<String>>();
		public Map<String, String> sacks = new LinkedHashMap<String, String>();
		public Set<String> unlockedRecipes = new LinkedHashSet<String>();
		public Map<String, String> nucleusCrystals = new LinkedHashMap<String, String>();
		public Map<String, ForgeJob> forgeSlots = new LinkedHashMap<String, ForgeJob>();
		// Universal Deep Menu Snapshots: menu title -> compact item + key lore/progress lines
		public Map<String, List<String>> menuSnapshots = new LinkedHashMap<String, List<String>>();

		public void ensureInitialized() {
			if (dailiesDone == null) dailiesDone = new LinkedHashSet<String>();
			if (equippedArmorDetailed == null) equippedArmorDetailed = new ArrayList<String>();
			if (hotbarDetailed == null) hotbarDetailed = new ArrayList<String>();
			if (fullInventory == null) fullInventory = new ArrayList<String>();
			if (equipment == null) equipment = new ArrayList<String>();
			if (wardrobeSets == null) wardrobeSets = new LinkedHashMap<String, String>();
			if (enderChestPages == null) enderChestPages = new LinkedHashMap<String, List<String>>();
			if (backpacks == null) backpacks = new LinkedHashMap<String, List<String>>();
			if (personalVault == null) personalVault = new ArrayList<String>();
			if (allPets == null) allPets = new ArrayList<String>();
			if (accessoryPages == null) accessoryPages = new LinkedHashMap<String, List<String>>();
			if (sacks == null) sacks = new LinkedHashMap<String, String>();
			if (unlockedRecipes == null) unlockedRecipes = new LinkedHashSet<String>();
			if (nucleusCrystals == null) nucleusCrystals = new LinkedHashMap<String, String>();
			if (forgeSlots == null) forgeSlots = new LinkedHashMap<String, ForgeJob>();
			if (menuSnapshots == null) menuSnapshots = new LinkedHashMap<String, List<String>>();
			if (glacitePowder == null) glacitePowder = "0";
			if (powerStone == null) powerStone = "";
			if (gardenCopper == null) gardenCopper = "";
			if (gardenSummary == null) gardenSummary = "";
			if (godPotionTimer == null) godPotionTimer = "";
			if (boosterCookieTimer == null) boosterCookieTimer = "";
			if (activeBossBar == null) activeBossBar = "";
			if (activeEvent == null) activeEvent = "";
			if (activeSlayerQuest == null) activeSlayerQuest = "";
			if (dungeonStatus == null) dungeonStatus = "";
			if (liveActionBar == null) liveActionBar = "";
			if (dailyResetDate == null) dailyResetDate = "";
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
	private static final long JOIN_GREET_COOLDOWN_MS = 45L * 60L * 1000L;
	private static final long WARP_GUARD_MS = 2500L;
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
	private static final Pattern POWER_STONE_PATTERN = Pattern.compile("selected\\s*power[:\\s]+([a-z\\s]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern GARDEN_LVL_PATTERN = Pattern.compile("garden\\s*(?:level|lvl)?\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern COPPER_PATTERN = Pattern.compile("copper[:\\s]+([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern DURATION_PATTERN = Pattern.compile("(?:(\\d+)\\s*d)?\\s*(?:(\\d+)\\s*h)?\\s*(?:(\\d+)\\s*m)?\\s*(?:(\\d+)\\s*s)?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CRYSTAL_PATTERN = Pattern.compile("^(jade|amber|amethyst|sapphire|topaz)\\s*(?:crystal)?[:\\s]+(not found|found|placed)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SUMMON_PET = Pattern.compile("^you\\s+summoned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_DESPAWN_PET = Pattern.compile("^you\\s+despawned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_AUTOPET = Pattern.compile("^autopet\\s+equipped\\s+your\\s+(.+?)(?:!|\\s+view\\s+rule)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_RECIPE_UNLOCK = Pattern.compile("^you\\s+unlocked\\s+(?:the\\s+)?(.+?)\\s+recipe!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SB_LVLUP = Pattern.compile("skyblock\\s+level\\s+up.*?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SKILL_LVLUP = Pattern.compile("skill\\s+level\\s+up\\s+([a-z]+).*?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWDER_GHAST_LOC = Pattern.compile("powder\\s+ghast.*?(?:near|at|in)\\s+(?:the\\s+)?([a-z'\\s]{3,32}?)(?:!|\\.|\\(|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern FALLEN_STAR_LOC = Pattern.compile("fallen\\s+star.*?(?:near|at|in)\\s+(?:the\\s+)?([a-z'\\s]{3,32}?)(?:!|\\.|\\(|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern GARDEN_PEST_LOC = Pattern.compile("pest.*?appeared\\s+in\\s+(?:plot\\s*-?\\s*)?([a-z0-9#'\\s-]{1,28}?)(?:!|\\.|\\(|$)", Pattern.CASE_INSENSITIVE);
	private static final Pattern PLAYER_LEVEL_PREFIX = Pattern.compile("^\\[\\d+\\]\\s*");
	private static final Pattern PLAYER_RANK_PREFIX = Pattern.compile("^\\[(?:vip|mvp|yt|youtube|admin|mod|helper|gm|owner|staff|pig|builder|minister)[^\\]]*\\]", Pattern.CASE_INSENSITIVE);
	private static final Pattern DROP_BANNER_START = Pattern.compile("^(?:crazy\\s+rare\\s+drop|very\\s+rare\\s+drop|insane\\s+drop|pray\\s+to\\s+rngesus|rngesus\\s+incarnate|rare\\s+drop|pet\\s+drop|rng\\s+meter)[!:\\s]+(.+)", Pattern.CASE_INSENSITIVE);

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

	private static final String[] TRASH_DROP_BLACKLIST = new String[]{
		"poisonous potato", "potato", "carrot", "rotten flesh", "bone", "string",
		"spider eye", "ender pearl", "obsidian", "foul flesh", "hamster wheel",
		"arrow poison", "undead catalyst", "beheaded horror", "rune",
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
	private boolean godPotWarnedThisSession = false;
	private long worldJoinedMs = 0L;
	private long lastActionBarMs = 0L;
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

	private boolean canWriteSnapshot() {
		return worldJoinedMs > 0L && (System.currentTimeMillis() - worldJoinedMs) >= WARP_GUARD_MS;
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
			snap.lastSuggestionText = "";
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
		godPotWarnedThisSession = false;
	}

	public void onClientTick(Minecraft mc) {
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled || mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		tickCounter++;

		if (worldJoinedMs == 0L) {
			worldJoinedMs = System.currentTimeMillis();
			pendingJoinGreet = true;
		}

		// Every 10 ticks (~0.5s): Universal Deep Fingerprinted Menu Scanner (~0 FPS)
		if (tickCounter % 10 == 0) {
			scanOpenedMenus(mc);
		}

		// Every 20 ticks (~1s): Live HUD (BossBar + Scoreboard + Ordered Tab) & Gear NBT
		if (tickCounter % 20 == 0) {
			scanLiveHud(mc);
			if (canWriteSnapshot()) scanLiveInventoryAndArmor(mc);
		}

		// Every 100 ticks (~5s): Passive Forge finish check
		if (tickCounter % 100 == 0 && canWriteSnapshot()) {
			checkReadyForgeJobs();
		}

		// Persistent non-repeating join suggestion (~4.5s after joining SkyBlock)
		if (pendingJoinGreet && c.autoGreetOnJoin && (System.currentTimeMillis() - worldJoinedMs) >= 4500L) {
			pendingJoinGreet = false;
			if (NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) trySendSmartJoinSuggestion();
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
		boolean cooldownOver = (now - snap.lastGreetTimestampMs) >= JOIN_GREET_COOLDOWN_MS;
		boolean hasReadyForge = hasAnyReadyForge(snap, now);
		if (!cooldownOver && !hasReadyForge) return;

		boolean hasLearnedProfile = !snap.skills.isEmpty() || snap.hotmTier > 0 || snap.catacombsLevel > 0
			|| snap.gardenLevel > 0 || !snap.wardrobeSets.isEmpty() || !snap.menuSnapshots.isEmpty() || hasReadyForge;

		if (!hasLearnedProfile) {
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
			if (hi) {
				if (vibe == 1) sendAiChat("Forge ready ho gaya! (" + items + ") — jaake claim karo warna slot waste ho raha hai~");
				else if (vibe == 2) sendAiChat("Forge complete: " + items + ". Claim and queue your next craft.");
				else sendAiChat("Hey! Tumhara Forge ready hai: " + items + "~ Claim karke naya craft start kar lo!");
			} else {
				if (vibe == 1) sendAiChat("Your Forge is done (" + items + ")! Go claim it before you waste Forge time~");
				else if (vibe == 2) sendAiChat("Forge ready to claim: " + items + ". Queue your next Forge slot.");
				else sendAiChat("Hey! Your Forge finished: " + items + "~ Go grab it and start the next craft!");
			}
		}
	}

	// --- Full Live HUD Capture (BossBar + Scoreboard + Ordered Tab + 2.5s Warp Guard!) ---

	private void scanLiveHud(Minecraft mc) {
		if (!NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) return;

		String detectedProfile = (SBInfo.getInstance() != null && SBInfo.getInstance().currentProfile != null)
			? SBInfo.getInstance().currentProfile.trim() : "";

		boolean ironmanSeen = false;
		String purseSeen = null, bitsSeen = null, bankSeen = null, petSeen = null, mayorSeen = null;
		String eventSeen = "", slayerQuestSeen = "", godPotSeen = null, cookieSeen = null, dungeonSeen = "";
		String tabMithril = null, tabGem = null, tabGlacite = null;
		int tabMp = 0, sbLvlSeen = 0, tabHotm = 0;
		Map<String, String> crystalsSeen = new LinkedHashMap<String, String>();

		// 1. Live BossBar Capture (Reads EVENT MITHRIL GOURMAND, 2x Powder, Boss HP, etc.!)
		String bossBarSeen = "";
		try {
			if (BossStatus.bossName != null && BossStatus.statusBarTime > 0) {
				bossBarSeen = McQueenEconomyTracker.stripVisualJunk(BossStatus.bossName);
				String bbLow = bossBarSeen.toLowerCase(Locale.US);
				if (bbLow.contains("2x powder")) eventSeen = "2x Powder";
				else if (bbLow.contains("event ") || bbLow.contains("goblin raid") || bbLow.contains("raffle")
					|| bbLow.contains("mithril gourmand") || bbLow.contains("gone with the wind") || bbLow.contains("better together")) {
					eventSeen = bossBarSeen;
				}
			}
		} catch (Exception ignored) {}

		// 2. Scoreboard Capture (Purse, Bits, Ironman, Slayer Quest, Jacob's Contest, Events)
		Scoreboard sb = mc.theWorld.getScoreboard();
		if (sb != null) {
			ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
			if (obj != null) {
				List<Score> scores = new ArrayList<Score>(sb.getSortedScores(obj));
				Collections.reverse(scores); // Top-to-bottom order so multi-line Slayer Quest & Jacob read cleanly
				boolean inSlayer = false;
				boolean inJacob = false;
				StringBuilder slayerBuf = new StringBuilder();
				for (Score sc : scores) {
					if (sc == null || sc.getPlayerName() == null || sc.getPlayerName().startsWith("#")) continue;
					String line = ScorePlayerTeam.formatPlayerName(sb.getPlayersTeam(sc.getPlayerName()), sc.getPlayerName());
					String stripped = McQueenEconomyTracker.stripVisualJunk(line);
					String clean = McQueenCrystalTracker.stripClean(line);

					if (clean.contains("ironman")) ironmanSeen = true;
					Matcher pm = PURSE_PATTERN.matcher(clean);
					if (pm.find()) purseSeen = pm.group(1);
					Matcher bm = BITS_PATTERN.matcher(clean);
					if (bm.find()) bitsSeen = bm.group(1);
					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));

					if (clean.equals("slayer quest")) {
						inSlayer = true;
						continue;
					} else if (inSlayer) {
						if (stripped.isEmpty() || clean.contains("mc.fakepixel") || clean.contains("purse:") || clean.contains("bits:")) {
							inSlayer = false;
						} else {
							if (slayerBuf.length() > 0) slayerBuf.append(" | ");
							slayerBuf.append(stripped);
							if (slayerBuf.length() > 70) inSlayer = false;
						}
					}

					if (clean.startsWith("event:")) {
						String ev = stripped.replaceFirst("(?i)^event:\\s*", "").trim();
						if (!ev.isEmpty()) eventSeen = ev;
					} else if (clean.contains("2x powder")) eventSeen = "2x Powder";
					else if (clean.contains("jacob's contest") || clean.contains("jacobs contest")) {
						inJacob = true;
						if (eventSeen.isEmpty()) eventSeen = "Jacob's Contest";
					} else if (inJacob && eventSeen.equals("Jacob's Contest") && !clean.contains("remaining") && stripped.length() > 2 && stripped.length() < 28) {
						eventSeen = "Jacob's Contest (" + stripped + ")";
						inJacob = false;
					}
				}
				slayerQuestSeen = slayerBuf.toString();
			}
		}

		// 3. Ordered Tab Scan (2-Line Pet, Profile, Bank, MP, SB Lv, HotM/Powders, God Pot, Cookie, 5 Crystals, Dungeons)
		if (mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> rawInfos = mc.getNetHandler().getPlayerInfoMap();
			if (rawInfos != null && !rawInfos.isEmpty()) {
				List<NetworkPlayerInfo> sorted = new ArrayList<NetworkPlayerInfo>(rawInfos);
				Collections.sort(sorted, new Comparator<NetworkPlayerInfo>() {
					@Override
					public int compare(NetworkPlayerInfo a, NetworkPlayerInfo b) {
						String ta = (a != null && a.getPlayerTeam() != null && a.getPlayerTeam().getRegisteredName() != null) ? a.getPlayerTeam().getRegisteredName() : "";
						String tb = (b != null && b.getPlayerTeam() != null && b.getPlayerTeam().getRegisteredName() != null) ? b.getPlayerTeam().getRegisteredName() : "";
						int cmp = ta.compareToIgnoreCase(tb);
						if (cmp != 0) return cmp;
						String na = (a != null && a.getGameProfile() != null && a.getGameProfile().getName() != null) ? a.getGameProfile().getName() : "";
						String nb = (b != null && b.getGameProfile() != null && b.getGameProfile().getName() != null) ? b.getGameProfile().getName() : "";
						return na.compareToIgnoreCase(nb);
					}
				});

				boolean expectPetNextLine = false;
				StringBuilder dgBuf = new StringBuilder();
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
						if (!stripped.isEmpty() && !clean.equals("none") && !clean.startsWith("no pet") && !clean.contains(":")) petSeen = stripped;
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
					if (mpm.find()) { try { tabMp = Integer.parseInt(mpm.group(1).replace(",", "")); } catch (NumberFormatException ignored) {} }
					Matcher sbm = SB_LEVEL_PATTERN.matcher(clean);
					if (sbm.find()) { try { sbLvlSeen = Math.max(sbLvlSeen, Integer.parseInt(sbm.group(1))); } catch (NumberFormatException ignored) {} }
					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));

					if (clean.contains("hotm") || clean.contains("heart of the mountain")) {
						Matcher hm = HOTM_TIER_PATTERN.matcher(clean);
						if (hm.find()) { int t = parseRomanOrInt(hm.group(1)); if (t >= 1 && t <= 15) tabHotm = Math.max(tabHotm, t); }
					}
					if (clean.contains("mithril powder:")) tabMithril = clean.replace("mithril powder:", "").trim();
					else if (clean.contains("gemstone powder:")) tabGem = clean.replace("gemstone powder:", "").trim();
					else if (clean.contains("glacite powder:")) tabGlacite = clean.replace("glacite powder:", "").trim();

					if (clean.startsWith("god potion:")) godPotSeen = stripped.replaceFirst("(?i)^god potion:\\s*", "").trim();
					else if (clean.startsWith("cookie buff:") || clean.startsWith("booster cookie:")) cookieSeen = stripped.replaceFirst("(?i)^(?:cookie buff|booster cookie):\\s*", "").trim();

					Matcher cry = CRYSTAL_PATTERN.matcher(clean);
					if (cry.find()) crystalsSeen.put(capitalize(cry.group(1)), capitalizeWords(cry.group(2)));

					if (clean.startsWith("secrets found:") || clean.startsWith("crypts:") || clean.startsWith("dungeon:") || clean.startsWith("class:")) {
						if (dgBuf.length() > 0) dgBuf.append(" | ");
						dgBuf.append(stripped);
					}
				}
				dungeonSeen = dgBuf.toString();
			}
		}

		// Handle Profile Switch with 2.5s Warp Guard so Main & Ironman data NEVER mix!
		if (!detectedProfile.isEmpty() && !detectedProfile.equalsIgnoreCase(currentProfileName)) {
			if (dirty) { saveProfiles(); dirty = false; }
			currentProfileName = detectedProfile;
			clearChatMemory();
			worldJoinedMs = System.currentTimeMillis();
			pendingJoinGreet = true;
			lastGuiFingerprint = "";
			return;
		}
		if (!canWriteSnapshot()) return;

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
		if (godPotSeen != null) {
			snap.godPotionTimer = godPotSeen;
			long gpMs = parseDurationMs(godPotSeen);
			if (gpMs > 0L && gpMs <= 15L * 60L * 1000L && !godPotWarnedThisSession) {
				godPotWarnedThisSession = true;
				sendAiChat(isHinglish()
					? ("Heads up! Tumhara God Potion sirf " + godPotSeen + " bacha hai—Slayer/grind se pehle check kar lena!")
					: ("Heads up! Your God Potion only has " + godPotSeen + " left—refresh before a big Slayer or grind!"));
			}
		}
		if (cookieSeen != null) snap.boosterCookieTimer = cookieSeen;
		if (!crystalsSeen.isEmpty()) { snap.nucleusCrystals.putAll(crystalsSeen); }
		snap.activeBossBar = bossBarSeen;
		snap.activeEvent = eventSeen;
		snap.activeSlayerQuest = slayerQuestSeen;
		snap.dungeonStatus = dungeonSeen;

		if (eventSeen.toLowerCase(Locale.US).contains("2x powder") && !"2x Powder".equals(lastAlertedEvent)) {
			lastAlertedEvent = "2x Powder";
			sendAiChat(isHinglish()
				? "2x Powder Event active hai! Abhi chests ya Mithril grind best rahega~"
				: "2x Powder Event just went active! Great time to grind chests or Mithril for double powder~");
		} else if (eventSeen.isEmpty()) {
			lastAlertedEvent = "";
		}

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		if (tracker != null && !tracker.getCurrentZone().isEmpty()) snap.currentZone = tracker.getCurrentZone();
		else if (SBInfo.getInstance() != null && SBInfo.getInstance().getLocation() != null) snap.currentZone = SBInfo.getInstance().getLocation();

		int bestMp = Math.max(tabMp, AccessoryBagOverlay.getLastComputedMagicalPower());
		if (bestMp > 0 && bestMp != snap.magicalPower) { snap.magicalPower = bestMp; dirty = true; }
		snap.lastUpdatedMs = System.currentTimeMillis();
	}

	private void scanLiveInventoryAndArmor(Minecraft mc) {
		if (mc.thePlayer == null) return;
		ProfileSnapshot snap = getCurrentSnapshot();

		List<String> armorPlain = new ArrayList<String>();
		List<String> armorDetailed = new ArrayList<String>();
		ItemStack[] arm = mc.thePlayer.inventory.armorInventory;
		for (int i = arm.length - 1; i >= 0; i--) {
			if (arm[i] != null) {
				String real = McQueenEconomyTracker.getRealDisplayName(arm[i]);
				if (!real.isEmpty()) {
					armorPlain.add(real);
					armorDetailed.add(McQueenEconomyTracker.describeItemUpgrades(arm[i]));
				}
			}
		}
		if (!armorPlain.isEmpty() && (!armorPlain.equals(snap.equippedArmor) || !armorDetailed.equals(snap.equippedArmorDetailed))) {
			snap.equippedArmor.clear();
			snap.equippedArmor.addAll(armorPlain);
			snap.equippedArmorDetailed.clear();
			snap.equippedArmorDetailed.addAll(armorDetailed);
			dirty = true;
		}

		List<String> hotbarPlain = new ArrayList<String>();
		List<String> hotbarDetailed = new ArrayList<String>();
		Map<String, Integer> invCounts = new LinkedHashMap<String, Integer>();
		ItemStack[] main = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < main.length; i++) {
			ItemStack st = main[i];
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			if (real.isEmpty() || real.toLowerCase(Locale.US).contains("skyblock menu")) continue;
			if (i < 9) {
				hotbarPlain.add(real);
				hotbarDetailed.add(McQueenEconomyTracker.describeItemUpgrades(st));
			}
			Integer prev = invCounts.get(real);
			invCounts.put(real, (prev == null ? 0 : prev) + Math.max(1, st.stackSize));
		}
		if (!hotbarPlain.isEmpty()) {
			snap.notableItems.clear();
			snap.notableItems.addAll(hotbarPlain);
			snap.hotbarDetailed.clear();
			snap.hotbarDetailed.addAll(hotbarDetailed);
		}
		List<String> compactInv = formatItemCounts(invCounts, 36);
		if (!compactInv.equals(snap.fullInventory)) { snap.fullInventory.clear(); snap.fullInventory.addAll(compactInv); }
	}

	// --- Universal Deep Menu Snapshotter (Reads EVERY SkyBlock Menu Automatically -> ~0 FPS!) ---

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

			// Always let Economy Tracker scan BZ / AH / NPC / Recipes (prices are server-wide!)
			if (economyTracker != null) economyTracker.scanContainer(title, inv, this);

			// Guard profile writes during the 2.5s warp window
			if (!canWriteSnapshot()) return;

			ProfileSnapshot snap = getCurrentSnapshot();

			// 1. UNIVERSAL DEEP CAPTURE: Save compact NBT item + key lore/progress lines for EVERY non-AH/BZ menu!
			if (economyTracker == null || !economyTracker.isEconomyGuiTitle(title)) {
				captureUniversalMenuSnapshot(rawTitle, title, inv, sz, snap);
			}

			// 2. Targeted Structured Extraction (for instant HUD, offline commands & priority math)
			extractStructuredMenuFields(rawTitle, title, inv, sz, snap);
		} catch (Exception ignored) {
		}
	}

	/**
	 * Captures ANY SkyBlock menu generically (HotM perk tree, Skills XP, Commissions, Garden Desk/Composter,
	 * Core Stats, Dungeons, Slayers, Bestiary, Calendar, Museum, etc.) so we NEVER miss new menu details.
	 */
	private void captureUniversalMenuSnapshot(String rawTitle, String titleClean, IInventory inv, int sz, ProfileSnapshot snap) {
		// Skip giant pure-storage menus that already have dedicated storage maps
		if (titleClean.contains("ender chest") || titleClean.contains("backpack")
			|| titleClean.contains("personal vault") || titleClean.contains("accessory bag")
			|| titleClean.startsWith("wardrobe") || titleClean.contains("recipe book")) {
			return;
		}
		List<String> entries = new ArrayList<String>();
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String real = McQueenEconomyTracker.getRealDisplayName(st);
			if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
			if (real.equalsIgnoreCase("close") || real.equalsIgnoreCase("go back")) continue;

			String keyStats = extractKeyLoreSummary(McQueenEconomyTracker.readRawLoreStripped(st), 3);
			String entry = keyStats.isEmpty() ? real : (real + " (" + keyStats + ")");
			entries.add(entry);
			if (entries.size() >= 32) break;
		}
		if (!entries.isEmpty()) {
			String key = rawTitle.length() > 36 ? rawTitle.substring(0, 36).trim() : rawTitle;
			snap.menuSnapshots.put(key, entries);
			// Cap total stored generic menus to 28 (oldest evicted cleanly) so JSON stays compact
			while (snap.menuSnapshots.size() > 28) {
				String firstKey = snap.menuSnapshots.keySet().iterator().next();
				snap.menuSnapshots.remove(firstKey);
			}
			dirty = true;
		}
	}

	private static String extractKeyLoreSummary(List<String> loreRaw, int maxLines) {
		if (loreRaw == null || loreRaw.isEmpty()) return "";
		List<String> picked = new ArrayList<String>();
		for (String line : loreRaw) {
			if (line == null || line.isEmpty()) continue;
			String low = line.toLowerCase(Locale.US);
			if (low.startsWith("click to") || low.startsWith("right-click") || low.startsWith("left-click")
				|| low.startsWith("shift-click") || low.startsWith("right click") || low.equals("maxed!")) continue;
			boolean useful = line.contains("%") || line.contains("/") || line.contains(":")
				|| low.contains("level ") || low.contains("tier ") || low.contains("xp")
				|| low.contains("unlocked") || low.contains("locked") || low.contains("selected")
				|| low.contains("active") || low.contains("ready") || low.contains("cooldown")
				|| low.contains("bonus") || low.contains("fortune") || low.contains("speed")
				|| low.contains("strength") || low.contains("damage") || low.contains("pristine");
			if (useful) {
				String clean = line.length() > 58 ? (line.substring(0, 55) + "...") : line;
				picked.add(clean);
				if (picked.size() >= maxLines) break;
			}
		}
		return joinList(picked, "; ");
	}

	private void extractStructuredMenuFields(String rawTitle, String title, IInventory inv, int sz, ProfileSnapshot snap) {
		// SkyBlock Menu (Selected Pet, SB Level)
		if (title.equals("skyblock menu")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String disp = McQueenEconomyTracker.getRealDisplayName(st).toLowerCase(Locale.US);
				List<String> lcList = McQueenEconomyTracker.readRawLoreClean(st);
				List<String> lrList = McQueenEconomyTracker.readRawLoreStripped(st);
				for (int li = 0; li < lcList.size(); li++) {
					String lc = lcList.get(li);
					if (disp.contains("pets") && lc.startsWith("selected pet:")) {
						String p = lrList.get(li).replaceFirst("(?i)selected\\s*pet:\\s*", "").trim();
						if (!p.isEmpty() && !p.equalsIgnoreCase("none")) { snap.activePet = p; dirty = true; }
					}
					Matcher sbm = SB_LEVEL_PATTERN.matcher(lc);
					if (sbm.find()) { try { int lv = Integer.parseInt(sbm.group(1)); if (lv > snap.skyblockLevel) { snap.skyblockLevel = lv; dirty = true; } } catch (NumberFormatException ignored) {} }
				}
			}
			return;
		}

		// Pets Menu (Full Pet Collection with Held Item & Candy + Active Pet!)
		if (title.equals("pets") || title.startsWith("pets (")) {
			Set<String> seenPets = new LinkedHashSet<String>(snap.allPets);
			for (int i = 10; i < Math.min(sz, 44); i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String real = McQueenEconomyTracker.getRealDisplayName(st);
				if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
				if (!PET_LVL_LINE_PATTERN.matcher(real).matches() && !McQueenEconomyTracker.getSkyblockId(st).startsWith("PET")) continue;
				List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);
				seenPets.add(McQueenEconomyTracker.describeItemUpgrades(st));
				for (String l : lore) {
					if (l.contains("click to despawn") || l.contains("currently active") || l.contains("currently equipped")) {
						snap.activePet = McQueenEconomyTracker.describeItemUpgrades(st);
						dirty = true;
						break;
					}
				}
			}
			if (!seenPets.isEmpty()) { snap.allPets.clear(); snap.allPets.addAll(seenPets); dirty = true; }
			return;
		}

		// Heart of the Mountain Menu (FIXED "unlocked" vs "locked" + 1.8.9 tile.thinStainedGlass!)
		if (title.contains("heart of the mountain")) {
			int maxTier = 0;
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String dispClean = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
				List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);

				if (dispClean.contains("heart of the mountain")) {
					Matcher dm = HOTM_TIER_PATTERN.matcher(dispClean);
					if (dm.find()) { int t = parseRomanOrInt(dm.group(1)); if (t >= 1 && t <= 15) maxTier = Math.max(maxTier, t); }
					for (String line : lore) {
						if (line.contains("next tier") || line.contains("to reach tier")) continue;
						Matcher hm = HOTM_TIER_PATTERN.matcher(line);
						if (hm.find()) { int t = parseRomanOrInt(hm.group(1)); if (t >= 1 && t <= 15) maxTier = Math.max(maxTier, t); }
					}
				}
				if (dispClean.matches("^tier\\s+([ivxlcdm]+|\\d+)$")) {
					int meta = st.getItemDamage();
					boolean isGlass = McQueenEconomyTracker.isStainedGlassItem(st);
					boolean unlocked = false, locked = false;
					for (String line : lore) {
						if (line.contains("not unlocked") || line.contains("tier locked") || line.equals("locked")
							|| (line.contains("locked") && !line.contains("unlocked"))
							|| line.contains("requires ") || line.contains("xp to unlock")) locked = true;
						else if (line.contains("unlocked") || line.contains("tier reached")) unlocked = true;
					}
					if (isGlass && (meta == 5 || meta == 13)) unlocked = true;
					if (isGlass && (meta == 14 || meta == 7 || meta == 8 || meta == 15)) locked = true;
					if (unlocked && !locked) {
						int t = parseRomanOrInt(dispClean.replaceFirst("^tier\\s+", "").trim());
						if (t >= 1 && t <= 15) maxTier = Math.max(maxTier, t);
					}
				}
				for (String line : lore) {
					if (line.contains("mithril powder:")) { snap.mithrilPowder = line.replace("mithril powder:", "").trim(); dirty = true; }
					else if (line.contains("gemstone powder:")) { snap.gemstonePowder = line.replace("gemstone powder:", "").trim(); dirty = true; }
					else if (line.contains("glacite powder:")) { snap.glacitePowder = line.replace("glacite powder:", "").trim(); dirty = true; }
				}
			}
			if (maxTier > 0 && maxTier != snap.hotmTier) { snap.hotmTier = maxTier; dirty = true; }
			return;
		}

		// The Forge (Passive Forge Timers!)
		if (title.equals("the forge") || title.startsWith("forge")) {
			long now = System.currentTimeMillis();
			Map<String, ForgeJob> updated = new LinkedHashMap<String, ForgeJob>();
			for (int i = 9; i < Math.min(sz, 36); i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String real = McQueenEconomyTracker.getRealDisplayName(st);
				if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
				String low = real.toLowerCase(Locale.US);
				if (low.contains("empty") || low.contains("locked") || low.contains("start new")) continue;
				for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
					if (l.contains("ready!") || l.contains("click to collect")) {
						ForgeJob j = new ForgeJob();
						j.itemName = real.replaceFirst("(?i)^slot\\s*#?\\d+[:\\s-]*", "").trim();
						j.finishAtMs = now;
						j.notified = true;
						updated.put("Slot " + i, j);
						break;
					}
					if (l.contains("time remaining:")) {
						long remMs = parseDurationMs(l.replace("time remaining:", "").trim());
						if (remMs > 0L) {
							ForgeJob j = new ForgeJob();
							j.itemName = real.replaceFirst("(?i)^slot\\s*#?\\d+[:\\s-]*", "").trim();
							j.finishAtMs = now + remMs;
							j.notified = false;
							updated.put("Slot " + i, j);
						}
						break;
					}
				}
			}
			snap.forgeSlots.clear();
			snap.forgeSlots.putAll(updated);
			dirty = true;
			return;
		}

		// Garden Desk & Sub-Menus
		if (title.equals("desk") || title.contains("garden") || title.contains("skymart") || title.contains("visitor")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String low = McQueenEconomyTracker.getRealDisplayName(st).toLowerCase(Locale.US);
				if (low.contains("garden level") || low.contains("desk")) {
					Matcher gl = GARDEN_LVL_PATTERN.matcher(low);
					if (gl.find()) { int lv = parseRomanOrInt(gl.group(1)); if (lv > 0 && lv <= 50) { snap.gardenLevel = Math.max(snap.gardenLevel, lv); dirty = true; } }
				}
				for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
					Matcher lgl = GARDEN_LVL_PATTERN.matcher(l);
					if (lgl.find() && (low.contains("garden") || low.contains("desk"))) {
						int lv = parseRomanOrInt(lgl.group(1));
						if (lv > 0 && lv <= 50) { snap.gardenLevel = Math.max(snap.gardenLevel, lv); dirty = true; }
					}
					Matcher cp = COPPER_PATTERN.matcher(l);
					if (cp.find() && (low.contains("copper") || low.contains("skymart") || low.contains("visitor") || title.equals("desk"))) {
						snap.gardenCopper = cp.group(1);
						dirty = true;
					}
				}
			}
			if (snap.gardenLevel > 0 || !snap.gardenCopper.isEmpty()) {
				snap.gardenSummary = (snap.gardenLevel > 0 ? ("Lv " + snap.gardenLevel) : "")
					+ (!snap.gardenCopper.isEmpty() ? ((snap.gardenLevel > 0 ? " | " : "") + "Copper " + snap.gardenCopper) : "");
			}
		}

		// Experimentation Table & Commissions Daily Auto-Check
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
		if (title.contains("commission")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
					if (l.contains("0 daily bonus") || l.contains("daily bonus: 4/4") || l.contains("all daily bonuses claimed")) {
						if (snap.dailiesDone.add("Daily Commissions")) dirty = true;
						break;
					}
				}
			}
		}

		// Storage Menus (Wardrobe with full NBT upgrades, E-Chest, Backpacks, Vault, Equipment, Accessories, Sacks)
		if (title.startsWith("wardrobe")) {
			int baseSlot = (extractPageNumber(rawTitle) - 1) * 9;
			for (int col = 0; col < 9 && (col + 36) < sz; col++) {
				List<String> pieces = new ArrayList<String>();
				for (int row = 0; row < 4; row++) {
					ItemStack st = inv.getStackInSlot(row * 9 + col);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (McQueenEconomyTracker.isMenuFiller(st, real) || real.toLowerCase(Locale.US).contains("empty slot")) continue;
					pieces.add(McQueenEconomyTracker.describeItemUpgrades(st));
				}
				if (!pieces.isEmpty()) {
					ItemStack btn = inv.getStackInSlot(36 + col);
					boolean equipped = btn != null && McQueenEconomyTracker.getRealDisplayName(btn).toLowerCase(Locale.US).contains("equipped");
					snap.wardrobeSets.put("Slot " + (baseSlot + col + 1), joinList(pieces, ", ") + (equipped ? " [EQUIPPED]" : ""));
					dirty = true;
				}
			}
			return;
		}
		if (title.contains("ender chest")) {
			snap.enderChestPages.put("Page " + extractPageNumber(rawTitle), formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 54)), 45));
			dirty = true;
			return;
		}
		if (title.contains("backpack")) {
			Matcher sm = SLOT_NUM_PATTERN.matcher(rawTitle);
			snap.backpacks.put(sm.find() ? ("Backpack #" + sm.group(1)) : rawTitle, formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 54)), 45));
			dirty = true;
			return;
		}
		if (title.contains("personal vault")) {
			snap.personalVault.clear();
			snap.personalVault.addAll(formatItemCounts(scanStorageSlots(inv, 9, Math.min(sz, 45)), 45));
			dirty = true;
			return;
		}
		if (title.contains("your equipment") || title.equals("equipment")) {
			List<String> eq = new ArrayList<String>();
			for (int slot : new int[]{10, 19, 28, 37}) {
				if (slot >= sz) continue;
				ItemStack st = inv.getStackInSlot(slot);
				if (st == null) continue;
				String real = McQueenEconomyTracker.getRealDisplayName(st);
				if (!McQueenEconomyTracker.isMenuFiller(st, real) && !real.toLowerCase(Locale.US).contains("empty equipment")) {
					eq.add(McQueenEconomyTracker.describeItemUpgrades(st));
				}
			}
			if (!eq.isEmpty()) { snap.equipment.clear(); snap.equipment.addAll(eq); dirty = true; }
			return;
		}
		if (title.contains("accessory bag") || title.contains("thaumaturgy")) {
			if (title.contains("thaumaturgy")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher mpm = TAB_MP_PATTERN.matcher(lc);
						if (mpm.find()) { try { int mp = Integer.parseInt(mpm.group(1).replace(",", "")); if (mp > 0) { snap.magicalPower = mp; dirty = true; } } catch (NumberFormatException ignored) {} }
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
			return;
		}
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
			return;
		}

		// Core Progression Summaries (Skills, Bank, Slayers, Cata, Mayor, Collections, Bestiary, Recipes)
		if (title.contains("your skills")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				Matcher m = SKILL_TITLE_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
				if (m.matches()) { int lv = parseRomanOrInt(m.group(2)); if (lv > 0) { snap.skills.put(capitalize(m.group(1)), lv); dirty = true; } }
			}
		} else if (title.contains("bank")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
					Matcher m = BANK_PATTERN.matcher(line);
					if (m.find()) { snap.bank = m.group(1); dirty = true; break; }
					if (line.contains("current balance:")) { String v = line.replace("current balance:", "").trim(); if (!v.isEmpty()) { snap.bank = v; dirty = true; } }
				}
			}
		} else if (title.contains("slayer")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String disp = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
				for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
					Matcher m = SLAYER_TITLE_PATTERN.matcher(disp + " " + line);
					if (m.find()) { int lv = parseRomanOrInt(m.group(2)); if (lv > 0) { snap.slayers.put(capitalize(m.group(1)), lv); dirty = true; } }
				}
			}
		} else if (title.contains("catacombs") || title.contains("dungeoneering")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				Matcher m = CATA_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
				if (m.find()) { int lv = parseRomanOrInt(m.group(1)); if (lv > 0) { snap.catacombsLevel = lv; dirty = true; } }
			}
		} else if (title.contains("mayor") || title.contains("election") || title.contains("calendar")) {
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
		} else if (title.contains("collection")) {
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
		} else if (title.contains("bestiary")) {
			for (int i = 0; i < sz; i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String d = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
				Matcher bm = BESTIARY_MILESTONE_PATTERN.matcher(d);
				if (bm.find()) { int ms = parseRomanOrInt(bm.group(1)); if (ms > snap.bestiaryMilestone) { snap.bestiaryMilestone = ms; dirty = true; } }
				for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
					Matcher lbm = BESTIARY_MILESTONE_PATTERN.matcher(l);
					if (lbm.find()) { int ms = parseRomanOrInt(lbm.group(1)); if (ms > snap.bestiaryMilestone) { snap.bestiaryMilestone = ms; dirty = true; } }
				}
			}
		} else if (title.contains("recipe book") || title.contains("recipes")) {
			for (int i = 9; i < Math.min(sz, 45); i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null) continue;
				String real = McQueenEconomyTracker.getRealDisplayName(st);
				if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
				String unloc = (st.getItem() != null) ? st.getUnlocalizedName().toLowerCase(Locale.US) : "";
				if (unloc.contains("dye") && st.getItemDamage() == 8) continue;
				boolean locked = false;
				for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
					if (l.contains("not unlocked") || (l.contains("requires ") && l.contains("collection"))) { locked = true; break; }
				}
				if (!locked && !real.toLowerCase(Locale.US).contains("recipes")) {
					snap.unlockedRecipes.add(real);
					if (snap.unlockedRecipes.size() > 300) break;
					dirty = true;
				}
			}
		}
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

	// --- Strict Anti-Player-Chat Filter ---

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

	// --- Chat & ActionBar Listener (ActionBar Unlocked + Powder Ghast/Fallen Star/Goblin/Pest + Rare Drops!) ---

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.message == null) return;
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled) return;

		// Type 2 = ActionBar (Throttled 1x/sec -> live HP, Defense, Mana, Skill XP gain!)
		if (event.type == 2) {
			long now = System.currentTimeMillis();
			if ((now - lastActionBarMs) >= 1000L && canWriteSnapshot()) {
				lastActionBarMs = now;
				String bar = McQueenEconomyTracker.stripVisualJunk(event.message.getUnformattedText());
				if (!bar.isEmpty() && bar.length() <= 140) {
					getCurrentSnapshot().liveActionBar = bar;
				}
			}
			return;
		}

		String rawStripped = McQueenEconomyTracker.stripVisualJunk(event.message.getUnformattedText());
		String clean = McQueenCrystalTracker.stripClean(event.message.getUnformattedText());
		if (clean.isEmpty() || isPlayerChatMessage(rawStripped, clean)) return;

		if (economyTracker != null) economyTracker.onChatClean(clean);

		ProfileSnapshot snap = getCurrentSnapshot();

		// 1. Live Pet, Mayor & Recipe Unlocks
		Matcher sum = CHAT_SUMMON_PET.matcher(rawStripped);
		if (sum.find()) { snap.activePet = sum.group(1).trim(); dirty = true; }
		else {
			Matcher auto = CHAT_AUTOPET.matcher(rawStripped);
			if (auto.find()) { snap.activePet = auto.group(1).trim(); dirty = true; }
			else if (CHAT_DESPAWN_PET.matcher(clean).find()) { snap.activePet = "None"; dirty = true; }
		}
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

		// 2. Time-Sensitive Location Alerts: Powder Ghast, Fallen Star, Golden/Diamond Goblin, Garden Pest!
		if (clean.contains("powder ghast") && (clean.contains("near") || clean.contains("spawn") || clean.contains("spotted") || clean.contains("in the"))) {
			Matcher pg = POWDER_GHAST_LOC.matcher(rawStripped);
			String place = pg.find() ? capitalizeWords(pg.group(1).trim()) : "Dwarven Mines";
			triggerLocationAlert("powder_ghast", place);
			return;
		}
		if (clean.contains("fallen star") && (clean.contains("fell") || clean.contains("landed") || clean.contains("near") || clean.contains("in the"))) {
			Matcher fs = FALLEN_STAR_LOC.matcher(rawStripped);
			String place = fs.find() ? capitalizeWords(fs.group(1).trim()) : "Dwarven Mines";
			triggerLocationAlert("fallen_star", place);
			return;
		}
		if ((clean.contains("golden goblin") || clean.contains("diamond goblin")) && clean.contains("spawn")) {
			triggerLocationAlert("goblin", clean.contains("diamond") ? "Diamond Goblin" : "Golden Goblin");
			return;
		}
		if (clean.contains("pest") && clean.contains("appeared in")) {
			Matcher pm = GARDEN_PEST_LOC.matcher(rawStripped);
			String plot = pm.find() ? pm.group(1).trim() : "your Garden";
			triggerLocationAlert("pest", plot);
			return;
		}

		// 3. Passive Daily Checklist
		if (clean.contains("experimentation table") && (clean.contains("finished") || clean.contains("claimed") || clean.contains("superpairs"))) {
			if (snap.dailiesDone.add("Experimentation Table")) dirty = true;
		}
		if (clean.contains("daily bonus") && clean.contains("commission") && clean.contains("4/4")) {
			if (snap.dailiesDone.add("Daily Commissions")) { dirty = true; triggerReaction("milestone", "4/4 Daily Commissions", false); }
		}
		if (clean.contains("heavy pearl") && (clean.contains("claimed") || clean.contains("received"))) {
			if (snap.dailiesDone.add("Heavy Pearls")) dirty = true;
		}
		if ((clean.contains("fetchur") || clean.contains("puzzler")) && (clean.contains("reward") || clean.contains("coins") || clean.contains("mithril powder"))) {
			if (snap.dailiesDone.add("Fetchur/Puzzler")) dirty = true;
		}

		// 4. HotM Tier Up
		if (clean.contains("heart of the mountain") && clean.contains("tier") && (clean.contains("unlocked") || clean.contains("reached") || clean.contains("upgraded"))) {
			Matcher hm = HOTM_TIER_PATTERN.matcher(clean);
			if (hm.find()) {
				int tier = parseRomanOrInt(hm.group(1));
				if (tier > snap.hotmTier) { snap.hotmTier = tier; dirty = true; triggerReaction("milestone", "HotM Tier " + tier, true); }
			}
		}

		// 5. Real Server-Only Rare Drop Reactions (Useful Whitelist + Trash Blacklist)
		Matcher dropM = DROP_BANNER_START.matcher(rawStripped);
		if (dropM.find()) {
			String payloadRaw = dropM.group(1).replaceAll("\\(.*?\\)", "").trim();
			String payloadClean = payloadRaw.toLowerCase(Locale.US);
			boolean isUltra = clean.startsWith("crazy rare drop") || clean.startsWith("insane drop")
				|| clean.startsWith("pray to rngesus") || clean.startsWith("rngesus incarnate");

			String mega = matchKeyword(payloadClean, MEGA_RNG_KEYWORDS);
			if (mega != null) { triggerReaction("mega_rng", capitalizeWords(mega), true); return; }
			if (isTrashDrop(payloadClean)) return;

			String useful = matchKeyword(payloadClean, USEFUL_DROP_KEYWORDS);
			if (useful != null) { triggerReaction("useful_rng", capitalizeWords(useful), false); return; }
			if (clean.startsWith("pet drop") && !payloadRaw.isEmpty()) { triggerReaction("useful_rng", payloadRaw + " Pet", false); return; }
			if (isUltra && !payloadRaw.isEmpty()) { triggerReaction("mega_rng", payloadRaw, true); return; }
			return;
		}

		// 6. Milestones (SB Level, Skills, Cata, Slayer, Bestiary, Collection, Nucleus)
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
				if ((lvl >= 20 && lvl % 5 == 0) || lvl >= 30) triggerReaction("milestone", sk + " " + lvl, lvl == 50 || lvl == 60);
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

	private void triggerLocationAlert(String type, String placeOrMob) {
		boolean hi = isHinglish();
		int vibe = getVibeIndex();
		String hl = EnumChatFormatting.AQUA + placeOrMob + EnumChatFormatting.WHITE;
		String msg;

		if ("powder_ghast".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "Oye! Powder Ghast " + hl + " pe spawn hua hai—jaldi bhaago wahan warna free Mithril Powder chhoot jayega~";
				else if (vibe == 2) msg = "Powder Ghast spawned at " + hl + ". Move there immediately with a bow for fast Mithril Powder.";
				else msg = "Yay! Powder Ghast " + hl + " pe aaya hai~ Jaldi jao, free Mithril Powder grab kar lo!";
			} else {
				if (vibe == 1) msg = "Hey slowpoke! Powder Ghast just spawned at " + hl + "—sprint there right now for free Mithril Powder~";
				else if (vibe == 2) msg = "Powder Ghast active at " + hl + ". Head over immediately for fast Mithril Powder.";
				else msg = "Quick! A Powder Ghast spawned at " + hl + "~ Hurry over and grab that free Mithril Powder!";
			}
		} else if ("fallen_star".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "Fallen Star " + hl + " pe gira hai—jao Starfall loot lo before koi aur le jaye~";
				else if (vibe == 2) msg = "Fallen Star landed at " + hl + ". Good for Starfall and Fallen Star commissions.";
				else msg = "Fallen Star " + hl + " pe land hua hai~ Starfall grab kar lo!";
			} else {
				if (vibe == 1) msg = "Fallen Star dropped at " + hl + "~ Race over there before everyone steals the Starfall!";
				else if (vibe == 2) msg = "Fallen Star active at " + hl + ". Ideal for Starfall or commission progress.";
				else msg = "A Fallen Star landed at " + hl + "~ Go snag the Starfall!";
			}
		} else if ("goblin".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = hl + " spawn hua hai!! Jaldi maaro warna bhaag jayega~";
				else if (vibe == 2) msg = hl + " spawned nearby—eliminate it immediately for bonus Mithril Powder.";
				else msg = "Ooh! " + hl + " spawn hua hai—jaldi kill karke free Powder le lo~";
			} else {
				if (vibe == 1) msg = "Don't miss it—a " + hl + " just popped out! Smack it before it runs away~";
				else if (vibe == 2) msg = hl + " spawned. Kill it quickly for free Mithril Powder.";
				else msg = "Nice! A " + hl + " spawned right near you—grab that bonus Powder~";
			}
		} else {
			if (hi) {
				if (vibe == 1) msg = "Pest " + hl + " mein ghus gaya hai! Jaldi vacuum karo warna Farming Fortune gir jayegi~";
				else if (vibe == 2) msg = "Garden Pest spawned in " + hl + ". Clear it soon to protect Farming Fortune.";
				else msg = "Heads up! Plot " + hl + " mein Pest aaya hai—vacuum karke free drops lo~";
			} else {
				if (vibe == 1) msg = "A Pest invaded " + hl + "! Go vacuum it before it wrecks your Farming Fortune~";
				else if (vibe == 2) msg = "Garden Pest detected in " + hl + ". Clear it to avoid Fortune loss.";
				else msg = "Heads up! A Pest spawned in " + hl + "~ Clear it for bonus Farming drops!";
			}
		}
		sendAiChat(msg);
	}

	private static String matchKeyword(String text, String[] list) {
		for (String kw : list) { if (text.contains(kw)) return kw; }
		return null;
	}

	private static boolean isTrashDrop(String payloadClean) {
		for (String junk : TRASH_DROP_BLACKLIST) {
			if (payloadClean.equals(junk) || payloadClean.startsWith(junk + " ") || payloadClean.endsWith(" " + junk) || payloadClean.contains(" " + junk + " ")) return true;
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
			if (hi) msg = (vibe == 1) ? ("WHOA!! " + detail + " drop ho gaya?! Itna insane RNG kahan se laaye ho~ jaldi slot lock kar lo!")
				: ((vibe == 2) ? ("Massive RNG hit: " + detail + ". Lock it with /mq slotlock and plan keeping vs selling.")
				: ("OHH HUGE GG!! Tumne " + detail + " drop kar liya!! So proud of your grind~"));
			else msg = (vibe == 1) ? ("NO WAY—you actually dropped " + detail + "?! Save some RNG for the rest of us, grinder~")
				: ((vibe == 2) ? ("Major RNG drop: " + detail + ". Lock the slot immediately and evaluate keeping vs selling.")
				: ("HUGE GG!! You just dropped " + detail + "!! All that grinding paid off~"));
		} else if ("useful_rng".equals(type)) {
			if (hi) msg = (vibe == 1) ? ("Oho! " + detail + " drop~ Nice luck! Aise hi grind karte raho toh jaldi rich ban jaoge~")
				: ((vibe == 2) ? ("Solid drop: " + detail + ". Useful for Forge/progression or coins.")
				: ("Nice drop!! " + detail + " mil gaya—bahut kaam ka drop hai, GG~"));
			else msg = (vibe == 1) ? ("Ooh, a " + detail + " drop~ Look at that luck waking up! Keep farming~")
				: ((vibe == 2) ? ("Useful drop logged: " + detail + ". Great progression material.")
				: ("Nice GG!! You got a " + detail + "—super useful drop, keep it up~"));
		} else if ("sblvl".equals(type)) {
			if (hi) msg = (vibe == 1) ? (detail + " unlocked~ Nice! Ab aise hi aage badho, warna main taunt maarna shuru kar dungi!")
				: ((vibe == 2) ? (detail + " reached. Solid permanent Health & Strength gain.")
				: ("Yay! Congrats on hitting " + detail + "~ Tumhara profile har din stronger ho raha hai!"));
			else msg = (vibe == 1) ? ("Look at you hitting " + detail + "~ Keep that pace up before I tease you for slacking~")
				: ((vibe == 2) ? (detail + " achieved. Clean permanent stat upgrade.")
				: ("Woohoo! Congrats on " + detail + "!! Your profile is glowing up fast~"));
		} else if ("nucleus".equals(type)) {
			if (hi) msg = (vibe == 1) ? "Nucleus run done~ Alloy mila ya phir bas Ruby se kaam chalana pada? Next run mein pakka luck chamkega!"
				: ((vibe == 2) ? "Crystal Nucleus run complete. Check loot and chain your next run."
				: "Nice Crystal Nucleus clear! Har run tumhe Divan's Alloy ke aur paas le jata hai~");
			else msg = (vibe == 1) ? "Nucleus run cleared~ Did you snag an Alloy or did RNG troll you again?"
				: ((vibe == 2) ? "Crystal Nucleus run completed. Good rhythm—keep chaining runs."
				: "Awesome Nucleus clear! Every run gets you closer to that dream drop~");
		} else {
			if (hi) msg = (vibe == 1) ? ("Oho, " + detail + "! Finally progress dikh raha hai—chalo ab agle milestone pe attack karo~")
				: ((vibe == 2) ? (detail + " completed. Clean milestone—stay focused on your next upgrade.")
				: ("GG on " + detail + "! Bahut badhiya grind chal raha hai, aise hi lage raho~"));
			else msg = (vibe == 1) ? ("Ooh, " + detail + "! Look who's actually locking in today—don't stop now~")
				: ((vibe == 2) ? (detail + " achieved. Strong milestone—keep stacking upgrades.")
				: ("GG on " + detail + "!! You're crushing it today—keep that momentum going~"));
		}
		sendAiChat(msg);
	}

	// --- Personalized Non-Repeating Priority Engine ---

	public List<String> buildRankedPriorities() {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> tasks = new ArrayList<String>();
		boolean hi = isHinglish();
		long now = System.currentTimeMillis();

		List<String> readyForge = new ArrayList<String>();
		for (ForgeJob j : snap.forgeSlots.values()) { if (j != null && j.finishAtMs > 0L && now >= j.finishAtMs) readyForge.add(j.itemName); }
		if (!readyForge.isEmpty()) {
			tasks.add(hi ? ("Forge Ready (" + joinList(readyForge, ", ") + ") — claim karke naya Forge craft start karo!")
				: ("Forge Ready (" + joinList(readyForge, ", ") + ") — claim it and queue your next craft!"));
		}
		if (!snap.activeEvent.isEmpty()) {
			String evLow = snap.activeEvent.toLowerCase(Locale.US);
			if (evLow.contains("2x powder")) tasks.add(hi ? "Abhi 2x Powder live hai! Jaldi CH chests ya Mithril grind karo!" : "2x Powder is live! Grind CH chests or Mithril now for double powder!");
			else if (evLow.contains("jacob")) tasks.add(hi ? (snap.activeEvent + " live hai — Garden mein medal grab kar lo!") : (snap.activeEvent + " is live — hop into Garden for medals!"));
		}

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) {
			McQueenExtrasUtil.CraftGoal g = ex.getActiveGoal();
			int done = 0;
			for (McQueenExtrasUtil.GoalItem gi : g.items) { if (gi.currentQty >= gi.targetQty) done++; }
			tasks.add(hi ? ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — isko finish karo!")
				: ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — keep pushing this!"));
		}

		String mayor = (snap.mayorName != null) ? snap.mayorName.toLowerCase(Locale.US) : "";
		if (mayor.contains("cole")) tasks.add(hi ? "Mayor Cole active hai! Commissions + Powder/Gemstone grind best rahega." : "Mayor Cole is active! Prioritize Commissions, Powder, and Mining Fiestas.");
		else if (mayor.contains("aatrox")) tasks.add(hi ? "Mayor Aatrox active hai! Saste Slayers + extra XP push karo." : "Mayor Aatrox is active! Take advantage of cheaper Slayers & +25% Slayer XP.");
		else if (mayor.contains("paul")) tasks.add(hi ? "Mayor Paul active hai! +10 Dungeon score + 20% sasta chest — Catacombs runs best hain." : "Mayor Paul is active! Run Catacombs for easy S+ and 20% cheaper chests.");
		else if (mayor.contains("finnegan")) tasks.add(hi ? "Mayor Finnegan active hai! Garden Visitors, Pests aur Farming contests best hain." : "Mayor Finnegan is active! Great time for Garden Visitors, Pests & Contests.");
		else if (mayor.contains("derpy")) tasks.add(hi ? "Mayor Derpy active hai (+50% Skill XP)! Apne lowest skills push karo!" : "Mayor Derpy is active (+50% Skill XP)! Grind your lowest skills now.");

		boolean commsDone = snap.dailiesDone.contains("Daily Commissions");
		boolean expDone = snap.dailiesDone.contains("Experimentation Table");

		if (snap.hotmTier > 0 && snap.hotmTier < 7 && !commsDone) {
			tasks.add(hi ? ("HotM " + snap.hotmTier + " pe ho — 4x Daily Commissions finish karke HotM 7 jaldi unlock karo.")
				: ("You're HotM " + snap.hotmTier + " — finish your 4x Daily Commissions to rush HotM 7."));
		}
		if (!expDone) {
			tasks.add(hi ? "Aaj ka Experimentation Table baki hai — free Enchanting XP + T7 book chance mat chhodo."
				: "Experimentation Table is still pending today — grab your free Enchanting XP & T7 chance.");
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
				tasks.add(hi ? ("Lowest core skill " + lowSkill + " hai — thoda grind karke Skill Avg & SB XP badhao!")
					: ("Your lowest core skill is " + lowSkill + " — leveling it boosts Skill Avg & SB XP fast!"));
			}
		}
		if (snap.gardenLevel > 0) {
			tasks.add(hi ? ("Garden Lv " + snap.gardenLevel + " — Visitors & Crop Milestones push karke Farming Fortune badhao.")
				: ("Garden Lv " + snap.gardenLevel + " — serve Visitors & push Crop Milestones for Fortune."));
		}
		if (tasks.isEmpty()) {
			tasks.add(hi ? "Menus (/skills, /hotm, /desk, Wardrobe) kholo ya /mq ask <question> pucho!"
				: "Open /skills, /hotm, /desk & Wardrobe or run /mq ask <question>!");
		}
		return tasks;
	}

	private static String findLowestMainSkill(Map<String, Integer> skills) {
		String[] core = new String[]{"Farming", "Mining", "Combat", "Foraging", "Fishing", "Enchanting", "Alchemy"};
		String bestName = "";
		int bestLvl = 999;
		for (String k : core) { Integer v = skills.get(k); if (v != null && v > 0 && v < bestLvl) { bestLvl = v; bestName = k + " " + v; } }
		return bestName;
	}

	public void sendSuggestionToChat(boolean manual) {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> list = buildRankedPriorities();
		if (list.isEmpty()) return;

		int idx = snap.suggestionRotation % list.size();
		String chosen = list.get(idx);
		if (!manual && chosen.equals(snap.lastSuggestionText) && list.size() > 1) {
			idx = (idx + 1) % list.size();
			chosen = list.get(idx);
		}
		if (!manual && chosen.equals(snap.lastSuggestionText)) return;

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
		}
		if (vibe == 1) return manual ? ("Alright " + prof + " (" + modeTag + ") grinder, listen up~") : ("Look who's back on " + prof + " (" + modeTag + ")~");
		if (vibe == 2) return prof + " (" + modeTag + ") brief:";
		return manual ? ("Hey! Here's what looks best for " + prof + " (" + modeTag + ") right now~") : ("Welcome back to " + prof + " (" + modeTag + ")~");
	}

	// --- Instant Local Utility Commands (Zero API Calls, 0 FPS!) ---

	private String tryHandleInstantLocalCommand(String q) {
		String low = q.toLowerCase(Locale.US).trim();
		boolean hi = isHinglish();
		if (low.equals("status") || low.equals("stats") || low.equals("debug") || low.equals("memory")) return buildStatusSummary();
		if (low.equals("clear") || low.equals("clear memory") || low.equals("reset chat")) {
			clearChatMemory();
			return hi ? "Chat memory clear kar di! Ab fresh conversation shuru karte hain~" : "Cleared our recent chat memory! Ready for a fresh topic~";
		}
		if (low.startsWith("find ")) return searchPlayerStorage(q.substring(5).trim(), hi);
		if (low.equals("dupes") || low.equals("duplicates") || low.equals("duplicate talismans") || low.equals("check dupes")) return findDuplicateAccessories(hi);
		if (low.equals("prices") || low.equals("cache")) return economyTracker.lookupItemSummary("", hi);
		if (low.startsWith("price ")) return economyTracker.lookupItemSummary(q.substring(6).trim(), hi);
		if (low.equals("compare") || low.equals("deal") || low.equals("ah deal")) return economyTracker.formatLastAuctionSummary(hi, getCurrentSnapshot().ironman);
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
		sb.append("\n- Deep Menus Cached (").append(s.menuSnapshots.size()).append("): ").append(trimListString(new ArrayList<String>(s.menuSnapshots.keySet()), 150));
		sb.append("\n- Storage: Wardrobe ").append(s.wardrobeSets.size()).append(", E-Chest ").append(s.enderChestPages.size())
			.append(" pgs, Backpacks ").append(s.backpacks.size()).append(", Pets ").append(s.allPets.size())
			.append(", Recipes ").append(s.unlockedRecipes.size()).append(", Forge ").append(s.forgeSlots.size());
		sb.append("\n- HUD: Event=").append(s.activeEvent.isEmpty() ? "None" : s.activeEvent)
			.append(" | GodPot=").append(s.godPotionTimer.isEmpty() ? "?" : s.godPotionTimer)
			.append(" | Dailies=").append(s.dailiesDone.isEmpty() ? "None" : s.dailiesDone.toString())
			.append(" | Prices=").append(economyTracker != null ? economyTracker.getCachedPriceCount() : 0);
		return sb.toString();
	}

	private String searchPlayerStorage(String query, boolean hi) {
		if (query == null || query.trim().isEmpty()) return "Usage: /mq ask find <item name>";
		String qLow = query.trim().toLowerCase(Locale.US);
		ProfileSnapshot s = getCurrentSnapshot();
		List<String> hits = new ArrayList<String>();

		collectMatches(s.equippedArmorDetailed, "Equipped Armor", qLow, hits);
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
			return hi ? ("'" + query + "' scanned storage mein nahi mila! Unscanned E-Chest/Backpack ek baar open kar lo.")
				: ("Couldn't find '" + query + "' in scanned storage! Open any unscanned E-Chest/Backpack page once.");
		}
		StringBuilder sb = new StringBuilder("Found '" + query + "' (" + hits.size() + "):");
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
				String fam = item.toLowerCase(Locale.US).replaceAll("[^a-z0-9\\s]", "").replaceAll("\\b(talisman|ring|artifact|relic|heirloom)\\b", "").replaceAll("\\s+", " ").trim();
				if (fam.isEmpty()) continue;
				List<String> list = families.get(fam);
				if (list == null) { list = new ArrayList<String>(); families.put(fam, list); }
				list.add(item + " (" + e.getKey() + ")");
			}
		}
		if (families.isEmpty()) return hi ? "Accessory Bag abhi scan nahi hua! Ek baar open karo, phir /mq ask dupes run karo~" : "Open your Accessory Bag once, then run /mq ask dupes~";
		List<String> dupes = new ArrayList<String>();
		for (Map.Entry<String, List<String>> e : families.entrySet()) { if (e.getValue().size() > 1) dupes.add(capitalizeWords(e.getKey()) + ": " + joinList(e.getValue(), " + ")); }
		if (dupes.isEmpty()) return hi ? ("Clean! Koi duplicate accessory family nahi mili (MP: " + s.magicalPower + ")~") : ("Clean! No duplicate accessory families detected (MP: " + s.magicalPower + ")~");
		StringBuilder sb = new StringBuilder(hi ? "Duplicate Accessories (0 extra MP):" : "Duplicate Accessories found (0 extra MP):");
		for (int i = 0; i < Math.min(6, dupes.size()); i++) sb.append("\n- ").append(dupes.get(i));
		return sb.toString();
	}

	// --- Hybrid /mq ask <question> (TLS 1.2 + Failover Gemini API + 5-Turn Memory + Smart Menu Routing!) ---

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
		if (instant != null) { lastReply = instant; deliverAnswer(instant, openGuiOnFinish); return; }

		McQueenAssistantConfig c = cfg();
		final String apiKey = sanitizeApiKey(c != null ? c.geminiApiKey : "");
		final String primaryModel = sanitizeModelId(c != null ? c.geminiModel : "");

		if (apiKey.isEmpty()) { String offline = generateOfflineAnswer(q); lastReply = offline; deliverAnswer(offline, openGuiOnFinish); return; }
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

				final String errTag = (!success && finalRes != null && finalRes.errorReason != null && !finalRes.errorReason.isEmpty()) ? (" [" + finalRes.errorReason + "]") : "";
				final String finalAnswer = success
					? finalRes.text.trim()
					: (generateOfflineAnswer(q) + (isHinglish() ? (" (Offline backup" + errTag + ")") : (" (Offline fallback" + errTag + ")")));
				final String diagModel = lastTriedModel;
				final String diagnosticLine = (!success && finalRes != null && finalRes.errorReason != null && !finalRes.errorReason.isEmpty()) ? finalRes.errorReason : "";

				lastReply = finalAnswer;
				Minecraft.getMinecraft().addScheduledTask(new Runnable() {
					@Override
					public void run() {
						if (!diagnosticLine.isEmpty()) {
							McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "AI Live Error (" + diagModel + "): " + EnumChatFormatting.YELLOW + diagnosticLine);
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
			if (openGui || Minecraft.getMinecraft().currentScreen == null) NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();
		}
	}

	// --- Smart Prompt Packing (Routes Top 3 Relevant Universal Deep Menu Snapshots + Live HUD!) ---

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
			.append(" helping the player on FAKEPIXEL SKYBLOCK (Minecraft 1.8.9). ").append(langDesc)
			.append(" Keep replies concise (3-5 short lines, plain text, no markdown stars). ")
			.append("STRICT FAKEPIXEL RULES: Rely on the player's scanned stats/menus below, never tell an Ironman to buy on AH/BZ, never invent Hypixel market prices if missing from the Fakepixel cache, and never assume Hypixel-only updates that differ from Fakepixel.\n\n");

		sb.append("LIVE PLAYER HUD & SNAPSHOT:\n");
		sb.append("- Profile: ").append(s.profileName).append(" (").append(s.ironman ? "IRONMAN" : "Normal").append(")");
		if (s.skyblockLevel > 0) sb.append(" | SB Lv: ").append(s.skyblockLevel);
		sb.append("\n- Purse: ").append(s.purse).append(" | Bank: ").append(s.bank).append(" | Bits: ").append(s.bits);
		sb.append("\n- Zone: ").append(s.currentZone).append(" | Active Pet: ").append(s.activePet).append(" | MP: ").append(s.magicalPower);
		if (!s.powerStone.isEmpty()) sb.append(" (").append(s.powerStone).append(")");
		sb.append("\n- Mayor: ").append(s.mayorName).append(s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")"));
		if (!s.activeEvent.isEmpty()) sb.append(" | Event: ").append(s.activeEvent);
		if (!s.activeBossBar.isEmpty() && !s.activeBossBar.equalsIgnoreCase(s.activeEvent)) sb.append(" | BossBar: ").append(s.activeBossBar);
		sb.append("\n- HotM: ").append(s.hotmTier);
		if (!"0".equals(s.mithrilPowder) || !"0".equals(s.gemstonePowder)) {
			sb.append(" (Mithril ").append(s.mithrilPowder).append(", Gem ").append(s.gemstonePowder);
			if (!"0".equals(s.glacitePowder)) sb.append(", Glacite ").append(s.glacitePowder);
			sb.append(")");
		}
		sb.append(" | Cata: ").append(s.catacombsLevel);
		if (s.bestiaryMilestone > 0) sb.append(" | Bestiary MS: ").append(s.bestiaryMilestone);
		if (!s.gardenSummary.isEmpty()) sb.append(" | Garden: ").append(s.gardenSummary);
		sb.append("\n");

		if (!s.liveActionBar.isEmpty()) sb.append("- Live ActionBar: ").append(s.liveActionBar).append("\n");
		if (!s.activeSlayerQuest.isEmpty()) sb.append("- Active Slayer Quest: ").append(s.activeSlayerQuest).append("\n");
		if (!s.dungeonStatus.isEmpty()) sb.append("- Live Dungeon: ").append(s.dungeonStatus).append("\n");
		if (!s.godPotionTimer.isEmpty() || !s.boosterCookieTimer.isEmpty()) {
			sb.append("- Buffs: GodPot=").append(s.godPotionTimer.isEmpty() ? "?" : s.godPotionTimer)
				.append(" | Cookie=").append(s.boosterCookieTimer.isEmpty() ? "?" : s.boosterCookieTimer).append("\n");
		}
		if (!s.nucleusCrystals.isEmpty()) sb.append("- Nucleus Crystals: ").append(s.nucleusCrystals.toString()).append("\n");
		if (!s.dailiesDone.isEmpty()) sb.append("- Dailies Completed Today (DO NOT re-suggest): ").append(s.dailiesDone.toString()).append("\n");

		List<String> armShow = !s.equippedArmorDetailed.isEmpty() ? s.equippedArmorDetailed : s.equippedArmor;
		List<String> hotShow = !s.hotbarDetailed.isEmpty() ? s.hotbarDetailed : s.notableItems;
		if (!armShow.isEmpty()) sb.append("- Equipped Armor (NBT): ").append(trimListString(armShow, 360)).append("\n");
		if (!s.equipment.isEmpty()) sb.append("- Equipment (NBT): ").append(trimListString(s.equipment, 260)).append("\n");
		if (!hotShow.isEmpty()) sb.append("- Hotbar (NBT): ").append(trimListString(hotShow, 360)).append("\n");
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

		// Smartly attach storage/pets/recipes when relevant
		if (containsAny(qLow, "armor", "wardrobe", "gear", "setup", "chest", "echest", "ender", "backpack", "vault", "storage", "have", "inv", "weapon", "item", "upgrade", "damage", "ehp", "use", "wear", "craft", "sell")) {
			if (!s.wardrobeSets.isEmpty()) sb.append("- Wardrobe: ").append(trimMapString(s.wardrobeSets, 380)).append("\n");
			if (!s.enderChestPages.isEmpty()) sb.append("- Ender Chest: ").append(trimNestedMap(s.enderChestPages, 360)).append("\n");
			if (!s.backpacks.isEmpty()) sb.append("- Backpacks: ").append(trimNestedMap(s.backpacks, 280)).append("\n");
			if (!s.personalVault.isEmpty()) sb.append("- Vault: ").append(trimListString(s.personalVault, 180)).append("\n");
			if (!s.sacks.isEmpty()) sb.append("- Sacks: ").append(trimMapString(s.sacks, 200)).append("\n");
		}
		if (containsAny(qLow, "pet", "pets", "damage", "mining", "farming", "slayer", "dungeon", "combat", "setup", "best") && !s.allPets.isEmpty()) {
			sb.append("- Owned Pets: ").append(trimListString(s.allPets, 300)).append("\n");
		}
		if (containsAny(qLow, "recipe", "craft", "unlock", "collection", "ironman", "make")) {
			if (!s.collections.isEmpty()) sb.append("- Collections: ").append(trimMapString(s.collections, 240)).append("\n");
			if (!s.unlockedRecipes.isEmpty()) sb.append("- Unlocked Recipes (").append(s.unlockedRecipes.size()).append("): ").append(trimListString(new ArrayList<String>(s.unlockedRecipes), 260)).append("\n");
		}

		// Attach Top 3 Relevant Universal Deep Menu Snapshots (HotM perk tree, Skills XP, Commissions, Garden Desk, Core Stats, etc.!)
		appendRelevantMenuSnapshots(sb, s.menuSnapshots, qLow);

		// Attach Fakepixel Economy Cache only for economy/price/buy questions
		if (economyTracker != null) {
			String econCtx = economyTracker.buildEconomyPromptContext(userQuestion, s.ironman);
			if (!econCtx.isEmpty()) sb.append("\n").append(econCtx);
		}

		sb.append("\nPLAYER QUESTION: ").append(userQuestion);
		return sb.toString();
	}

	private static void appendRelevantMenuSnapshots(StringBuilder sb, Map<String, List<String>> menus, String qLow) {
		if (menus == null || menus.isEmpty()) return;
		List<Map.Entry<String, Integer>> scored = new ArrayList<Map.Entry<String, Integer>>();
		for (Map.Entry<String, List<String>> e : menus.entrySet()) {
			if (e.getValue() == null || e.getValue().isEmpty()) continue;
			String tLow = e.getKey().toLowerCase(Locale.US);
			int score = 0;
			if (tLow.contains("heart of the mountain") && containsAny(qLow, "hotm", "mining", "powder", "perk", "tree", "drill", "mithril", "gem", "hollow", "next")) score += 10;
			if (tLow.contains("skill") && containsAny(qLow, "skill", "xp", "level", "farming", "mining", "combat", "foraging", "fishing", "enchanting", "next")) score += 9;
			if (tLow.contains("commission") && containsAny(qLow, "commission", "comm", "hotm", "mining", "daily", "dwarven", "hollow", "next")) score += 9;
			if ((tLow.contains("desk") || tLow.contains("garden") || tLow.contains("crop") || tLow.contains("composter") || tLow.contains("visitor") || tLow.contains("plot"))
				&& containsAny(qLow, "garden", "farm", "crop", "desk", "composter", "copper", "visitor", "plot", "jacob", "money", "coin")) score += 10;
			if ((tLow.contains("stats") || tLow.contains("profile") || tLow.contains("equipment"))
				&& containsAny(qLow, "stat", "damage", "dmg", "ehp", "crit", "strength", "fortune", "speed", "pristine", "magic find", "why", "low")) score += 10;
			if ((tLow.contains("dungeon") || tLow.contains("catacombs")) && containsAny(qLow, "dungeon", "cata", "floor", "f7", "class", "mage", "bers", "arch", "tank", "healer")) score += 10;
			if (tLow.contains("slayer") && containsAny(qLow, "slayer", "rev", "eman", "enderman", "voidgloom", "sven", "tara", "blaze", "boss")) score += 10;
			if (tLow.contains("bestiary") && containsAny(qLow, "bestiary", "combat", "level", "xp", "sb")) score += 9;
			if (tLow.contains("forge") && containsAny(qLow, "forge", "drill", "mithril", "titanium", "craft", "money")) score += 9;
			// Direct word match against menu title
			for (String tok : tLow.split("\\s+")) {
				if (tok.length() >= 4 && qLow.contains(tok)) score += 6;
			}
			if (score > 0) scored.add(new java.util.AbstractMap.SimpleEntry<String, Integer>(e.getKey(), score));
		}
		Collections.sort(scored, new Comparator<Map.Entry<String, Integer>>() {
			@Override
			public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
				return b.getValue().compareTo(a.getValue());
			}
		});
		int attached = 0;
		for (Map.Entry<String, Integer> sc : scored) {
			List<String> vals = menus.get(sc.getKey());
			if (vals == null || vals.isEmpty()) continue;
			sb.append("- Menu [").append(sc.getKey()).append("]: ").append(trimListString(vals, 420)).append("\n");
			if (++attached >= 3) break;
		}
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
		try { return callGeminiApi(apiKey, model, prompt, history, false); }
		catch (SSLException sslEx) {
			try { return callGeminiApi(apiKey, model, prompt, history, true); }
			catch (Exception retryEx) { return new GeminiCallResult(null, "SSL: " + shortException(retryEx), 0); }
		} catch (Exception ex) { return new GeminiCallResult(null, shortException(ex), 0); }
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
			if (economyTracker != null && economyTracker.getLastInspectedAuction() != null) return economyTracker.formatLastAuctionSummary(hi, s.ironman);
		}
		if (q.contains("money") || q.contains("coin") || q.contains("paisa") || q.contains("rich")) {
			return s.ironman
				? (hi ? ("Ironman NPC coins: 1) Garden Melon/Pumpkin/Wart, 2) HotM 7 Gemstone mining, 3) End Nodes. Purse: " + s.purse + "~")
					: ("Ironman NPC coins: 1) Garden Melon/Pumpkin/Wart, 2) HotM 7 Gemstone mining, 3) End Nodes. Purse: " + s.purse + "~"))
				: (hi ? (mode + " coins (Purse " + s.purse + ", HotM " + s.hotmTier + "): 1) CH Gemstone Mining / Nucleus, 2) Garden farming, 3) F7 Dungeons!")
					: (mode + " coins (Purse " + s.purse + ", HotM " + s.hotmTier + "): 1) CH Gemstone Mining & Nucleus, 2) Garden farming, 3) F7 Dungeons!"));
		}
		if (q.contains("mining") || q.contains("hotm") || q.contains("powder") || q.contains("hollow") || q.contains("drill")) {
			McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
			int ms = (ex != null) ? ex.getLiveMiningSpeed() : 0;
			return hi ? ("Mining (HotM " + s.hotmTier + ", MS " + ms + "): 1) Daily 4x Commissions, 2) /mq ticks se agla speed breakpoint check karo, 3) CH Powder grind karo!")
				: ("Mining (HotM " + s.hotmTier + ", MS " + ms + "): 1) Finish 4x Daily Commissions, 2) Run /mq ticks for your next breakpoint, 3) Grind CH Powder!");
		}

		List<String> prios = buildRankedPriorities();
		StringBuilder out = new StringBuilder(buildGreetingOpener(s.profileName, mode, true));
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

	private static long parseDurationMs(String text) {
		if (text == null || text.trim().isEmpty()) return 0L;
		Matcher m = DURATION_PATTERN.matcher(text.trim());
		if (!m.find()) return 0L;
		long sec = 0L;
		try {
			if (m.group(1) != null) sec += Long.parseLong(m.group(1)) * 86400L;
			if (m.group(2) != null) sec += Long.parseLong(m.group(2)) * 3600L;
			if (m.group(3) != null) sec += Long.parseLong(m.group(3)) * 60L;
			if (m.group(4) != null) sec += Long.parseLong(m.group(4));
		} catch (NumberFormatException ignored) {}
		return sec * 1000L;
	}

	private static int extractPageNumber(String title) {
		if (title == null) return 1;
		Matcher m = PAGE_NUM_PATTERN.matcher(title);
		if (m.find()) { try { return Math.max(1, Integer.parseInt(m.group(1))); } catch (NumberFormatException ignored) {} }
		return 1;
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
