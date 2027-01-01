package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import java.util.Arrays;
import net.minecraft.util.Vec3i;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class McQueenCrystalTracker {

	public enum CrystalStatus {
		UNKNOWN,
		NOT_FOUND,
		NOT_PLACED,
		PLACED
	}

	public static class Waypoint {
		public String name;
		public double x;
		public double y;
		public double z;
		public boolean hidden;
		public boolean manual;
		public int shareX = Integer.MIN_VALUE;
		public int shareY = Integer.MIN_VALUE;
		public int shareZ = Integer.MIN_VALUE;

		public Waypoint(String name, double x, double y, double z) {
			this(name, x, y, z, false);
		}

		public Waypoint(String name, double x, double y, double z, boolean manual) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.hidden = false;
			this.manual = manual;
		}
	}

	private static class DetectorSample {
		final double x, y, z, dist;

		DetectorSample(double x, double y, double z, double dist) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.dist = dist;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String[] AUTOMATON_PARTS = {
		"Control Switch", "Electron Transmitter", "FTX 3070",
		"Robotron Reflector", "Superlite Motor", "Synthetic Heart"
	};

	private static final Pattern TREASURE_DIST_PATTERN = Pattern.compile("treasure:\\s*([0-9]+(?:\\.[0-9]+)?)m", Pattern.CASE_INSENSITIVE);
	private static final Pattern COORDS_PATTERN = Pattern.compile("(-?\\d{2,4})[,\\s]+(\\d{1,3})[,\\s]+(-?\\d{2,4})");
	private static final Pattern LOBBY_ID_PATTERN = Pattern.compile(
		"\\b(m\\d+[a-z]{1,4}|mini\\d+[a-z]{1,4}|ch[-_]?\\d+[a-z0-9]*|hollows[-_]?\\d+[a-z0-9]*|crystal[-_]?\\d+[a-z0-9]*|fp[-_]?ch[-_]?\\d+)\\b",
		Pattern.CASE_INSENSITIVE
	);
	private static final Pattern TAB_SERVER_PATTERN = Pattern.compile("server:\\s*([a-z0-9_\\-]+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern HEAT_PATTERN = Pattern.compile("heat:\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

	private final File chCacheFile;
	private final List<Waypoint> waypoints = new ArrayList<Waypoint>();
	private Waypoint lastTargetedWaypoint = null;
	private boolean navigationPaused = false;
	private int restoredLobbySavedDay = -1;
	private long restoredLobbySavedMs = 0L;
	private int lastSavedLobbyDay = -1;
	private static final int MAX_SAVED_LOBBIES = 12;

	private boolean inCrystalHollows = false;
	private String currentZone = "";
	private String lobbyId = "";
	private String restoredLobbyId = "";
	private int lobbyDay = 0;
	private long rawServerTotalTime = -1L;
	private long rawServerWorldTime = -1L;
	private boolean lobbyResettingAlert = false;
	private final double[] tpsSamples = new double[6];
	private int tpsSampleCount = 0;
	private int tpsSampleCursor = 0;
	private long lastTimePacketMs = 0L;
	private long lastTimePacketWorldTicks = -1L;
	private double estimatedTps = 20.0;
	private long nucleusResetGraceUntilMs = 0L;

	private CrystalStatus jade = CrystalStatus.UNKNOWN;
	private CrystalStatus sapphire = CrystalStatus.UNKNOWN;
	private CrystalStatus topaz = CrystalStatus.UNKNOWN;
	private CrystalStatus amethyst = CrystalStatus.UNKNOWN;
	private CrystalStatus amber = CrystalStatus.UNKNOWN;

	private final List<String> missingAutomatonParts = new ArrayList<String>();
	private int jungleKeyCount = 0;

	private long lastCompassUseMs = 0L;
	private long lastCompassClickPacketWindowMs = 0L;
	private long kingsScentExpireMs = 0L;
	private boolean hasFirstRay = false;
	private double ray1X, ray1Z, ray1DirX, ray1DirZ;

	private final List<DetectorSample> detectorSamples = new ArrayList<DetectorSample>();
	private BlockPos solvedTreasurePos = null;
	private final List<BlockPos> mdDisplayGuesses = new ArrayList<BlockPos>();
	private boolean mdConfirmed = false;
	private int mdMismatchCount = 0;
	private int mdReadingsUsed = 0;
	private Vec3i divanMinesCenter = null;
	private final Set<BlockPos> mdCandidates = new HashSet<BlockPos>();
	private double mdPrevX = Double.NaN, mdPrevY = Double.NaN, mdPrevZ = Double.NaN, mdPrevDist = -1.0;
	private double mdLastEvalX = Double.NaN, mdLastEvalY = Double.NaN, mdLastEvalZ = Double.NaN;
	private long mdLastChestFoundMs = 0L;
	private static final Set<Long> DIVAN_KNOWN_OFFSETS = new HashSet<Long>(Arrays.asList(
		-10171958951910L, 10718829084646L, -10721714765806L, -10996458455018L, -1100920913904L,
		11268584898530L, -11271269253148L, -11546281377832L, 11818542038999L, 12093285728240L,
		-1409286164L, 1922736062492L, 2197613969419L, 2197613969430L, -3024999153708L,
		3571936395295L, 3572003504106L, 3572003504135L, 3572070612949L, -3574822076373L,
		-3574822076394L, -4399455797228L, -5224156626944L, 548346527764L, 5496081743901L,
		5770959650816L, 5771093868518L, -6048790347736L, 6320849682418L, -6323668254708L,
		6595593371674L, 6595660480473L, 6870471278619L, 7145349185553L, 8244995030996L,
		-8247679385612L, -8247679385640L, 8519872937959L, -8522557292584L, -9622068920278L,
		-9896946827278L, -9896946827286L
	));

	private final CopyOnWriteArrayList<BlockPos> spawnedChests = new CopyOnWriteArrayList<BlockPos>();
	private final Set<BlockPos> announcedChests = new HashSet<BlockPos>();

	private final List<BlockPos> foundGrottos = new ArrayList<BlockPos>();
	private final Set<String> announcedAlerts = new HashSet<String>();
	private long lastWormAlertMs = 0L;
	private String activeAlertText = "";
	private long alertExpireMs = 0L;
	private int currentHeat = 0;
	private boolean heatAlarmArmed = true;
	private final Random shareRng = new Random();

	private int tickCounter = 0;

	public McQueenCrystalTracker(File neuDir) {
		this.chCacheFile = (neuDir != null) ? new File(neuDir, "mcqueen_ch_cache.json") : null;
	}

	private McQueenHollowsConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows : null;
	}

	private McQueenNavigationConfig navCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.navigation : null;
	}

	public boolean isInCrystalHollows() { return inCrystalHollows; }
	public String getCurrentZone() { return currentZone; }
	public String getLobbyId() { return lobbyId; }
	public int getLobbyDay() { return lobbyDay; }
	public long getRawServerTotalTime() { return rawServerTotalTime; }
	public long getRawServerWorldTime() { return rawServerWorldTime; }
	public boolean isLobbyResettingAlert() { return lobbyResettingAlert; }

	public String getLobbyResetTag() {
		if (lobbyResettingAlert) return EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + " LOBBY RESETTING!";
		if (lobbyDay >= 15) return EnumChatFormatting.RED + " (Resetting Soon!)";
		if (lobbyDay >= 10) return EnumChatFormatting.YELLOW + " (Old)";
		return "";
	}

	public double getEstimatedTps() {
		return estimatedTps;
	}

	public String getTpsFormattedTag() {
		if (tpsSampleCount == 0) return "";
		EnumChatFormatting col = estimatedTps >= 18.5 ? EnumChatFormatting.GREEN
			: (estimatedTps >= 15.0 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
		return EnumChatFormatting.GRAY + " | " + col + String.format(Locale.US, "%.1f TPS", estimatedTps);
	}

	public Waypoint findActiveWaypointMatching(String query) {
		if (query == null || query.trim().isEmpty()) return null;
		String q = query.trim().toLowerCase(Locale.US);
		List<Waypoint> active = getActiveWaypoints();
		for (Waypoint wp : active) {
			if (wp.name != null && wp.name.toLowerCase(Locale.US).equals(q)) return wp;
		}
		for (Waypoint wp : active) {
			if (wp.name != null && wp.name.toLowerCase(Locale.US).contains(q)) return wp;
		}
		return null;
	}

	public List<Waypoint> getNonNucleusActiveWaypoints() {
		List<Waypoint> out = new ArrayList<Waypoint>();
		for (Waypoint wp : getActiveWaypoints()) {
			if (!"Crystal Nucleus".equalsIgnoreCase(wp.name)) {
				out.add(wp);
			}
		}
		return out;
	}

	public CrystalStatus getJade() { return jade; }
	public CrystalStatus getSapphire() { return sapphire; }
	public CrystalStatus getTopaz() { return topaz; }
	public CrystalStatus getAmethyst() { return amethyst; }
	public CrystalStatus getAmber() { return amber; }

	public boolean isCrystalDone(CrystalStatus s) {
		return s == CrystalStatus.PLACED || s == CrystalStatus.NOT_PLACED;
	}

	public boolean isInPrecursorRemnants() {
		String z = currentZone.toLowerCase(Locale.US);
		return z.contains("precursor") || z.contains("lost precursor");
	}

	private boolean isInMagmaFieldsZone() {
		String z = currentZone.toLowerCase(Locale.US);
		return z.contains("magma") || z.contains("khazad");
	}

	public List<String> getMissingAutomatonNames() { return missingAutomatonParts; }
	public int getJungleKeyCount() { return jungleKeyCount; }

	public double getCooldownSecondsLeft() {
		long elapsed = System.currentTimeMillis() - lastCompassUseMs;
		double left = (20000L - elapsed) / 1000.0;
		return left > 0.0 ? left : 0.0;
	}

	public BlockPos getSolvedTreasurePos() { return solvedTreasurePos; }
	public synchronized List<BlockPos> getMetalDetectorGuesses() {
		if (!mdDisplayGuesses.isEmpty()) return new ArrayList<BlockPos>(mdDisplayGuesses);
		if (solvedTreasurePos != null) return Collections.singletonList(solvedTreasurePos);
		return Collections.emptyList();
	}
	public synchronized boolean isMetalDetectorConfirmed() {
		return mdConfirmed && solvedTreasurePos != null && mdDisplayGuesses.size() <= 1;
	}
	public List<BlockPos> getHighlightedChests() { return spawnedChests; }
	public Waypoint getLastTargetedWaypoint() { return lastTargetedWaypoint; }
	public boolean isNavigationPaused() { return navigationPaused; }

	public void toggleNavigationPaused() {
		navigationPaused = !navigationPaused;
		sendChat("Waypoint Navigation: " + (navigationPaused ? (EnumChatFormatting.YELLOW + "PAUSED") : (EnumChatFormatting.GREEN + "ACTIVE")));
	}

	public void stopNavigation(boolean notify) {
		lastTargetedWaypoint = null;
		navigationPaused = false;
		McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();
		if (pf != null) pf.stopPath(false);
		saveUnifiedChCache();
		if (notify) {
			sendChat(EnumChatFormatting.YELLOW + "Stopped active waypoint navigation.");
		}
	}

	public boolean isTargetedWaypoint(Waypoint wp) {
		if (wp == null || lastTargetedWaypoint == null || wp.name == null || lastTargetedWaypoint.name == null) return false;
		return wp == lastTargetedWaypoint || wp.name.equalsIgnoreCase(lastTargetedWaypoint.name);
	}

	/**
	 * Toggles navigation ON for a waypoint—or cleanly turns navigation OFF if you click the already-active waypoint!
	 */
	public void toggleManualTargetWaypoint(Waypoint wp, boolean announce) {
		if (wp == null) return;
		if (isTargetedWaypoint(wp) && !navigationPaused) {
			stopNavigation(announce);
			return;
		}
		setManualTargetWaypoint(wp, announce);
	}

	public void setManualTargetWaypoint(Waypoint wp, boolean announce) {
		if (wp == null) return;
		if (wp.hidden && !"Crystal Nucleus".equalsIgnoreCase(wp.name)) {
			wp.hidden = false;
		}
		this.lastTargetedWaypoint = wp;
		this.navigationPaused = false;
		saveUnifiedChCache();
		McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();
		if (pf != null) {
			pf.startWaypointPath(wp, false);
		}
		if (announce) {
			sendChat(EnumChatFormatting.AQUA + "Navigating to " + EnumChatFormatting.WHITE + wp.name
				+ EnumChatFormatting.GRAY + " (" + (int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z) + ")");
		}
	}

	public void setCustomTargetWaypoint(String name, double x, double y, double z) {
		String lbl = (name == null || name.trim().isEmpty()) ? ("XYZ (" + (int) Math.round(x) + "," + (int) Math.round(y) + "," + (int) Math.round(z) + ")") : name.trim();
		addOrUpdateWaypoint(lbl, x, y, z, true, true);
		Waypoint wp = findWaypointByName(lbl);
		if (wp != null) {
			setManualTargetWaypoint(wp, false);
		}
	}

	/**
	 * Real Hide <-> Unhide toggle (keeps waypoint saved in /mq wp list so you can Unhide anytime!).
	 */
	public void toggleHideWaypoint(Waypoint wp) {
		if (wp == null) return;
		if ("Crystal Nucleus".equalsIgnoreCase(wp.name)) {
			McQueenHollowsConfig c = cfg();
			if (c != null) {
				c.nucleusEnabled = !c.nucleusEnabled;
				NotEnoughUpdates.INSTANCE.saveConfig();
				if (!c.nucleusEnabled && isTargetedWaypoint(wp)) {
					stopNavigation(false);
				}
				sendChat((c.nucleusEnabled ? EnumChatFormatting.GREEN + "Unhidden: " : EnumChatFormatting.YELLOW + "Hidden: ")
					+ EnumChatFormatting.WHITE + "Crystal Nucleus");
			}
			return;
		}
		wp.hidden = !wp.hidden;
		if (wp.hidden && isTargetedWaypoint(wp)) {
			stopNavigation(false);
		}
		saveUnifiedChCache();
		sendChat((wp.hidden ? EnumChatFormatting.YELLOW + "Hidden waypoint: " : EnumChatFormatting.GREEN + "Unhidden waypoint: ")
			+ EnumChatFormatting.WHITE + wp.name);
	}

	/**
	 * Permanently deletes a waypoint from the current lobby.
	 */
	public void deleteWaypointPermanently(Waypoint wp) {
		if (wp == null) return;
		if ("Crystal Nucleus".equalsIgnoreCase(wp.name)) {
			McQueenHollowsConfig c = cfg();
			if (c != null) {
				c.nucleusEnabled = false;
				NotEnoughUpdates.INSTANCE.saveConfig();
			}
			if (isTargetedWaypoint(wp)) stopNavigation(false);
			sendChat(EnumChatFormatting.YELLOW + "Crystal Nucleus is fixed (hidden instead; tap Show anytime).");
			return;
		}
		if (isTargetedWaypoint(wp)) {
			stopNavigation(false);
		}
		waypoints.remove(wp);
		saveUnifiedChCache();
		sendChat(EnumChatFormatting.RED + "Deleted waypoint: " + EnumChatFormatting.WHITE + wp.name);
	}

	public void dismissWaypoint(Waypoint wp) {
		toggleHideWaypoint(wp);
	}

	private int clampShareCoord(int val, int minV, int maxV, boolean applyClamp) {
		if (!applyClamp) return val;
		return Math.max(minV, Math.min(maxV, val));
	}

	private int snapNearCompact(int raw, int minV, int maxV, boolean isY, boolean inChBounds) {
		int floor5 = (int) (Math.floor(raw / 5.0) * 5);
		int[] cands = isY
			? new int[]{floor5, floor5 + 5, floor5 - 5}
			: new int[]{floor5, floor5 + 5, floor5 - 5, floor5 + 10};
		List<Integer> valid = new ArrayList<Integer>();
		for (int v : cands) {
			int cv = clampShareCoord(v, minV, maxV, inChBounds);
			if (cv != raw && Math.abs(cv - raw) <= (isY ? 7 : 9) && !valid.contains(cv)) {
				valid.add(cv);
			}
		}
		if (valid.isEmpty()) return clampShareCoord(floor5 + 5, minV, maxV, inChBounds);
		return valid.get(shareRng.nextInt(valid.size()));
	}

	private int randomNonExactOffset(int raw, int minStep, int maxStep, int minV, int maxV, boolean inChBounds) {
		List<Integer> valid = new ArrayList<Integer>();
		for (int d = minStep; d <= maxStep; d++) {
			int p = clampShareCoord(raw + d, minV, maxV, inChBounds);
			int m = clampShareCoord(raw - d, minV, maxV, inChBounds);
			if (p != raw && !valid.contains(p)) valid.add(p);
			if (m != raw && !valid.contains(m)) valid.add(m);
		}
		if (valid.isEmpty()) return raw;
		return valid.get(shareRng.nextInt(valid.size()));
	}

	private void ensureSafeShareCoords(Waypoint wp) {
		if (wp == null) return;
		if (wp.shareX != Integer.MIN_VALUE && wp.shareY != Integer.MIN_VALUE && wp.shareZ != Integer.MIN_VALUE) {
			return;
		}
		int rx = (int) Math.round(wp.x);
		int ry = (int) Math.round(wp.y);
		int rz = (int) Math.round(wp.z);
		boolean inChBounds = (rx >= 200 && rx <= 825 && rz >= 200 && rz <= 825);
		boolean alreadyCompact = (rx % 5 == 0) && (ry % 5 == 0) && (rz % 5 == 0);

		int sx, sy, sz;
		if (alreadyCompact) {
			// Already multiple of 5 (e.g. 300, 65, 400): pick natural random nearby coords (X/Z +-3..10, Y +-2..5)
			sx = randomNonExactOffset(rx, 3, 10, 205, 820, inChBounds);
			sy = randomNonExactOffset(ry, 2, 5, 32, 180, inChBounds);
			sz = randomNonExactOffset(rz, 3, 10, 205, 820, inChBounds);
		} else {
			// Exact non-compact compass coords (e.g. 347, 64, 389): snap cleanly to nearby compact multiples of 5
			sx = snapNearCompact(rx, 205, 820, false, inChBounds);
			sy = snapNearCompact(ry, 32, 180, true, inChBounds);
			sz = snapNearCompact(rz, 205, 820, false, inChBounds);
		}
		if (sx == rx && sy == ry && sz == rz) {
			sx = clampShareCoord(rx + 5, 205, 820, inChBounds);
		}
		wp.shareX = sx;
		wp.shareY = sy;
		wp.shareZ = sz;
		saveUnifiedChCache();
	}

	/**
	 * Maps any Crystal Hollows structure display name to its compact lowercase share keyword
	 * (no colons, no commas, no capital letters) while full display names stay unchanged in-game.
	 */
	public static String toShortShareName(String rawName) {
		if (rawName == null) return "coords";
		String clean = rawName.replaceAll("(?i)§.", "").replace("(Chat)", "").trim().toLowerCase(Locale.US);
		if (clean.isEmpty()) return "coords";
		if (clean.contains("divan") && clean.contains("bal")) return "divan";
		if (clean.contains("divan")) return "divan";
		if (clean.contains("temple")) return "temple";
		if (clean.contains("king") || clean.contains("yolkar")) return "king";
		if (clean.contains("queen")) return "queen";
		if (clean.contains("grotto") || clean.contains("fairy")) return "grotto";
		if (clean.contains("corleone")) return "corleone";
		if (clean.contains("city") || clean.contains("precursor")) return "city";
		if (clean.contains("bal") || clean.contains("khazad")) return "bal";
		if (clean.contains("nucleus")) return "nucleus";
		if (clean.contains("odawa")) return "odawa";
		if (clean.contains("key guardian") || clean.contains("guardian")) return "key";
		String stripped = clean.replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
		return stripped.isEmpty() ? "coords" : stripped;
	}

	/**
	 * Returns compact lowercase approximate coordinates for Copy / Chat sharing
	 * (e.g. "divan 100 65 300" — no colons, no commas, all lowercase, never raw compass coords!).
	 */
	public String formatWaypointCoordsText(Waypoint wp) {
		if (wp == null) return "";
		if ("Crystal Nucleus".equalsIgnoreCase(wp.name)) {
			return "nucleus 513 106 513";
		}
		ensureSafeShareCoords(wp);
		return toShortShareName(wp.name) + " " + wp.shareX + " " + wp.shareY + " " + wp.shareZ;
	}

	public void copyWaypointToClipboard(Waypoint wp) {
		if (wp == null) return;
		String msg = formatWaypointCoordsText(wp);
		try {
			net.minecraft.client.gui.GuiScreen.setClipboardString(msg);
		} catch (Throwable ignored) {}
		sendChat(EnumChatFormatting.GREEN + "Copied to clipboard: " + EnumChatFormatting.WHITE + msg);
	}

	public void shareWaypointToChat(Waypoint wp) {
		if (wp == null) return;
		Minecraft mc = Minecraft.getMinecraft();
		String msg = formatWaypointCoordsText(wp);
		try {
			net.minecraft.client.gui.GuiScreen.setClipboardString(msg);
		} catch (Throwable ignored) {}
		if (mc != null && mc.thePlayer != null) {
			mc.thePlayer.sendChatMessage(msg);
		}
	}

	public void resetCurrentLobby(boolean notify) {
		String curId = lobbyId;
		waypoints.clear();
		lastTargetedWaypoint = null;
		navigationPaused = false;
		resetMetalDetectorState(false);
		foundGrottos.clear();
		announcedAlerts.clear();
		hasFirstRay = false;
		restoredLobbySavedDay = -1;
		restoredLobbySavedMs = 0L;
		lastSavedLobbyDay = -1;
		McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();
		if (pf != null) pf.stopPath(false);
		McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
		if (routes != null) routes.clearCrystalHollowsRoutes(false);
		if (curId != null && !curId.isEmpty()) {
			removeLobbyEntryFromCache(curId);
		}
		if (notify) {
			sendChat(EnumChatFormatting.YELLOW + "Reset waypoints for current lobby"
				+ ((curId != null && !curId.isEmpty()) ? (" [" + curId + "]") : "")
				+ " (other saved CH lobbies kept intact).");
		}
	}

	/**
	 * Strictly manual navigation target: NEVER auto-switches to another structure when you disable navigation!
	 */
	public Waypoint getCurrentNavigationTarget(Minecraft mc) {
		if (navigationPaused || lastTargetedWaypoint == null) return null;
		if ("Crystal Nucleus".equalsIgnoreCase(lastTargetedWaypoint.name)) {
			McQueenHollowsConfig c = cfg();
			if (c != null && c.nucleusEnabled && inCrystalHollows) return lastTargetedWaypoint;
			return null;
		}
		List<Waypoint> active = getActiveWaypoints();
		for (int i = 0; i < active.size(); i++) {
			Waypoint w = active.get(i);
			if (w == lastTargetedWaypoint || (w.name != null && w.name.equalsIgnoreCase(lastTargetedWaypoint.name))) {
				return w;
			}
		}
		return null;
	}

	/**
	 * Returns ALL lobby waypoints (visible AND hidden) for /mq wp list so you can Unhide or permanently Delete them!
	 */
	public List<Waypoint> getAllLobbyWaypointsForList() {
		List<Waypoint> out = new ArrayList<Waypoint>();
		McQueenHollowsConfig c = cfg();
		if (c == null) return out;
		if (inCrystalHollows) {
			Waypoint nuc = new Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false);
			nuc.hidden = !c.nucleusEnabled;
			out.add(nuc);
		}
		for (int i = 0; i < waypoints.size(); i++) {
			out.add(waypoints.get(i));
		}
		return out;
	}

	public String getActiveAlertText() {
		if (System.currentTimeMillis() > alertExpireMs) {
			activeAlertText = "";
		}
		return activeAlertText;
	}

	public List<Waypoint> getActiveWaypoints() {
		List<Waypoint> out = new ArrayList<Waypoint>();
		McQueenHollowsConfig c = cfg();
		McQueenNavigationConfig nav = navCfg();
		if (c == null) return out;
		boolean beaconsOn = c.beaconsEnabled;
		boolean wpOn = (nav == null) || nav.waypointsEnabled;
		if (!beaconsOn && !wpOn) return out;

		if (beaconsOn && inCrystalHollows && c.nucleusEnabled) {
			out.add(new Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false));
		}

		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			if (wp.hidden) continue;
			if (wp.manual && !wpOn) continue;
			if (!wp.manual && !beaconsOn) continue;
			if (c.autoHideFinished && isWaypointCrystalFinished(wp)) continue;
			out.add(wp);
		}
		return out;
	}

	public boolean isWaypointCrystalFinished(Waypoint wp) {
		if (wp == null || wp.manual || wp.name == null) return false;
		String n = wp.name.toLowerCase(Locale.US);
		if (n.contains("divan") && n.contains("bal")) {
			return isCrystalDone(jade) && isCrystalDone(topaz);
		}
		if (n.contains("divan") && isCrystalDone(jade)) return true;
		if ((n.contains("precursor") || n.contains("robot")) && isCrystalDone(sapphire)) return true;
		if ((n.contains("bal") || n.contains("khazad")) && isCrystalDone(topaz)) return true;
		if ((n.contains("jungle") || n.contains("temple") || n.contains("odawa")) && isCrystalDone(amethyst)) return true;
		if ((n.contains("goblin") || n.contains("queen") || n.contains("yolkar")) && isCrystalDone(amber)) return true;
		return false;
	}

	public Waypoint pickPathfinderTarget(Minecraft mc) {
		List<Waypoint> active = getActiveWaypoints();
		if (active.isEmpty() || mc == null || mc.thePlayer == null) return null;

		if (lastTargetedWaypoint != null && active.contains(lastTargetedWaypoint)) {
			if (!"Crystal Nucleus".equalsIgnoreCase(lastTargetedWaypoint.name)) {
				return lastTargetedWaypoint;
			}
		}

		Waypoint best = null;
		double bestDist = Double.MAX_VALUE;
		for (Waypoint wp : active) {
			if ("Crystal Nucleus".equalsIgnoreCase(wp.name)) continue;
			double d = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, wp.x + 0.5, wp.y + 0.5, wp.z + 0.5);
			if (d > 6.0 && d < bestDist) {
				bestDist = d;
				best = wp;
			}
		}
		return best;
	}

	public void onTimeUpdatePacket(long totalWorldTime, long worldTime) {
		long now = System.currentTimeMillis();
		if (lastTimePacketMs > 0L) {
			long elapsedMs = now - lastTimePacketMs;
			if (elapsedMs >= 250L && elapsedMs <= 10000L) {
				long tickDelta = 20L;
				if (totalWorldTime > lastTimePacketWorldTicks && lastTimePacketWorldTicks >= 0L) {
					long d = totalWorldTime - lastTimePacketWorldTicks;
					if (d >= 5L && d <= 200L) tickDelta = d;
				}
				double sample = Math.max(0.0, Math.min(20.0, (tickDelta * 1000.0) / (double) elapsedMs));
				tpsSamples[tpsSampleCursor] = sample;
				tpsSampleCursor = (tpsSampleCursor + 1) % tpsSamples.length;
				if (tpsSampleCount < tpsSamples.length) tpsSampleCount++;
				double sum = 0.0;
				for (int i = 0; i < tpsSampleCount; i++) sum += tpsSamples[i];
				estimatedTps = sum / tpsSampleCount;
			}
		}
		lastTimePacketMs = now;
		lastTimePacketWorldTicks = totalWorldTime;

		if (totalWorldTime >= 0L) {
			rawServerTotalTime = totalWorldTime;
		}
		long absWorldTime = Math.abs(worldTime);
		if (absWorldTime >= 0L) {
			rawServerWorldTime = absWorldTime;
		}
		recomputeLobbyDay(Minecraft.getMinecraft());
		validateRestoredLobbyDay();
	}

	private void recomputeLobbyDay(Minecraft mc) {
		long bestTicks = 0L;
		if (rawServerTotalTime > 0L) {
			bestTicks = Math.max(bestTicks, rawServerTotalTime);
		}
		if (rawServerWorldTime > 0L) {
			bestTicks = Math.max(bestTicks, rawServerWorldTime);
		}
		if (mc != null && mc.theWorld != null) {
			long clientTotal = mc.theWorld.getTotalWorldTime();
			if (clientTotal > 0L) {
				bestTicks = Math.max(bestTicks, clientTotal);
			}
		}
		lobbyDay = (int) (bestTicks / 24000L);
	}

	public void onBlockChangePacket(BlockPos pos, IBlockState newState) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.chestEspEnabled || !inCrystalHollows) return;
		if (pos == null || newState == null || newState.getBlock() != Blocks.chest) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;

		double dist = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		if (dist > 10.5) return;

		IBlockState oldState = mc.theWorld.getBlockState(pos);
		Block oldBlock = (oldState != null) ? oldState.getBlock() : null;
		if (oldBlock == Blocks.air || oldBlock == Blocks.stone || oldBlock == Blocks.stained_hardened_clay || oldBlock == Blocks.cobblestone) {
			if (!spawnedChests.contains(pos)) {
				spawnedChests.add(pos);
			}
			if (!announcedChests.contains(pos)) {
				announcedChests.add(pos);
				mc.thePlayer.playSound("note.pling", 0.55F, 1.5F);
			}
		}
	}

	public void onWorldUnload() {
		if (inCrystalHollows && lobbyId != null && !lobbyId.isEmpty()) {
			if (lobbyResettingAlert) {
				removeLobbyEntryFromCache(lobbyId);
			} else {
				saveUnifiedChCache();
			}
		}

		waypoints.clear();
		lastTargetedWaypoint = null;
		navigationPaused = false;
		restoredLobbySavedDay = -1;
		restoredLobbySavedMs = 0L;
		lastSavedLobbyDay = -1;
		detectorSamples.clear();
		solvedTreasurePos = null;
		spawnedChests.clear();
		announcedChests.clear();
		foundGrottos.clear();
		announcedAlerts.clear();
		hasFirstRay = false;
		kingsScentExpireMs = 0L;
		lastWormAlertMs = 0L;
		inCrystalHollows = false;
		currentZone = "";
		lobbyId = "";
		restoredLobbyId = "";
		rawServerTotalTime = -1L;
		rawServerWorldTime = -1L;
		lobbyDay = 0;
		lobbyResettingAlert = false;
		currentHeat = 0;
		heatAlarmArmed = true;
		tpsSampleCount = 0;
		tpsSampleCursor = 0;
		lastTimePacketMs = 0L;
		lastTimePacketWorldTicks = -1L;
		estimatedTps = 20.0;
		jade = CrystalStatus.UNKNOWN;
		sapphire = CrystalStatus.UNKNOWN;
		topaz = CrystalStatus.UNKNOWN;
		amethyst = CrystalStatus.UNKNOWN;
		amber = CrystalStatus.UNKNOWN;
	}

	public void clearAll(boolean notify) {
		waypoints.clear();
		lastTargetedWaypoint = null;
		resetMetalDetectorState(false);
		foundGrottos.clear();
		hasFirstRay = false;
		saveUnifiedChCache();
		if (notify) {
			sendChat(EnumChatFormatting.YELLOW + "Cleared all lobby waypoints.");
		}
	}

	private JsonObject readCacheRoot() {
		if (chCacheFile == null || !chCacheFile.exists() || chCacheFile.length() == 0L) return new JsonObject();
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(chCacheFile), StandardCharsets.UTF_8));
			JsonObject root = GSON.fromJson(br, JsonObject.class);
			if (root == null) return new JsonObject();
			// Seamless migration from legacy v1.0 single-lobby format to multi-lobby "lobbies" map
			if (!root.has("lobbies") && root.has("lobbyId")) {
				JsonObject migrated = new JsonObject();
				JsonObject lobbies = new JsonObject();
				String oldId = root.get("lobbyId").getAsString().toLowerCase(Locale.US).trim();
				if (!oldId.isEmpty()) {
					lobbies.add(oldId, root);
				}
				migrated.add("lobbies", lobbies);
				return migrated;
			}
			return root;
		} catch (Exception ignored) {
			return new JsonObject();
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	private void writeCacheRoot(JsonObject root) {
		if (chCacheFile == null || root == null) return;
		BufferedWriter bw = null;
		try {
			if (chCacheFile.getParentFile() != null && !chCacheFile.getParentFile().exists()) {
				chCacheFile.getParentFile().mkdirs();
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(chCacheFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(root));
			bw.flush();
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	public synchronized void saveUnifiedChCache() {
		saveUnifiedChCacheForLobby(this.lobbyId);
	}

	private synchronized void saveUnifiedChCacheForLobby(String targetLobbyId) {
		if (chCacheFile == null || targetLobbyId == null || targetLobbyId.isEmpty()) return;
		try {
			String key = targetLobbyId.toLowerCase(Locale.US).trim();
			if (key.isEmpty()) return;

			JsonObject root = readCacheRoot();
			JsonObject lobbies = (root.has("lobbies") && root.get("lobbies").isJsonObject())
				? root.getAsJsonObject("lobbies")
				: new JsonObject();

			JsonObject entry = new JsonObject();
			entry.addProperty("lobbyId", targetLobbyId);
			entry.addProperty("lobbyDay", lobbyDay);
			entry.addProperty("timestampMs", System.currentTimeMillis());
			if (lastTargetedWaypoint != null && lastTargetedWaypoint.name != null) {
				entry.addProperty("activeTargetName", lastTargetedWaypoint.name);
			}

			JsonArray wpArr = new JsonArray();
			for (Waypoint wp : waypoints) {
				JsonObject wo = new JsonObject();
				wo.addProperty("name", wp.name);
				wo.addProperty("x", wp.x);
				wo.addProperty("y", wp.y);
				wo.addProperty("z", wp.z);
				wo.addProperty("hidden", wp.hidden);
				wo.addProperty("manual", wp.manual);
				if (wp.shareX != Integer.MIN_VALUE) {
					wo.addProperty("shareX", wp.shareX);
					wo.addProperty("shareY", wp.shareY);
					wo.addProperty("shareZ", wp.shareZ);
				}
				wpArr.add(wo);
			}
			entry.add("waypoints", wpArr);

			JsonArray grottoArr = new JsonArray();
			for (BlockPos gp : foundGrottos) {
				JsonObject go = new JsonObject();
				go.addProperty("x", gp.getX());
				go.addProperty("y", gp.getY());
				go.addProperty("z", gp.getZ());
				grottoArr.add(go);
			}
			entry.add("foundGrottos", grottoArr);

			if (solvedTreasurePos != null) {
				JsonObject to = new JsonObject();
				to.addProperty("x", solvedTreasurePos.getX());
				to.addProperty("y", solvedTreasurePos.getY());
				to.addProperty("z", solvedTreasurePos.getZ());
				entry.add("solvedTreasure", to);
			}

			McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
			if (routes != null) {
				entry.add("chRoutes", routes.serializeChRoutesToJson());
				entry.addProperty("activeChRouteName", routes.getActiveChRouteName());
			}

			lobbies.add(key, entry);

			// Prune oldest lobbies if more than MAX_SAVED_LOBBIES (12)
			if (lobbies.entrySet().size() > MAX_SAVED_LOBBIES) {
				List<Map.Entry<String, JsonElement>> list = new ArrayList<Map.Entry<String, JsonElement>>(lobbies.entrySet());
				Collections.sort(list, new Comparator<Map.Entry<String, JsonElement>>() {
					@Override
					public int compare(Map.Entry<String, JsonElement> a, Map.Entry<String, JsonElement> b) {
						long ta = (a.getValue().isJsonObject() && a.getValue().getAsJsonObject().has("timestampMs"))
							? a.getValue().getAsJsonObject().get("timestampMs").getAsLong() : 0L;
						long tb = (b.getValue().isJsonObject() && b.getValue().getAsJsonObject().has("timestampMs"))
							? b.getValue().getAsJsonObject().get("timestampMs").getAsLong() : 0L;
						return Long.compare(tb, ta);
					}
				});
				JsonObject trimmed = new JsonObject();
				for (int i = 0; i < Math.min(MAX_SAVED_LOBBIES, list.size()); i++) {
					trimmed.add(list.get(i).getKey(), list.get(i).getValue());
				}
				lobbies = trimmed;
			}

			root.add("lobbies", lobbies);
			writeCacheRoot(root);
			if (targetLobbyId.equalsIgnoreCase(this.lobbyId)) lastSavedLobbyDay = lobbyDay;
		} catch (Exception ignored) {}
	}

	private synchronized void removeLobbyEntryFromCache(String targetLobbyId) {
		if (chCacheFile == null || targetLobbyId == null || targetLobbyId.isEmpty()) return;
		try {
			String key = targetLobbyId.toLowerCase(Locale.US).trim();
			JsonObject root = readCacheRoot();
			if (root.has("lobbies") && root.get("lobbies").isJsonObject()) {
				JsonObject lobbies = root.getAsJsonObject("lobbies");
				if (lobbies.has(key)) {
					lobbies.remove(key);
					root.add("lobbies", lobbies);
					writeCacheRoot(root);
				}
			}
		} catch (Exception ignored) {}
	}

	private void wipeChCacheFile() {
		if (lobbyId != null && !lobbyId.isEmpty()) {
			removeLobbyEntryFromCache(lobbyId);
		}
	}

	private void validateRestoredLobbyDay() {
		if (restoredLobbySavedDay < 0 || lobbyId == null || lobbyId.isEmpty()) return;
		if (rawServerTotalTime < 0L && rawServerWorldTime < 0L) return;
		boolean dayRolledBack = (restoredLobbySavedDay >= 2 && lobbyDay < restoredLobbySavedDay);
		long elapsedDays = (restoredLobbySavedMs > 0L)
			? ((System.currentTimeMillis() - restoredLobbySavedMs) / (20L * 60L * 1000L))
			: 0L;
		boolean passedMaxDay = (restoredLobbySavedDay + elapsedDays) > 21L && lobbyDay < 4;
		if (dayRolledBack || passedMaxDay) {
			String lid = lobbyId;
			restoredLobbySavedDay = -1;
			restoredLobbySavedMs = 0L;
			waypoints.clear();
			lastTargetedWaypoint = null;
			foundGrottos.clear();
			solvedTreasurePos = null;
			removeLobbyEntryFromCache(lid);
			McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
			if (routes != null) routes.clearCrystalHollowsRoutes(false);
			McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();
			if (pf != null) pf.clearPath();
			sendChat(EnumChatFormatting.YELLOW + "Lobby [" + lid + "] reset detected (Day " + lobbyDay + ") — cleared stale waypoints.");
		}
	}

	private synchronized void checkAndRestoreLobbyCache(String detectedLobbyId) {
		if (detectedLobbyId == null || detectedLobbyId.isEmpty()) return;
		if (detectedLobbyId.equalsIgnoreCase(restoredLobbyId)) return;
		// Handle same-dimension lobby switch (without WorldUnload): save previous lobby & wipe memory first!
		if (restoredLobbyId != null && !restoredLobbyId.isEmpty()) {
			if (lobbyResettingAlert) {
				removeLobbyEntryFromCache(restoredLobbyId);
			} else {
				saveUnifiedChCacheForLobby(restoredLobbyId);
			}
			waypoints.clear();
			lastTargetedWaypoint = null;
			navigationPaused = false;
			foundGrottos.clear();
			solvedTreasurePos = null;
			detectorSamples.clear();
			announcedAlerts.clear();
			restoredLobbySavedDay = -1;
			restoredLobbySavedMs = 0L;
			lastSavedLobbyDay = -1;
		}
		restoredLobbyId = detectedLobbyId;

		McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
		McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();

		JsonObject root = readCacheRoot();
		JsonObject lobbies = (root.has("lobbies") && root.get("lobbies").isJsonObject())
			? root.getAsJsonObject("lobbies") : null;
		String key = detectedLobbyId.toLowerCase(Locale.US).trim();

		if (lobbies == null || !lobbies.has(key) || !lobbies.get(key).isJsonObject()) {
			if (routes != null) routes.clearCrystalHollowsRoutes(false);
			if (pf != null) pf.clearPath();
			return;
		}

		try {
			JsonObject entry = lobbies.getAsJsonObject(key);
			int cachedDay = entry.has("lobbyDay") ? entry.get("lobbyDay").getAsInt() : 0;
			long cachedTs = entry.has("timestampMs") ? entry.get("timestampMs").getAsLong() : 0L;
			long ageMs = System.currentTimeMillis() - cachedTs;

			// Estimate elapsed SkyBlock days (~20 minutes per SkyBlock day)
			long estElapsedDays = ageMs / (20L * 60L * 1000L);
			boolean passedDay21 = (cachedDay + estElapsedDays) > 21L;
			boolean dayRolledBack = (cachedDay >= 2 && lobbyDay < cachedDay && (rawServerTotalTime >= 0L || rawServerWorldTime >= 0L));
			boolean tooOld = ageMs > (7L * 60L * 60L * 1000L);

			if (dayRolledBack || passedDay21 || tooOld) {
				removeLobbyEntryFromCache(detectedLobbyId);
				if (routes != null) routes.clearCrystalHollowsRoutes(false);
				if (pf != null) pf.clearPath();
				sendChat(EnumChatFormatting.YELLOW + "Lobby [" + detectedLobbyId + "] reset detected — cleared old beacons & CH routes.");
				return;
			}

			restoredLobbySavedDay = cachedDay;
			restoredLobbySavedMs = cachedTs;

			int restoredWps = 0;
			if (entry.has("waypoints") && entry.get("waypoints").isJsonArray()) {
				for (JsonElement el : entry.getAsJsonArray("waypoints")) {
					if (el == null || !el.isJsonObject()) continue;
					JsonObject wo = el.getAsJsonObject();
					if (!wo.has("name")) continue;
					String name = wo.get("name").getAsString();
					double x = wo.get("x").getAsDouble();
					double y = wo.get("y").getAsDouble();
					double z = wo.get("z").getAsDouble();
					boolean hidden = wo.has("hidden") && wo.get("hidden").getAsBoolean();
					boolean manual = wo.has("manual") && wo.get("manual").getAsBoolean();
					if (findWaypointByName(name) == null) {
						Waypoint wp = new Waypoint(name, x, y, z, manual);
						wp.hidden = hidden;
						if (wo.has("shareX") && wo.has("shareY") && wo.has("shareZ")) {
							wp.shareX = wo.get("shareX").getAsInt();
							wp.shareY = wo.get("shareY").getAsInt();
							wp.shareZ = wo.get("shareZ").getAsInt();
						}
						waypoints.add(wp);
						restoredWps++;
					}
				}
			}

			if (entry.has("foundGrottos") && entry.get("foundGrottos").isJsonArray()) {
				for (JsonElement el : entry.getAsJsonArray("foundGrottos")) {
					if (el == null || !el.isJsonObject()) continue;
					JsonObject go = el.getAsJsonObject();
					if (go.has("x") && go.has("y") && go.has("z")) {
						foundGrottos.add(new BlockPos(go.get("x").getAsInt(), go.get("y").getAsInt(), go.get("z").getAsInt()));
					}
				}
			}

			if (entry.has("solvedTreasure") && entry.get("solvedTreasure").isJsonObject()) {
				JsonObject to = entry.getAsJsonObject("solvedTreasure");
				if (to.has("x") && to.has("y") && to.has("z")) {
					solvedTreasurePos = new BlockPos(to.get("x").getAsInt(), to.get("y").getAsInt(), to.get("z").getAsInt());
				}
			}

			if (entry.has("activeTargetName") && !entry.get("activeTargetName").isJsonNull()) {
				String tName = entry.get("activeTargetName").getAsString();
				if ("Crystal Nucleus".equalsIgnoreCase(tName)) {
					lastTargetedWaypoint = new Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false);
				} else {
					Waypoint foundT = findWaypointByName(tName);
					if (foundT != null) lastTargetedWaypoint = foundT;
				}
			}

			int restoredRoutes = 0;
			if (routes != null && entry.has("chRoutes") && entry.get("chRoutes").isJsonArray()) {
				String activeName = entry.has("activeChRouteName") ? entry.get("activeChRouteName").getAsString() : "";
				restoredRoutes = routes.restoreChRoutesFromJson(entry.getAsJsonArray("chRoutes"), activeName);
			}

			if (restoredWps > 0 || restoredRoutes > 0) {
				sendChat(EnumChatFormatting.GREEN + "Lobby [" + detectedLobbyId + "] (Day " + Math.max(lobbyDay, cachedDay) + ") — restored "
					+ EnumChatFormatting.AQUA + restoredWps + " waypoints"
					+ (restoredRoutes > 0 ? (EnumChatFormatting.GRAY + " & " + EnumChatFormatting.LIGHT_PURPLE + restoredRoutes + " CH routes") : "")
					+ EnumChatFormatting.GREEN + "!");
			}
		} catch (Exception ignored) {}
	}

	private boolean hasKingsScent() {
		return System.currentTimeMillis() < kingsScentExpireMs;
	}

	private Waypoint findWaypointByName(String exactName) {
		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			if (wp.name != null && wp.name.equalsIgnoreCase(exactName)) {
				return wp;
			}
		}
		return null;
	}

	public void addOrUpdateWaypoint(String name, double x, double y, double z, boolean announce) {
		addOrUpdateWaypoint(name, x, y, z, announce, false);
	}

	public void addOrUpdateWaypoint(String name, double x, double y, double z, boolean announce, boolean manual) {
		McQueenHollowsConfig c = cfg();
		if (!manual && c != null && c.nucleusEnabled && "Crystal Nucleus".equalsIgnoreCase(name)) {
			if (announce) {
				sendChat(EnumChatFormatting.AQUA + "Compass pointed to " + EnumChatFormatting.WHITE + "Crystal Nucleus" + EnumChatFormatting.GRAY + " (already marked).");
			}
			return;
		}

		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			boolean sameName = wp.name.equalsIgnoreCase(name);
			boolean veryClose = distance3D(wp.x, wp.y, wp.z, x, y, z) < 16.0;

			if (veryClose && !sameName) {
				String a = wp.name.toLowerCase(Locale.US);
				String b = name.toLowerCase(Locale.US);
				if ((a.contains("yolkar") && b.contains("queen")) || (a.contains("queen") && b.contains("yolkar"))
					|| (a.contains("odawa") && b.contains("jungle")) || (a.contains("jungle") && b.contains("odawa"))) {
					continue;
				}
			}

			if (sameName || veryClose) {
				if (veryClose && "Divan / Bal".equalsIgnoreCase(name)) {
					String exLow = wp.name.toLowerCase(Locale.US);
					if (exLow.equals("mines of divan") || exLow.equals("khazad-dum (bal)")) {
						name = wp.name;
					}
				}
				wp.name = name;
				wp.x = x;
				wp.y = y;
				wp.z = z;
				wp.hidden = false;
				wp.shareX = Integer.MIN_VALUE;
				if (manual) wp.manual = true;
				saveUnifiedChCache();
				if (announce) {
					sendChat(EnumChatFormatting.AQUA + "Updated beacon: " + EnumChatFormatting.GREEN + name
						+ EnumChatFormatting.GRAY + " (" + (int) Math.round(x) + ", " + (int) Math.round(y) + ", " + (int) Math.round(z) + ")");
				}
				return;
			}
		}

		Waypoint added = new Waypoint(name, x, y, z, manual);
		waypoints.add(added);
		saveUnifiedChCache();
		if (announce) {
			sendChat(EnumChatFormatting.GREEN + "Added beacon: " + EnumChatFormatting.AQUA + name
				+ EnumChatFormatting.GRAY + " (" + (int) Math.round(x) + ", " + (int) Math.round(y) + ", " + (int) Math.round(z) + ")");
		}
	}

	public void addManualWaypoint(String name) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		double x = Math.floor(mc.thePlayer.posX);
		double y = Math.floor(mc.thePlayer.posY);
		double z = Math.floor(mc.thePlayer.posZ);
		addOrUpdateWaypoint(name, x, y, z, true, true);
	}

	public void spawnTestBeacon() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		float yawRad = (float) Math.toRadians(mc.thePlayer.rotationYaw);
		double tx = Math.floor(mc.thePlayer.posX - Math.sin(yawRad) * 15.0);
		double ty = Math.floor(mc.thePlayer.posY + 1.0);
		double tz = Math.floor(mc.thePlayer.posZ + Math.cos(yawRad) * 15.0);
		addOrUpdateWaypoint("Test Beacon", tx, ty, tz, true, true);
	}

	public void shareToChat(String customLabel) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		int x = (int) Math.floor(mc.thePlayer.posX);
		int y = (int) Math.floor(mc.thePlayer.posY);
		int z = (int) Math.floor(mc.thePlayer.posZ);
		String rawLabel = (customLabel != null && !customLabel.trim().isEmpty())
			? customLabel.trim()
			: (!currentZone.isEmpty() ? currentZone : "coords");
		String shortLabel = toShortShareName(rawLabel);
		mc.thePlayer.sendChatMessage(shortLabel + " " + x + " " + y + " " + z);
	}

	@SubscribeEvent
	public void onInteract(PlayerInteractEvent event) {
		McQueenHollowsConfig c = cfg();
		if (c == null) return;

		if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && event.pos != null) {
			spawnedChests.remove(event.pos);
		}

		if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR && event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		ItemStack held = mc.thePlayer.getHeldItem();
		if (held == null || held.getItem() != Items.compass) return;
		if (inCrystalHollows || stripClean(held.getDisplayName()).contains("wishing")) {
			long now = System.currentTimeMillis();
			lastCompassClickPacketWindowMs = now;
			if (getCooldownSecondsLeft() <= 0.1) {
				lastCompassUseMs = now;
			}
		}
	}

	public void onSpawnPacket(int sx, int sy, int sz, String source) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.beaconsEnabled) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || !inCrystalHollows) return;

		if (c.debugMode) {
			sendChat(EnumChatFormatting.GRAY + "[Debug " + source + "] SpawnPacket: " + sx + ", " + sy + ", " + sz
				+ " | totalTicks=" + rawServerTotalTime + " worldTicks=" + rawServerWorldTime + " day=" + lobbyDay);
		}

		if (sx == 0 && sy == 0 && sz == 0) return;

		ItemStack held = mc.thePlayer.getHeldItem();
		boolean holdingCompass = held != null && held.getItem() == Items.compass;
		boolean recentClick = (System.currentTimeMillis() - lastCompassClickPacketWindowMs <= 4500L);
		if (!holdingCompass && !recentClick) {
			return;
		}
		if (!recentClick && sx >= 460 && sx <= 565 && sz >= 460 && sz <= 565 && sy >= 100 && sy <= 115) {
			return;
		}

		if (c.twoClickMode) {
			handleTwoClickRay(mc, sx, sz);
		} else {
			String guessedName = guessStructureName(sx, sy, sz);
			addOrUpdateWaypoint(guessedName, sx, sy, sz, true, false);
		}
	}

	private void handleTwoClickRay(Minecraft mc, double tx, double tz) {
		double px = mc.thePlayer.posX;
		double pz = mc.thePlayer.posZ;
		double dx = tx - px;
		double dz = tz - pz;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1.0) return;
		dx /= len;
		dz /= len;

		if (!hasFirstRay) {
			hasFirstRay = true;
			ray1X = px;
			ray1Z = pz;
			ray1DirX = dx;
			ray1DirZ = dz;
			sendChat(EnumChatFormatting.YELLOW + "Ray #1 saved! Move ~20 blocks sideways and use Wishing Compass again.");
			return;
		}

		double det = ray1DirX * (-dz) - ray1DirZ * (-dx);
		if (Math.abs(det) < 0.05) {
			sendChat(EnumChatFormatting.RED + "Rays are parallel—move sideways before clicking again.");
			return;
		}
		double rx = px - ray1X;
		double rz = pz - ray1Z;
		double t = (rx * (-dz) - rz * (-dx)) / det;
		double ix = Math.round(ray1X + ray1DirX * t);
		double iz = Math.round(ray1Z + ray1DirZ * t);
		double iy = Math.round(mc.thePlayer.posY);

		hasFirstRay = false;
		String name = guessStructureName((int) ix, (int) iy, (int) iz);
		addOrUpdateWaypoint(name, ix, iy, iz, true, false);
	}

	private int countJungleKeysLive(Minecraft mc) {
		if (mc == null || mc.thePlayer == null) return jungleKeyCount;
		int keys = 0;
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null) continue;
			boolean isKey = false;
			if (st.hasTagCompound()) {
				NBTTagCompound tag = st.getTagCompound();
				if (tag.hasKey("ExtraAttributes", 10)) {
					NBTTagCompound ea = tag.getCompoundTag("ExtraAttributes");
					if (ea.hasKey("id", 8) && "JUNGLE_KEY".equalsIgnoreCase(ea.getString("id"))) {
						isKey = true;
					}
				}
			}
			if (!isKey && stripClean(st.getDisplayName()).contains("jungle key")) {
				isKey = true;
			}
			if (isKey) keys += st.stackSize;
		}
		jungleKeyCount = keys;
		return keys;
	}

	private String guessStructureName(int x, int y, int z) {
		Minecraft mc = Minecraft.getMinecraft();

		if (x >= 460 && x <= 565 && z >= 460 && z <= 565 && y >= 64) {
			return "Crystal Nucleus";
		}

		if (x >= 513 && z < 513) {
			if (y <= 64) {
				if (isCrystalDone(topaz) && !isCrystalDone(jade)) {
					return "Mines of Divan";
				}
				if (isCrystalDone(jade) && !isCrystalDone(topaz)) {
					return "Khazad-dum (Bal)";
				}
				if (!isCrystalDone(topaz) && isInMagmaFieldsZone()) {
					return "Khazad-dum (Bal)";
				}
				if (!isCrystalDone(jade) && !isCrystalDone(topaz)) {
					return "Divan / Bal";
				}
			}
			return "Mines of Divan";
		}

		if (!isCrystalDone(topaz) && (y <= 55 || (isInMagmaFieldsZone() && y <= 64))) {
			return "Khazad-dum (Bal)";
		}

		if (x < 513 && z < 513) {
			int keys = countJungleKeysLive(mc);
			if (keys > 0) {
				return "Jungle Temple";
			}
			Waypoint existingOdawa = findWaypointByName("Odawa");
			if (existingOdawa != null && distance3D(existingOdawa.x, existingOdawa.y, existingOdawa.z, x, y, z) > 20.0) {
				return "Jungle Temple";
			}
			return "Odawa";
		}

		if (x < 513 && z >= 513) {
			if (hasKingsScent()) {
				return "Goblin Queen's Den";
			}
			Waypoint existingYolkar = findWaypointByName("King Yolkar");
			if (existingYolkar != null && distance3D(existingYolkar.x, existingYolkar.y, existingYolkar.z, x, y, z) > 20.0) {
				return "Goblin Queen's Den";
			}
			if (mc.thePlayer != null && isNearKingYolkarNpc(mc) && distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, x, y, z) > 25.0) {
				return "Goblin Queen's Den";
			}
			return "King Yolkar";
		}

		return "Precursor City";
	}

	private boolean isNearKingYolkarNpc(Minecraft mc) {
		if (mc.theWorld == null || mc.thePlayer == null || mc.theWorld.loadedEntityList == null) return false;
		List<Entity> list = mc.theWorld.loadedEntityList;
		for (int i = 0; i < list.size(); i++) {
			Entity e = list.get(i);
			if (!(e instanceof EntityArmorStand)) continue;
			String n = e.getCustomNameTag();
			if (n != null && stripClean(n).contains("king yolkar")) {
				if (distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, e.posX, e.posY, e.posZ) < 20.0) {
					return true;
				}
			}
		}
		return false;
	}

	private void handleNucleusRunCompleted(Minecraft mc) {
		jade = CrystalStatus.NOT_FOUND;
		sapphire = CrystalStatus.NOT_FOUND;
		topaz = CrystalStatus.NOT_FOUND;
		amethyst = CrystalStatus.NOT_FOUND;
		amber = CrystalStatus.NOT_FOUND;
		nucleusResetGraceUntilMs = System.currentTimeMillis() + 5000L;

		for (Waypoint wp : waypoints) {
			wp.hidden = false;
		}
		saveUnifiedChCache();
		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		if (ex != null) ex.onNucleusRunCompleted();
		if (mc != null && mc.thePlayer != null) {
			sendChat(EnumChatFormatting.GREEN + "Nucleus run completed! All discovered structure beacons are visible again.");
		}
	}

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		McQueenHollowsConfig c = cfg();
		if (c == null || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		String clean = stripClean(raw);

		if (event.type == 2) {
			if (c.metalDetectorEnabled && inCrystalHollows) {
				Matcher m = TREASURE_DIST_PATTERN.matcher(clean);
				if (m.find()) {
					try {
						double dist = Double.parseDouble(m.group(1));
						recordMetalDetectorReading(dist);
					} catch (NumberFormatException ignored) {}
				}
			}
			return;
		}

		String strippedAscii = McQueenEconomyTracker.stripVisualJunk(raw);
		if (McQueenAssistant.isPlayerChatOnly(strippedAscii, clean)) return;

		if (inCrystalHollows && (clean.contains("scheduled reboot") || clean.contains("game update")
			|| clean.contains("evacuating to hub") || clean.contains("server will restart")
			|| clean.contains("server reboot") || clean.contains("lobby is closing")
			|| clean.contains("restarting soon") || clean.contains("this server will reboot"))) {
			if (!lobbyResettingAlert) {
				lobbyResettingAlert = true;
				wipeChCacheFile();
				Minecraft mc = Minecraft.getMinecraft();
				if (mc != null && mc.thePlayer != null) {
					triggerAlert(mc, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "CH LOBBY RESETTING!");
				}
			}
		}

		if (inCrystalHollows && (clean.contains("crystal nucleus bundle")
			|| clean.contains("crystal nucleus loot")
			|| clean.contains("completed the crystal nucleus")
			|| clean.contains("all 5 crystals")
			|| (clean.contains("crystal nucleus") && (clean.contains("rewards") || clean.contains("loot bundle") || clean.contains("run complete"))))) {
			if (System.currentTimeMillis() > nucleusResetGraceUntilMs) {
				handleNucleusRunCompleted(Minecraft.getMinecraft());
			}
		}

		if (System.currentTimeMillis() > nucleusResetGraceUntilMs
			&& (clean.contains("crystal found") || clean.contains("you found the"))) {
			if (clean.contains("topaz")) topaz = CrystalStatus.NOT_PLACED;
			else if (clean.contains("jade")) jade = CrystalStatus.NOT_PLACED;
			else if (clean.contains("sapphire")) sapphire = CrystalStatus.NOT_PLACED;
			else if (clean.contains("amethyst")) amethyst = CrystalStatus.NOT_PLACED;
			else if (clean.contains("amber")) amber = CrystalStatus.NOT_PLACED;
		}

		if (clean.contains("king's scent") || clean.contains("kings scent")) {
			if (clean.contains("expired") || clean.contains("wore off") || clean.contains("ended")) {
				kingsScentExpireMs = 0L;
			} else {
				kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
			}
		} else if (clean.contains("king yolkar") && (clean.contains("egg") || clean.contains("smell") || clean.contains("scent") || clean.contains("queen"))) {
			kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
		}

		if (clean.contains("you found") && clean.contains("with your metal detector")) {
			resetMetalDetectorState(false);
			mdLastChestFoundMs = System.currentTimeMillis();
			return;
		}

		if (c.chatCoordsEnabled && inCrystalHollows && raw.contains(":")) {
			Matcher cm = COORDS_PATTERN.matcher(raw.replaceAll("(?i)§.", ""));
			if (cm.find()) {
				try {
					int x = Integer.parseInt(cm.group(1));
					int y = Integer.parseInt(cm.group(2));
					int z = Integer.parseInt(cm.group(3));
					if (x >= 200 && x <= 825 && y >= 25 && y <= 190 && z >= 200 && z <= 825) {
						String label = detectChatStructureLabel(clean);
						if (label != null) {
							addOrUpdateWaypoint(label + " (Chat)", x, y, z, true, false);
						}
					}
				} catch (NumberFormatException ignored) {}
			}
		}
	}

	private String detectChatStructureLabel(String clean) {
		if (clean.contains("grotto") || clean.contains("fairy")) return "Fairy Grotto";
		if (clean.contains("corleone")) return "Boss Corleone";
		if (clean.contains("divan")) return "Mines of Divan";
		if (clean.contains("bal") || clean.contains("khazad")) return "Khazad-dum (Bal)";
		if (clean.contains("temple")) return "Jungle Temple";
		if (clean.contains("odawa")) return "Odawa";
		if (clean.contains("king") || clean.contains("yolkar")) return "King Yolkar";
		if (clean.contains("queen")) return "Goblin Queen";
		if (clean.contains("city") || clean.contains("precursor")) return "Precursor City";
		if (clean.contains("key guardian")) return "Key Guardian";
		return null;
	}

	private synchronized void resetMetalDetectorState(boolean clearCenter) {
		detectorSamples.clear();
		mdCandidates.clear();
		mdDisplayGuesses.clear();
		solvedTreasurePos = null;
		mdConfirmed = false;
		mdMismatchCount = 0;
		mdReadingsUsed = 0;
		mdLastEvalX = Double.NaN;
		mdLastEvalY = Double.NaN;
		mdLastEvalZ = Double.NaN;
		if (clearCenter) divanMinesCenter = null;
	}

	private void locateDivanCenterFromKeepers(Minecraft mc) {
		if (divanMinesCenter != null || mc == null || mc.theWorld == null) return;
		for (Object obj : mc.theWorld.loadedEntityList) {
			if (!(obj instanceof EntityArmorStand)) continue;
			EntityArmorStand stand = (EntityArmorStand) obj;
			if (!stand.hasCustomName()) continue;
			String name = stripClean(stand.getCustomNameTag());
			if (!name.contains("keeper of ")) continue;
			int ox = 0, oz = 0;
			if (name.contains("diamond")) { ox = 33; oz = 3; }
			else if (name.contains("lapis")) { ox = -33; oz = -3; }
			else if (name.contains("emerald")) { ox = -3; oz = 33; }
			else if (name.contains("gold")) { ox = 3; oz = -33; }
			else continue;
			BlockPos kp = stand.getPosition();
			divanMinesCenter = new Vec3i(kp.getX() + ox, kp.getY(), kp.getZ() + oz);
			return;
		}
	}

	private static boolean isDivanTreasureFloorBlock(Minecraft mc, BlockPos pos) {
		if (mc == null || mc.theWorld == null) return false;
		if (!mc.theWorld.isBlockLoaded(pos)) return false;
		net.minecraft.block.Block above = mc.theWorld.getBlockState(pos.up()).getBlock();
		if (above != null && above != Blocks.air && above.getMaterial().blocksMovement()) return false;
		net.minecraft.block.Block b = mc.theWorld.getBlockState(pos).getBlock();
		if (b == null || b == Blocks.air) return false;
		return b == Blocks.gold_block || b == Blocks.prismarine || b == Blocks.chest
			|| b == Blocks.stained_glass || b == Blocks.stained_glass_pane
			|| b == Blocks.wool || b == Blocks.stained_hardened_clay
			|| b == Blocks.stone || b == Blocks.cobblestone
			|| b == Blocks.emerald_block || b == Blocks.diamond_block || b == Blocks.lapis_block;
	}

	private static double distMatchesReading(double px, double py, double pz, BlockPos pos, double reading) {
		double d1 = Math.abs(distance3D(px, py, pz, pos.getX(), pos.getY() + 1.0, pos.getZ()) - reading);
		double d2 = Math.abs(distance3D(px, py, pz, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) - reading);
		return Math.min(d1, d2);
	}

	private static List<BlockPos> clusterCandidates(Collection<BlockPos> input, double px, double py, double pz, int maxClusters) {
		List<BlockPos> sorted = new ArrayList<BlockPos>(input);
		Collections.sort(sorted, new Comparator<BlockPos>() {
			@Override
			public int compare(BlockPos a, BlockPos b) {
				double da = distance3D(px, py, pz, a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5);
				double db = distance3D(px, py, pz, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
				return Double.compare(da, db);
			}
		});
		List<BlockPos> reps = new ArrayList<BlockPos>();
		for (BlockPos bp : sorted) {
			boolean merged = false;
			for (BlockPos r : reps) {
				if (distance3D(r.getX(), r.getY(), r.getZ(), bp.getX(), bp.getY(), bp.getZ()) <= 2.6) {
					merged = true;
					break;
				}
			}
			if (!merged) {
				reps.add(bp);
				if (reps.size() >= maxClusters) break;
			}
		}
		return reps;
	}

	private synchronized void recordMetalDetectorReading(double dist) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
		long now = System.currentTimeMillis();
		if ((now - mdLastChestFoundMs) < 1200L && dist < 6.0) return;

		locateDivanCenterFromKeepers(mc);

		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY + (mc.thePlayer.getEyeHeight() - mc.thePlayer.getDefaultEyeHeight());
		double pz = mc.thePlayer.posZ;

		// Anti-flicker ping guard: require 2 consecutive mismatched readings before clearing a locked treasure!
		if (solvedTreasurePos != null && mdConfirmed) {
			double errNow = distMatchesReading(px, py, pz, solvedTreasurePos, dist);
			if (errNow > 4.5) {
				mdMismatchCount++;
				if (mdMismatchCount < 2) return;
				resetMetalDetectorState(false);
			} else {
				mdMismatchCount = 0;
				return;
			}
		}

		// Stand-Still Ping Filter: eliminates 250-350ms mobile ping drift!
		boolean standingStill = !Double.isNaN(mdPrevX)
			&& distance3D(px, py, pz, mdPrevX, mdPrevY, mdPrevZ) <= 0.14
			&& Math.abs(mdPrevDist - dist) <= 0.18;
		mdPrevX = px;
		mdPrevY = py;
		mdPrevZ = pz;
		mdPrevDist = dist;
		if (!standingStill) return;

		if (!Double.isNaN(mdLastEvalX) && distance3D(px, py, pz, mdLastEvalX, mdLastEvalY, mdLastEvalZ) < 1.2) {
			return;
		}
		mdLastEvalX = px;
		mdLastEvalY = py;
		mdLastEvalZ = pz;
		mdReadingsUsed++;

		// Step 1: Fast Mines of Divan Keeper center + 42 verified chest offsets (shows Guess A/B immediately when multiple match!)
		if (divanMinesCenter != null && mdCandidates.isEmpty()) {
			List<BlockPos> knownHits = new ArrayList<BlockPos>();
			for (Long off : DIVAN_KNOWN_OFFSETS) {
				BlockPos rel = BlockPos.fromLong(off);
				BlockPos cand = new BlockPos(
					divanMinesCenter.getX() + rel.getX(),
					divanMinesCenter.getY() + rel.getY(),
					divanMinesCenter.getZ() + rel.getZ()
				);
				if (distMatchesReading(px, py, pz, cand, dist) <= 0.28) {
					knownHits.add(cand);
				}
			}
			if (knownHits.size() == 1) {
				lockSolvedTreasureSilently(mc, knownHits.get(0), true);
				return;
			} else if (knownHits.size() >= 2) {
				mdCandidates.addAll(knownHits);
				mdDisplayGuesses.clear();
				mdDisplayGuesses.addAll(clusterCandidates(knownHits, px, py, pz, 4));
				mdConfirmed = false;
				solvedTreasurePos = null;
				mdMismatchCount = 0;
				return;
			}
		}

		// Step 2: Exact candidate intersection across Mines of Divan floor blocks (Fakepixel-safe fallback!)
		if (mdCandidates.isEmpty()) {
			int cx = (int) Math.floor(px);
			int cz = (int) Math.floor(pz);
			int minY = Math.max(60, (int) Math.floor(py) - 10);
			int maxY = Math.min(90, (int) Math.floor(py) + 3);
			int rad = Math.min(60, (int) Math.ceil(dist) + 2);
			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					double horizSq = (double) dx * dx + (double) dz * dz;
					if (horizSq > (dist + 3.0) * (dist + 3.0)) continue;
					for (int y = minY; y <= maxY; y++) {
						BlockPos bp = new BlockPos(cx + dx, y, cz + dz);
						if (distMatchesReading(px, py, pz, bp, dist) <= 0.18 && isDivanTreasureFloorBlock(mc, bp)) {
							mdCandidates.add(bp);
						}
					}
				}
			}
		} else {
			Set<BlockPos> narrowed = new HashSet<BlockPos>();
			for (BlockPos bp : mdCandidates) {
				if (distMatchesReading(px, py, pz, bp, dist) <= 0.24) {
					narrowed.add(bp);
				}
			}
			if (narrowed.isEmpty()) {
				mdMismatchCount++;
				if (mdMismatchCount < 2) return;
				resetMetalDetectorState(false);
				return;
			}
			mdMismatchCount = 0;
			mdCandidates.clear();
			mdCandidates.addAll(narrowed);
		}

		if (divanMinesCenter != null && mdCandidates.size() > 1) {
			List<BlockPos> knownMatches = new ArrayList<BlockPos>();
			for (BlockPos bp : mdCandidates) {
				BlockPos rel = new BlockPos(bp.getX() - divanMinesCenter.getX(), bp.getY() - divanMinesCenter.getY(), bp.getZ() - divanMinesCenter.getZ());
				if (DIVAN_KNOWN_OFFSETS.contains(rel.toLong())) knownMatches.add(bp);
			}
			if (knownMatches.size() == 1) {
				lockSolvedTreasureSilently(mc, knownMatches.get(0), true);
				return;
			} else if (knownMatches.size() >= 2 && knownMatches.size() <= 4) {
				mdDisplayGuesses.clear();
				mdDisplayGuesses.addAll(clusterCandidates(knownMatches, px, py, pz, 4));
				mdConfirmed = false;
				solvedTreasurePos = null;
				return;
			}
		}

		List<BlockPos> clusters = clusterCandidates(mdCandidates, px, py, pz, 6);
		if (clusters.size() == 1) {
			boolean confirmed = (mdReadingsUsed >= 2);
			lockSolvedTreasureSilently(mc, clusters.get(0), confirmed);
		} else if (clusters.size() >= 2 && clusters.size() <= 4) {
			mdDisplayGuesses.clear();
			mdDisplayGuesses.addAll(clusters);
			mdConfirmed = false;
			solvedTreasurePos = null;
		}
	}

	private void lockSolvedTreasureSilently(Minecraft mc, BlockPos solved, boolean confirmed) {
		boolean isNewConfirm = confirmed && (!mdConfirmed || solvedTreasurePos == null || !solvedTreasurePos.equals(solved));
		solvedTreasurePos = solved;
		mdConfirmed = confirmed;
		mdMismatchCount = 0;
		mdDisplayGuesses.clear();
		mdDisplayGuesses.add(solved);
		if (confirmed) {
			mdCandidates.clear();
		}
		if (isNewConfirm && mc != null && mc.thePlayer != null) {
			mc.thePlayer.playSound("random.orb", 0.7F, 1.35F);
		}
	}

	public void onClientTick(Minecraft mc) {
		McQueenHollowsConfig c = cfg();
		if (c == null) return;

		tickCounter++;

		if (tickCounter % 15 == 0) {
			updateScoreboardAndTab(mc);
			if (inCrystalHollows) {
				if (lobbyId != null && !lobbyId.isEmpty()) {
					checkAndRestoreLobbyCache(lobbyId);
					if (lobbyDay > 0 && lobbyDay != lastSavedLobbyDay && (!waypoints.isEmpty() || !foundGrottos.isEmpty())) {
						saveUnifiedChCache();
					}
				}
				confirmVisitedCompassWaypoint(mc);
				updateInventoryChecks(mc);
				pruneSpawnedChests(mc);
				if (c.rareMobRadarEnabled) scanRareMobs(mc);

				BlockPos refTreasure = solvedTreasurePos;
				if (refTreasure == null && !mdDisplayGuesses.isEmpty()) refTreasure = mdDisplayGuesses.get(0);
				if (refTreasure != null && mc.thePlayer != null) {
					double td = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
						refTreasure.getX() + 0.5, refTreasure.getY() + 0.5, refTreasure.getZ() + 0.5);
					boolean inDivan = currentZone.toLowerCase(Locale.US).contains("mines of divan");
					if (td > 80.0 || (!inDivan && td > 35.0)) {
						resetMetalDetectorState(false);
					}
				}
			} else {
				spawnedChests.clear();
				resetMetalDetectorState(true);
			}
		}

		if (tickCounter % 35 == 0 && inCrystalHollows && c.blockScanEnabled) {
			scanFairyGrottoLight(mc);
		}
	}

	private void pruneSpawnedChests(Minecraft mc) {
		if (spawnedChests.isEmpty() || mc.theWorld == null || mc.thePlayer == null) return;
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.chestEspEnabled) {
			spawnedChests.clear();
			return;
		}
		List<BlockPos> remove = new ArrayList<BlockPos>();
		for (BlockPos pos : spawnedChests) {
			double d = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (d > 24.0 || mc.theWorld.getBlockState(pos).getBlock() != Blocks.chest) {
				remove.add(pos);
			}
		}
		if (!remove.isEmpty()) {
			spawnedChests.removeAll(remove);
		}
	}

	private void confirmVisitedCompassWaypoint(Minecraft mc) {
		if (mc.thePlayer == null || currentZone == null || currentZone.isEmpty() || waypoints.isEmpty()) return;
		String z = currentZone.toLowerCase(Locale.US);

		String confirmed = null;
		if (z.contains("mines of divan")) confirmed = "Mines of Divan";
		else if (z.contains("khazad")) confirmed = "Khazad-dum (Bal)";
		if (confirmed == null) return;

		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;

		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			if (wp.manual || wp.name == null || wp.name.equalsIgnoreCase(confirmed)) continue;
			String wLow = wp.name.toLowerCase(Locale.US);
			boolean isDivanOrBal = wLow.contains("divan") || wLow.contains("bal") || wLow.contains("khazad");
			if (!isDivanOrBal) continue;

			double dist = distance3D(px, py, pz, wp.x, wp.y, wp.z);
			if (dist <= 85.0) {
				wp.name = confirmed;
				wp.hidden = false;
				saveUnifiedChCache();
				sendChat(EnumChatFormatting.GREEN + "Confirmed beacon: " + EnumChatFormatting.AQUA + confirmed
					+ EnumChatFormatting.GRAY + " (" + (int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z) + ")");
				return;
			}
		}
	}

	private void updateScoreboardAndTab(Minecraft mc) {
		inCrystalHollows = false;
		currentZone = "";
		String detectedLobbyFromTick = "";
		recomputeLobbyDay(mc);

		Scoreboard sb = mc.theWorld.getScoreboard();
		if (sb != null) {
			ScoreObjective obj = sb.getObjectiveInDisplaySlot(1);
			if (obj != null) {
				Collection<Score> scores = sb.getSortedScores(obj);
				for (Score sc : scores) {
					if (sc == null || sc.getPlayerName() == null || sc.getPlayerName().startsWith("#")) continue;
					ScorePlayerTeam team = sb.getPlayersTeam(sc.getPlayerName());
					String line = ScorePlayerTeam.formatPlayerName(team, sc.getPlayerName());
					String clean = stripClean(line);
					if (clean.contains("crystal nucleus") || clean.contains("jungle") || clean.contains("mithril deposits")
						|| clean.contains("goblin holdout") || clean.contains("precursor remnants")
						|| clean.contains("magma fields") || clean.contains("mines of divan")
						|| clean.contains("khazad") || clean.contains("fairy grotto")
						|| clean.contains("goblin queen") || clean.contains("lost precursor")) {
						inCrystalHollows = true;
						currentZone = normalizeAsciiLabel(line);
					}
					Matcher hm = HEAT_PATTERN.matcher(clean);
					if (hm.find()) {
						try {
							currentHeat = Integer.parseInt(hm.group(1));
							McQueenHollowsConfig hc2 = cfg();
							if (hc2 != null && hc2.heatAlarmEnabled && inCrystalHollows) {
								if (currentHeat >= 85 && heatAlarmArmed) {
									heatAlarmArmed = false;
									triggerAlert(mc, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "HEAT " + currentHeat + "! Go Y=65+");
									sendChat(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "Heat reached " + currentHeat + "! "
										+ EnumChatFormatting.YELLOW + "Teleport up to Y=65+ to cool off safely.");
								} else if (currentHeat <= 60) {
									heatAlarmArmed = true;
								}
							}
						} catch (NumberFormatException ignored) {}
					}
					Matcher lm = LOBBY_ID_PATTERN.matcher(clean);
					if (lm.find()) {
						detectedLobbyFromTick = lm.group(1);
					}
				}
			}
		}

		if (mc.getNetHandler() == null) return;
		Collection<NetworkPlayerInfo> infos = mc.getNetHandler().getPlayerInfoMap();
		if (infos == null) return;

		boolean prevAllPlaced = (jade == CrystalStatus.PLACED && sapphire == CrystalStatus.PLACED
			&& topaz == CrystalStatus.PLACED && amethyst == CrystalStatus.PLACED && amber == CrystalStatus.PLACED);
		boolean ignoreTabPlaced = System.currentTimeMillis() < nucleusResetGraceUntilMs;

		for (NetworkPlayerInfo info : infos) {
			if (info == null) continue;
			String raw = null;
			if (info.getDisplayName() != null) {
				raw = info.getDisplayName().getUnformattedText();
			} else if (info.getGameProfile() != null && info.getGameProfile().getName() != null) {
				raw = ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName());
			}
			if (raw == null) continue;
			String clean = stripClean(raw);

			if (clean.contains("area: crystal hollows")) {
				inCrystalHollows = true;
			}
			Matcher sm = TAB_SERVER_PATTERN.matcher(clean);
			if (sm.find() && detectedLobbyFromTick.isEmpty()) {
				detectedLobbyFromTick = sm.group(1);
			}
			if (clean.contains("king's scent") || clean.contains("kings scent")) {
				kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
			}
			if (!ignoreTabPlaced) {
				if (clean.startsWith("jade:")) jade = parseCrystalStatus(clean);
				else if (clean.startsWith("sapphire:")) sapphire = parseCrystalStatus(clean);
				else if (clean.startsWith("topaz:")) topaz = parseCrystalStatus(clean);
				else if (clean.startsWith("amethyst:")) amethyst = parseCrystalStatus(clean);
				else if (clean.startsWith("amber:")) amber = parseCrystalStatus(clean);
			}
		}

		if (!detectedLobbyFromTick.isEmpty()) {
			lobbyId = detectedLobbyFromTick;
		}

		boolean nowAllNotFound = (jade == CrystalStatus.NOT_FOUND && sapphire == CrystalStatus.NOT_FOUND
			&& topaz == CrystalStatus.NOT_FOUND && amethyst == CrystalStatus.NOT_FOUND && amber == CrystalStatus.NOT_FOUND);
		if (prevAllPlaced && nowAllNotFound) {
			handleNucleusRunCompleted(mc);
		}
	}

	private CrystalStatus parseCrystalStatus(String clean) {
		if (clean.contains("not found") || clean.contains("missing")) return CrystalStatus.NOT_FOUND;
		if (clean.contains("not placed") || clean.contains("found") || clean.contains("collected")) return CrystalStatus.NOT_PLACED;
		if (clean.contains("placed")) return CrystalStatus.PLACED;
		return CrystalStatus.UNKNOWN;
	}

	private void updateInventoryChecks(Minecraft mc) {
		Set<String> foundParts = new HashSet<String>();
		countJungleKeysLive(mc);
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null) continue;
			String clean = stripClean(st.getDisplayName());
			for (String part : AUTOMATON_PARTS) {
				if (clean.contains(part.toLowerCase(Locale.US))) {
					foundParts.add(part);
				}
			}
		}
		missingAutomatonParts.clear();
		for (String part : AUTOMATON_PARTS) {
			if (!foundParts.contains(part)) missingAutomatonParts.add(part);
		}
	}

	private void scanRareMobs(Minecraft mc) {
		List<Entity> entities = mc.theWorld.loadedEntityList;
		if (entities == null) return;
		long now = System.currentTimeMillis();

		for (int i = 0; i < entities.size(); i++) {
			Entity e = entities.get(i);
			if (!(e instanceof EntityArmorStand)) continue;
			String rawName = e.getCustomNameTag();
			if (rawName == null || rawName.isEmpty()) continue;
			String clean = stripClean(rawName);

			if (clean.contains("'s ") || clean.contains("pet")) continue;

			String staticBoss = null;
			if (clean.contains("boss corleone")) staticBoss = "Boss Corleone";
			else if (clean.contains("key guardian")) staticBoss = "Key Guardian";

			if (staticBoss != null && !announcedAlerts.contains(staticBoss)) {
				announcedAlerts.add(staticBoss);
				triggerAlert(mc, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + staticBoss + " NEARBY!");
				addOrUpdateWaypoint(staticBoss, Math.floor(e.posX), Math.floor(e.posY), Math.floor(e.posZ), true, false);
				continue;
			}

			boolean inNucleusBox = (e.posX >= 460.0 && e.posX <= 565.0 && e.posZ >= 460.0 && e.posZ <= 565.0);
			boolean hasMobHealth = rawName.contains("/") || rawName.contains("❤");
			if (!inNucleusBox && hasMobHealth && (now - lastWormAlertMs > 12000L)) {
				if (clean.contains("scatha")) {
					lastWormAlertMs = now;
					triggerAlert(mc, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "SCATHA SPAWNED!");
					sendChat(EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "Scatha spawned nearby!");
				} else if (clean.contains("worm") && clean.contains("lv")) {
					lastWormAlertMs = now;
					triggerAlert(mc, EnumChatFormatting.YELLOW + "" + EnumChatFormatting.BOLD + "WORM SPAWNED!");
				}
			}
		}
	}

	private void scanFairyGrottoLight(Minecraft mc) {
		int px = MathHelper.floor_double(mc.thePlayer.posX);
		int py = MathHelper.floor_double(mc.thePlayer.posY);
		int pz = MathHelper.floor_double(mc.thePlayer.posZ);

		for (BlockPos existing : foundGrottos) {
			if (distance3D(px, py, pz, existing.getX(), existing.getY(), existing.getZ()) < 45.0) {
				return;
			}
		}

		int magentaCount = 0;
		int hitX = 0, hitY = 0, hitZ = 0;
		for (int dx = -18; dx <= 18; dx += 3) {
			for (int dy = -9; dy <= 9; dy += 3) {
				for (int dz = -18; dz <= 18; dz += 3) {
					BlockPos pos = new BlockPos(px + dx, py + dy, pz + dz);
					IBlockState st = mc.theWorld.getBlockState(pos);
					Block b = st.getBlock();
					if (b == Blocks.stained_glass || b == Blocks.stained_glass_pane) {
						int meta = b.getMetaFromState(st);
						if (meta == EnumDyeColor.MAGENTA.getMetadata()) {
							magentaCount++;
							hitX = pos.getX();
							hitY = pos.getY();
							hitZ = pos.getZ();
							if (magentaCount >= 4) {
								BlockPos gPos = new BlockPos(hitX, hitY, hitZ);
								foundGrottos.add(gPos);
								String label = (foundGrottos.size() == 1) ? "Fairy Grotto" : ("Fairy Grotto #" + foundGrottos.size());
								triggerAlert(mc, EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + "FAIRY GROTTO FOUND!");
								addOrUpdateWaypoint(label, hitX, hitY, hitZ, true, false);
								return;
							}
						}
					}
				}
			}
		}
	}

	private void triggerAlert(Minecraft mc, String banner) {
		activeAlertText = banner;
		alertExpireMs = System.currentTimeMillis() + 4500L;
		if (mc != null && mc.thePlayer != null) {
			mc.thePlayer.playSound("random.levelup", 0.75F, 1.25F);
		}
	}

	public static void sendChat(String msg) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.thePlayer != null) {
			mc.thePlayer.addChatMessage(new ChatComponentText(
				EnumChatFormatting.GOLD + "[McQueen] " + EnumChatFormatting.RESET + msg
			));
		}
	}

	public static String normalizeAsciiLabel(String s) {
		if (s == null) return "";
		String noColor = s.replaceAll("(?i)§.", "");
		String norm = Normalizer.normalize(noColor, Normalizer.Form.NFD).replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
		return norm.replaceAll("[^\\x20-\\x7E]", "").trim();
	}

	public static String stripClean(String s) {
		if (s == null) return "";
		return normalizeAsciiLabel(s).toLowerCase(Locale.US);
	}

	public static double distance3D(double x1, double y1, double z1, double x2, double y2, double z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
