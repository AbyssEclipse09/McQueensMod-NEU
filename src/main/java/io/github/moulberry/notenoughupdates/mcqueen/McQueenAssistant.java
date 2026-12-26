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
 * - 100% dynamic custom name everywhere via getAiName() (/mq ai name <Name> or /mq settings) + Vibe + English/Hinglish.
 * - 100% passive, zero extra packets, ~0 FPS: reads Scoreboard, ordered multi-line Tab, raw server NBT Inventory/Armor
 *   (ignores Item Customizer renames), and every opened menu (Wardrobe, E-Chest pages, Backpacks, Equipment, Pets,
 *   Accessory Bag/MP, Sacks, Vault, HotM, Skills, Slayers, Dungeons, Bestiary, SB Level, Unlocked Recipes, Collections,
 *   Bank, Mayor, Garden, Minions, Commissions, Essence, Museum, Rep, Stash) per profile (Main vs Ironman).
 * - Built-in Fakepixel Economy Tracker (McQueenEconomyTracker) for live NPC/BZ/AH prices & AH Buy-vs-Craft verdicts.
 * - Hybrid Brain: Instant Offline Commands (find/dupes/price/compare/clear), 5-Turn Chat Memory, Proactive Big-Event
 *   Reactions, Java 8 Android TLS 1.2 SSL Fix, and Automatic 503/429 Model Failover.
 */
public class McQueenAssistant {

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

		// Extended universal profile memory (backwards-compatible with older JSON files)
		public int skyblockLevel = 0;
		public String glacitePowder = "0";
		public String powerStone = "";
		public int bestiaryMilestone = 0;
		public String unlockedRecipesSummary = "";
		public int fairySouls = 0;
		public String minionSummary = "";
		public String gardenSummary = "";
		public String museumSummary = "";
		public String factionRep = "";
		public String stashSummary = "";
		public String dailyResetDate = "";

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
			if (glacitePowder == null) glacitePowder = "0";
			if (powerStone == null) powerStone = "";
			if (unlockedRecipesSummary == null) unlockedRecipesSummary = "";
			if (minionSummary == null) minionSummary = "";
			if (gardenSummary == null) gardenSummary = "";
			if (museumSummary == null) museumSummary = "";
			if (factionRep == null) factionRep = "";
			if (stashSummary == null) stashSummary = "";
			if (dailyResetDate == null) dailyResetDate = "";
		}
	}

	private static class ChatTurn {
		final String userQuestion;
		final String assistantReply;

		ChatTurn(String userQuestion, String assistantReply) {
			this.userQuestion = userQuestion;
			this.assistantReply = assistantReply;
		}
	}

	private static class GeminiCallResult {
		final String text;
		final String errorReason;
		final int httpCode;

		GeminiCallResult(String text, String errorReason, int httpCode) {
			this.text = text;
			this.errorReason = errorReason;
			this.httpCode = httpCode;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String[] FAILOVER_MODELS = new String[]{
		"gemini-helium",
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
	private static final Pattern HOTM_TIER_PATTERN = Pattern.compile("(?:heart of the mountain\\s*(?:tier|lvl|level)?|current tier:?|tier)\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern MAYOR_PATTERN = Pattern.compile("mayor\\s+(cole|aatrox|paul|diana|marina|derpy|jerry|finn?egan|foxy|diaz|barry|scorpius)", Pattern.CASE_INSENSITIVE);
	private static final Pattern COLLECTION_PATTERN = Pattern.compile("^([a-z][a-z\\s]{2,22})\\s+([ivxlcdm]+|\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern PAGE_NUM_PATTERN = Pattern.compile("\\((\\d+)\\s*/\\s*\\d+\\)");
	private static final Pattern SLOT_NUM_PATTERN = Pattern.compile("slot\\s*#?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BESTIARY_MILESTONE_PATTERN = Pattern.compile("bestiary\\s*milestone\\s*([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern FAIRY_SOULS_PATTERN = Pattern.compile("fairy\\s*souls?[:\\s]+(\\d+)\\s*/\\s*\\d+", Pattern.CASE_INSENSITIVE);
	private static final Pattern POWER_STONE_PATTERN = Pattern.compile("selected\\s*power[:\\s]+([a-z\\s]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SUMMON_PET = Pattern.compile("you\\s+summoned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_DESPAWN_PET = Pattern.compile("you\\s+despawned\\s+your\\s+(.+?)!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_AUTOPET = Pattern.compile("autopet\\s+equipped\\s+your\\s+(.+?)(?:!|\\s+view\\s+rule)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_RECIPE_UNLOCK = Pattern.compile("you\\s+unlocked\\s+(?:the\\s+)?(.+?)\\s+recipe!", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SB_LVLUP = Pattern.compile("skyblock\\s+level\\s+up.*?(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SKILL_LVLUP = Pattern.compile("skill\\s+level\\s+up\\s+([a-z]+).*?(\\d+)", Pattern.CASE_INSENSITIVE);

	private static final String[] BIG_RNG_KEYWORDS = new String[]{
		"shadow fury", "giant's sword", "giants sword", "necron's handle", "necrons handle",
		"implosion", "wither shield", "shadow warp", "warden heart", "judgement core",
		"divan's alloy", "divans alloy", "overflux capacitor", "scatha", "quick claw",
		"phoenix", "scroll", "dark claymore", "chimera", "fatal tempo", "enrager"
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
	private String lastGreetedProfile = "";
	private long lastGreetTimeMs = 0L;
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

	public McQueenEconomyTracker getEconomyTracker() {
		return economyTracker;
	}

	private McQueenAssistantConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenAssistant : null;
	}

	// --- 100% Dynamic Name Control (Fallback only when name box is empty) ---

	public String getAiName() {
		McQueenAssistantConfig c = cfg();
		if (c == null || c.assistantName == null || c.assistantName.trim().isEmpty()) {
			return "Aria";
		}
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
		if (isHinglish()) {
			sendAiChat("Yay! Ab se tum mujhe " + EnumChatFormatting.LIGHT_PURPLE + clean + EnumChatFormatting.WHITE + " bula sakte ho~ Ready to grind?");
		} else {
			sendAiChat("Ooh, I love it! Call me " + EnumChatFormatting.LIGHT_PURPLE + clean + EnumChatFormatting.WHITE + " from now on~ Ready to grind?");
		}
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

	public synchronized void clearChatMemory() {
		chatHistory.clear();
	}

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
		if (dirty) {
			saveProfiles();
			dirty = false;
		}
		if (economyTracker != null && economyTracker.isDirty()) {
			economyTracker.save();
		}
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

		// Every 10 ticks (~0.5s): Lightweight throttled chest scanner (skips work if GUI unchanged -> ~0 FPS)
		if (tickCounter % 10 == 0) {
			scanOpenedMenus(mc);
		}

		// Every 20 ticks (~1s): Passive live scoreboard, ordered Tab, and raw-NBT inventory/armor scan
		if (tickCounter % 20 == 0) {
			scanLiveTabAndScoreboard(mc);
			scanLiveInventoryAndArmor(mc);
		}

		// Auto-greet & suggest priorities ~3.5s after joining SkyBlock or switching profile
		if (pendingJoinGreet && c.autoGreetOnJoin && (System.currentTimeMillis() - worldJoinedMs) >= 3500L) {
			pendingJoinGreet = false;
			if (NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) {
				long now = System.currentTimeMillis();
				boolean profileSwitched = !currentProfileName.equalsIgnoreCase(lastGreetedProfile);
				boolean cooldownOver = (now - lastGreetTimeMs) >= (12L * 60L * 1000L);
				if (profileSwitched || cooldownOver) {
					lastGreetedProfile = currentProfileName;
					lastGreetTimeMs = now;
					sendSuggestionToChat(false);
				}
			}
		}

		// Save dirty profile snapshots & Fakepixel economy cache periodically (~15s)
		if (tickCounter % 300 == 0) {
			if (dirty) {
				saveProfiles();
				dirty = false;
			}
			if (economyTracker != null && economyTracker.isDirty()) {
				economyTracker.save();
			}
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
		int tabMp = 0;
		int sbLvlSeen = 0;

		Scoreboard sb = mc.theWorld.getScoreboard();
		if (sb != null) {
			ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
			if (obj != null) {
				Collection<Score> scores = sb.getSortedScores(obj);
				for (Score sc : scores) {
					if (sc == null || sc.getPlayerName() == null || sc.getPlayerName().startsWith("#")) continue;
					ScorePlayerTeam team = sb.getPlayersTeam(sc.getPlayerName());
					String line = ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName());
					String clean = McQueenCrystalTracker.stripClean(line);

					if (clean.contains("ironman")) ironmanSeen = true;

					Matcher pm = PURSE_PATTERN.matcher(clean);
					if (pm.find()) purseSeen = pm.group(1);

					Matcher bm = BITS_PATTERN.matcher(clean);
					if (bm.find()) bitsSeen = bm.group(1);

					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));
				}
			}
		}

		// Ordered Tab Scan (Fixes 2-Line Pet Widget: "Pet:" followed on next line by "[Lvl X] <Pet>")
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

					// 2-line Pet widget check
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
							String candidate = petm.group(1).trim();
							if (!candidate.isEmpty() && !candidate.equalsIgnoreCase("none") && !candidate.equalsIgnoreCase("no pet")) {
								petSeen = candidate;
							} else if (candidate.isEmpty()) {
								expectPetNextLine = true;
							}
						} else if (petSeen == null && PET_LVL_LINE_PATTERN.matcher(stripped).matches()) {
							// Standalone [Lvl X] Pet line in Tab widget
							petSeen = stripped;
						}
					}

					Matcher prm = TAB_PROFILE_PATTERN.matcher(clean);
					if (prm.find() && detectedProfile.isEmpty()) {
						detectedProfile = capitalize(prm.group(1));
					}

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

					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));
				}
			}
		}

		if (!detectedProfile.isEmpty() && !detectedProfile.equalsIgnoreCase(currentProfileName)) {
			currentProfileName = detectedProfile;
			clearChatMemory();
			pendingJoinGreet = true;
			worldJoinedMs = System.currentTimeMillis() - 1500L;
		}

		ProfileSnapshot snap = getCurrentSnapshot();
		snap.profileName = currentProfileName;
		if (ironmanSeen && !snap.ironman) {
			snap.ironman = true;
			dirty = true;
		}
		if (purseSeen != null) snap.purse = purseSeen;
		if (bitsSeen != null) snap.bits = bitsSeen;
		if (bankSeen != null && !bankSeen.equals(snap.bank)) {
			snap.bank = bankSeen;
			dirty = true;
		}
		if (petSeen != null && !petSeen.isEmpty() && !petSeen.equals(snap.activePet)) {
			snap.activePet = petSeen;
			dirty = true;
		}
		if (mayorSeen != null && !mayorSeen.isEmpty() && !mayorSeen.equals(snap.mayorName)) {
			snap.mayorName = mayorSeen;
			dirty = true;
		}
		if (sbLvlSeen > 0 && sbLvlSeen != snap.skyblockLevel) {
			snap.skyblockLevel = sbLvlSeen;
			dirty = true;
		}

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		if (tracker != null && !tracker.getCurrentZone().isEmpty()) {
			snap.currentZone = tracker.getCurrentZone();
		} else if (SBInfo.getInstance() != null && SBInfo.getInstance().getLocation() != null) {
			snap.currentZone = SBInfo.getInstance().getLocation();
		}

		int bagMp = AccessoryBagOverlay.getLastComputedMagicalPower();
		int bestMp = Math.max(tabMp, bagMp);
		if (bestMp > 0 && bestMp != snap.magicalPower) {
			snap.magicalPower = bestMp;
			dirty = true;
		}
		snap.lastUpdatedMs = System.currentTimeMillis();
	}

	private void scanLiveInventoryAndArmor(Minecraft mc) {
		if (mc.thePlayer == null) return;
		ProfileSnapshot snap = getCurrentSnapshot();

		// Uses RAW server NBT names so Item Customizer renames NEVER confuse the assistant!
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

		if (!hotbar.isEmpty()) {
			snap.notableItems.clear();
			snap.notableItems.addAll(hotbar);
		}
		List<String> compactInv = formatItemCounts(invCounts, 36);
		if (!compactInv.equals(snap.fullInventory)) {
			snap.fullInventory.clear();
			snap.fullInventory.addAll(compactInv);
		}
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

			// Always let Fakepixel Economy Tracker passively scan BZ / AH / NPC / Recipe GUIs
			if (economyTracker != null) {
				economyTracker.scanContainer(title, inv, this);
			}

			ProfileSnapshot snap = getCurrentSnapshot();

			// 1. SkyBlock Menu (SkyBlock Level, Selected Pet, Fairy Souls)
			if (title.equals("skyblock menu")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenEconomyTracker.getRealDisplayName(st).toLowerCase(Locale.US);
					List<String> loreClean = McQueenEconomyTracker.readRawLoreClean(st);
					List<String> loreRaw = McQueenEconomyTracker.readRawLoreStripped(st);
					for (int li = 0; li < loreClean.size(); li++) {
						String lc = loreClean.get(li);
						String lr = loreRaw.get(li);
						if (disp.contains("pets") && lc.startsWith("selected pet:")) {
							String p = lr.replaceFirst("(?i)selected\\s*pet:\\s*", "").trim();
							if (!p.isEmpty() && !p.equalsIgnoreCase("none")) {
								snap.activePet = p;
								dirty = true;
							}
						}
						Matcher sbm = SB_LEVEL_PATTERN.matcher(lc);
						if (sbm.find()) {
							try {
								int lvl = Integer.parseInt(sbm.group(1));
								if (lvl > snap.skyblockLevel) {
									snap.skyblockLevel = lvl;
									dirty = true;
								}
							} catch (NumberFormatException ignored) {}
						}
						Matcher fm = FAIRY_SOULS_PATTERN.matcher(lc);
						if (fm.find()) {
							try {
								int fs = Integer.parseInt(fm.group(1));
								if (fs > snap.fairySouls) {
									snap.fairySouls = fs;
									dirty = true;
								}
							} catch (NumberFormatException ignored) {}
						}
					}
				}
			}

			// 2. SkyBlock Leveling Menu
			if (title.contains("skyblock leveling") || title.contains("skyblock level")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher sbm = SB_LEVEL_PATTERN.matcher(lc);
						if (sbm.find()) {
							try {
								int lvl = Integer.parseInt(sbm.group(1));
								if (lvl > 0) {
									snap.skyblockLevel = Math.max(snap.skyblockLevel, lvl);
									dirty = true;
								}
							} catch (NumberFormatException ignored) {}
						}
					}
				}
			}

			// 3. Pets Menu (Full Pet Collection + Active Pet Fix!)
			if (title.equals("pets") || title.startsWith("pets (")) {
				Set<String> seenPets = new LinkedHashSet<String>(snap.allPets);
				for (int i = 10; i < Math.min(sz, 44); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					if (!PET_LVL_LINE_PATTERN.matcher(real).matches() && !McQueenEconomyTracker.getSkyblockId(st).startsWith("PET")) {
						continue;
					}
					List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);
					String rarity = extractRarityTag(lore);
					String entry = rarity.isEmpty() ? real : (real + " (" + rarity + ")");
					seenPets.add(entry);
					for (String l : lore) {
						if (l.contains("click to despawn") || l.contains("currently active") || l.contains("currently equipped")) {
							snap.activePet = real;
							dirty = true;
							break;
						}
					}
				}
				if (!seenPets.isEmpty()) {
					snap.allPets.clear();
					snap.allPets.addAll(seenPets);
					dirty = true;
				}
			}

			// 4. Wardrobe Menu (All Armor Sets Across Pages + Equipped Slot)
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
						boolean equipped = false;
						if (btn != null) {
							String bName = McQueenEconomyTracker.getRealDisplayName(btn).toLowerCase(Locale.US);
							if (bName.contains("equipped")) equipped = true;
						}
						String slotKey = "Slot " + (baseSlot + col + 1);
						StringBuilder sb = new StringBuilder();
						for (int k = 0; k < pieces.size(); k++) {
							if (k > 0) sb.append(", ");
							sb.append(pieces.get(k));
						}
						if (equipped) sb.append(" [EQUIPPED]");
						snap.wardrobeSets.put(slotKey, sb.toString());
						dirty = true;
					}
				}
			}

			// 5. Ender Chest Pages (Saves Each Page Individually!)
			if (title.contains("ender chest")) {
				int page = extractPageNumber(rawTitle);
				String pageKey = "Page " + page;
				Map<String, Integer> counts = scanStorageSlots(inv, 9, Math.min(sz, 54));
				snap.enderChestPages.put(pageKey, formatItemCounts(counts, 45));
				dirty = true;
			}

			// 6. Backpacks
			if (title.contains("backpack")) {
				Matcher sm = SLOT_NUM_PATTERN.matcher(rawTitle);
				String bpKey = sm.find() ? ("Backpack #" + sm.group(1)) : rawTitle;
				Map<String, Integer> counts = scanStorageSlots(inv, 9, Math.min(sz, 54));
				snap.backpacks.put(bpKey, formatItemCounts(counts, 45));
				dirty = true;
			}

			// 7. Personal Vault
			if (title.contains("personal vault")) {
				Map<String, Integer> counts = scanStorageSlots(inv, 9, Math.min(sz, 45));
				snap.personalVault.clear();
				snap.personalVault.addAll(formatItemCounts(counts, 45));
				dirty = true;
			}

			// 8. Equipment & Stats
			if (title.contains("your equipment") || title.equals("equipment")) {
				List<String> eq = new ArrayList<String>();
				int[] eqSlots = new int[]{10, 19, 28, 37};
				for (int slot : eqSlots) {
					if (slot >= sz) continue;
					ItemStack st = inv.getStackInSlot(slot);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (!McQueenEconomyTracker.isMenuFiller(st, real) && !real.toLowerCase(Locale.US).contains("empty equipment")) {
						eq.add(real);
					}
				}
				if (!eq.isEmpty()) {
					snap.equipment.clear();
					snap.equipment.addAll(eq);
					dirty = true;
				}
			}

			// 9. Accessory Bag & Thaumaturgy (MP, Power Stone, All Stored Accessories for Dupe Audit)
			if (title.contains("accessory bag") || title.contains("thaumaturgy")) {
				if (title.contains("thaumaturgy")) {
					for (int i = 0; i < sz; i++) {
						ItemStack st = inv.getStackInSlot(i);
						if (st == null) continue;
						for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
							Matcher mpm = TAB_MP_PATTERN.matcher(lc);
							if (mpm.find()) {
								try {
									int mp = Integer.parseInt(mpm.group(1).replace(",", ""));
									if (mp > 0) {
										snap.magicalPower = mp;
										dirty = true;
									}
								} catch (NumberFormatException ignored) {}
							}
							Matcher psm = POWER_STONE_PATTERN.matcher(lc);
							if (psm.find()) {
								snap.powerStone = capitalizeWords(psm.group(1).trim());
								dirty = true;
							}
						}
					}
				} else {
					int page = extractPageNumber(rawTitle);
					List<String> accList = new ArrayList<String>();
					for (int i = 0; i < Math.min(sz, 45); i++) {
						ItemStack st = inv.getStackInSlot(i);
						if (st == null) continue;
						String real = McQueenEconomyTracker.getRealDisplayName(st);
						if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
						accList.add(real);
					}
					if (!accList.isEmpty()) {
						snap.accessoryPages.put("Page " + page, accList);
						dirty = true;
					}
				}
			}

			// 10. Sacks
			if (title.contains("sack")) {
				for (int i = 9; i < Math.min(sz, 45); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					for (String lc : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (lc.startsWith("stored:")) {
							String amt = lc.replace("stored:", "").trim();
							if (!amt.startsWith("0/") && !amt.equals("0")) {
								snap.sacks.put(real, amt);
								dirty = true;
							}
							break;
						}
					}
				}
			}

			// 11. Heart of the Mountain Menu (FIXED Tier + Mithril/Gemstone/Glacite Powder!)
			if (title.contains("heart of the mountain")) {
				int maxUnlockedTier = 0;
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String dispClean = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);

					boolean isHotmIcon = dispClean.contains("heart of the mountain");
					boolean isTierPane = dispClean.startsWith("tier ");
					if (isHotmIcon) {
						for (String line : lore) {
							Matcher hm = HOTM_TIER_PATTERN.matcher(line);
							if (hm.find()) {
								int tier = parseRomanOrInt(hm.group(1));
								if (tier >= 1 && tier <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, tier);
							}
						}
						Matcher dm = HOTM_TIER_PATTERN.matcher(dispClean);
						if (dm.find()) {
							int tier = parseRomanOrInt(dm.group(1));
							if (tier >= 1 && tier <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, tier);
						}
					} else if (isTierPane) {
						boolean unlocked = false;
						boolean locked = false;
						for (String line : lore) {
							if (line.contains("unlocked") && !line.contains("not unlocked")) unlocked = true;
							if (line.contains("locked") || line.contains("requires ")) locked = true;
						}
						int meta = st.getItemDamage();
						String unloc = (st.getItem() != null) ? st.getUnlocalizedName().toLowerCase(Locale.US) : "";
						if (unloc.contains("stained_glass") && (meta == 5 || meta == 13)) {
							unlocked = true; // Lime/Green glass = unlocked tier
						}
						if (unlocked && !locked) {
							Matcher tm = HOTM_TIER_PATTERN.matcher(dispClean);
							if (tm.find()) {
								int tier = parseRomanOrInt(tm.group(1));
								if (tier >= 1 && tier <= 15) maxUnlockedTier = Math.max(maxUnlockedTier, tier);
							}
						}
					}

					for (String line : lore) {
						if (line.contains("mithril powder:")) {
							snap.mithrilPowder = line.replace("mithril powder:", "").trim();
							dirty = true;
						} else if (line.contains("gemstone powder:")) {
							snap.gemstonePowder = line.replace("gemstone powder:", "").trim();
							dirty = true;
						} else if (line.contains("glacite powder:")) {
							snap.glacitePowder = line.replace("glacite powder:", "").trim();
							dirty = true;
						}
					}
				}
				if (maxUnlockedTier > 0 && maxUnlockedTier != snap.hotmTier) {
					snap.hotmTier = maxUnlockedTier;
					dirty = true;
				}
			}

			// 12. Bestiary Menu
			if (title.contains("bestiary")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					String dispClean = McQueenCrystalTracker.stripClean(real);
					Matcher bm = BESTIARY_MILESTONE_PATTERN.matcher(dispClean);
					if (bm.find()) {
						int ms = parseRomanOrInt(bm.group(1));
						if (ms > snap.bestiaryMilestone) {
							snap.bestiaryMilestone = ms;
							dirty = true;
						}
					}
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher lbm = BESTIARY_MILESTONE_PATTERN.matcher(l);
						if (lbm.find()) {
							int ms = parseRomanOrInt(lbm.group(1));
							if (ms > snap.bestiaryMilestone) {
								snap.bestiaryMilestone = ms;
								dirty = true;
							}
						}
					}
					if (!McQueenEconomyTracker.isMenuFiller(st, real) && !dispClean.contains("bestiary")) {
						Matcher cm = COLLECTION_PATTERN.matcher(dispClean);
						if (cm.matches()) {
							int tier = parseRomanOrInt(cm.group(2));
							if (tier > 0) {
								snap.bestiaryMobs.put(capitalizeWords(cm.group(1).trim()), tier);
								dirty = true;
							}
						}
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
							if (l.contains("unlocked:") || l.contains("recipes unlocked")) {
								snap.unlockedRecipesSummary = l;
								dirty = true;
							}
						}
						continue;
					}
					if (McQueenEconomyTracker.isMenuFiller(st, real)) continue;
					String unloc = (st.getItem() != null) ? st.getUnlocalizedName().toLowerCase(Locale.US) : "";
					if (unloc.contains("dye") && st.getItemDamage() == 8) continue;
					boolean locked = false;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("not unlocked") || (l.contains("requires ") && l.contains("collection"))) {
							locked = true;
							break;
						}
					}
					if (!locked && !low.contains("recipes") && i >= 9 && i < 45) {
						snap.unlockedRecipes.add(real);
						if (snap.unlockedRecipes.size() > 300) break;
						dirty = true;
					}
				}
			}

			// 14. Skills Menu
			if (title.contains("your skills")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String clean = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					Matcher m = SKILL_TITLE_PATTERN.matcher(clean);
					if (m.matches()) {
						String sk = capitalize(m.group(1));
						int lvl = parseRomanOrInt(m.group(2));
						if (lvl > 0) {
							snap.skills.put(sk, lvl);
							dirty = true;
						}
					}
				}
			}

			// 15. Bank Menu
			if (title.contains("bank") || title.contains("personal bank")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher m = BANK_PATTERN.matcher(line);
						if (m.find()) {
							snap.bank = m.group(1);
							dirty = true;
							break;
						}
						if (line.contains("current balance:")) {
							String val = line.replace("current balance:", "").trim();
							if (!val.isEmpty()) {
								snap.bank = val;
								dirty = true;
							}
						}
					}
				}
			}

			// 16. Slayer / Maddox Menu
			if (title.contains("slayer")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					for (String line : McQueenEconomyTracker.readRawLoreClean(st)) {
						Matcher m = SLAYER_TITLE_PATTERN.matcher(disp + " " + line);
						if (m.find()) {
							String slayer = capitalize(m.group(1));
							int lvl = parseRomanOrInt(m.group(2));
							if (lvl > 0) {
								snap.slayers.put(slayer, lvl);
								dirty = true;
							}
						}
					}
				}
			}

			// 17. Catacombs / Dungeons Menu
			if (title.contains("catacombs") || title.contains("dungeoneering")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher m = CATA_PATTERN.matcher(McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st)));
					if (m.find()) {
						int lvl = parseRomanOrInt(m.group(1));
						if (lvl > 0) {
							snap.catacombsLevel = lvl;
							dirty = true;
						}
					}
				}
			}

			// 18. Election / Mayor / Calendar Menu
			if (title.contains("mayor") || title.contains("election") || title.contains("calendar")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					Matcher mm = MAYOR_PATTERN.matcher(disp);
					if (mm.find()) {
						snap.mayorName = capitalize(mm.group(1));
						List<String> lore = McQueenEconomyTracker.readRawLoreClean(st);
						StringBuilder perks = new StringBuilder();
						for (String l : lore) {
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

			// 19. Collections Menu
			if (title.contains("collection")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(McQueenEconomyTracker.getRealDisplayName(st));
					Matcher cm = COLLECTION_PATTERN.matcher(disp);
					if (cm.matches()) {
						String colName = capitalizeWords(cm.group(1).trim());
						if (!colName.equalsIgnoreCase("Go Back") && !colName.equalsIgnoreCase("Close")) {
							snap.collections.put(colName, cm.group(2).toUpperCase(Locale.US));
							dirty = true;
						}
					}
				}
			}

			// 20. Other Progression Menus (Commissions, Garden, Minions, Essence, Museum, Faction Rep, Stash)
			if (title.contains("commission")) {
				List<String> comms = new ArrayList<String>();
				for (int i = 9; i < Math.min(sz, 36); i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					if (real.toLowerCase(Locale.US).contains("commission")) {
						StringBuilder line = new StringBuilder(real);
						for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
							if (l.contains("%") || l.contains("done") || l.contains("completed")) {
								line.append(" (").append(l).append(")");
								break;
							}
						}
						comms.add(line.toString());
					}
				}
				if (!comms.isEmpty()) {
					snap.activeCommissions.clear();
					snap.activeCommissions.addAll(comms);
					dirty = true;
				}
			}
			if (title.contains("garden") || title.contains("crop milestone")) {
				StringBuilder g = new StringBuilder();
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String real = McQueenEconomyTracker.getRealDisplayName(st);
					String low = real.toLowerCase(Locale.US);
					if (low.contains("garden level") || low.contains("copper")) {
						if (g.length() > 0) g.append(" | ");
						g.append(real);
					}
				}
				if (g.length() > 0) {
					snap.gardenSummary = g.toString();
					dirty = true;
				}
			}
			if (title.contains("crafted minions") || title.contains("minion")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("minion slots") || l.contains("unique minions")) {
							snap.minionSummary = l;
							dirty = true;
							break;
						}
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
							if (l.contains("you currently have") || l.contains("owned:") || l.contains("amount:")) {
								snap.essence.put(real, l);
								dirty = true;
								break;
							}
						}
					}
				}
			}
			if (title.contains("museum")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("museum value") || l.contains("items donated")) {
							snap.museumSummary = l;
							dirty = true;
							break;
						}
					}
				}
			}
			if (title.contains("faction") || title.contains("reputation")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String l : McQueenEconomyTracker.readRawLoreClean(st)) {
						if (l.contains("reputation:") || l.contains("mage faction") || l.contains("barbarian faction")) {
							snap.factionRep = l;
							dirty = true;
							break;
						}
					}
				}
			}
		} catch (Exception ignored) {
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

	// --- Chat Listener: Pet Events, Recipes, Dailies, Fakepixel Economy & Big-Event Reactions ---

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled) return;

		String rawStripped = McQueenEconomyTracker.stripVisualJunk(event.message.getUnformattedText());
		String clean = McQueenCrystalTracker.stripClean(event.message.getUnformattedText());
		if (clean.isEmpty()) return;

		if (economyTracker != null) {
			economyTracker.onChatClean(clean);
		}

		ProfileSnapshot snap = getCurrentSnapshot();

		// 1. Live Pet Detection from Chat (Summon / Despawn / Autopet)
		Matcher sum = CHAT_SUMMON_PET.matcher(rawStripped);
		if (sum.find()) {
			snap.activePet = sum.group(1).trim();
			dirty = true;
		} else {
			Matcher auto = CHAT_AUTOPET.matcher(rawStripped);
			if (auto.find()) {
				snap.activePet = auto.group(1).trim();
				dirty = true;
			} else if (CHAT_DESPAWN_PET.matcher(clean).find()) {
				snap.activePet = "None";
				dirty = true;
			}
		}

		// 2. Mayor from chat
		Matcher mm = MAYOR_PATTERN.matcher(clean);
		if (mm.find() && (clean.contains("elected") || clean.contains("current mayor") || clean.contains("is mayor"))) {
			snap.mayorName = capitalize(mm.group(1));
			dirty = true;
		}

		// 3. Unlocked Recipe from chat
		Matcher rec = CHAT_RECIPE_UNLOCK.matcher(rawStripped);
		if (rec.find()) {
			String rName = rec.group(1).trim();
			if (!rName.isEmpty()) {
				snap.unlockedRecipes.add(rName);
				dirty = true;
			}
		}

		// 4. Stash count hint from chat
		if (clean.contains("items stashed away") || clean.contains("materials stashed away")) {
			snap.stashSummary = rawStripped;
			dirty = true;
		}

		// 5. Passive Daily Checklist Tracking (Resets Daily!)
		if (clean.contains("experimentation table") && (clean.contains("finished") || clean.contains("claimed") || clean.contains("superpairs"))) {
			if (snap.dailiesDone.add("Experimentation Table")) dirty = true;
		}
		if (clean.contains("daily bonus") && clean.contains("commission") && clean.contains("4/4")) {
			if (snap.dailiesDone.add("Daily Commissions")) {
				dirty = true;
				triggerReaction("daily", "4/4 Daily Commissions", false);
			}
		}
		if (clean.contains("heavy pearl") && (clean.contains("claimed") || clean.contains("received"))) {
			if (snap.dailiesDone.add("Heavy Pearls")) dirty = true;
		}
		if ((clean.contains("fetchur") || clean.contains("puzzler")) && (clean.contains("reward") || clean.contains("coins") || clean.contains("mithril powder"))) {
			if (snap.dailiesDone.add("Fetchur/Puzzler")) dirty = true;
		}

		// 6. HotM Tier Up from chat
		if (clean.contains("heart of the mountain") && clean.contains("tier") && (clean.contains("unlocked") || clean.contains("reached") || clean.contains("upgraded"))) {
			Matcher hm = HOTM_TIER_PATTERN.matcher(clean);
			if (hm.find()) {
				int tier = parseRomanOrInt(hm.group(1));
				if (tier > snap.hotmTier) {
					snap.hotmTier = tier;
					dirty = true;
					triggerReaction("milestone", "HotM Tier " + tier, false);
				}
			}
		}

		// 7. Proactive Big-Event Reactions (0 FPS, Zero API Quota, 100% Dynamic Name!)
		boolean isDropBanner = clean.contains("crazy rare drop") || clean.contains("insane drop")
			|| clean.contains("pray to rngesus") || clean.contains("rare drop!") || clean.contains("rng meter");
		if (isDropBanner) {
			String matchedBig = findBigRngKeyword(clean);
			if (matchedBig != null) {
				triggerReaction("big_rng", capitalizeWords(matchedBig), true);
				return;
			}
			if (clean.contains("crazy rare drop") || clean.contains("insane drop") || clean.contains("pray to rngesus")) {
				triggerReaction("big_rng", "an RNG drop", true);
				return;
			}
		}

		Matcher sbUp = CHAT_SB_LVLUP.matcher(clean);
		if (sbUp.find()) {
			try {
				int newLvl = Integer.parseInt(sbUp.group(1));
				if (newLvl > snap.skyblockLevel) {
					snap.skyblockLevel = newLvl;
					dirty = true;
				}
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
				boolean major = (lvl >= 20 && lvl % 5 == 0);
				if (major || lvl >= 30) {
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

	private static String findBigRngKeyword(String clean) {
		for (String kw : BIG_RNG_KEYWORDS) {
			if (clean.contains(kw)) return kw;
		}
		return null;
	}

	private void triggerReaction(String type, String detail, boolean bypassCooldown) {
		long now = System.currentTimeMillis();
		if (!bypassCooldown && (now - lastReactionTimeMs) < 12000L) return;
		lastReactionTimeMs = now;

		boolean hi = isHinglish();
		int vibe = getVibeIndex();
		String msg;

		if ("big_rng".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "WHOA!! " + detail + " drop ho gaya?! Itna RNG kahan se chura ke laaye ho~ ab flex karne se pehle MP bhi check kar lena!";
				else if (vibe == 2) msg = "Massive RNG hit: " + detail + ". Lock it with /mq slotlock and evaluate keeping vs selling cleanly.";
				else msg = "OHH GG!! Tumne " + detail + " drop kar liya!! So proud of your grind—is RNG ko celebrate karo~";
			} else {
				if (vibe == 1) msg = "NO WAY—you actually dropped " + detail + "?! Save some RNG for the rest of us, grinder~";
				else if (vibe == 2) msg = "Major RNG drop: " + detail + ". Lock the slot immediately and check whether it upgrades your setup or funds your next goal.";
				else msg = "HUGE GG!! You just dropped " + detail + "!! All that grinding finally paid off—so happy for you~";
			}
		} else if ("sblvl".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = detail + " unlocked~ Nice! Ab aise hi aage badho, warna main taunt maarna shuru kar dungi!";
				else if (vibe == 2) msg = detail + " reached. Solid account progression—extra Health and Strength locked in.";
				else msg = "Yay! Congrats on hitting " + detail + "~ Tumhara profile har din stronger ho raha hai!";
			} else {
				if (vibe == 1) msg = "Look at you hitting " + detail + "~ Not bad at all! Keep that pace up before I tease you for slacking~";
				else if (vibe == 2) msg = detail + " achieved. Clean permanent stat gain—keep knocking out high-XP tasks.";
				else msg = "Woohoo! Congrats on " + detail + "!! Your profile is glowing up so fast—keep going~";
			}
		} else if ("nucleus".equals(type)) {
			if (hi) {
				if (vibe == 1) msg = "Nucleus run done~ Alloy mila ya phir bas Ruby/Sapphire se kaam chalana pada? Agle run mein pakka luck chamkega!";
				else if (vibe == 2) msg = "Crystal Nucleus run complete. Check your loot and reset waypoints if you're chaining runs.";
				else msg = "Nice Crystal Nucleus clear! Har run tumhe Divan's Alloy ke ek step aur paas le jata hai~";
			} else {
				if (vibe == 1) msg = "Nucleus run cleared~ Did you snag an Alloy or did RNG troll you again? Next one's the lucky one!";
				else if (vibe == 2) msg = "Crystal Nucleus run completed. Good rhythm—keep chaining while your lobby routes are fresh.";
				else msg = "Awesome Nucleus clear! Every run gets you closer to that dream drop—keep it up~";
			}
		} else {
			if (hi) {
				if (vibe == 1) msg = "Oho, " + detail + "! Finally progress dikh raha hai—chalo ab agle milestone pe attack karo~";
				else if (vibe == 2) msg = detail + " completed. Clean milestone—stay focused on your top priority next.";
				else msg = "GG on " + detail + "! Bahut badhiya grind chal raha hai, aise hi lage raho~";
			} else {
				if (vibe == 1) msg = "Ooh, " + detail + "! Look who's actually locking in today—don't stop now~";
				else if (vibe == 2) msg = detail + " achieved. Strong milestone—keep stacking these upgrades.";
				else msg = "GG on " + detail + "!! You're crushing it today—keep that momentum going~";
			}
		}
		sendAiChat(msg);
	}

	// --- Offline Ranked Priority Engine (Daily-Aware, Instant, Zero API Needed!) ---

	public List<String> buildRankedPriorities() {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> tasks = new ArrayList<String>();
		boolean hi = isHinglish();

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) {
			McQueenExtrasUtil.CraftGoal g = ex.getActiveGoal();
			int done = 0;
			for (McQueenExtrasUtil.GoalItem gi : g.items) {
				if (gi.currentQty >= gi.targetQty) done++;
			}
			tasks.add(hi
				? ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — isko finish karo!")
				: ("Pinned Goal (" + g.title + "): " + done + "/" + g.items.size() + " mats ready — keep pushing this!"));
		}

		String mayor = (snap.mayorName != null) ? snap.mayorName.toLowerCase(Locale.US) : "";
		if (mayor.contains("cole")) {
			tasks.add(hi
				? "Mayor Cole active hai! CH/Dwarven commissions + Gemstone/Powder grinding karo (Mining Fiesta = 2x drops!)."
				: "Mayor Cole is active! Prioritize Commissions, Gemstone/Powder grinding, and Mining Fiestas.");
		} else if (mayor.contains("aatrox")) {
			tasks.add(hi
				? "Mayor Aatrox chal raha hai! Half-price Slayers + extra XP — abhi Revenant/Enderman Slayer grind best rahega."
				: "Mayor Aatrox is active! Take advantage of cheaper Slayers & +25% Slayer XP for Rev/Voidgloom grinding.");
		} else if (mayor.contains("paul")) {
			tasks.add(hi
				? "Mayor Paul active hai! +10 Dungeon score aur 20% sasta chest — abhi Catacombs/F7 runs best hain."
				: "Mayor Paul is active! Run Catacombs/Dungeons now for easy S+ score and 20% cheaper reward chests.");
		} else if (mayor.contains("diana")) {
			tasks.add(hi
				? "Mayor Diana active hai! Griffin Pet equip karo aur Mythological Burrows farm karo."
				: "Mayor Diana is active! Equip your Griffin Pet and run Mythological Ritual burrows.");
		} else if (mayor.contains("marina")) {
			tasks.add(hi
				? "Mayor Marina active hai! Fishing XP boost + Fishing Festival sharks mat miss karo."
				: "Mayor Marina is active! Great window for Fishing XP and Fishing Festival shark drops.");
		} else if (mayor.contains("derpy")) {
			tasks.add(hi
				? "Mayor Derpy active hai! +50% Skill XP mil raha hai — Alchemy/Enchanting/Foraging/Farming level up karo!"
				: "Mayor Derpy is active (+50% Skill XP & 2x Minion output)! Grind your lowest skills right now.");
		}

		boolean commsDone = snap.dailiesDone.contains("Daily Commissions");
		boolean expDone = snap.dailiesDone.contains("Experimentation Table");

		if (snap.ironman) {
			if (snap.hotmTier > 0 && snap.hotmTier < 7 && !commsDone) {
				tasks.add(hi
					? ("Ironman HotM " + snap.hotmTier + ": Daily 4x Commissions complete karke jaldi HotM 7 unlock karo.")
					: ("Ironman HotM " + snap.hotmTier + ": Do your 4 daily bonus commissions to rush HotM 7."));
			} else {
				List<String> pending = new ArrayList<String>();
				if (!commsDone) pending.add("Daily Commissions");
				if (!expDone) pending.add("Experimentation Table");
				pending.add("Crystal Nucleus / Bestiary");
				tasks.add("Ironman Focus: " + joinList(pending, ", ") + ".");
			}
			if (snap.magicalPower > 0 && snap.magicalPower < 450) {
				tasks.add(hi
					? ("MP abhi " + snap.magicalPower + " hai — Ironman pe easy Redstone Collection + craftable talismans banao.")
					: ("Your MP is " + snap.magicalPower + " — craft missing collection accessories to boost damage cleanly."));
			}
		} else {
			if (snap.magicalPower > 0 && snap.magicalPower < 550) {
				tasks.add(hi
					? ("MP " + snap.magicalPower + " hai — Accessory Bag ke Missing tab se saste talismans leke 550+ MP push karo.")
					: ("Your MP is " + snap.magicalPower + " — grab cheap missing accessories to push past 550+ MP."));
			}
			List<String> pending = new ArrayList<String>();
			if (!expDone) pending.add("Experimentation Table");
			if (!commsDone) pending.add("Daily Commissions");
			pending.add("best coin grind (CH Mining / Garden / F7)");
			tasks.add("Daily Wins: " + joinList(pending, ", ") + ".");
		}

		if (snap.skills.isEmpty()) {
			tasks.add(hi
				? "Tip: Ek baar /skills, /pets, /hotm, Wardrobe aur E-Chest open kar do taaki main tumhara poora profile yaad rakh sakoon!"
				: "Tip: Open /skills, /pets, /hotm, Wardrobe & E-Chest once so I remember your entire profile!");
		}

		return tasks;
	}

	public void sendSuggestionToChat(boolean manual) {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> list = buildRankedPriorities();
		String modeTag = snap.ironman ? "Ironman" : "Main";
		String opener = buildGreetingOpener(snap.profileName, modeTag, manual);
		String top1 = list.isEmpty() ? "" : list.get(0);
		String top2 = list.size() > 1 ? list.get(1) : "";

		String msg = opener + " " + top1 + (top2.isEmpty() ? "" : (" " + top2));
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

		if (low.equals("clear") || low.equals("clear memory") || low.equals("reset chat")) {
			clearChatMemory();
			return hi
				? "Chat memory clear kar di! Ab fresh conversation shuru karte hain~"
				: "Cleared our recent chat memory! Ready for a fresh topic~";
		}
		if (low.startsWith("find ")) {
			String term = q.substring(5).trim();
			return searchPlayerStorage(term, hi);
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

	private String searchPlayerStorage(String query, boolean hi) {
		if (query == null || query.trim().isEmpty()) {
			return "Usage: /mq ask find <item name>";
		}
		String qLow = query.trim().toLowerCase(Locale.US);
		ProfileSnapshot s = getCurrentSnapshot();
		List<String> hits = new ArrayList<String>();

		collectMatches(s.equippedArmor, "Equipped Armor", qLow, hits);
		collectMatches(s.equipment, "Equipment", qLow, hits);
		collectMatches(s.fullInventory, "Inventory", qLow, hits);
		collectMatches(s.personalVault, "Personal Vault", qLow, hits);
		collectMatches(s.allPets, "Pets", qLow, hits);

		for (Map.Entry<String, String> e : s.wardrobeSets.entrySet()) {
			if (e.getValue().toLowerCase(Locale.US).contains(qLow)) {
				hits.add("Wardrobe " + e.getKey() + ": " + e.getValue());
			}
		}
		for (Map.Entry<String, List<String>> e : s.enderChestPages.entrySet()) {
			collectMatches(e.getValue(), "Ender Chest " + e.getKey(), qLow, hits);
		}
		for (Map.Entry<String, List<String>> e : s.backpacks.entrySet()) {
			collectMatches(e.getValue(), e.getKey(), qLow, hits);
		}
		for (Map.Entry<String, List<String>> e : s.accessoryPages.entrySet()) {
			collectMatches(e.getValue(), "Accessory Bag " + e.getKey(), qLow, hits);
		}
		for (Map.Entry<String, String> e : s.sacks.entrySet()) {
			if (e.getKey().toLowerCase(Locale.US).contains(qLow)) {
				hits.add("Sack: " + e.getKey() + " (" + e.getValue() + ")");
			}
		}

		if (hits.isEmpty()) {
			return hi
				? ("'" + query + "' tumhare scanned storage mein nahi mila! Agar woh kisi E-Chest page ya Backpack mein hai toh ek baar us page ko open kar lo.")
				: ("Couldn't find '" + query + "' in your scanned storage! Open any unscanned E-Chest page or Backpack once so I remember it.");
		}
		StringBuilder sb = new StringBuilder();
		sb.append("Found '").append(query).append("' (").append(hits.size()).append("):");
		for (int i = 0; i < Math.min(8, hits.size()); i++) {
			sb.append("\n- ").append(hits.get(i));
		}
		return sb.toString();
	}

	private static void collectMatches(List<String> items, String source, String qLow, List<String> hits) {
		if (items == null) return;
		for (String it : items) {
			if (it != null && it.toLowerCase(Locale.US).contains(qLow)) {
				hits.add(source + ": " + it);
			}
		}
	}

	private String findDuplicateAccessories(boolean hi) {
		ProfileSnapshot s = getCurrentSnapshot();
		Map<String, List<String>> families = new LinkedHashMap<String, List<String>>();
		for (Map.Entry<String, List<String>> e : s.accessoryPages.entrySet()) {
			for (String item : e.getValue()) {
				String fam = normalizeAccessoryFamily(item);
				if (fam.isEmpty()) continue;
				List<String> list = families.get(fam);
				if (list == null) {
					list = new ArrayList<String>();
					families.put(fam, list);
				}
				list.add(item + " (" + e.getKey() + ")");
			}
		}
		if (families.isEmpty()) {
			return hi
				? "Abhi Accessory Bag scan nahi hua hai! Ek baar apna Accessory Bag open karo, phir /mq ask dupes run karo~"
				: "Your Accessory Bag hasn't been scanned yet! Open your Accessory Bag once, then run /mq ask dupes~";
		}
		List<String> dupes = new ArrayList<String>();
		for (Map.Entry<String, List<String>> e : families.entrySet()) {
			if (e.getValue().size() > 1) {
				dupes.add(capitalizeWords(e.getKey()) + ": " + joinList(e.getValue(), " + "));
			}
		}
		if (dupes.isEmpty()) {
			return hi
				? ("Clean! Tumhare scanned Accessory Bag mein koi duplicate talisman family nahi mili (MP: " + s.magicalPower + ")~")
				: ("Clean! No duplicate accessory families detected in your scanned Accessory Bag (MP: " + s.magicalPower + ")~");
		}
		StringBuilder sb = new StringBuilder();
		sb.append(hi ? "Duplicate Accessories mil gaye (0 extra MP dete hain):" : "Duplicate Accessories found (giving 0 extra MP):");
		for (int i = 0; i < Math.min(6, dupes.size()); i++) {
			sb.append("\n- ").append(dupes.get(i));
		}
		return sb.toString();
	}

	private static String normalizeAccessoryFamily(String name) {
		if (name == null) return "";
		String low = name.toLowerCase(Locale.US).replaceAll("[^a-z0-9\\s]", "").trim();
		low = low.replaceAll("\\b(talisman|ring|artifact|relic|heirloom)\\b", "").replaceAll("\\s+", " ").trim();
		return low;
	}

	// --- Hybrid /mq ask <question> (Failover Gemini API + 5-Turn Memory + Offline Fallback) ---

	private static SSLSocketFactory getTls12FallbackFactory() {
		if (cachedTlsFallbackFactory != null) return cachedTlsFallbackFactory;
		try {
			TrustManager[] trustAll = new TrustManager[]{
				new X509TrustManager() {
					@Override
					public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
					@Override
					public void checkClientTrusted(X509Certificate[] chain, String authType) {}
					@Override
					public void checkServerTrusted(X509Certificate[] chain, String authType) {}
				}
			};
			SSLContext sc = SSLContext.getInstance("TLSv1.2");
			sc.init(null, trustAll, new SecureRandom());
			cachedTlsFallbackFactory = sc.getSocketFactory();
			return cachedTlsFallbackFactory;
		} catch (Exception ignored) {
			return null;
		}
	}

	private static String sanitizeApiKey(String raw) {
		if (raw == null) return "";
		String s = raw.trim();
		if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
			s = s.substring(1, s.length() - 1).trim();
		}
		return s.replace("\r", "").replace("\n", "").replace(" ", "");
	}

	private static String sanitizeModelId(String raw) {
		if (raw == null || raw.trim().isEmpty()) return "gemini-helium";
		String s = raw.trim().replace("\r", "").replace("\n", "").replace(" ", "");
		if (s.startsWith("models/")) {
			s = s.substring("models/".length());
		}
		if (s.isEmpty() || s.equalsIgnoreCase("gemini-2.5-flash")) {
			return "gemini-3.5-flash-lite";
		}
		return s;
	}

	private static List<String> buildModelChain(String primaryModel) {
		List<String> chain = new ArrayList<String>();
		String p = sanitizeModelId(primaryModel);
		chain.add(p);
		for (String fb : FAILOVER_MODELS) {
			if (!chain.contains(fb)) {
				chain.add(fb);
			}
		}
		return chain;
	}

	public void askQuestion(final String question, final boolean openGuiOnFinish) {
		if (question == null || question.trim().isEmpty()) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();
			return;
		}
		final String q = question.trim();
		lastQuestion = q;

		// Instant 0-API local commands (clear / find / dupes / price / compare)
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
		synchronized (this) {
			historyCopy = new ArrayList<ChatTurn>(chatHistory);
		}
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
						if (res != null && res.text != null && !res.text.trim().isEmpty()) {
							break;
						}
						if (res != null && (res.httpCode == 401 || res.httpCode == 403)) {
							break;
						}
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
						while (chatHistory.size() > 5) {
							chatHistory.remove(0);
						}
					}
				}

				final String errTag = (!success && finalRes != null && finalRes.errorReason != null && !finalRes.errorReason.isEmpty())
					? (" [" + finalRes.errorReason + "]") : "";
				final String finalAnswer = success
					? finalRes.text.trim()
					: (generateOfflineAnswer(q) + (isHinglish()
						? (" (Offline backup" + errTag + ")")
						: (" (Offline fallback" + errTag + ")")));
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

	// --- Smart Prompt Packing (Protects Free TPM Quota While Using All Scanned Menus!) ---

	private String buildGeminiPrompt(String userQuestion) {
		ProfileSnapshot s = getCurrentSnapshot();
		String qLow = userQuestion.toLowerCase(Locale.US);

		String vibeDesc;
		if (getVibeIndex() == 1) vibeDesc = "playful, lightly teasing, energetic co-op partner";
		else if (getVibeIndex() == 2) vibeDesc = "calm, focused, smart strategist";
		else vibeDesc = "warm, sweet, encouraging co-op partner";

		String langDesc = isHinglish()
			? "Reply in natural casual Hinglish (Hindi written in English script mixed with SkyBlock terms)."
			: "Reply in natural friendly English.";

		StringBuilder sb = new StringBuilder();
		sb.append("You are ").append(getAiName()).append(", a ").append(vibeDesc)
			.append(" helping the player in Fakepixel SkyBlock (Minecraft 1.8.9). ")
			.append(langDesc)
			.append(" Keep your answer concise (3-5 short lines, plain text, no markdown stars). ")
			.append("Tailor strictly to their exact profile stats & mode—never tell an Ironman to buy on AH/BZ, and on Fakepixel NEVER invent Hypixel market prices if a price isn't in the Fakepixel cache below.\n\n");

		sb.append("PLAYER SNAPSHOT:\n");
		sb.append("- Profile: ").append(s.profileName).append(" (").append(s.ironman ? "IRONMAN" : "Normal").append(")");
		if (s.skyblockLevel > 0) sb.append(" | SB Level: ").append(s.skyblockLevel);
		sb.append("\n");
		sb.append("- Purse: ").append(s.purse).append(" | Bank: ").append(s.bank).append(" | Bits: ").append(s.bits).append("\n");
		sb.append("- Zone: ").append(s.currentZone).append(" | Active Pet: ").append(s.activePet)
			.append(" | MP: ").append(s.magicalPower);
		if (!s.powerStone.isEmpty()) sb.append(" (").append(s.powerStone).append(")");
		sb.append("\n");
		sb.append("- Mayor: ").append(s.mayorName).append(s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")")).append("\n");
		sb.append("- HotM: ").append(s.hotmTier);
		if (!"0".equals(s.mithrilPowder) || !"0".equals(s.gemstonePowder)) {
			sb.append(" (Mithril ").append(s.mithrilPowder).append(", Gem ").append(s.gemstonePowder);
			if (!"0".equals(s.glacitePowder)) sb.append(", Glacite ").append(s.glacitePowder);
			sb.append(")");
		}
		sb.append(" | Catacombs: ").append(s.catacombsLevel);
		if (s.bestiaryMilestone > 0) sb.append(" | Bestiary Milestone: ").append(s.bestiaryMilestone);
		sb.append("\n");

		if (!s.dailiesDone.isEmpty()) sb.append("- Dailies Completed Today: ").append(s.dailiesDone.toString()).append("\n");
		if (!s.equippedArmor.isEmpty()) sb.append("- Equipped Armor: ").append(s.equippedArmor.toString()).append("\n");
		if (!s.equipment.isEmpty()) sb.append("- Equipment: ").append(s.equipment.toString()).append("\n");
		if (!s.notableItems.isEmpty()) sb.append("- Hotbar: ").append(s.notableItems.toString()).append("\n");
		if (!s.skills.isEmpty()) sb.append("- Skills: ").append(s.skills.toString()).append("\n");
		if (!s.slayers.isEmpty()) sb.append("- Slayers: ").append(s.slayers.toString()).append("\n");

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) {
			sb.append("- Pinned Goal: ").append(ex.getActiveGoal().title).append("\n");
		}

		boolean wantsStorage = containsAny(qLow, "armor", "wardrobe", "gear", "setup", "chest", "echest", "ender", "backpack", "vault", "storage", "have", "inv", "inventory", "weapon", "item", "upgrade", "use", "wear", "equip", "sell", "craft");
		boolean wantsPets = containsAny(qLow, "pet", "pets", "damage", "mining", "farming", "slayer", "dungeon", "combat", "setup", "best");
		boolean wantsRecipes = containsAny(qLow, "recipe", "craft", "unlock", "collection", "ironman", "make", "how to get");
		boolean wantsProgress = containsAny(qLow, "bestiary", "level", "xp", "minion", "garden", "farm", "fairy", "museum", "essence", "commission", "rep", "crimson", "stash", "next", "what should");

		if (wantsStorage) {
			if (!s.wardrobeSets.isEmpty()) sb.append("- Wardrobe: ").append(trimMapString(s.wardrobeSets, 380)).append("\n");
			if (!s.fullInventory.isEmpty()) sb.append("- Full Inventory: ").append(trimListString(s.fullInventory, 280)).append("\n");
			if (!s.enderChestPages.isEmpty()) sb.append("- Ender Chest: ").append(trimNestedMap(s.enderChestPages, 420)).append("\n");
			if (!s.backpacks.isEmpty()) sb.append("- Backpacks: ").append(trimNestedMap(s.backpacks, 320)).append("\n");
			if (!s.personalVault.isEmpty()) sb.append("- Vault: ").append(trimListString(s.personalVault, 220)).append("\n");
			if (!s.sacks.isEmpty()) sb.append("- Sacks: ").append(trimMapString(s.sacks, 240)).append("\n");
		}
		if (wantsPets && !s.allPets.isEmpty()) {
			sb.append("- Owned Pets: ").append(trimListString(s.allPets, 300)).append("\n");
		}
		if (wantsRecipes) {
			if (!s.collections.isEmpty()) sb.append("- Collections: ").append(trimMapString(s.collections, 260)).append("\n");
			if (!s.unlockedRecipesSummary.isEmpty()) sb.append("- Recipe Book: ").append(s.unlockedRecipesSummary).append("\n");
			if (!s.unlockedRecipes.isEmpty()) {
				sb.append("- Unlocked Recipes (").append(s.unlockedRecipes.size()).append("): ")
					.append(trimListString(new ArrayList<String>(s.unlockedRecipes), 320)).append("\n");
			}
		}
		if (wantsProgress) {
			if (!s.bestiaryMobs.isEmpty()) sb.append("- Bestiary Mobs: ").append(trimMapString(s.bestiaryMobs, 220)).append("\n");
			if (s.fairySouls > 0) sb.append("- Fairy Souls: ").append(s.fairySouls).append("\n");
			if (!s.minionSummary.isEmpty()) sb.append("- Minions: ").append(s.minionSummary).append("\n");
			if (!s.gardenSummary.isEmpty()) sb.append("- Garden: ").append(s.gardenSummary).append("\n");
			if (!s.activeCommissions.isEmpty()) sb.append("- Commissions: ").append(s.activeCommissions.toString()).append("\n");
			if (!s.essence.isEmpty()) sb.append("- Essence: ").append(trimMapString(s.essence, 180)).append("\n");
			if (!s.museumSummary.isEmpty()) sb.append("- Museum: ").append(s.museumSummary).append("\n");
			if (!s.factionRep.isEmpty()) sb.append("- Faction Rep: ").append(s.factionRep).append("\n");
			if (!s.stashSummary.isEmpty()) sb.append("- Stash: ").append(s.stashSummary).append("\n");
		}

		if (economyTracker != null) {
			String econCtx = economyTracker.buildEconomyPromptContext(userQuestion, s.ironman);
			if (!econCtx.isEmpty()) {
				sb.append("\n").append(econCtx);
			}
		}

		sb.append("\nPLAYER QUESTION: ").append(userQuestion);
		return sb.toString();
	}

	private static boolean containsAny(String text, String... words) {
		for (String w : words) {
			if (text.contains(w)) return true;
		}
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
			try {
				return callGeminiApi(apiKey, model, prompt, history, true);
			} catch (Exception retryEx) {
				return new GeminiCallResult(null, "SSL: " + shortException(retryEx), 0);
			}
		} catch (Exception ex) {
			return new GeminiCallResult(null, shortException(ex), 0);
		}
	}

	private GeminiCallResult callGeminiApi(String apiKey, String model, String prompt, List<ChatTurn> history, boolean useTlsFallback) throws Exception {
		String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";
		URL url = new URL(endpoint);
		HttpURLConnection conn = (HttpURLConnection) url.openConnection();
		if (useTlsFallback && (conn instanceof HttpsURLConnection)) {
			SSLSocketFactory sf = getTls12FallbackFactory();
			if (sf != null) {
				((HttpsURLConnection) conn).setSSLSocketFactory(sf);
			}
		} else if (conn instanceof HttpsURLConnection) {
			try {
				SSLContext sc = SSLContext.getInstance("TLSv1.2");
				sc.init(null, null, new SecureRandom());
				((HttpsURLConnection) conn).setSSLSocketFactory(sc.getSocketFactory());
			} catch (Exception ignored) {
			}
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

		JsonObject body = new JsonObject();
		body.add("contents", contents);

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
			while ((line = br.readLine()) != null) {
				resp.append(line);
			}
			br.close();
			bodyText = resp.toString();
		}

		if (code < 200 || code >= 300) {
			return new GeminiCallResult(null, parseApiError(code, bodyText), code);
		}

		JsonObject root = GSON.fromJson(bodyText, JsonObject.class);
		if (root == null || !root.has("candidates")) {
			return new GeminiCallResult(null, "Empty API response", code);
		}
		JsonArray cands = root.getAsJsonArray("candidates");
		if (cands == null || cands.size() == 0) {
			return new GeminiCallResult(null, "No candidates returned", code);
		}
		JsonObject c0 = cands.get(0).getAsJsonObject();
		if (!c0.has("content") || !c0.get("content").isJsonObject()) {
			return new GeminiCallResult(null, "Blocked/empty candidate", code);
		}
		JsonArray rParts = c0.getAsJsonObject("content").getAsJsonArray("parts");
		if (rParts == null || rParts.size() == 0) {
			return new GeminiCallResult(null, "Empty response parts", code);
		}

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
			if (!isThought) {
				if (visibleText.length() > 0) visibleText.append("\n");
				visibleText.append(t);
			}
			if (anyText.length() > 0) anyText.append("\n");
			anyText.append(t);
		}

		String out = visibleText.length() > 0 ? visibleText.toString() : anyText.toString();
		if (out.trim().isEmpty()) {
			return new GeminiCallResult(null, "No text in response", code);
		}
		return new GeminiCallResult(out, null, code);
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
					String reason = "";
					if (err.has("details") && err.get("details").isJsonArray()) {
						JsonArray det = err.getAsJsonArray("details");
						for (int i = 0; i < det.size(); i++) {
							JsonElement d = det.get(i);
							if (d != null && d.isJsonObject() && d.getAsJsonObject().has("reason")) {
								reason = d.getAsJsonObject().get("reason").getAsString();
								break;
							}
						}
					}
					String status = err.has("status") ? err.get("status").getAsString() : "";
					String msg = err.has("message") ? err.get("message").getAsString() : "";
					if (!reason.isEmpty()) return "HTTP " + httpCode + " " + reason;
					if (!msg.isEmpty()) {
						if (msg.length() > 70) msg = msg.substring(0, 67) + "...";
						return "HTTP " + httpCode + ": " + msg;
					}
					if (!status.isEmpty()) return "HTTP " + httpCode + " " + status;
				}
			}
		} catch (Exception ignored) {
		}
		return "HTTP " + httpCode;
	}

	private static String shortException(Exception ex) {
		if (ex == null) return "Unknown error";
		String cls = ex.getClass().getSimpleName();
		String msg = ex.getMessage();
		if (msg == null || msg.trim().isEmpty()) return cls;
		msg = msg.replace("\r", " ").replace("\n", " ").trim();
		if (msg.length() > 55) msg = msg.substring(0, 52) + "...";
		return cls + ": " + msg;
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
			if (s.ironman) {
				return hi
					? ("Ironman pe NPC coins best aate hain: 1) Garden mein Melon/Pumpkin/Nether Wart farming, 2) HotM 7 + Gemstone mining, 3) Arachne/End Nodes early coins ke liye. Tumhara Purse abhi " + s.purse + " hai~")
					: ("On Ironman, your best NPC coin methods are: 1) Garden Melon/Pumpkin/Wart farming, 2) Crystal Hollows Gemstone mining once HotM 7 + good powder, 3) End Nodes for fast early cash. Current purse: " + s.purse + "~");
			}
			return hi
				? ("Tumhare " + mode + " profile (Purse " + s.purse + ", HotM " + s.hotmTier + ") ke liye best coin options: 1) CH Gemstone Mining / Nucleus runs, 2) Garden high-fortune farming, 3) F7 Dungeons RNG drops agar Cata ready hai!")
				: ("For your " + mode + " profile (Purse " + s.purse + ", HotM " + s.hotmTier + "), top coin methods are: 1) CH Gemstone Mining & Nucleus runs, 2) High-Fortune Garden farming, 3) Floor 7 Dungeon runs for RNG drops if your Cata is ready!");
		}

		if (q.contains("mining") || q.contains("hotm") || q.contains("powder") || q.contains("hollow") || q.contains("drill")) {
			McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
			int ms = (ex != null) ? ex.getLiveMiningSpeed() : 0;
			return hi
				? ("Mining plan (HotM " + s.hotmTier + ", MS " + ms + "): 1) Daily 4x Commissions mat chhodo, 2) /mq ticks check karke agle tick breakpoint ke liye Mining Speed push karo, 3) Powder grinding karke Mining Speed + Fortune max karo!")
				: ("Mining plan (HotM " + s.hotmTier + ", MS " + ms + "): 1) Finish your 4 daily bonus Commissions, 2) Run /mq ticks to see exact Mining Speed needed for the next tick breakpoint, 3) Grind Powder in CH to max Speed & Fortune perks!");
		}

		if (q.contains("slayer") || q.contains("eman") || q.contains("enderman") || q.contains("rev") || q.contains("boss")) {
			return hi
				? ("Slayer plan (MP " + s.magicalPower + ", Pet: " + s.activePet + ", Armor: " + (s.equippedArmor.isEmpty() ? "check gear" : s.equippedArmor.get(0)) + "): 1) MP 500+ aur Syphon healing ready rakho, 2) Enderman T4 ke liye Final Destination + Atomsplit + Summons zaroori hain, 3) Mayor Aatrox ke time push karo!")
				: ("Slayer plan (MP " + s.magicalPower + ", Pet: " + s.activePet + "): 1) Keep MP & healing solid, 2) For Enderman T4, use high-kill Final Destination + Atomsplit Katana + summons for hitphase, 3) Push big Slayer XP during Mayor Aatrox!");
		}

		if (q.contains("dungeon") || q.contains("cata") || q.contains("f7") || q.contains("floor")) {
			return hi
				? ("Dungeon plan (Cata " + s.catacombsLevel + ", MP " + s.magicalPower + "): 1) S+ runs aur secrets consistency pe focus karo, 2) Armor 5-star + fragged + Rejuvenate 5 rakho, 3) Mayor Paul active ho toh zyada runs khelo cheap chests ke liye!")
				: ("Dungeon plan (Cata " + s.catacombsLevel + ", MP " + s.magicalPower + "): 1) Focus on clean S+ runs and secret speed, 2) Keep armor 5-starred with Rejuvenate 5, 3) Grind extra runs whenever Mayor Paul is elected for 20% cheaper chests!");
		}

		if (q.contains("farm") || q.contains("garden") || q.contains("crop")) {
			return hi
				? ("Garden plan: 1) Visitors complete karke Copper + Garden XP lo, 2) Melon/Pumpkin NPC coins ke liye aur Mushroom Farming XP ke liye best hai, 3) /mq hud se live crops/hr aur coins/hr track karte raho!")
				: ("Garden plan: 1) Serve Visitors for Copper & Garden XP, 2) Farm Melons/Pumpkins for NPC coins or Mushrooms for fast Farming XP, 3) Watch your live crops/hr & coins/hr HUD to optimize lanes!");
		}

		if (q.contains("mayor") || q.contains("buff") || q.contains("perk")) {
			return hi
				? ("Current Mayor: " + s.mayorName + (s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")")) + ". Agar Unknown dikha raha hai toh ek baar Election/Calendar menu khol lo, main turant yaad kar lungi!")
				: ("Current Mayor: " + s.mayorName + (s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")")) + ". If it says Unknown, just open the Calendar/Election menu once and I'll cache it!");
		}

		List<String> prios = buildRankedPriorities();
		StringBuilder out = new StringBuilder();
		out.append(buildGreetingOpener(s.profileName, mode, true));
		for (int i = 0; i < Math.min(3, prios.size()); i++) {
			out.append("\n").append(i + 1).append(") ").append(prios.get(i));
		}
		if (economyTracker != null && economyTracker.getCachedPriceCount() > 0) {
			out.append("\n[Fakepixel Prices Cached: ").append(economyTracker.getCachedPriceCount()).append("]");
		}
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
		if (m.find()) {
			try {
				return Math.max(1, Integer.parseInt(m.group(1)));
			} catch (NumberFormatException ignored) {}
		}
		return 1;
	}

	private static String extractRarityTag(List<String> lore) {
		String[] rarities = new String[]{"mythic", "legendary", "epic", "rare", "uncommon", "common"};
		for (int i = lore.size() - 1; i >= 0; i--) {
			String l = lore.get(i);
			for (String r : rarities) {
				if (l.startsWith(r) || l.contains(" " + r)) {
					return capitalize(r);
				}
			}
		}
		return "";
	}

	private static String joinList(List<String> list, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(sep);
			sb.append(list.get(i));
		}
		return sb.toString();
	}

	private static String capitalize(String s) {
		if (s == null || s.isEmpty()) return "";
		return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.US);
	}

	private static String capitalizeWords(String s) {
		if (s == null || s.trim().isEmpty()) return "";
		String[] parts = s.trim().split("\\s+");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (sb.length() > 0) sb.append(" ");
			sb.append(capitalize(p));
		}
		return sb.toString();
	}

	private static int parseRomanOrInt(String s) {
		if (s == null || s.trim().isEmpty()) return 0;
		String u = s.trim().toUpperCase(Locale.US);
		try {
			return Integer.parseInt(u);
		} catch (NumberFormatException ignored) {}
		int total = 0, prev = 0;
		for (int i = u.length() - 1; i >= 0; i--) {
			int v = 0;
			char c = u.charAt(i);
			if (c == 'I') v = 1;
			else if (c == 'V') v = 5;
			else if (c == 'X') v = 10;
			else if (c == 'L') v = 50;
			else if (c == 'C') v = 100;
			if (v < prev) total -= v;
			else total += v;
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
