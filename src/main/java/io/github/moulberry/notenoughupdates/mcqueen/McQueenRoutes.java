package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.EnumChatFormatting;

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
import java.util.List;
import java.util.Locale;

public class McQueenRoutes {

	public enum RouteScope {
		CRYSTAL_HOLLOWS,
		SKYBLOCK,
		GARDEN
	}

	public static class PathNode {
		public final double x;
		public final double y;
		public final double z;
		public final boolean stopPoint;
		public final float yaw;
		public final float pitch;
		public final boolean hasAngle;

		public PathNode(double x, double y, double z, boolean stopPoint) {
			this(x, y, z, stopPoint, 0.0F, 0.0F, false);
		}

		public PathNode(double x, double y, double z, boolean stopPoint, float yaw, float pitch, boolean hasAngle) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.stopPoint = stopPoint;
			this.yaw = yaw;
			this.pitch = pitch;
			this.hasAngle = hasAngle;
		}
	}

	public static class SavedRoute {
		public String name;
		public final RouteScope scope;
		public String areaTag;
		public boolean loop;
		public final List<PathNode> nodes = new ArrayList<PathNode>();

		public SavedRoute(String name, RouteScope scope, String areaTag, boolean loop) {
			this.name = name;
			this.scope = scope;
			this.areaTag = areaTag == null ? "" : areaTag;
			this.loop = loop;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final McQueenCrystalTracker tracker;
	private final File permanentFile;
	private final File gardenFile;

	// Section 1: Crystal Hollows (Lobby-Only, auto-clears on lobby change)
	private final List<SavedRoute> chRoutes = new ArrayList<SavedRoute>();
	// Section 2: SkyBlock Permanent (Anywhere in SkyBlock, saved to disk forever)
	private final List<SavedRoute> sbRoutes = new ArrayList<SavedRoute>();
	// Section 3: Garden Permanent (Saved to mcqueen_garden_routes.json until manually deleted)
	private final List<SavedRoute> gardenRoutes = new ArrayList<SavedRoute>();

	private boolean recording = false;
	private boolean paused = false;
	private SavedRoute recordingRoute = null;
	private double lastRecX = 0.0, lastRecY = 0.0, lastRecZ = 0.0;
	private float lastRecYaw = 0.0F;

	private SavedRoute activeRoute = null;
	private int activeNodeIndex = 0;
	private boolean activeReversed = false;
	private String lastChLobbyId = "";

	public McQueenRoutes(McQueenCrystalTracker tracker, File neuDir) {
		this.tracker = tracker;
		this.permanentFile = new File(neuDir, "mcqueen_routes.cfg");
		this.gardenFile = new File(neuDir, "mcqueen_garden_routes.json");
		loadPermanentRoutes();
		loadGardenRoutes();
	}

	private McQueenRoutesConfig cfg() {
		return NotEnoughUpdates.INSTANCE.config.mcqueenRoutes;
	}

	public List<SavedRoute> getCrystalHollowsRoutes() { return chRoutes; }
	public List<SavedRoute> getSkyBlockRoutes() { return sbRoutes; }
	public List<SavedRoute> getGardenRoutes() { return gardenRoutes; }

	public List<SavedRoute> getAllSavedRoutes() {
		List<SavedRoute> all = new ArrayList<SavedRoute>();
		all.addAll(gardenRoutes);
		all.addAll(chRoutes);
		all.addAll(sbRoutes);
		return all;
	}

	public boolean isRecording() { return recording && recordingRoute != null; }
	public boolean isPaused() { return paused; }
	public SavedRoute getRecordingRoute() { return recordingRoute; }
	public SavedRoute getActiveRoute() { return activeRoute; }
	public boolean isActiveReversed() { return activeReversed; }

	public int getActiveNodeIndex() {
		if (activeRoute == null || activeRoute.nodes.isEmpty()) return 0;
		if (activeNodeIndex < 0 || activeNodeIndex >= activeRoute.nodes.size()) activeNodeIndex = 0;
		return activeNodeIndex;
	}

	public void setActiveNodeIndex(int idx) {
		if (activeRoute == null || activeRoute.nodes.isEmpty()) {
			activeNodeIndex = 0;
			return;
		}
		if (idx < 0) idx = 0;
		if (idx >= activeRoute.nodes.size()) idx = activeRoute.nodes.size() - 1;
		activeNodeIndex = idx;
	}

	public void onWorldUnload() {
		clearCrystalHollowsRoutes(false);
		lastChLobbyId = "";
	}

	private void clearCrystalHollowsRoutes(boolean notify) {
		boolean hadCh = !chRoutes.isEmpty();
		chRoutes.clear();
		if (activeRoute != null && activeRoute.scope == RouteScope.CRYSTAL_HOLLOWS) {
			activeRoute = null;
			activeNodeIndex = 0;
		}
		if (recording && recordingRoute != null && recordingRoute.scope == RouteScope.CRYSTAL_HOLLOWS) {
			recording = false;
			paused = false;
			recordingRoute = null;
		}
		if (notify && hadCh) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "Cleared old Crystal Hollows lobby routes.");
		}
	}

	public void startRecording(String rawName, RouteScope forcedScope) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;

		if (recording && recordingRoute != null) {
			stopRecording(true);
		}

		RouteScope scope = forcedScope;
		if (scope == null) {
			McQueenGardenUtil g = McQueenManager.getInstance().getGarden();
			if (g != null && g.isInGarden()) {
				scope = RouteScope.GARDEN;
			} else if (tracker.isInCrystalHollows()) {
				scope = RouteScope.CRYSTAL_HOLLOWS;
			} else {
				scope = RouteScope.SKYBLOCK;
			}
		}

		String cleanName = (rawName == null) ? "" : rawName.trim().replace("|", "").replace(";", "");
		if (cleanName.isEmpty()) {
			int nextNum;
			String pfx;
			if (scope == RouteScope.GARDEN) {
				nextNum = gardenRoutes.size() + 1;
				pfx = "Garden Route ";
			} else if (scope == RouteScope.CRYSTAL_HOLLOWS) {
				nextNum = chRoutes.size() + 1;
				pfx = "CH Route ";
			} else {
				nextNum = sbRoutes.size() + 1;
				pfx = "SB Route ";
			}
			cleanName = pfx + nextNum;
		}

		String area = detectAreaTag(mc, scope);
		boolean loopDef = cfg() == null || cfg().routeLoopDefault;
		recordingRoute = new SavedRoute(cleanName, scope, area, loopDef);
		recording = true;
		paused = false;

		double px = Math.floor(mc.thePlayer.posX) + 0.5;
		double py = Math.floor(mc.thePlayer.posY);
		double pz = Math.floor(mc.thePlayer.posZ) + 0.5;
		boolean saveAngles = (scope == RouteScope.GARDEN);
		recordingRoute.nodes.add(new PathNode(px, py, pz, true, mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch, saveAngles));
		lastRecX = px;
		lastRecY = py;
		lastRecZ = pz;
		lastRecYaw = mc.thePlayer.rotationYaw;

		String scopeLabel;
		if (scope == RouteScope.GARDEN) {
			scopeLabel = EnumChatFormatting.GREEN + "Garden [Permanent + Angles]";
		} else if (scope == RouteScope.CRYSTAL_HOLLOWS) {
			scopeLabel = EnumChatFormatting.LIGHT_PURPLE + "Crystal Hollows [Lobby-Only]";
		} else {
			scopeLabel = EnumChatFormatting.AQUA + "SkyBlock [Permanent]";
		}

		McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Recording started: "
			+ EnumChatFormatting.AQUA + cleanName + EnumChatFormatting.GRAY + " (" + scopeLabel + EnumChatFormatting.GRAY + ")");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "Walk your farm/mining path, then use "
			+ EnumChatFormatting.YELLOW + "/mq r stop");
	}

	public void togglePauseRecording() {
		if (!isRecording()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No route is currently recording.");
			return;
		}
		paused = !paused;
		McQueenCrystalTracker.sendChat(paused
			? (EnumChatFormatting.YELLOW + "Recording PAUSED.")
			: (EnumChatFormatting.GREEN + "Recording RESUMED."));
	}

	public void markStopPoint() {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null) return;
		double px = Math.floor(mc.thePlayer.posX) + 0.5;
		double py = Math.floor(mc.thePlayer.posY);
		double pz = Math.floor(mc.thePlayer.posZ) + 0.5;
		float yaw = mc.thePlayer.rotationYaw;
		float pitch = mc.thePlayer.rotationPitch;

		if (isRecording()) {
			boolean saveAngles = (recordingRoute.scope == RouteScope.GARDEN);
			recordingRoute.nodes.add(new PathNode(px, py, pz, true, yaw, pitch, saveAngles));
			lastRecX = px; lastRecY = py; lastRecZ = pz;
			lastRecYaw = yaw;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Marked Corner/Stop #" + recordingRoute.nodes.size()
				+ EnumChatFormatting.GRAY + " on " + EnumChatFormatting.AQUA + recordingRoute.name);
			return;
		}
		if (activeRoute != null) {
			boolean saveAngles = (activeRoute.scope == RouteScope.GARDEN);
			activeRoute.nodes.add(new PathNode(px, py, pz, true, yaw, pitch, saveAngles));
			if (activeRoute.scope == RouteScope.SKYBLOCK) savePermanentRoutes();
			else if (activeRoute.scope == RouteScope.GARDEN) saveGardenRoutes();
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Added Stop #" + activeRoute.nodes.size()
				+ EnumChatFormatting.GRAY + " to " + EnumChatFormatting.AQUA + activeRoute.name);
			return;
		}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Start recording (/mq r start <name>) or load a route first.");
	}

	public void stopRecording(boolean save) {
		if (!recording || recordingRoute == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No active recording to stop.");
			return;
		}

		Minecraft mc = Minecraft.getMinecraft();
		SavedRoute finished = recordingRoute;
		recording = false;
		paused = false;
		recordingRoute = null;

		if (!save) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Cancelled recording: " + finished.name);
			return;
		}

		if (mc.thePlayer != null) {
			double px = Math.floor(mc.thePlayer.posX) + 0.5;
			double py = Math.floor(mc.thePlayer.posY);
			double pz = Math.floor(mc.thePlayer.posZ) + 0.5;
			if (McQueenCrystalTracker.distance3D(px, py, pz, lastRecX, lastRecY, lastRecZ) >= 1.0) {
				boolean saveAngles = (finished.scope == RouteScope.GARDEN);
				finished.nodes.add(new PathNode(px, py, pz, true, mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch, saveAngles));
			}
		}

		List<SavedRoute> targetList = getListForScope(finished.scope);
		boolean replaced = false;
		for (int i = 0; i < targetList.size(); i++) {
			if (targetList.get(i).name.equalsIgnoreCase(finished.name)) {
				targetList.set(i, finished);
				replaced = true;
				break;
			}
		}
		if (!replaced) targetList.add(finished);
		if (finished.scope == RouteScope.SKYBLOCK) savePermanentRoutes();
		else if (finished.scope == RouteScope.GARDEN) saveGardenRoutes();

		activeRoute = finished;
		activeNodeIndex = 0;
		activeReversed = false;
		if (cfg() != null) cfg().routesRenderEnabled = true;

		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Saved & Loaded route "
			+ EnumChatFormatting.AQUA + finished.name + EnumChatFormatting.GRAY + " (" + finished.nodes.size() + " pts)");
	}

	private List<SavedRoute> getListForScope(RouteScope scope) {
		if (scope == RouteScope.GARDEN) return gardenRoutes;
		if (scope == RouteScope.CRYSTAL_HOLLOWS) return chRoutes;
		return sbRoutes;
	}

	public void loadRoute(SavedRoute route) {
		if (route == null) return;
		activeRoute = route;
		activeReversed = false;
		if (cfg() != null) cfg().routesRenderEnabled = true;

		Minecraft mc = Minecraft.getMinecraft();
		int bestIdx = 0;
		if (mc.thePlayer != null && !route.nodes.isEmpty()) {
			double bestDist = Double.MAX_VALUE;
			for (int i = 0; i < route.nodes.size(); i++) {
				PathNode n = route.nodes.get(i);
				double d = McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, n.x, n.y, n.z);
				if (d < bestDist) {
					bestDist = d;
					bestIdx = i;
				}
			}
		}
		activeNodeIndex = bestIdx;
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Loaded route: "
			+ EnumChatFormatting.AQUA + route.name + EnumChatFormatting.GRAY + " (" + route.nodes.size() + " pts)");
	}

	public void cycleSavedRoute() {
		List<SavedRoute> pool = new ArrayList<SavedRoute>();
		McQueenGardenUtil g = McQueenManager.getInstance().getGarden();
		if (g != null && g.isInGarden()) {
			pool.addAll(gardenRoutes);
		}
		if (tracker.isInCrystalHollows()) {
			pool.addAll(chRoutes);
		}
		if (pool.isEmpty()) {
			pool.addAll(gardenRoutes);
			pool.addAll(chRoutes);
		}
		pool.addAll(sbRoutes);

		// Deduplicate preserving order
		List<SavedRoute> unique = new ArrayList<SavedRoute>();
		for (SavedRoute r : pool) {
			if (!unique.contains(r)) unique.add(r);
		}
		if (unique.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No saved routes yet. Start one with /mq r start <name>");
			return;
		}
		int idx = unique.indexOf(activeRoute);
		int next = (idx + 1) % unique.size();
		loadRoute(unique.get(next));
	}

	public boolean loadRouteByName(String query) {
		if (query == null || query.trim().isEmpty()) return false;
		String q = query.trim().toLowerCase(Locale.US);
		for (SavedRoute r : getAllSavedRoutes()) {
			if (r.name.equalsIgnoreCase(q)) { loadRoute(r); return true; }
		}
		for (SavedRoute r : getAllSavedRoutes()) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { loadRoute(r); return true; }
		}
		return false;
	}

	public boolean deleteRouteByName(String query) {
		if (query == null || query.trim().isEmpty()) return false;
		String q = query.trim().toLowerCase(Locale.US);
		for (SavedRoute r : getAllSavedRoutes()) {
			if (r.name.equalsIgnoreCase(q)) { deleteRoute(r); return true; }
		}
		for (SavedRoute r : getAllSavedRoutes()) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { deleteRoute(r); return true; }
		}
		return false;
	}

	public void deleteRoute(SavedRoute route) {
		if (route == null) return;
		if (activeRoute == route) {
			unloadRoute();
		}
		if (route.scope == RouteScope.CRYSTAL_HOLLOWS) {
			chRoutes.remove(route);
		} else if (route.scope == RouteScope.GARDEN) {
			gardenRoutes.remove(route);
			saveGardenRoutes();
		} else {
			sbRoutes.remove(route);
			savePermanentRoutes();
		}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Deleted route: " + EnumChatFormatting.AQUA + route.name);
	}

	public void unloadRoute() {
		McQueenGardenUtil g = McQueenManager.getInstance().getGarden();
		if (g != null && g.isAutoFollowActive()) {
			g.stopAllAutomation("Route unloaded", false);
		}
		if (activeRoute != null) {
			String old = activeRoute.name;
			activeRoute = null;
			activeNodeIndex = 0;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Unloaded route: " + EnumChatFormatting.AQUA + old);
		}
	}

	public void toggleActiveReversed() {
		activeReversed = !activeReversed;
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Route direction: "
			+ (activeReversed ? EnumChatFormatting.YELLOW + "Reversed" : EnumChatFormatting.GREEN + "Forward"));
	}

	public void advanceActiveNode() {
		if (activeRoute == null || activeRoute.nodes.isEmpty()) return;
		int size = activeRoute.nodes.size();
		if (activeReversed) {
			activeNodeIndex--;
			if (activeNodeIndex < 0) activeNodeIndex = activeRoute.loop ? (size - 1) : 0;
		} else {
			activeNodeIndex++;
			if (activeNodeIndex >= size) activeNodeIndex = activeRoute.loop ? 0 : (size - 1);
		}
	}

	public void printRouteListToChat() {
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Garden Permanent (" + gardenRoutes.size() + "): " + formatNames(gardenRoutes));
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "CH Lobby Routes (" + chRoutes.size() + "): " + formatNames(chRoutes));
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "SkyBlock Permanent (" + sbRoutes.size() + "): " + formatNames(sbRoutes));
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "Tip: Use " + EnumChatFormatting.YELLOW + "/mq r gui"
			+ EnumChatFormatting.GRAY + " to load, unload, farm, or delete routes with 1 tap.");
	}

	private static String formatNames(List<SavedRoute> list) {
		if (list.isEmpty()) return EnumChatFormatting.GRAY + "None";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(EnumChatFormatting.GRAY).append(", ");
			sb.append(EnumChatFormatting.AQUA).append(list.get(i).name)
				.append(EnumChatFormatting.GRAY).append("(").append(list.get(i).nodes.size()).append(")");
		}
		return sb.toString();
	}

	public void onClientTick(Minecraft mc) {
		if (mc.theWorld == null || mc.thePlayer == null) return;

		if (tracker.isInCrystalHollows()) {
			String curLobby = tracker.getLobbyId();
			if (curLobby != null && !curLobby.isEmpty()) {
				if (!lastChLobbyId.isEmpty() && !lastChLobbyId.equalsIgnoreCase(curLobby)) {
					clearCrystalHollowsRoutes(true);
				}
				lastChLobbyId = curLobby;
			}
		}

		if (isRecording() && !paused) {
			double px = mc.thePlayer.posX;
			double py = mc.thePlayer.posY;
			double pz = mc.thePlayer.posZ;
			double dist = McQueenCrystalTracker.distance3D(px, py, pz, lastRecX, lastRecY, lastRecZ);
			float yawDiff = Math.abs(wrapAngle(mc.thePlayer.rotationYaw - lastRecYaw));
			float spacing = (cfg() != null) ? Math.max(1.5F, cfg().routeRecordSpacing) : 3.0F;
			if (recordingRoute.scope == RouteScope.GARDEN) {
				spacing = Math.min(spacing, 4.0F);
			}

			boolean teleportJump = dist >= 6.0;
			boolean spacingReached = dist >= spacing;
			boolean sharpTurn = dist >= 1.5 && yawDiff >= 35.0F;
			boolean verticalShift = dist >= 1.8 && Math.abs(py - lastRecY) >= 1.4;

			if (teleportJump || spacingReached || sharpTurn || verticalShift) {
				if (recordingRoute.nodes.size() < 800) {
					double nx = Math.floor(px) + 0.5;
					double ny = Math.floor(py);
					double nz = Math.floor(pz) + 0.5;
					boolean saveAngles = (recordingRoute.scope == RouteScope.GARDEN);
					recordingRoute.nodes.add(new PathNode(nx, ny, nz, teleportJump || sharpTurn, mc.thePlayer.rotationYaw, mc.thePlayer.rotationPitch, saveAngles));
					lastRecX = nx; lastRecY = ny; lastRecZ = nz;
					lastRecYaw = mc.thePlayer.rotationYaw;
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Max 800 nodes reached - saving route.");
					stopRecording(true);
				}
			}
		}

		// Standard proximity node advance when NOT being driven by Garden auto-follow (auto-follow advances precisely itself)
		McQueenGardenUtil g = McQueenManager.getInstance().getGarden();
		boolean gardenDriving = (g != null && g.isAutoFollowActive() && activeRoute != null && activeRoute.scope == RouteScope.GARDEN);
		if (!gardenDriving && cfg() != null && cfg().routesRenderEnabled && activeRoute != null && !activeRoute.nodes.isEmpty()) {
			int idx = getActiveNodeIndex();
			PathNode target = activeRoute.nodes.get(idx);
			double dist = McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, target.x, target.y, target.z);
			if (dist <= 3.4 && activeRoute.nodes.size() > 1) {
				advanceActiveNode();
			}
		}
	}

	// --- Permanent Garden Routes JSON Storage (mcqueen_garden_routes.json) ---

	public void saveGardenRoutes() {
		BufferedWriter bw = null;
		try {
			JsonArray root = new JsonArray();
			for (SavedRoute r : gardenRoutes) {
				JsonObject ro = new JsonObject();
				ro.addProperty("name", r.name);
				ro.addProperty("areaTag", r.areaTag);
				ro.addProperty("loop", r.loop);
				JsonArray arr = new JsonArray();
				for (PathNode n : r.nodes) {
					JsonObject no = new JsonObject();
					no.addProperty("x", n.x);
					no.addProperty("y", n.y);
					no.addProperty("z", n.z);
					no.addProperty("stop", n.stopPoint);
					no.addProperty("yaw", n.yaw);
					no.addProperty("pitch", n.pitch);
					no.addProperty("hasAngle", n.hasAngle);
					arr.add(no);
				}
				ro.add("nodes", arr);
				root.add(ro);
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(gardenFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(root));
		} catch (IOException ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	public void loadGardenRoutes() {
		gardenRoutes.clear();
		if (!gardenFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(gardenFile), StandardCharsets.UTF_8));
			JsonArray root = GSON.fromJson(br, JsonArray.class);
			if (root == null) return;
			for (JsonElement el : root) {
				if (el == null || !el.isJsonObject()) continue;
				JsonObject ro = el.getAsJsonObject();
				String name = ro.has("name") ? ro.get("name").getAsString() : "Garden Route";
				String area = ro.has("areaTag") ? ro.get("areaTag").getAsString() : "Garden";
				boolean loop = !ro.has("loop") || ro.get("loop").getAsBoolean();
				SavedRoute route = new SavedRoute(name, RouteScope.GARDEN, area, loop);
				if (ro.has("nodes") && ro.get("nodes").isJsonArray()) {
					for (JsonElement nel : ro.getAsJsonArray("nodes")) {
						if (nel == null || !nel.isJsonObject()) continue;
						JsonObject no = nel.getAsJsonObject();
						double x = no.has("x") ? no.get("x").getAsDouble() : 0.0;
						double y = no.has("y") ? no.get("y").getAsDouble() : 0.0;
						double z = no.has("z") ? no.get("z").getAsDouble() : 0.0;
						boolean stop = no.has("stop") && no.get("stop").getAsBoolean();
						float yaw = no.has("yaw") ? no.get("yaw").getAsFloat() : 0.0F;
						float pitch = no.has("pitch") ? no.get("pitch").getAsFloat() : 0.0F;
						boolean hasAngle = no.has("hasAngle") && no.get("hasAngle").getAsBoolean();
						route.nodes.add(new PathNode(x, y, z, stop, yaw, pitch, hasAngle));
					}
				}
				if (!route.nodes.isEmpty()) gardenRoutes.add(route);
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	// --- Permanent SkyBlock Routes Storage (mcqueen_routes.cfg) ---

	public void savePermanentRoutes() {
		BufferedWriter bw = null;
		try {
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(permanentFile), "UTF-8"));
			for (SavedRoute r : sbRoutes) {
				StringBuilder sb = new StringBuilder();
				sb.append(cleanToken(r.name)).append("|").append(cleanToken(r.areaTag)).append("|").append(r.loop).append("|");
				for (int i = 0; i < r.nodes.size(); i++) {
					PathNode n = r.nodes.get(i);
					if (i > 0) sb.append(";");
					sb.append(String.format(Locale.US, "%.1f,%.1f,%.1f,%d", n.x, n.y, n.z, n.stopPoint ? 1 : 0));
				}
				bw.write(sb.toString());
				bw.newLine();
			}
		} catch (IOException ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	public void loadPermanentRoutes() {
		sbRoutes.clear();
		if (!permanentFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(permanentFile), "UTF-8"));
			String line;
			while ((line = br.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				String[] parts = line.split("\\|", -1);
				if (parts.length < 4) continue;
				SavedRoute route = new SavedRoute(parts[0].trim(), RouteScope.SKYBLOCK, parts[1].trim(), Boolean.parseBoolean(parts[2].trim()));
				if (!parts[3].trim().isEmpty()) {
					String[] nodeEntries = parts[3].split(";");
					for (String ne : nodeEntries) {
						String[] coords = ne.split(",");
						if (coords.length >= 3) {
							try {
								double x = Double.parseDouble(coords[0].trim());
								double y = Double.parseDouble(coords[1].trim());
								double z = Double.parseDouble(coords[2].trim());
								boolean stop = coords.length >= 4 && "1".equals(coords[3].trim());
								route.nodes.add(new PathNode(x, y, z, stop));
							} catch (NumberFormatException ignored) {}
						}
					}
				}
				if (!route.nodes.isEmpty()) sbRoutes.add(route);
			}
		} catch (IOException ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	private String detectAreaTag(Minecraft mc, RouteScope scope) {
		if (scope == RouteScope.GARDEN) {
			return "Garden";
		}
		if (scope == RouteScope.CRYSTAL_HOLLOWS) {
			String lob = tracker.getLobbyId();
			return (lob != null && !lob.isEmpty()) ? ("CH [" + lob + "]") : "Crystal Hollows";
		}
		if (mc.getNetHandler() != null) {
			Collection<NetworkPlayerInfo> infos = mc.getNetHandler().getPlayerInfoMap();
			if (infos != null) {
				for (NetworkPlayerInfo info : infos) {
					if (info == null) continue;
					String raw = (info.getDisplayName() != null)
						? info.getDisplayName().getUnformattedText()
						: (info.getGameProfile() != null ? ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName()) : null);
					if (raw != null && McQueenCrystalTracker.stripClean(raw).startsWith("area:")) {
						String clean = raw.replaceAll("(?i)\u00a7.", "").replaceAll("[^\\x20-\\x7E]", "").trim();
						int idx = clean.indexOf(':');
						if (idx >= 0 && idx + 1 < clean.length()) return clean.substring(idx + 1).trim();
					}
				}
			}
		}
		return "SkyBlock";
	}

	private static String cleanToken(String s) {
		return s == null ? "" : s.replace("|", "").replace(";", "").trim();
	}

	private static float wrapAngle(float angle) {
		angle = angle % 360.0F;
		if (angle >= 180.0F) angle -= 360.0F;
		if (angle < -180.0F) angle += 360.0F;
		return angle;
	}
}
