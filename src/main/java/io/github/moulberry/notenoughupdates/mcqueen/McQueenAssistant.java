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
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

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
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * McQueen v10 Hybrid Girl AI Personal Assistant for Fakepixel SkyBlock:
 * - Full user control over her name (/mq ai name <Name> or /mq settings) + Vibe + English/Hinglish.
 * - 100% passive, zero extra packets: reads Scoreboard, Tab, Inventory, Armor, MP, and opened menus
 *   (Skills, Bank, Collections, Slayers, Dungeons, HotM, Election/Mayor) per profile (Main vs Ironman).
 * - Auto-greets & suggests what to do on join / profile switch.
 * - Hybrid Brain: Built-in Offline Smart Planner + Optional Free Google Gemini API (/mq ask <question>).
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
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern PURSE_PATTERN = Pattern.compile("(?:purse|piggy):\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BITS_PATTERN = Pattern.compile("bits:\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern BANK_PATTERN = Pattern.compile("bank(?:\\s+account)?(?:\\s+balance)?:?\\s*([0-9.,kmb]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_PROFILE_PATTERN = Pattern.compile("profile:\\s*([a-z]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_PET_PATTERN = Pattern.compile("pet:\\s*(.+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TAB_MP_PATTERN = Pattern.compile("magical power:\\s*([0-9,]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern SKILL_TITLE_PATTERN = Pattern.compile("^(farming|mining|combat|foraging|fishing|enchanting|alchemy|taming|carpentry|runecrafting)\\s+([ivxlcdm]+|\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern SLAYER_TITLE_PATTERN = Pattern.compile("^(revenant|tarantula|sven|voidgloom|inferno|zombie|spider|wolf|enderman|blaze).*?lvl\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern CATA_PATTERN = Pattern.compile("catacombs\\s+([ivxlcdm]+|\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern HOTM_PATTERN = Pattern.compile("heart of the mountain\\s+tier\\s+(\\d+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern MAYOR_PATTERN = Pattern.compile("mayor\\s+(cole|aatrox|paul|diana|marina|derpy|jerry|finn?egan|foxy|diaz|barry|scorpius)", Pattern.CASE_INSENSITIVE);
	private static final Pattern COLLECTION_PATTERN = Pattern.compile("^([a-z][a-z\\s]{2,22})\\s+([ivxlcdm]+|\\d+)$", Pattern.CASE_INSENSITIVE);

	private final File profilesFile;
	private final Map<String, ProfileSnapshot> profiles = new HashMap<String, ProfileSnapshot>();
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
	private boolean pendingJoinGreet = false;
	private boolean dirty = false;
	private int tickCounter = 0;

	private volatile String lastQuestion = "";
	private volatile String lastReply = "";
	private volatile boolean thinking = false;

	public McQueenAssistant(File neuDir) {
		this.profilesFile = (neuDir != null) ? new File(neuDir, "mcqueen_assistant_profiles.json") : null;
		loadProfiles();
	}

	private McQueenAssistantConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenAssistant : null;
	}

	// --- Full Name Control ---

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

	public ProfileSnapshot getCurrentSnapshot() {
		ProfileSnapshot snap = profiles.get(currentProfileName);
		if (snap == null) {
			snap = new ProfileSnapshot();
			snap.profileName = currentProfileName;
			profiles.put(currentProfileName, snap);
		}
		return snap;
	}

	public void resetCurrentProfileSnapshot() {
		ProfileSnapshot fresh = new ProfileSnapshot();
		fresh.profileName = currentProfileName;
		profiles.put(currentProfileName, fresh);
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
		worldJoinedMs = 0L;
		pendingJoinGreet = false;
	}

	public void onClientTick(Minecraft mc) {
		McQueenAssistantConfig c = cfg();
		if (c == null || !c.enabled || mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		tickCounter++;

		if (worldJoinedMs == 0L) {
			worldJoinedMs = System.currentTimeMillis();
			pendingJoinGreet = true;
		}

		// Every 20 ticks (~1s): Passive live scoreboard, tab, inventory/armor, MP & open menu scan
		if (tickCounter % 20 == 0) {
			scanLiveTabAndScoreboard(mc);
			scanLiveInventoryAndArmor(mc);
			scanOpenedMenus(mc);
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

		// Save dirty profile snapshots periodically (~15s)
		if (dirty && tickCounter % 300 == 0) {
			saveProfiles();
			dirty = false;
		}
	}

	// --- Passive Account Scanners (Zero Extra Packets!) ---

	private void scanLiveTabAndScoreboard(Minecraft mc) {
		if (!NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) return;

		// Detect profile name from SBInfo or Tab list
		String detectedProfile = (SBInfo.getInstance() != null && SBInfo.getInstance().currentProfile != null)
			? SBInfo.getInstance().currentProfile.trim() : "";

		boolean ironmanSeen = false;
		String purseSeen = null;
		String bitsSeen = null;
		String bankSeen = null;
		String petSeen = null;
		String mayorSeen = null;
		int tabMp = 0;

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

		if (mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> infos = mc.getNetHandler().getPlayerInfoMap();
			if (infos != null) {
				for (NetworkPlayerInfo info : infos) {
					if (info == null) continue;
					String raw = (info.getDisplayName() != null)
						? info.getDisplayName().getUnformattedText()
						: (info.getGameProfile() != null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName()) : null);
					if (raw == null) continue;
					String clean = McQueenCrystalTracker.stripClean(raw);

					if (clean.contains("ironman")) ironmanSeen = true;

					Matcher prm = TAB_PROFILE_PATTERN.matcher(clean);
					if (prm.find() && detectedProfile.isEmpty()) {
						detectedProfile = capitalize(prm.group(1));
					}

					Matcher bkm = BANK_PATTERN.matcher(clean);
					if (bkm.find()) bankSeen = bkm.group(1);

					Matcher petm = TAB_PET_PATTERN.matcher(clean);
					if (petm.find()) petSeen = raw.replaceAll("(?i)\u00a7.", "").replaceFirst("(?i)pet:\\s*", "").trim();

					Matcher mpm = TAB_MP_PATTERN.matcher(clean);
					if (mpm.find()) {
						try { tabMp = Integer.parseInt(mpm.group(1).replace(",", "")); } catch (NumberFormatException ignored) {}
					}

					Matcher mm = MAYOR_PATTERN.matcher(clean);
					if (mm.find()) mayorSeen = capitalize(mm.group(1));
				}
			}
		}

		if (!detectedProfile.isEmpty() && !detectedProfile.equalsIgnoreCase(currentProfileName)) {
			currentProfileName = detectedProfile;
			pendingJoinGreet = true;
			worldJoinedMs = System.currentTimeMillis() - 1500L;
		}

		ProfileSnapshot snap = getCurrentSnapshot();
		snap.profileName = currentProfileName;
		if (ironmanSeen) snap.ironman = true;
		if (purseSeen != null) snap.purse = purseSeen;
		if (bitsSeen != null) snap.bits = bitsSeen;
		if (bankSeen != null) snap.bank = bankSeen;
		if (petSeen != null && !petSeen.isEmpty()) snap.activePet = petSeen;
		if (mayorSeen != null && !mayorSeen.isEmpty()) snap.mayorName = mayorSeen;

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		if (tracker != null && !tracker.getCurrentZone().isEmpty()) {
			snap.currentZone = tracker.getCurrentZone();
		} else if (SBInfo.getInstance() != null && SBInfo.getInstance().getLocation() != null) {
			snap.currentZone = SBInfo.getInstance().getLocation();
		}

		// Direct zero-cost MP read from AccessoryBagOverlay + Tab!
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

		List<String> armor = new ArrayList<String>();
		ItemStack[] arm = mc.thePlayer.inventory.armorInventory;
		for (int i = arm.length - 1; i >= 0; i--) {
			if (arm[i] != null) {
				String clean = cleanDisplayName(arm[i].getDisplayName());
				if (!clean.isEmpty()) armor.add(clean);
			}
		}
		if (!armor.isEmpty()) {
			snap.equippedArmor.clear();
			snap.equippedArmor.addAll(armor);
		}

		List<String> items = new ArrayList<String>();
		ItemStack[] main = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < Math.min(9, main.length); i++) {
			if (main[i] != null) {
				String clean = cleanDisplayName(main[i].getDisplayName());
				if (!clean.isEmpty() && !clean.toLowerCase(Locale.US).contains("skyblock menu")) {
					items.add(clean);
				}
			}
		}
		if (!items.isEmpty()) {
			snap.notableItems.clear();
			snap.notableItems.addAll(items);
		}
	}

	private void scanOpenedMenus(Minecraft mc) {
		if (!(mc.currentScreen instanceof GuiChest)) return;
		try {
			ContainerChest cc = (ContainerChest) ((GuiChest) mc.currentScreen).inventorySlots;
			IInventory inv = cc.getLowerChestInventory();
			if (inv == null) return;
			String title = McQueenCrystalTracker.stripClean(inv.getDisplayName().getUnformattedText());
			if (title.isEmpty()) return;

			ProfileSnapshot snap = getCurrentSnapshot();
			int sz = inv.getSizeInventory();

			// 1. Skills Menu
			if (title.contains("your skills")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String clean = McQueenCrystalTracker.stripClean(st.getDisplayName());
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

			// 2. Bank Menu
			if (title.contains("bank") || title.contains("personal bank")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					for (String line : readLoreClean(st)) {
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

			// 3. Slayer / Maddox Menu
			if (title.contains("slayer")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(st.getDisplayName());
					for (String line : readLoreClean(st)) {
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

			// 4. Catacombs / Dungeons Menu
			if (title.contains("catacombs") || title.contains("dungeoneering")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					Matcher m = CATA_PATTERN.matcher(McQueenCrystalTracker.stripClean(st.getDisplayName()));
					if (m.find()) {
						int lvl = parseRomanOrInt(m.group(1));
						if (lvl > 0) {
							snap.catacombsLevel = lvl;
							dirty = true;
						}
					}
				}
			}

			// 5. Heart of the Mountain Menu
			if (title.contains("heart of the mountain")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(st.getDisplayName());
					Matcher hm = HOTM_PATTERN.matcher(disp);
					if (hm.find()) {
						int tier = parseRomanOrInt(hm.group(1));
						if (tier > snap.hotmTier) {
							snap.hotmTier = tier;
							dirty = true;
						}
					}
					for (String line : readLoreClean(st)) {
						if (line.contains("mithril powder:")) {
							snap.mithrilPowder = line.replace("mithril powder:", "").trim();
							dirty = true;
						} else if (line.contains("gemstone powder:")) {
							snap.gemstonePowder = line.replace("gemstone powder:", "").trim();
							dirty = true;
						}
					}
				}
			}

			// 6. Election / Mayor / Calendar Menu
			if (title.contains("mayor") || title.contains("election") || title.contains("calendar")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(st.getDisplayName());
					Matcher mm = MAYOR_PATTERN.matcher(disp);
					if (mm.find()) {
						snap.mayorName = capitalize(mm.group(1));
						List<String> lore = readLoreClean(st);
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

			// 7. Collections Menu
			if (title.contains("collection")) {
				for (int i = 0; i < sz; i++) {
					ItemStack st = inv.getStackInSlot(i);
					if (st == null) continue;
					String disp = McQueenCrystalTracker.stripClean(st.getDisplayName());
					Matcher cm = COLLECTION_PATTERN.matcher(disp);
					if (cm.matches()) {
						String colName = capitalize(cm.group(1).trim());
						if (!colName.equalsIgnoreCase("Go Back") && !colName.equalsIgnoreCase("Close")) {
							snap.collections.put(colName, cm.group(2).toUpperCase(Locale.US));
							if (snap.collections.size() > 16) break;
							dirty = true;
						}
					}
				}
			}
		} catch (Exception ignored) {
		}
	}

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		if (event.type == 2 || event.message == null) return;
		String clean = McQueenCrystalTracker.stripClean(event.message.getUnformattedText());
		if (clean.isEmpty()) return;

		Matcher mm = MAYOR_PATTERN.matcher(clean);
		if (mm.find() && (clean.contains("elected") || clean.contains("current mayor") || clean.contains("is mayor"))) {
			ProfileSnapshot snap = getCurrentSnapshot();
			snap.mayorName = capitalize(mm.group(1));
			dirty = true;
		}
	}

	// --- Offline Ranked Priority Engine (Instant, Zero API Needed!) ---

	public List<String> buildRankedPriorities() {
		ProfileSnapshot snap = getCurrentSnapshot();
		List<String> tasks = new ArrayList<String>();
		boolean hi = isHinglish();

		// 1. Pinned Craft / Upgrade Goal first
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

		// 2. Mayor-Specific Priority
		String mayor = (snap.mayorName != null) ? snap.mayorName.toLowerCase(Locale.US) : "";
		if (mayor.contains("cole")) {
			tasks.add(hi
				? "Mayor Cole active hai! Daily CH/Dwarven commissions + Gemstone/Powder grinding karo (Mining Fiesta = 2x drops!)."
				: "Mayor Cole is active! Prioritize Daily Commissions, Gemstone/Powder grinding, and Mining Fiestas.");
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

		// 3. Profile-Aware Progression Advice (Ironman vs Normal)
		if (snap.ironman) {
			if (snap.hotmTier > 0 && snap.hotmTier < 7) {
				tasks.add(hi
					? ("Ironman HotM " + snap.hotmTier + ": Daily 4x Commissions complete karke jaldi HotM 7 unlock karo.")
					: ("Ironman HotM " + snap.hotmTier + ": Do your 4 daily bonus commissions to rush HotM 7."));
			} else {
				tasks.add(hi
					? "Ironman Daily: Daily Commissions, Experimentation Table, aur Crystal Nucleus runs se parts/alloys collect karo."
					: "Ironman Daily: Knock out daily Commissions, Experimentation Table, and Crystal Nucleus runs.");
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
			tasks.add(hi
				? "Daily Wins: Experimentation Table (Enchanting XP + T7 books), Daily Commissions, aur best money grind (CH Mining / Garden / F7)."
				: "Daily Wins: Run Experimentation Table, daily Commissions, then focus on your best coin grind (CH Mining / Garden / F7).");
		}

		// 4. Tip if menus haven't been opened yet
		if (snap.skills.isEmpty()) {
			tasks.add(hi
				? "Tip: Ek baar /skills, Bank, aur /hotm open kar do taaki main tumhare exact levels yaad rakh sakoon!"
				: "Tip: Open /skills, Bank, and /hotm once so I can remember your exact levels for this profile!");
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

	// --- Hybrid /mq ask <question> (Live Gemini API if key set, Offline Girl Companion Fallback otherwise!) ---

	private static class GeminiCallResult {
		final String text;
		final String errorReason;

		GeminiCallResult(String text, String errorReason) {
			this.text = text;
			this.errorReason = errorReason;
		}
	}

	private static volatile SSLSocketFactory cachedTlsFallbackFactory = null;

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
		if (raw == null || raw.trim().isEmpty()) return "gemini-3.8-flash";
		String s = raw.trim().replace("\r", "").replace("\n", "").replace(" ", "");
		if (s.startsWith("models/")) {
			s = s.substring("models/".length());
		}
		return s.isEmpty() ? "gemini-3.8-flash" : s;
	}

	public void askQuestion(final String question, final boolean openGuiOnFinish) {
		if (question == null || question.trim().isEmpty()) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();
			return;
		}
		final String q = question.trim();
		lastQuestion = q;

		McQueenAssistantConfig c = cfg();
		final String apiKey = sanitizeApiKey(c != null ? c.geminiApiKey : "");
		final String model = sanitizeModelId(c != null ? c.geminiModel : "");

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
		aiExecutor.submit(new Runnable() {
			@Override
			public void run() {
				GeminiCallResult res;
				try {
					res = callGeminiApiWithSslFallback(apiKey, model, prompt);
				} catch (Exception ex) {
					res = new GeminiCallResult(null, shortException(ex));
				} finally {
					thinking = false;
					askingBusy.set(false);
				}

				final String errTag = (res != null && res.errorReason != null && !res.errorReason.isEmpty())
					? (" [" + res.errorReason + "]")
					: "";
				final String finalAnswer = (res != null && res.text != null && !res.text.trim().isEmpty())
					? res.text.trim()
					: (generateOfflineAnswer(q) + (isHinglish()
						? (" (Offline backup" + errTag + ")")
						: (" (Offline fallback" + errTag + ")")));
				final String diagnosticLine = (res != null && res.text == null && res.errorReason != null && !res.errorReason.isEmpty())
					? res.errorReason : "";

				lastReply = finalAnswer;
				Minecraft.getMinecraft().addScheduledTask(new Runnable() {
					@Override
					public void run() {
						if (!diagnosticLine.isEmpty()) {
							McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "AI Live Error (" + model + "): "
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

	private String buildGeminiPrompt(String userQuestion) {
		ProfileSnapshot s = getCurrentSnapshot();
		String vibeDesc;
		if (getVibeIndex() == 1) vibeDesc = "playful, lightly teasing, energetic girl co-op partner";
		else if (getVibeIndex() == 2) vibeDesc = "calm, focused, smart girl strategist";
		else vibeDesc = "warm, sweet, supportive girl co-op partner";

		String langDesc = isHinglish()
			? "Reply in natural casual Hinglish (Hindi written in English script mixed with SkyBlock terms)."
			: "Reply in natural friendly English.";

		StringBuilder sb = new StringBuilder();
		sb.append("You are ").append(getAiName()).append(", a ").append(vibeDesc)
			.append(" helping the player in Fakepixel SkyBlock (Minecraft 1.8.9). ")
			.append(langDesc)
			.append(" Keep your answer concise (3-5 short bullet lines, plain text, no markdown stars, tailored strictly to their exact profile stats & mode—never tell an Ironman to buy items on AH).\n\n");

		sb.append("PLAYER SNAPSHOT:\n");
		sb.append("- Profile: ").append(s.profileName).append(" (").append(s.ironman ? "IRONMAN" : "Normal").append(")\n");
		sb.append("- Purse: ").append(s.purse).append(" | Bank: ").append(s.bank).append(" | Bits: ").append(s.bits).append("\n");
		sb.append("- Zone: ").append(s.currentZone).append(" | Active Pet: ").append(s.activePet).append(" | Magical Power: ").append(s.magicalPower).append("\n");
		sb.append("- Mayor: ").append(s.mayorName).append(s.mayorPerks.isEmpty() ? "" : (" (" + s.mayorPerks + ")")).append("\n");
		sb.append("- HotM: ").append(s.hotmTier).append(" | Catacombs: ").append(s.catacombsLevel).append("\n");
		if (!s.skills.isEmpty()) sb.append("- Skills: ").append(s.skills.toString()).append("\n");
		if (!s.slayers.isEmpty()) sb.append("- Slayers: ").append(s.slayers.toString()).append("\n");
		if (!s.collections.isEmpty()) sb.append("- Collections: ").append(s.collections.toString()).append("\n");
		if (!s.equippedArmor.isEmpty()) sb.append("- Armor: ").append(s.equippedArmor.toString()).append("\n");
		if (!s.notableItems.isEmpty()) sb.append("- Hotbar: ").append(s.notableItems.toString()).append("\n");

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null && ex.getActiveGoal() != null) {
			sb.append("- Pinned Goal: ").append(ex.getActiveGoal().title).append("\n");
		}
		sb.append("\nPLAYER QUESTION: ").append(userQuestion);
		return sb.toString();
	}

	private GeminiCallResult callGeminiApiWithSslFallback(String apiKey, String model, String prompt) {
		try {
			return callGeminiApi(apiKey, model, prompt, false);
		} catch (SSLException sslEx) {
			// Java 8 on Android/Zalith often ships an outdated cacerts truststore that rejects Google GTS Root certs.
			// Retry strictly on this generativelanguage.googleapis.com connection using TLSv1.2 fallback factory.
			try {
				return callGeminiApi(apiKey, model, prompt, true);
			} catch (Exception retryEx) {
				return new GeminiCallResult(null, "SSL: " + shortException(retryEx));
			}
		} catch (Exception ex) {
			return new GeminiCallResult(null, shortException(ex));
		}
	}

	private GeminiCallResult callGeminiApi(String apiKey, String model, String prompt, boolean useTlsFallback) throws Exception {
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
		conn.setConnectTimeout(12000);
		conn.setReadTimeout(25000);
		conn.setDoOutput(true);
		conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
		conn.setRequestProperty("Accept", "application/json");
		conn.setRequestProperty("x-goog-api-key", apiKey);

		JsonObject part = new JsonObject();
		part.addProperty("text", prompt);
		JsonArray parts = new JsonArray();
		parts.add(part);
		JsonObject content = new JsonObject();
		content.add("parts", parts);
		JsonArray contents = new JsonArray();
		contents.add(content);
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
			return new GeminiCallResult(null, parseApiError(code, bodyText));
		}

		JsonObject root = GSON.fromJson(bodyText, JsonObject.class);
		if (root == null || !root.has("candidates")) {
			return new GeminiCallResult(null, "Empty API response");
		}
		JsonArray cands = root.getAsJsonArray("candidates");
		if (cands == null || cands.size() == 0) {
			return new GeminiCallResult(null, "No candidates returned");
		}
		JsonObject c0 = cands.get(0).getAsJsonObject();
		if (!c0.has("content") || !c0.get("content").isJsonObject()) {
			return new GeminiCallResult(null, "Blocked/empty candidate");
		}
		JsonArray rParts = c0.getAsJsonObject("content").getAsJsonArray("parts");
		if (rParts == null || rParts.size() == 0) {
			return new GeminiCallResult(null, "Empty response parts");
		}

		// Collect non-thought text parts first (handles Gemini 3.x / 4.x thinking models cleanly!)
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
			return new GeminiCallResult(null, "No text in response");
		}
		return new GeminiCallResult(out, null);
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
					if (!reason.isEmpty()) {
						return "HTTP " + httpCode + " " + reason;
					}
					if (!msg.isEmpty()) {
						if (msg.length() > 70) msg = msg.substring(0, 67) + "...";
						return "HTTP " + httpCode + ": " + msg;
					}
					if (!status.isEmpty()) {
						return "HTTP " + httpCode + " " + status;
					}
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

		if (q.contains("money") || q.contains("coin") || q.contains("paisa") || q.contains("rich")) {
			if (s.ironman) {
				return hi
					? ("Ironman pe NPC coins best aate hain: 1) Garden mein Melon/Pumpkin/Nether Wart farming, 2) HotM 7 + Gemstone mining (Ruby/Armadillo/Dillo routes), 3) Arachne/End Nodes early coins ke liye. Tumhara Purse abhi " + s.purse + " hai~")
					: ("On Ironman, your best NPC coin methods are: 1) Garden Melon/Pumpkin/Wart farming, 2) Crystal Hollows Gemstone mining once HotM 7 + good powder, 3) End Nodes for fast early cash. Current purse: " + s.purse + "~");
			}
			return hi
				? ("Tumhare " + mode + " profile (Purse " + s.purse + ", HotM " + s.hotmTier + ") ke liye best coin options: 1) CH Gemstone Mining / Nucleus runs, 2) Garden high-fortune farming, 3) F7 Dungeons RNG drops (Handle/Scrolls) agar Cata ready hai!")
				: ("For your " + mode + " profile (Purse " + s.purse + ", HotM " + s.hotmTier + "), top coin methods are: 1) CH Gemstone Mining & Nucleus runs, 2) High-Fortune Garden farming, 3) Floor 7 Dungeon runs for RNG drops if your Cata is ready!");
		}

		if (q.contains("mining") || q.contains("hotm") || q.contains("powder") || q.contains("hollow") || q.contains("drill")) {
			McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
			int ms = (ex != null) ? ex.getLiveMiningSpeed() : 0;
			return hi
				? ("Mining plan (HotM " + s.hotmTier + ", MS " + ms + "): 1) Daily 4x Commissions mat chhodo, 2) /mq ticks check karke agle tick breakpoint ke liye Mining Speed push karo, 3) Powder grinding karke Mining Speed + Fortune max karo before big gemstone runs!")
				: ("Mining plan (HotM " + s.hotmTier + ", MS " + ms + "): 1) Finish your 4 daily bonus Commissions, 2) Run /mq ticks to see exact Mining Speed needed for the next tick breakpoint, 3) Grind Powder in CH to max Speed & Fortune perks!");
		}

		if (q.contains("slayer") || q.contains("eman") || q.contains("enderman") || q.contains("rev") || q.contains("boss")) {
			return hi
				? ("Slayer plan (MP " + s.magicalPower + ", Armor: " + (s.equippedArmor.isEmpty() ? "check gear" : s.equippedArmor.get(0)) + "): 1) MP 500+ aur Syphon/Life Steal healing items ready rakho, 2) Enderman T4 ke liye Final Destination + Atomsplit + Ender Artifact/Summons zaroori hain, 3) Mayor Aatrox ke time push karna best hai!")
				: ("Slayer plan (MP " + s.magicalPower + "): 1) Make sure your MP & healing (Wand of Atonement / Overflux) are solid, 2) For Enderman T4, use high-kill Final Destination + Atomsplit Katana + summons for hitphase, 3) Push big Slayer XP during Mayor Aatrox!");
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

		// Default: combine ranked priorities
		List<String> prios = buildRankedPriorities();
		StringBuilder out = new StringBuilder();
		out.append(buildGreetingOpener(s.profileName, mode, true));
		for (int i = 0; i < Math.min(3, prios.size()); i++) {
			out.append("\n").append(i + 1).append(") ").append(prios.get(i));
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

	private static List<String> readLoreClean(ItemStack st) {
		List<String> out = new ArrayList<String>();
		if (st == null || !st.hasTagCompound()) return out;
		NBTTagCompound tag = st.getTagCompound();
		if (!tag.hasKey("display", 10)) return out;
		NBTTagCompound disp = tag.getCompoundTag("display");
		if (!disp.hasKey("Lore", 9)) return out;
		NBTTagList lore = disp.getTagList("Lore", 8);
		for (int i = 0; i < lore.tagCount(); i++) {
			out.add(McQueenCrystalTracker.stripClean(lore.getStringTagAt(i)));
		}
		return out;
	}

	private static String cleanDisplayName(String s) {
		if (s == null) return "";
		return s.replaceAll("(?i)\u00a7.", "").replaceAll("[^\\x20-\\x7E]", "").trim();
	}

	private static String capitalize(String s) {
		if (s == null || s.isEmpty()) return "";
		return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase(Locale.US);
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
