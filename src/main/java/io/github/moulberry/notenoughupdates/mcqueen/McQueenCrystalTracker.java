package io.github.moulberry.notenoughupdates.mcqueen;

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
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

		public Waypoint(String name, double x, double y, double z) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.hidden = false;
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

	private static final String[] AUTOMATON_PARTS = {
		"Control Switch", "Electron Transmitter", "FTX 3070",
		"Robotron Reflector", "Superlite Motor", "Synthetic Heart"
	};

	private static final Pattern TREASURE_DIST_PATTERN = Pattern.compile("treasure:\\s*([0-9]+(?:\\.[0-9]+)?)m", Pattern.CASE_INSENSITIVE);
	private static final Pattern COORDS_PATTERN = Pattern.compile("(-?\\d{2,4})[,\\s]+(\\d{1,3})[,\\s]+(-?\\d{2,4})");
	private static final Pattern LOBBY_ID_PATTERN = Pattern.compile("\\b(m\\d+[a-z]{1,3}|mini\\d+[a-z]{1,3}|ch-\\d+)\\b", Pattern.CASE_INSENSITIVE);

	private final List<Waypoint> waypoints = new ArrayList<Waypoint>();

	// Crystal Hollows Live State
	private boolean inCrystalHollows = false;
	private String currentZone = "";
	private String lobbyId = "";
	private int lobbyDay = 0;

	private CrystalStatus jade = CrystalStatus.UNKNOWN;
	private CrystalStatus sapphire = CrystalStatus.UNKNOWN;
	private CrystalStatus topaz = CrystalStatus.UNKNOWN;
	private CrystalStatus amethyst = CrystalStatus.UNKNOWN;
	private CrystalStatus amber = CrystalStatus.UNKNOWN;

	private final List<String> missingAutomatonParts = new ArrayList<String>();
	private int jungleKeyCount = 0;

	// Wishing Compass Cooldown, King's Scent & 2-Click Triangulation
	private long lastCompassUseMs = 0L;
	private long kingsScentExpireMs = 0L;
	private boolean hasFirstRay = false;
	private double ray1X, ray1Z, ray1DirX, ray1DirZ;

	// Metal Detector Solver
	private final List<DetectorSample> detectorSamples = new ArrayList<DetectorSample>();
	private BlockPos solvedTreasurePos = null;

	// Powder Chest ESP & Rare Mob / Grotto Alerts
	private final List<BlockPos> highlightedChests = new ArrayList<BlockPos>();
	private final Set<BlockPos> announcedChests = new HashSet<BlockPos>();
	private final Set<String> announcedAlerts = new HashSet<String>();
	private long lastWormAlertMs = 0L;
	private String activeAlertText = "";
	private long alertExpireMs = 0L;

	private int tickCounter = 0;

	private McQueenHollowsConfig cfg() {
		return NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
	}

	// --- Public Accessors ---

	public boolean isInCrystalHollows() {
		return inCrystalHollows;
	}

	public String getCurrentZone() {
		return currentZone;
	}

	public String getLobbyId() {
		return lobbyId;
	}

	public int getLobbyDay() {
		return lobbyDay;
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

	private boolean isInMagmaFields(Minecraft mc) {
		String z = currentZone.toLowerCase(Locale.US);
		if (z.contains("magma") || z.contains("khazad")) return true;
		return mc != null && mc.thePlayer != null && mc.thePlayer.posY <= 64.0;
	}

	public List<String> getMissingAutomatonNames() {
		return missingAutomatonParts;
	}

	public int getJungleKeyCount() {
		return jungleKeyCount;
	}

	public double getCooldownSecondsLeft() {
		long elapsed = System.currentTimeMillis() - lastCompassUseMs;
		double left = (20000L - elapsed) / 1000.0;
		return left > 0.0 ? left : 0.0;
	}

	public BlockPos getSolvedTreasurePos() {
		return solvedTreasurePos;
	}

	public List<BlockPos> getHighlightedChests() {
		return highlightedChests;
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
		if (c == null || !c.enabled) return out;

		if (inCrystalHollows && c.nucleusEnabled) {
			out.add(new Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0));
		}

		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			if (wp.hidden) continue;
			if (c.autoHideFinished && isWaypointCrystalFinished(wp.name)) continue;
			out.add(wp);
		}
		return out;
	}

	private boolean isWaypointCrystalFinished(String name) {
		if (name == null) return false;
		String n = name.toLowerCase(Locale.US);
		// Ambiguous "Divan / Bal" stays visible until BOTH Jade and Topaz are done
		if (n.contains("divan") && n.contains("bal")) {
			return isCrystalDone(jade) && isCrystalDone(topaz);
		}
		if (n.contains("divan") && isCrystalDone(jade)) return true;
		if ((n.contains("precursor") || n.contains("robot")) && isCrystalDone(sapphire)) return true;
		if ((n.contains("bal") || n.contains("khazad")) && isCrystalDone(topaz)) return true;
		if ((n.contains("jungle") || n.contains("temple")) && isCrystalDone(amethyst)) return true;
		if ((n.contains("goblin") || n.contains("queen") || n.contains("yolkar")) && isCrystalDone(amber)) return true;
		return false;
	}

	// --- Waypoint Actions ---

	public void onWorldUnload() {
		waypoints.clear();
		detectorSamples.clear();
		solvedTreasurePos = null;
		highlightedChests.clear();
		announcedChests.clear();
		announcedAlerts.clear();
		hasFirstRay = false;
		kingsScentExpireMs = 0L;
		lastWormAlertMs = 0L;
		inCrystalHollows = false;
		currentZone = "";
		lobbyId = "";
		jade = CrystalStatus.UNKNOWN;
		sapphire = CrystalStatus.UNKNOWN;
		topaz = CrystalStatus.UNKNOWN;
		amethyst = CrystalStatus.UNKNOWN;
		amber = CrystalStatus.UNKNOWN;
	}

	public void clearAll(boolean notify) {
		waypoints.clear();
		detectorSamples.clear();
		solvedTreasurePos = null;
		hasFirstRay = false;
		if (notify) {
			sendChat(EnumChatFormatting.YELLOW + "Cleared all lobby waypoints.");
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
		for (int i = 0; i < waypoints.size(); i++) {
			Waypoint wp = waypoints.get(i);
			boolean sameName = wp.name.equalsIgnoreCase(name);
			boolean veryClose = distance3D(wp.x, wp.y, wp.z, x, y, z) < 16.0;
			// Never let King Yolkar and Goblin Queen's Den overwrite each other
			if (veryClose && !sameName) {
				String a = wp.name.toLowerCase(Locale.US);
				String b = name.toLowerCase(Locale.US);
				if ((a.contains("yolkar") && b.contains("queen")) || (a.contains("queen") && b.contains("yolkar"))) {
					continue;
				}
			}
			if (sameName || veryClose) {
				// Never downgrade an already-confirmed Divan or Bal waypoint back to "Divan / Bal"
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
				if (announce) {
					sendChat(EnumChatFormatting.AQUA + "Updated beacon: " + EnumChatFormatting.GREEN + name
						+ EnumChatFormatting.GRAY + " (" + (int) Math.round(x) + ", " + (int) Math.round(y) + ", " + (int) Math.round(z) + ")");
				}
				return;
			}
		}
		waypoints.add(new Waypoint(name, x, y, z));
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
		addOrUpdateWaypoint(name, x, y, z, true);
	}

	public void spawnTestBeacon() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		float yawRad = (float) Math.toRadians(mc.thePlayer.rotationYaw);
		double tx = Math.floor(mc.thePlayer.posX - Math.sin(yawRad) * 15.0);
		double ty = Math.floor(mc.thePlayer.posY + 1.0);
		double tz = Math.floor(mc.thePlayer.posZ + Math.cos(yawRad) * 15.0);
		addOrUpdateWaypoint("Test Beacon", tx, ty, tz, true);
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

	// --- Wishing Compass Packet & Right-Click Handling ---

	@SubscribeEvent
	public void onInteract(PlayerInteractEvent event) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return;
		if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR && event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		ItemStack held = mc.thePlayer.getHeldItem();
		if (held == null || held.getItem() != Items.compass) return;
		// Works even if Wishing Compass was custom-renamed via /mq cust
		if (inCrystalHollows || stripClean(held.getDisplayName()).contains("wishing")) {
			if (getCooldownSecondsLeft() <= 0.1) {
				lastCompassUseMs = System.currentTimeMillis();
			}
		}
	}

	public void onSpawnPacket(int sx, int sy, int sz, String source) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || !inCrystalHollows) return;

		if (c.debugMode) {
			sendChat(EnumChatFormatting.GRAY + "[Debug " + source + "] SpawnPacket: " + sx + ", " + sy + ", " + sz);
		}

		// Ignore world origin / default spam
		if (sx == 0 && sy == 0 && sz == 0) return;

		// Accept if holding a compass (even renamed) or used Wishing Compass within the last 4 seconds
		ItemStack held = mc.thePlayer.getHeldItem();
		boolean holdingCompass = held != null && held.getItem() == Items.compass;
		if (!holdingCompass && (System.currentTimeMillis() - lastCompassUseMs > 4000L)) {
			return;
		}
		lastCompassUseMs = System.currentTimeMillis();

		if (c.twoClickMode) {
			handleTwoClickRay(mc, sx, sz);
		} else {
			// Immediately add visible waypoint straight from the Wishing Compass packet (no visit required!)
			String guessedName = guessStructureName(sx, sy, sz);
			addOrUpdateWaypoint(guessedName, sx, sy, sz, true);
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
		addOrUpdateWaypoint(name, ix, iy, iz, true);
	}

	private String guessStructureName(int x, int y, int z) {
		Minecraft mc = Minecraft.getMinecraft();

		// 1. Crystal Nucleus center box
		if (x >= 460 && x <= 565 && z >= 460 && z <= 565 && y >= 64) {
			return "Crystal Nucleus";
		}

		// 2. Mithril Deposits quadrant (X >= 513, Z < 513) — handle Divan vs Bal overlap cleanly!
		if (x >= 513 && z < 513) {
			if (y <= 64) {
				// Already collected Topaz -> cannot be Bal, must be Mines of Divan!
				if (isCrystalDone(topaz) && !isCrystalDone(jade)) {
					return "Mines of Divan";
				}
				// Already collected Jade -> must be Khazad-dum (Bal)!
				if (isCrystalDone(jade) && !isCrystalDone(topaz)) {
					return "Khazad-dum (Bal)";
				}
				// Standing inside Magma Fields -> Khazad-dum (Bal)
				if (!isCrystalDone(topaz) && isInMagmaFields(mc)) {
					return "Khazad-dum (Bal)";
				}
				// Neither Jade nor Topaz collected yet & Y <= 64 -> show "Divan / Bal" immediately, then update on visit!
				if (!isCrystalDone(jade) && !isCrystalDone(topaz)) {
					return "Divan / Bal";
				}
			}
			return "Mines of Divan";
		}

		// 3. Magma Fields / Khazad-dum (Bal) in other quadrants (only when Topaz is still missing)
		if (!isCrystalDone(topaz) && (isInMagmaFields(mc) || y <= 55)) {
			return "Khazad-dum (Bal)";
		}

		// 4. Other Upper Crystal Hollows Biome Quadrants
		if (x < 513 && z < 513) return "Jungle Temple";
		if (x < 513 && z >= 513) {
			// Orange Area (Goblin Holdout):
			// Stage 1 (No King's Scent yet) -> King Yolkar
			// Stage 2 (Has King's Scent OR King Yolkar already saved >20m away) -> Goblin Queen's Den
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

	// --- Chat Coords & Metal Detector Actionbar ---

	@SubscribeEvent
	public void onChatReceived(ClientChatReceivedEvent event) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled || event.message == null) return;
		String raw = event.message.getUnformattedText();
		if (raw == null || raw.isEmpty()) return;
		String clean = stripClean(raw);

		// 1. Actionbar (type 2): Metal Detector distance solver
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

		// Detect crystal pickups directly from chat as instant backup to Tab parsing
		if (clean.contains("crystal found") || clean.contains("you found the")) {
			if (clean.contains("topaz")) topaz = CrystalStatus.NOT_PLACED;
			else if (clean.contains("jade")) jade = CrystalStatus.NOT_PLACED;
			else if (clean.contains("sapphire")) sapphire = CrystalStatus.NOT_PLACED;
			else if (clean.contains("amethyst")) amethyst = CrystalStatus.NOT_PLACED;
			else if (clean.contains("amber")) amber = CrystalStatus.NOT_PLACED;
		}

		// Detect King's Scent buff from King Yolkar (3 Goblin Eggs -> 20 min buff)
		if (clean.contains("king's scent") || clean.contains("kings scent")) {
			if (clean.contains("expired") || clean.contains("wore off") || clean.contains("ended")) {
				kingsScentExpireMs = 0L;
			} else {
				kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
			}
		} else if (clean.contains("king yolkar") && (clean.contains("egg") || clean.contains("smell") || clean.contains("scent") || clean.contains("queen"))) {
			kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
		}

		// Reset Metal Detector when treasure is found
		if (clean.contains("you found") && clean.contains("with your metal detector")) {
			detectorSamples.clear();
			solvedTreasurePos = null;
			return;
		}

		// 2. Chat Coordinate Beacons (inside Crystal Hollows)
		if (c.chatCoordsEnabled && inCrystalHollows && raw.contains(":")) {
			Matcher cm = COORDS_PATTERN.matcher(raw.replaceAll("(?i)\u00a7.", ""));
			if (cm.find()) {
				try {
					int x = Integer.parseInt(cm.group(1));
					int y = Integer.parseInt(cm.group(2));
					int z = Integer.parseInt(cm.group(3));
					if (x >= 200 && x <= 825 && y >= 25 && y <= 190 && z >= 200 && z <= 825) {
						String label = detectChatStructureLabel(clean);
						if (label != null) {
							addOrUpdateWaypoint(label + " (Chat)", x, y, z, true);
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

		// Fine 1-block refinement around best coarse match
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

	// --- Lightweight Mobile-Throttled Tick ---

	public void onClientTick(Minecraft mc) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled) return;

		tickCounter++;

		// Every 15 ticks (~0.75s): Scoreboard + Tab + Confirm Visited "Divan / Bal" Compass Waypoint + Inventory checklist
		if (tickCounter % 15 == 0) {
			updateScoreboardAndTab(mc);
			if (inCrystalHollows) {
				confirmVisitedCompassWaypoint(mc);
				updateInventoryChecks(mc);
				if (c.chestEspEnabled) scanNearbyChests(mc);
				else highlightedChests.clear();
				if (c.rareMobRadarEnabled) scanRareMobs(mc);
			} else {
				highlightedChests.clear();
				solvedTreasurePos = null;
			}
		}

		// Every 35 ticks (~1.75s): Lightweight Fairy Grotto Magenta Glass Scan (mobile-safe radius)
		if (tickCounter % 35 == 0 && inCrystalHollows && c.blockScanEnabled) {
			scanFairyGrottoLight(mc);
		}
	}

	/**
	 * When you visit a structure whose compass waypoint was labeled "Divan / Bal" (or mislabeled Bal/Divan),
	 * automatically updates that existing waypoint to the confirmed structure name without creating unwanted waypoints.
	 */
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
			if (wp.name == null || wp.name.equalsIgnoreCase(confirmed)) continue;
			String wLow = wp.name.toLowerCase(Locale.US);
			boolean isDivanOrBal = wLow.contains("divan") || wLow.contains("bal") || wLow.contains("khazad");
			if (!isDivanOrBal) continue;

			double dist = distance3D(px, py, pz, wp.x, wp.y, wp.z);
			if (dist <= 85.0) {
				wp.name = confirmed;
				wp.hidden = false;
				sendChat(EnumChatFormatting.GREEN + "Confirmed beacon: " + EnumChatFormatting.AQUA + confirmed
					+ EnumChatFormatting.GRAY + " (" + (int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z) + ")");
				return;
			}
		}
	}

	private void updateScoreboardAndTab(Minecraft mc) {
		inCrystalHollows = false;
		currentZone = "";
		lobbyDay = (int) (mc.theWorld.getWorldTime() / 24000L);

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
						currentZone = line.replaceAll("(?i)\u00a7.", "").replaceAll("[^\\x20-\\x7E]", "").trim();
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
			if (clean.contains("king's scent") || clean.contains("kings scent")) {
				kingsScentExpireMs = System.currentTimeMillis() + (20L * 60L * 1000L);
			}
			if (clean.startsWith("jade:")) jade = parseCrystalStatus(clean);
			else if (clean.startsWith("sapphire:")) sapphire = parseCrystalStatus(clean);
			else if (clean.startsWith("topaz:")) topaz = parseCrystalStatus(clean);
			else if (clean.startsWith("amethyst:")) amethyst = parseCrystalStatus(clean);
			else if (clean.startsWith("amber:")) amber = parseCrystalStatus(clean);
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
		int keys = 0;
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null) continue;
			String clean = stripClean(st.getDisplayName());
			if (clean.contains("jungle key")) keys += st.stackSize;
			for (String part : AUTOMATON_PARTS) {
				if (clean.contains(part.toLowerCase(Locale.US))) {
					foundParts.add(part);
				}
			}
		}
		jungleKeyCount = keys;
		missingAutomatonParts.clear();
		for (String part : AUTOMATON_PARTS) {
			if (!foundParts.contains(part)) missingAutomatonParts.add(part);
		}
	}

	private void scanNearbyChests(Minecraft mc) {
		highlightedChests.clear();
		List<TileEntity> tiles = mc.theWorld.loadedTileEntityList;
		if (tiles == null) return;
		for (int i = 0; i < tiles.size(); i++) {
			TileEntity te = tiles.get(i);
			if (!(te instanceof TileEntityChest)) continue;
			BlockPos pos = te.getPos();
			double d = distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			if (d <= 28.0) {
				highlightedChests.add(pos);
				if (d <= 12.0 && !announcedChests.contains(pos)) {
					announcedChests.add(pos);
					mc.thePlayer.playSound("note.pling", 0.55F, 1.5F);
				}
			}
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

			// Ignore player pets (e.g., "[Lv100] Player's Scatha") so pets never trigger fake alerts
			if (clean.contains("'s ") || clean.contains("pet")) continue;

			// Fixed-room rare bosses: save waypoint + alert
			String staticBoss = null;
			if (clean.contains("boss corleone")) staticBoss = "Boss Corleone";
			else if (clean.contains("key guardian")) staticBoss = "Key Guardian";

			if (staticBoss != null && !announcedAlerts.contains(staticBoss)) {
				announcedAlerts.add(staticBoss);
				triggerAlert(mc, EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + staticBoss + " NEARBY!");
				addOrUpdateWaypoint(staticBoss, Math.floor(e.posX), Math.floor(e.posY), Math.floor(e.posZ), true);
				continue;
			}

			// Moving Worms / Scathas: NEVER save a permanent ghost waypoint!
			// Only fire banner + chat alert when a real wild Worm/Scatha with a health bar spawns outside Crystal Nucleus.
			boolean inNucleusBox = (e.posX >= 460.0 && e.posX <= 565.0 && e.posZ >= 460.0 && e.posZ <= 565.0);
			boolean hasMobHealth = rawName.contains("/") || rawName.contains("\u2764");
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
		if (announcedAlerts.contains("Fairy Grotto")) return;
		int px = MathHelper.floor_double(mc.thePlayer.posX);
		int py = MathHelper.floor_double(mc.thePlayer.posY);
		int pz = MathHelper.floor_double(mc.thePlayer.posZ);
		int magentaCount = 0;
		int hitX = 0, hitY = 0, hitZ = 0;

		// Coarse 3-block stride keeps scan under 0.2ms on Android!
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
								announcedAlerts.add("Fairy Grotto");
								triggerAlert(mc, EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + "FAIRY GROTTO FOUND!");
								addOrUpdateWaypoint("Fairy Grotto", hitX, hitY, hitZ, true);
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
		alertExpireMs = System.currentTimeMillis() + 4000L;
		mc.thePlayer.playSound("random.levelup", 0.75F, 1.25F);
	}

	// --- Shared Helpers ---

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
		return s.replaceAll("(?i)\u00a7.", "").replaceAll("[^\\x20-\\x7E]", "").trim().toLowerCase(Locale.US);
	}

	public static double distance3D(double x1, double y1, double z1, double x2, double y2, double z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
// McQueen bundle 2026-12-15
