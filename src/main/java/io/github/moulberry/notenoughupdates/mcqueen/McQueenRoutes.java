package io.github.moulberry.notenoughupdates.mcqueen;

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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public class McQueenRoutes {

	public enum RouteScope {
		CRYSTAL_HOLLOWS,
		SKYBLOCK
	}

	public static class PathNode {
		public final double x;
		public final double y;
		public final double z;
		public final boolean stopPoint;

		public PathNode(double x, double y, double z, boolean stopPoint) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.stopPoint = stopPoint;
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

	private final McQueenCrystalTracker tracker;
	private final File permanentFile;

	// Section 1: Crystal Hollows (Lobby-Only, auto-clears on lobby change)
	private final List<SavedRoute> chRoutes = new ArrayList<SavedRoute>();
	// Section 2: SkyBlock Permanent (Anywhere in SkyBlock, saved to disk forever)
	private final List<SavedRoute> sbRoutes = new ArrayList<SavedRoute>();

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
		loadPermanentRoutes();
	}

	private McQueenRoutesConfig cfg() {
		return NotEnoughUpdates.INSTANCE.config.mcqueenRoutes;
	}

	public List<SavedRoute> getCrystalHollowsRoutes() { return chRoutes; }
	public List<SavedRoute> getSkyBlockRoutes() { return sbRoutes; }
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
			scope = tracker.isInCrystalHollows() ? RouteScope.CRYSTAL_HOLLOWS : RouteScope.SKYBLOCK;
		}

		String cleanName = (rawName == null) ? "" : rawName.trim().replace("|", "").replace(";", "");
		if (cleanName.isEmpty()) {
			int nextNum = (scope == RouteScope.CRYSTAL_HOLLOWS ? chRoutes.size() : sbRoutes.size()) + 1;
			cleanName = (scope == RouteScope.CRYSTAL_HOLLOWS ? "CH Route " : "SB Route ") + nextNum;
		}

		String area = detectAreaTag(mc, scope);
		boolean loopDef = cfg() == null || cfg().routeLoopDefault;
		recordingRoute = new SavedRoute(cleanName, scope, area, loopDef);
		recording = true;
		paused = false;

		double px = Math.floor(mc.thePlayer.posX) + 0.5;
		double py = Math.floor(mc.thePlayer.posY);
		double pz = Math.floor(mc.thePlayer.posZ) + 0.5;
		recordingRoute.nodes.add(new PathNode(px, py, pz, true));
		lastRecX = px;
		lastRecY = py;
		lastRecZ = pz;
		lastRecYaw = mc.thePlayer.rotationYaw;

		String scopeLabel = (scope == RouteScope.CRYSTAL_HOLLOWS)
			? (EnumChatFormatting.LIGHT_PURPLE + "Crystal Hollows [Lobby-Only]")
			: (EnumChatFormatting.GREEN + "SkyBlock [Permanent]");

		McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Recording started: "
			+ EnumChatFormatting.AQUA + cleanName + EnumChatFormatting.GRAY + " (" + scopeLabel + EnumChatFormatting.GRAY + ")");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "Walk/Etherwarp your path, then use "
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

		if (isRecording()) {
			recordingRoute.nodes.add(new PathNode(px, py, pz, true));
			lastRecX = px; lastRecY = py; lastRecZ = pz;
			lastRecYaw = mc.thePlayer.rotationYaw;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Marked Vein/Stop #" + recordingRoute.nodes.size()
				+ EnumChatFormatting.GRAY + " on " + EnumChatFormatting.AQUA + recordingRoute.name);
			return;
		}
		if (activeRoute != null) {
			activeRoute.nodes.add(new PathNode(px, py, pz, true));
			if (activeRoute.scope == RouteScope.SKYBLOCK) savePermanentRoutes();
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
			if (McQueenCrystalTracker.distance3D(px, py, pz, lastRecX, lastRecY, lastRecZ) >= 1.2) {
				finished.nodes.add(new PathNode(px, py, pz, true));
			}
		}

		List<SavedRoute> targetList = (finished.scope == RouteScope.CRYSTAL_HOLLOWS) ? chRoutes : sbRoutes;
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

		activeRoute = finished;
		activeNodeIndex = 0;
		activeReversed = false;
		if (cfg() != null) cfg().routesRenderEnabled = true;

		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Saved & Loaded route "
			+ EnumChatFormatting.AQUA + finished.name + EnumChatFormatting.GRAY + " (" + finished.nodes.size() + " pts)");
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
		if (tracker.isInCrystalHollows()) {
			pool.addAll(chRoutes);
		}
		pool.addAll(sbRoutes);
		if (pool.isEmpty()) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No saved routes yet. Start one with /mq r start <name>");
			return;
		}
		int idx = pool.indexOf(activeRoute);
		int next = (idx + 1) % pool.size();
		loadRoute(pool.get(next));
	}

	public boolean loadRouteByName(String query) {
		if (query == null || query.trim().isEmpty()) return false;
		String q = query.trim().toLowerCase(Locale.US);
		for (SavedRoute r : chRoutes) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { loadRoute(r); return true; }
		}
		for (SavedRoute r : sbRoutes) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { loadRoute(r); return true; }
		}
		return false;
	}

	public boolean deleteRouteByName(String query) {
		if (query == null || query.trim().isEmpty()) return false;
		String q = query.trim().toLowerCase(Locale.US);
		for (SavedRoute r : chRoutes) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { deleteRoute(r); return true; }
		}
		for (SavedRoute r : sbRoutes) {
			if (r.name.toLowerCase(Locale.US).contains(q)) { deleteRoute(r); return true; }
		}
		return false;
	}

	public void deleteRoute(SavedRoute route) {
		if (route == null) return;
		if (activeRoute == route) { activeRoute = null; activeNodeIndex = 0; }
		if (route.scope == RouteScope.CRYSTAL_HOLLOWS) chRoutes.remove(route);
		else { sbRoutes.remove(route); savePermanentRoutes(); }
		McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Deleted route: " + EnumChatFormatting.AQUA + route.name);
	}

	public void unloadRoute() {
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
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "CH Lobby Routes (" + chRoutes.size() + "): " + formatNames(chRoutes));
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "SkyBlock Permanent (" + sbRoutes.size() + "): " + formatNames(sbRoutes));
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

			boolean teleportJump = dist >= 6.0;
			boolean spacingReached = dist >= spacing;
			boolean sharpTurn = dist >= 1.8 && yawDiff >= 45.0F;
			boolean verticalShift = dist >= 2.0 && Math.abs(py - lastRecY) >= 1.6;

			if (teleportJump || spacingReached || sharpTurn || verticalShift) {
				if (recordingRoute.nodes.size() < 600) {
					double nx = Math.floor(px) + 0.5;
					double ny = Math.floor(py);
					double nz = Math.floor(pz) + 0.5;
					recordingRoute.nodes.add(new PathNode(nx, ny, nz, teleportJump));
					lastRecX = nx; lastRecY = ny; lastRecZ = nz;
					lastRecYaw = mc.thePlayer.rotationYaw;
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Max 600 nodes reached - saving route.");
					stopRecording(true);
				}
			}
		}

		if (cfg() != null && cfg().routesRenderEnabled && activeRoute != null && !activeRoute.nodes.isEmpty()) {
			int idx = getActiveNodeIndex();
			PathNode target = activeRoute.nodes.get(idx);
			double dist = McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, target.x, target.y, target.z);
			if (dist <= 3.4 && activeRoute.nodes.size() > 1) {
				advanceActiveNode();
			}
		}
	}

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
