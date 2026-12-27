package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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

	private final File chCacheFile;
	private final List<Waypoint> waypoints = new ArrayList<Waypoint>();
	private Waypoint lastTargetedWaypoint = null;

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

	private final CopyOnWriteArrayList<BlockPos> spawnedChests = new CopyOnWriteArrayList<BlockPos>();
	private final Set<BlockPos> announcedChests = new HashSet<BlockPos>();

	private final List<BlockPos> foundGrottos = new ArrayList<BlockPos>();
	private final Set<String> announcedAlerts = new HashSet<String>();
	private long lastWormAlertMs = 0L;
	private String activeAlertText = "";
	private long alertExpireMs = 0L;

	private int tickCounter = 0;

	public McQueenCrystalTracker(File neuDir) {
		this.chCacheFile = (neuDir != null) ? new File(neuDir, "mcqueen_ch_cache.json") : null;
	}

	private McQueenHollowsConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows : null;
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
	public List<BlockPos> getHighlightedChests() { return spawnedChests; }
	public Waypoint getLastTargetedWaypoint() { return lastTargetedWaypoint; }

	public String getActiveAlertText() {
		if (System.currentTimeMillis() > alertExpireMs) {
			activeAlertText = "";
		}
		return activeAlertText;
	}

	public List<Waypoint> getActiveWaypoints() {
		List<Waypoint> out = new ArrayList<Waypoint>();
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return out;

		if (inCrystalHollows && c.nucleusEnabled) {
			out.add(new Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false));
		}

		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			if (wp.hidden) continue;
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
		if (c == null || !c.enabled || !c.chestEspEnabled || !inCrystalHollows) return;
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
				wipeChCacheFile();
			} else {
				saveUnifiedChCache();
			}
		}

		waypoints.clear();
		lastTargetedWaypoint = null;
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
		detectorSamples.clear();
		solvedTreasurePos = null;
		foundGrottos.clear();
		hasFirstRay = false;
		saveUnifiedChCache();
		if (notify) {
			sendChat(EnumChatFormatting.YELLOW + "Cleared all lobby waypoints.");
		}
	}

	public void saveUnifiedChCache() {
		if (chCacheFile == null || lobbyId == null || lobbyId.isEmpty()) return;
		BufferedWriter bw = null;
		try {
			JsonObject root = new JsonObject();
			root.addProperty("lobbyId", lobbyId);
			root.addProperty("lobbyDay", lobbyDay);
			root.addProperty("timestampMs", System.currentTimeMillis());

			JsonArray wpArr = new JsonArray();
			for (Waypoint wp : waypoints) {
				JsonObject wo = new JsonObject();
				wo.addProperty("name", wp.name);
				wo.addProperty("x", wp.x);
				wo.addProperty("y", wp.y);
				wo.addProperty("z", wp.z);
				wo.addProperty("hidden", wp.hidden);
				wo.addProperty("manual", wp.manual);
				wpArr.add(wo);
			}
			root.add("waypoints", wpArr);

			McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
			if (routes != null) {
				root.add("chRoutes", routes.serializeChRoutesToJson());
				root.addProperty("activeChRouteName", routes.getActiveChRouteName());
			}

			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(chCacheFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(root));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void wipeChCacheFile() {
		try {
			if (chCacheFile != null && chCacheFile.exists()) {
				chCacheFile.delete();
			}
		} catch (Exception ignored) {
		}
	}

	private void checkAndRestoreLobbyCache(String detectedLobbyId) {
		if (detectedLobbyId == null || detectedLobbyId.isEmpty()) return;
		if (detectedLobbyId.equalsIgnoreCase(restoredLobbyId)) return;
		restoredLobbyId = detectedLobbyId;

		McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
		McQueenPathfinder pf = McQueenManager.getInstance().getPathfinder();

		if (chCacheFile == null || !chCacheFile.exists()) {
			if (routes != null) routes.clearCrystalHollowsRoutes(false);
			if (pf != null) pf.clearPath();
			return;
		}

		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(chCacheFile), StandardCharsets.UTF_8));
			JsonObject root = GSON.fromJson(br, JsonObject.class);
			if (root == null || !root.has("lobbyId")) return;

			String cachedId = root.get("lobbyId").getAsString();
			int cachedDay = root.has("lobbyDay") ? root.get("lobbyDay").getAsInt() : 0;
			long cachedTs = root.has("timestampMs") ? root.get("timestampMs").getAsLong() : 0L;
			long ageMs = System.currentTimeMillis() - cachedTs;

			if (!detectedLobbyId.equalsIgnoreCase(cachedId)) {
				wipeChCacheFile();
				if (routes != null) routes.clearCrystalHollowsRoutes(false);
				if (pf != null) pf.clearPath();
				return;
			}

			boolean dayRolledBack = (cachedDay >= 2 && lobbyDay <= 1 && (rawServerTotalTime >= 0L || rawServerWorldTime >= 0L));
			boolean tooOld = ageMs > (6L * 60L * 60L * 1000L);
			if (dayRolledBack || tooOld) {
				wipeChCacheFile();
				if (routes != null) routes.clearCrystalHollowsRoutes(false);
				if (pf != null) pf.clearPath();
				sendChat(EnumChatFormatting.YELLOW + "Lobby [" + detectedLobbyId + "] reset detected — cleared old beacons & CH routes.");
				return;
			}

			int restoredWps = 0;
			if (root.has("waypoints") && root.get("waypoints").isJsonArray()) {
				for (JsonElement el : root.getAsJsonArray("waypoints")) {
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
						waypoints.add(wp);
						restoredWps++;
					}
				}
			}

			int restoredRoutes = 0;
			if (routes != null && root.has("chRoutes") && root.get("chRoutes").isJsonArray()) {
				String activeName = root.has("activeChRouteName") ? root.get("activeChRouteName").getAsString() : "";
				restoredRoutes = routes.restoreChRoutesFromJson(root.getAsJsonArray("chRoutes"), activeName);
			}

			if (restoredWps > 0 || restoredRoutes > 0) {
				sendChat(EnumChatFormatting.GREEN + "Rejoined lobby [" + detectedLobbyId + "] — restored "
					+ EnumChatFormatting.AQUA + restoredWps + " beacons"
					+ (restoredRoutes > 0 ? (EnumChatFormatting.GRAY + " & " + EnumChatFormatting.LIGHT_PURPLE + restoredRoutes + " CH routes") : "")
					+ EnumChatFormatting.GREEN + "!");
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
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
				if (manual) wp.manual = true;
				lastTargetedWaypoint = wp;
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
		lastTargetedWaypoint = added;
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
		String label = (customLabel != null && !customLabel.trim().isEmpty())
			? customLabel.trim()
			: (!currentZone.isEmpty() ? currentZone : "Coords");
		mc.thePlayer.sendChatMessage(label + ": " + x + ", " + y + ", " + z);
	}

	@SubscribeEvent
	public void onInteract(PlayerInteractEvent event) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return;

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
		if (c == null || !c.enabled) return;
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
		if (c == null || !c.enabled || event.message == null) return;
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
			detectorSamples.clear();
			solvedTreasurePos = null;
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

	private void recordMetalDetectorReading(double dist) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;

		if (!detectorSamples.isEmpty()) {
			DetectorSample last = detectorSamples.get(detectorSamples.size() - 1);
			if (distance3D(px, py, pz, last.x, last.y, last.z) < 2.2) return;
		}
		detectorSamples.add(new DetectorSample(px, py, pz, dist));
		if (detectorSamples.size() > 6) detectorSamples.remove(0);

		if (detectorSamples.size() >= 3) {
			solveTreasureFromSamples(px, py, pz);
		}
	}

	private void solveTreasureFromSamples(double px, double py, double pz) {
		int bestX = 0, bestY = 0, bestZ = 0;
		double bestErr = Double.MAX_VALUE;
		int cx = (int) Math.floor(px);
		int cy = (int) Math.floor(py);
		int cz = (int) Math.floor(pz);
		int r = 38;

		for (int x = cx - r; x <= cx + r; x += 2) {
			for (int z = cz - r; z <= cz + r; z += 2) {
				for (int y = Math.max(60, cy - 8); y <= Math.min(115, cy + 4); y += 2) {
					double err = calcSampleError(x + 0.5, y + 0.5, z + 0.5);
					if (err < bestErr) {
						bestErr = err;
						bestX = x;
						bestY = y;
						bestZ = z;
					}
				}
			}
		}

		for (int x = bestX - 2; x <= bestX + 2; x++) {
			for (int z = bestZ - 2; z <= bestZ + 2; z++) {
				for (int y = bestY - 2; y <= bestY + 2; y++) {
					double err = calcSampleError(x + 0.5, y + 0.5, z + 0.5);
					if (err < bestErr) {
						bestErr = err;
						bestX = x;
						bestY = y;
						bestZ = z;
					}
				}
			}
		}

		if (bestErr < 1.6) {
			BlockPos solved = new BlockPos(bestX, bestY, bestZ);
			if (solvedTreasurePos == null || !solvedTreasurePos.equals(solved)) {
				solvedTreasurePos = solved;
				sendChat(EnumChatFormatting.GOLD + "Metal Detector Solved! " + EnumChatFormatting.YELLOW
					+ bestX + ", " + bestY + ", " + bestZ);
			}
		}
	}

	private double calcSampleError(double tx, double ty, double tz) {
		double sum = 0.0;
		for (int i = 0; i < detectorSamples.size(); i++) {
			DetectorSample s = detectorSamples.get(i);
			double d = distance3D(s.x, s.y, s.z, tx, ty, tz);
			double diff = d - s.dist;
			sum += diff * diff;
		}
		return Math.sqrt(sum / detectorSamples.size());
	}

	public void onClientTick(Minecraft mc) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return;

		tickCounter++;

		if (tickCounter % 15 == 0) {
			updateScoreboardAndTab(mc);
			if (inCrystalHollows) {
				if (lobbyId != null && !lobbyId.isEmpty()) {
					checkAndRestoreLobbyCache(lobbyId);
				}
				confirmVisitedCompassWaypoint(mc);
				updateInventoryChecks(mc);
				pruneSpawnedChests(mc);
				if (c.rareMobRadarEnabled) scanRareMobs(mc);

				if (solvedTreasurePos != null && mc.thePlayer != null) {
					double td = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
						solvedTreasurePos.getX() + 0.5, solvedTreasurePos.getY() + 0.5, solvedTreasurePos.getZ() + 0.5);
					boolean inDivan = currentZone.toLowerCase(Locale.US).contains("mines of divan");
					if (td > 80.0 || (!inDivan && td > 35.0)) {
						solvedTreasurePos = null;
						detectorSamples.clear();
					}
				}
			} else {
				spawnedChests.clear();
				solvedTreasurePos = null;
				detectorSamples.clear();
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
						currentZone = line.replaceAll("(?i)§.", "").replaceAll("[^\\x20-\\x7E]", "").trim();
					}
					Matcher lm = LOBBY_ID_PATTERN.matcher(clean);
					if (lm.find()) {
						lobbyId = lm.group(1);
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
			if (sm.find() && (lobbyId == null || lobbyId.isEmpty())) {
				lobbyId = sm.group(1);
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

	public static String stripClean(String s) {
		if (s == null) return "";
		return s.replaceAll("(?i)§.", "").replaceAll("[^\\x20-\\x7E]", "").trim().toLowerCase(Locale.US);
	}

	public static double distance3D(double x1, double y1, double z1, double x2, double y2, double z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
