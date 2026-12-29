package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * McQueen's Mod - Permanent Gemstone Route & Bob-omb Throw Waypoints ('B')
 * - 100% Visual & Safe (no packet modification, no movement automation).
 * - Every route, standing pad (#1, #2...), and 'B' bomb throw block is saved permanently
 *   across game quits, lobby switches, and JAR updates (with auto-backup recovery).
 * - Dedicated 'Bombs' ON/OFF toggle to show/hide 'B' bomb outlines independently of pads.
 */
public class McQueenGemstoneRoute {

	public static class RoutePoint {
		public int x;
		public int y;
		public int z;
		public String name = "";

		public RoutePoint() {}

		public RoutePoint(int x, int y, int z, String name) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.name = (name != null) ? name : "";
		}
	}

	public static class RoutesStore {
		public Map<String, List<RoutePoint>> routes = new LinkedHashMap<String, List<RoutePoint>>();
		public Map<String, List<RoutePoint>> bombsByRoute = new LinkedHashMap<String, List<RoutePoint>>();
		public String activeRouteName = "";
		public boolean enabled = true;
		public boolean showBoxes = true;
		public boolean showLines = true;
		public boolean showNumbers = true;
		public boolean showBombs = true;
		public boolean showHud = true;
		public boolean autoAdvance = true;
		public boolean onlyInCrystalHollows = false;

		public void ensureInitialized() {
			if (routes == null) routes = new LinkedHashMap<String, List<RoutePoint>>();
			if (bombsByRoute == null) bombsByRoute = new LinkedHashMap<String, List<RoutePoint>>();
			if (activeRouteName == null) activeRouteName = "";
		}
	}

	public static class ParseResult {
		public final List<RoutePoint> pads;
		public final List<RoutePoint> bombs;
		public final String formatLabel;

		public ParseResult(List<RoutePoint> pads, List<RoutePoint> bombs, String formatLabel) {
			this.pads = (pads != null) ? pads : new ArrayList<RoutePoint>();
			this.bombs = (bombs != null) ? bombs : new ArrayList<RoutePoint>();
			this.formatLabel = formatLabel;
		}
	}

	private static final McQueenGemstoneRoute INSTANCE = new McQueenGemstoneRoute();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern PLAIN_XYZ_PATTERN = Pattern.compile("(-?\\d{1,5})\\s*[,\\s]\\s*(-?\\d{1,3})\\s*[,\\s]\\s*(-?\\d{1,5})");
	private static final Pattern LABELED_XYZ_PATTERN = Pattern.compile("x\\s*[:=]?\\s*(-?\\d{1,5})\\D+y\\s*[:=]?\\s*(-?\\d{1,3})\\D+z\\s*[:=]?\\s*(-?\\d{1,5})", Pattern.CASE_INSENSITIVE);
	private static final Pattern BOMB_LINE_PREFIX = Pattern.compile("^\\s*(?:b|bomb|bob-?omb)\\s*[:\\)\\.-]+\\s*(.+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern INTEGER_PATTERN = Pattern.compile("^#?(\\d+)$");

	private File routesFile = null;
	private File backupRoutesFile = null;
	private RoutesStore store = new RoutesStore();
	private int currentIndex = 0;
	private long lastAdvanceMs = 0L;
	private boolean hooksRegistered = false;
	private boolean loadedOnce = false;
	private volatile String lastStatusMessage = "";

	public static McQueenGemstoneRoute getInstance() {
		return INSTANCE;
	}

	public synchronized void init(File neuDir) {
		if (neuDir != null && this.routesFile == null) {
			this.routesFile = new File(neuDir, "mcqueen_gemstone_routes.json");
			this.backupRoutesFile = new File(neuDir, "mcqueen_gemstone_routes_backup.json");
		}
		ensureLoaded();
		if (!hooksRegistered) {
			hooksRegistered = true;
			try {
				MinecraftForge.EVENT_BUS.register(this);
			} catch (Throwable ignored) {}
			try {
				ClientCommandHandler.instance.registerCommand(new GemstoneRouteCommand());
			} catch (Throwable ignored) {}
		}
	}

	public synchronized void ensureLoaded() {
		if (this.routesFile == null) {
			try {
				if (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.getNeuDir() != null) {
					File dir = NotEnoughUpdates.INSTANCE.getNeuDir();
					this.routesFile = new File(dir, "mcqueen_gemstone_routes.json");
					this.backupRoutesFile = new File(dir, "mcqueen_gemstone_routes_backup.json");
				}
			} catch (Throwable ignored) {}
		}
		if (!loadedOnce && this.routesFile != null) {
			load();
			loadedOnce = true;
		}
	}

	// --- Public Getters & Toggles for GUI ---

	public synchronized boolean isEnabled() { ensureLoaded(); return store.enabled; }
	public synchronized boolean isShowBoxes() { ensureLoaded(); return store.showBoxes; }
	public synchronized boolean isShowLines() { ensureLoaded(); return store.showLines; }
	public synchronized boolean isShowNumbers() { ensureLoaded(); return store.showNumbers; }
	public synchronized boolean isShowBombs() { ensureLoaded(); return store.showBombs; }
	public synchronized boolean isShowHud() { ensureLoaded(); return store.showHud; }
	public synchronized boolean isAutoAdvance() { ensureLoaded(); return store.autoAdvance; }
	public synchronized boolean isOnlyInCrystalHollows() { ensureLoaded(); return store.onlyInCrystalHollows; }
	public synchronized String getActiveRouteName() { ensureLoaded(); return store.activeRouteName; }
	public synchronized int getCurrentIndex() { return currentIndex; }
	public String getLastStatusMessage() { return lastStatusMessage; }

	public synchronized void setEnabled(boolean val) {
		ensureLoaded();
		store.enabled = val;
		save();
	}

	public synchronized void toggleEnabled() {
		ensureLoaded();
		store.enabled = !store.enabled;
		save();
		setStatus("Gemstone Route " + (store.enabled ? "ON" : "OFF"));
	}

	public synchronized void toggleBoxes() { ensureLoaded(); store.showBoxes = !store.showBoxes; save(); }
	public synchronized void toggleLines() { ensureLoaded(); store.showLines = !store.showLines; save(); }
	public synchronized void toggleNumbers() { ensureLoaded(); store.showNumbers = !store.showNumbers; save(); }
	public synchronized void toggleBombs() {
		ensureLoaded();
		store.showBombs = !store.showBombs;
		save();
		setStatus("Bomb Outlines ('B') " + (store.showBombs ? "ON" : "OFF"));
	}
	public synchronized void toggleHud() { ensureLoaded(); store.showHud = !store.showHud; save(); }
	public synchronized void toggleAutoAdvance() { ensureLoaded(); store.autoAdvance = !store.autoAdvance; save(); }
	public synchronized void toggleOnlyInCrystalHollows() { ensureLoaded(); store.onlyInCrystalHollows = !store.onlyInCrystalHollows; save(); }

	public synchronized List<String> getRouteNames() {
		ensureLoaded();
		store.ensureInitialized();
		return new ArrayList<String>(store.routes.keySet());
	}

	public synchronized int getRouteSize(String name) {
		ensureLoaded();
		store.ensureInitialized();
		List<RoutePoint> pts = store.routes.get(name);
		return (pts != null) ? pts.size() : 0;
	}

	public synchronized int getRouteBombCount(String name) {
		ensureLoaded();
		store.ensureInitialized();
		List<RoutePoint> bombs = store.bombsByRoute.get(name);
		return (bombs != null) ? bombs.size() : 0;
	}

	public synchronized List<RoutePoint> getActivePoints() {
		ensureLoaded();
		store.ensureInitialized();
		if (store.activeRouteName == null || store.activeRouteName.isEmpty()) return Collections.emptyList();
		List<RoutePoint> pts = store.routes.get(store.activeRouteName);
		return (pts != null) ? pts : Collections.<RoutePoint>emptyList();
	}

	public synchronized List<RoutePoint> getActiveBombPoints() {
		ensureLoaded();
		store.ensureInitialized();
		if (store.activeRouteName == null || store.activeRouteName.isEmpty()) return Collections.emptyList();
		List<RoutePoint> bombs = store.bombsByRoute.get(store.activeRouteName);
		return (bombs != null) ? bombs : Collections.<RoutePoint>emptyList();
	}

	private void setStatus(String msg) {
		this.lastStatusMessage = (msg != null) ? msg : "";
	}

	private void chat(String msg) {
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "[Gemstone Route] " + EnumChatFormatting.WHITE + msg);
	}

	// --- Route & Bomb Waypoint Operations (100% Permanent Across Restarts) ---

	public synchronized String importFromClipboard(String requestedName, boolean announceChat) {
		ensureLoaded();
		String clip = "";
		try {
			clip = GuiScreen.getClipboardString();
		} catch (Throwable ignored) {}
		if (clip == null || clip.trim().isEmpty()) {
			String err = "Clipboard is empty! Copy a route (Skytils / Coleweight / Soopy / coords) first.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		ParseResult parsed = parseWaypointsFromString(clip);
		if (parsed == null || (parsed.pads.isEmpty() && parsed.bombs.isEmpty())) {
			String err = "Could not detect valid coordinates in clipboard.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}

		store.ensureInitialized();
		String name = sanitizeRouteName(requestedName);
		if (name.isEmpty()) {
			int idx = 1;
			while (store.routes.containsKey("route_" + idx)) idx++;
			name = "route_" + idx;
		}

		// If clipboard contained ONLY bomb waypoints (e.g. all labeled 'B'), attach them to existing route if present
		if (parsed.pads.isEmpty() && !parsed.bombs.isEmpty()) {
			String target = store.routes.containsKey(name) ? name : store.activeRouteName;
			if (target == null || target.isEmpty()) {
				target = name;
				store.routes.put(target, new ArrayList<RoutePoint>());
			}
			store.bombsByRoute.put(target, parsed.bombs);
			store.activeRouteName = target;
			store.enabled = true;
			store.showBombs = true;
			save();
			String ok = "Saved " + parsed.bombs.size() + " permanent 'B' bomb spots to '" + target + "'!";
			setStatus(ok);
			if (announceChat) chat(EnumChatFormatting.GREEN + ok);
			return ok;
		}

		store.routes.put(name, parsed.pads);
		if (!parsed.bombs.isEmpty()) {
			store.bombsByRoute.put(name, parsed.bombs);
			store.showBombs = true;
		} else if (!store.bombsByRoute.containsKey(name)) {
			store.bombsByRoute.put(name, new ArrayList<RoutePoint>());
		}
		store.activeRouteName = name;
		store.enabled = true;
		currentIndex = 0;
		snapToNearestInternal();
		save();

		String bombPart = parsed.bombs.isEmpty() ? "" : (" + " + parsed.bombs.size() + " 'B' bombs");
		String ok = "Permanently saved '" + name + "' (" + parsed.pads.size() + " pads" + bombPart + ", " + parsed.formatLabel + ")!";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	public synchronized String pasteBombsFromClipboard(boolean announceChat) {
		ensureLoaded();
		String clip = "";
		try {
			clip = GuiScreen.getClipboardString();
		} catch (Throwable ignored) {}
		if (clip == null || clip.trim().isEmpty()) {
			String err = "Clipboard is empty! Copy bomb coordinates first.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		ParseResult parsed = parseWaypointsFromString(clip);
		List<RoutePoint> newBombs = new ArrayList<RoutePoint>();
		if (parsed != null) {
			for (RoutePoint b : parsed.bombs) newBombs.add(new RoutePoint(b.x, b.y, b.z, "B"));
			for (RoutePoint p : parsed.pads) newBombs.add(new RoutePoint(p.x, p.y, p.z, "B"));
		}
		if (newBombs.isEmpty()) {
			String err = "No valid bomb coordinates found in clipboard.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		String target = ensureActiveRouteExists();
		store.bombsByRoute.put(target, newBombs);
		store.enabled = true;
		store.showBombs = true;
		save();

		String ok = "Permanently saved " + newBombs.size() + " 'B' bomb blocks to '" + target + "'!";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	public synchronized String loadRoute(String name, boolean announceChat) {
		ensureLoaded();
		store.ensureInitialized();
		if (name == null || name.trim().isEmpty()) {
			String err = "Specify a route name or open /mq gr.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.YELLOW + err);
			return err;
		}
		String found = findRouteKeyIgnoreCase(name.trim());
		if (found == null) {
			String err = "Route '" + name.trim() + "' not found. Use /mq gr list.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		store.activeRouteName = found;
		store.enabled = true;
		currentIndex = 0;
		snapToNearestInternal();
		save();
		int padsCnt = getRouteSize(found);
		int bombsCnt = getRouteBombCount(found);
		String ok = "Loaded '" + found + "' (" + padsCnt + " pads, " + bombsCnt + " 'B' bombs) -> Pad #" + (currentIndex + 1);
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	public synchronized String deleteRoute(String name, boolean announceChat) {
		ensureLoaded();
		store.ensureInitialized();
		String found = findRouteKeyIgnoreCase(name != null ? name.trim() : "");
		if (found == null) {
			String err = "Route not found: " + name;
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		store.routes.remove(found);
		store.bombsByRoute.remove(found);
		if (found.equals(store.activeRouteName)) {
			store.activeRouteName = "";
			currentIndex = 0;
		}
		save();
		String ok = "Deleted route '" + found + "'.";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.YELLOW + ok);
		return ok;
	}

	private String ensureActiveRouteExists() {
		store.ensureInitialized();
		if (store.activeRouteName == null || store.activeRouteName.isEmpty() || !store.routes.containsKey(store.activeRouteName)) {
			store.activeRouteName = "custom";
			if (!store.routes.containsKey("custom")) {
				store.routes.put("custom", new ArrayList<RoutePoint>());
			}
			if (!store.bombsByRoute.containsKey("custom")) {
				store.bombsByRoute.put("custom", new ArrayList<RoutePoint>());
			}
		}
		return store.activeRouteName;
	}

	public synchronized String addPadAtFeet(boolean announceChat) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return "Player not in world.";
		String target = ensureActiveRouteExists();
		List<RoutePoint> pts = store.routes.get(target);
		int bx = (int) Math.floor(mc.thePlayer.posX);
		int by = (int) Math.floor(mc.thePlayer.posY) - 1;
		int bz = (int) Math.floor(mc.thePlayer.posZ);
		String num = String.valueOf(pts.size() + 1);
		pts.add(new RoutePoint(bx, by, bz, num));
		store.enabled = true;
		currentIndex = pts.size() - 1;
		save();

		String ok = "Saved Pad #" + num + " (" + bx + ", " + by + ", " + bz + ") to '" + target + "'.";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	public synchronized String addBombAtCrosshairOrFeet(boolean announceChat) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return "Player not in world.";
		String target = ensureActiveRouteExists();
		List<RoutePoint> bombs = store.bombsByRoute.get(target);
		if (bombs == null) {
			bombs = new ArrayList<RoutePoint>();
			store.bombsByRoute.put(target, bombs);
		}

		int bx, by, bz;
		String src;
		MovingObjectPosition mop = null;
		try {
			mop = mc.thePlayer.rayTrace(32.0, 1.0f);
		} catch (Throwable ignored) {}
		if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && mop.getBlockPos() != null) {
			BlockPos bp = mop.getBlockPos();
			bx = bp.getX();
			by = bp.getY();
			bz = bp.getZ();
			src = "target block";
		} else {
			bx = (int) Math.floor(mc.thePlayer.posX);
			by = (int) Math.floor(mc.thePlayer.posY) - 1;
			bz = (int) Math.floor(mc.thePlayer.posZ);
			src = "feet";
		}

		// Avoid duplicate bomb marker on the exact same block
		for (RoutePoint existing : bombs) {
			if (existing.x == bx && existing.y == by && existing.z == bz) {
				String dup = "Bomb 'B' already saved at (" + bx + ", " + by + ", " + bz + ").";
				setStatus(dup);
				if (announceChat) chat(EnumChatFormatting.YELLOW + dup);
				return dup;
			}
		}

		bombs.add(new RoutePoint(bx, by, bz, "B"));
		store.enabled = true;
		store.showBombs = true;
		save();

		String ok = "Saved permanent Bomb 'B' #" + bombs.size() + " (" + bx + ", " + by + ", " + bz + ", " + src + ") to '" + target + "'!";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GOLD + ok);
		return ok;
	}

	public synchronized String undoLastPad(boolean announceChat) {
		ensureLoaded();
		List<RoutePoint> pts = getActivePoints();
		if (pts.isEmpty()) {
			String err = "Active route has no standing pads to undo.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.YELLOW + err);
			return err;
		}
		RoutePoint removed = pts.remove(pts.size() - 1);
		if (currentIndex >= pts.size()) currentIndex = Math.max(0, pts.size() - 1);
		save();
		String ok = "Removed last pad (" + removed.x + ", " + removed.y + ", " + removed.z + "). " + pts.size() + " left.";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.YELLOW + ok);
		return ok;
	}

	public synchronized String undoLastBomb(boolean announceChat) {
		ensureLoaded();
		List<RoutePoint> bombs = getActiveBombPoints();
		if (bombs.isEmpty()) {
			String err = "Active route has no 'B' bomb spots to undo.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.YELLOW + err);
			return err;
		}
		RoutePoint removed = bombs.remove(bombs.size() - 1);
		save();
		String ok = "Removed last Bomb 'B' (" + removed.x + ", " + removed.y + ", " + removed.z + "). " + bombs.size() + " left.";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.YELLOW + ok);
		return ok;
	}

	public synchronized void stepNext(boolean announceChat) {
		List<RoutePoint> pts = getActivePoints();
		if (pts.isEmpty()) return;
		currentIndex = (currentIndex + 1) % pts.size();
		String msg = "Target -> Pad #" + (currentIndex + 1) + "/" + pts.size();
		setStatus(msg);
		if (announceChat) chat(msg);
	}

	public synchronized void stepPrev(boolean announceChat) {
		List<RoutePoint> pts = getActivePoints();
		if (pts.isEmpty()) return;
		currentIndex = (currentIndex - 1 + pts.size()) % pts.size();
		String msg = "Target -> Pad #" + (currentIndex + 1) + "/" + pts.size();
		setStatus(msg);
		if (announceChat) chat(msg);
	}

	public synchronized void snapToNearest(boolean announceChat) {
		if (snapToNearestInternal()) {
			List<RoutePoint> pts = getActivePoints();
			String msg = "Snapped to nearest Pad #" + (currentIndex + 1) + "/" + pts.size();
			setStatus(msg);
			if (announceChat) chat(EnumChatFormatting.AQUA + msg);
		}
	}

	private boolean snapToNearestInternal() {
		Minecraft mc = Minecraft.getMinecraft();
		List<RoutePoint> pts = getActivePoints();
		if (mc == null || mc.thePlayer == null || pts.isEmpty()) return false;
		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;
		int bestIdx = 0;
		double bestDistSq = Double.MAX_VALUE;
		for (int i = 0; i < pts.size(); i++) {
			RoutePoint p = pts.get(i);
			double dx = (p.x + 0.5) - px;
			double dy = (p.y + 1.0) - py;
			double dz = (p.z + 0.5) - pz;
			double d2 = dx * dx + dy * dy + dz * dz;
			if (d2 < bestDistSq) {
				bestDistSq = d2;
				bestIdx = i;
			}
		}
		currentIndex = bestIdx;
		return true;
	}

	public synchronized String exportActiveRouteToClipboard(boolean announceChat) {
		ensureLoaded();
		List<RoutePoint> pts = getActivePoints();
		List<RoutePoint> bombs = getActiveBombPoints();
		if (pts.isEmpty() && bombs.isEmpty()) {
			String err = "No active route to export.";
			setStatus(err);
			if (announceChat) chat(EnumChatFormatting.RED + err);
			return err;
		}
		JsonArray arr = new JsonArray();
		for (int i = 0; i < pts.size(); i++) {
			RoutePoint p = pts.get(i);
			JsonObject obj = new JsonObject();
			obj.addProperty("x", p.x);
			obj.addProperty("y", p.y);
			obj.addProperty("z", p.z);
			obj.addProperty("r", 0);
			obj.addProperty("g", 1);
			obj.addProperty("b", 0);
			JsonObject opts = new JsonObject();
			opts.addProperty("name", String.valueOf(i + 1));
			obj.add("options", opts);
			arr.add(obj);
		}
		for (int i = 0; i < bombs.size(); i++) {
			RoutePoint b = bombs.get(i);
			JsonObject obj = new JsonObject();
			obj.addProperty("x", b.x);
			obj.addProperty("y", b.y);
			obj.addProperty("z", b.z);
			obj.addProperty("r", 1);
			obj.addProperty("g", 0);
			obj.addProperty("b", 0);
			JsonObject opts = new JsonObject();
			opts.addProperty("name", "B");
			obj.add("options", opts);
			arr.add(obj);
		}
		String json = arr.toString();
		try {
			GuiScreen.setClipboardString(json);
		} catch (Throwable ignored) {}
		String ok = "Copied '" + store.activeRouteName + "' (" + pts.size() + " pads + " + bombs.size() + " 'B' bombs) to clipboard!";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	// --- Command Dispatcher (Handles BOTH `/mq gr ...` and `/gr ...`) ---

	public boolean handleCommandArgs(String[] args) {
		ensureLoaded();
		if (args == null || args.length == 0) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();
			return true;
		}
		String sub = args[0].toLowerCase(Locale.US).trim();
		if (sub.equals("gui") || sub.equals("menu") || sub.equals("open")) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();
			return true;
		}
		if (sub.equals("paste") || sub.equals("import")) {
			String name = (args.length >= 2) ? joinArgs(args, 1) : "";
			importFromClipboard(name, true);
			return true;
		}
		if (sub.equals("pastebombs") || sub.equals("importbombs") || sub.equals("bombs_paste")) {
			pasteBombsFromClipboard(true);
			return true;
		}
		if (sub.equals("load") || sub.equals("use") || sub.equals("select")) {
			String name = (args.length >= 2) ? joinArgs(args, 1) : "";
			loadRoute(name, true);
			return true;
		}
		if (sub.equals("off") || sub.equals("hide") || sub.equals("stop")) {
			setEnabled(false);
			chat(EnumChatFormatting.YELLOW + "Gemstone Route hidden (OFF). Your routes stay saved permanently!");
			return true;
		}
		if (sub.equals("on") || sub.equals("show")) {
			setEnabled(true);
			chat(EnumChatFormatting.GREEN + "Gemstone Route visible (ON).");
			return true;
		}
		if (sub.equals("toggle")) {
			toggleEnabled();
			chat("Gemstone Route is now " + (isEnabled() ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF")));
			return true;
		}
		if (sub.equals("bombs") || sub.equals("bomb")) {
			if (args.length >= 2) {
				String v = args[1].toLowerCase(Locale.US);
				synchronized (this) {
					store.showBombs = v.equals("on") || v.equals("true") || v.equals("show");
					save();
				}
			} else {
				toggleBombs();
			}
			chat("Bomb Throw Outlines ('B') are now " + (isShowBombs() ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF")));
			return true;
		}
		if (sub.equals("hud")) {
			toggleHud();
			chat("Route HUD is now " + (isShowHud() ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF")));
			return true;
		}
		if (sub.equals("add") || sub.equals("mark")) {
			addPadAtFeet(true);
			return true;
		}
		if (sub.equals("addbomb") || sub.equals("markbomb") || sub.equals("b")) {
			addBombAtCrosshairOrFeet(true);
			return true;
		}
		if (sub.equals("undo") || sub.equals("pop")) {
			undoLastPad(true);
			return true;
		}
		if (sub.equals("undobomb") || sub.equals("popbomb")) {
			undoLastBomb(true);
			return true;
		}
		if (sub.equals("next") || sub.equals("skip")) {
			stepNext(true);
			return true;
		}
		if (sub.equals("prev") || sub.equals("back")) {
			stepPrev(true);
			return true;
		}
		if (sub.equals("nearest") || sub.equals("closest") || sub.equals("reset")) {
			snapToNearest(true);
			return true;
		}
		if (sub.equals("export") || sub.equals("copy")) {
			exportActiveRouteToClipboard(true);
			return true;
		}
		if (sub.equals("delete") || sub.equals("remove") || sub.equals("del")) {
			String name = (args.length >= 2) ? joinArgs(args, 1) : "";
			deleteRoute(name, true);
			return true;
		}
		if (sub.equals("list")) {
			List<String> names = getRouteNames();
			if (names.isEmpty()) {
				chat(EnumChatFormatting.GRAY + "No saved routes yet! Copy coords and run /mq gr paste ruby1");
			} else {
				StringBuilder sb = new StringBuilder("Permanent Routes (" + names.size() + "): ");
				for (int i = 0; i < names.size(); i++) {
					String n = names.get(i);
					if (i > 0) sb.append(", ");
					boolean act = n.equals(getActiveRouteName());
					sb.append(act ? EnumChatFormatting.GREEN : EnumChatFormatting.AQUA).append(n)
						.append(EnumChatFormatting.GRAY).append("(").append(getRouteSize(n)).append("p/")
						.append(getRouteBombCount(n)).append("B)");
				}
				chat(sb.toString());
			}
			return true;
		}
		if (sub.equals("help")) {
			chat(EnumChatFormatting.AQUA + "/mq gr" + EnumChatFormatting.GRAY + " (GUI) | "
				+ EnumChatFormatting.AQUA + "paste <name>" + EnumChatFormatting.GRAY + " | "
				+ EnumChatFormatting.AQUA + "addbomb / bombs / undobomb" + EnumChatFormatting.GRAY + " | "
				+ EnumChatFormatting.AQUA + "add / load / next / off");
			return true;
		}
		if (findRouteKeyIgnoreCase(sub) != null) {
			loadRoute(sub, true);
			return true;
		}
		chat(EnumChatFormatting.YELLOW + "Unknown subcommand. Use /mq gr (GUI) or /mq gr paste <name>");
		return true;
	}

	// --- Auto-Advance Tick (20 TPS, Zero Packet Sending) ---

	public void onClientTick(Minecraft mc) {
		ensureLoaded();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
		if (!store.enabled || !store.autoAdvance) return;
		List<RoutePoint> pts;
		synchronized (this) {
			pts = getActivePoints();
			if (pts.size() < 2) return;
			if (currentIndex < 0 || currentIndex >= pts.size()) currentIndex = 0;
		}
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return;

		long now = System.currentTimeMillis();
		if ((now - lastAdvanceMs) < 350L) return;

		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;

		synchronized (this) {
			int n = pts.size();
			for (int offset = 0; offset <= Math.min(2, n - 1); offset++) {
				int idx = (currentIndex + offset) % n;
				RoutePoint p = pts.get(idx);
				double dx = (p.x + 0.5) - px;
				double dz = (p.z + 0.5) - pz;
				double dy = Math.abs((p.y + 1.0) - py);
				if ((dx * dx + dz * dz) <= 6.25 && dy <= 2.6) {
					currentIndex = (idx + 1) % n;
					lastAdvanceMs = now;
					break;
				}
			}
		}
	}

	private boolean isInCrystalHollows() {
		try {
			McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
			if (tracker != null && !tracker.getCurrentZone().isEmpty()) {
				String z = tracker.getCurrentZone().toLowerCase(Locale.US);
				if (z.contains("crystal") || z.contains("hollow") || z.contains("magma") || z.contains("jungle")
					|| z.contains("goblin") || z.contains("mithril deposits") || z.contains("precursor") || z.contains("nucleus")) {
					return true;
				}
			}
			if (SBInfo.getInstance() != null && SBInfo.getInstance().getLocation() != null) {
				String loc = SBInfo.getInstance().getLocation().toLowerCase(Locale.US);
				if (loc.contains("crystal") || loc.contains("hollow") || loc.contains("magma") || loc.contains("nucleus")) {
					return true;
				}
			}
		} catch (Throwable ignored) {}
		return false;
	}

	// --- Compact 1-Line Route HUD (Toggleable via 'HUD' chip) ---

	@SubscribeEvent
	public void onRenderGameOverlayText(RenderGameOverlayEvent.Text event) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
		if (!store.enabled || !store.showHud) return;
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return;

		String routeName;
		int padNum, padTotal, bombTotal, distMeters;
		boolean bombsOn;
		synchronized (this) {
			routeName = store.activeRouteName;
			if (routeName == null || routeName.isEmpty()) return;
			List<RoutePoint> pts = getActivePoints();
			List<RoutePoint> bombs = getActiveBombPoints();
			if (pts.isEmpty() && bombs.isEmpty()) return;
			padTotal = pts.size();
			bombTotal = bombs.size();
			bombsOn = store.showBombs;
			if (padTotal > 0) {
				if (currentIndex < 0 || currentIndex >= padTotal) currentIndex = 0;
				padNum = currentIndex + 1;
				RoutePoint cur = pts.get(currentIndex);
				double dx = (cur.x + 0.5) - mc.thePlayer.posX;
				double dy = (cur.y + 1.0) - mc.thePlayer.posY;
				double dz = (cur.z + 0.5) - mc.thePlayer.posZ;
				distMeters = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
			} else {
				padNum = 0;
				distMeters = 0;
			}
		}

		String hud = EnumChatFormatting.LIGHT_PURPLE + "Route: " + EnumChatFormatting.AQUA + routeName
			+ (padTotal > 0 ? (EnumChatFormatting.GRAY + " | " + EnumChatFormatting.WHITE + "Pad #" + padNum + "/" + padTotal + " (" + distMeters + "m)") : "")
			+ (bombTotal > 0 ? (EnumChatFormatting.GRAY + " | " + (bombsOn ? EnumChatFormatting.GOLD : EnumChatFormatting.DARK_GRAY) + "B: " + (bombsOn ? ("ON (" + bombTotal + ")") : "OFF")) : "");

		ScaledResolution sr = new ScaledResolution(mc);
		int sw = sr.getScaledWidth();
		int tw = mc.fontRendererObj.getStringWidth(hud);
		mc.fontRendererObj.drawStringWithShadow(hud, (sw - tw) / 2, 4, 0xFFFFFF);
	}

	// --- Lightweight GL4ES Plus-Safe 3D Waypoint, 2-Pad Lookahead & 'B' Bomb Renderer ---

	@SubscribeEvent
	public void onRenderWorldLast(RenderWorldLastEvent event) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
		if (!store.enabled) return;
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return;

		List<RoutePoint> pts;
		List<RoutePoint> bombs;
		int curIdx;
		boolean boxes, lines, nums, showBombs;
		synchronized (this) {
			List<RoutePoint> active = getActivePoints();
			List<RoutePoint> activeBombs = getActiveBombPoints();
			if (active.isEmpty() && (!store.showBombs || activeBombs.isEmpty())) return;
			pts = new ArrayList<RoutePoint>(active);
			bombs = new ArrayList<RoutePoint>(activeBombs);
			if (currentIndex < 0 || currentIndex >= pts.size()) currentIndex = 0;
			curIdx = currentIndex;
			boxes = store.showBoxes;
			lines = store.showLines;
			nums = store.showNumbers;
			showBombs = store.showBombs;
		}

		Entity view = mc.getRenderViewEntity();
		if (view == null) view = mc.thePlayer;
		double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
		double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
		double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;

		int n = pts.size();
		int nextIdx = (n > 0) ? ((curIdx + 1) % n) : 0;
		int look2Idx = (n > 0) ? ((curIdx + 2) % n) : 0;
		int prevIdx = (n > 0) ? ((curIdx - 1 + n) % n) : 0;

		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);

		try {
			// 1. Ordered loop lines with 2-pad lookahead (Cyan -> Lime Green -> Gold)
			if (lines && n > 1) {
				GL11.glLineWidth(2.0f);
				for (int i = 0; i < n; i++) {
					RoutePoint a = pts.get(i);
					RoutePoint b = pts.get((i + 1) % n);
					double distSq = distSqTo(a, vx, vy, vz);
					if (distSq > 196.0 * 196.0 && i != curIdx && i != nextIdx) continue;
					if (i == curIdx) {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							0.25f, 1.0f, 0.35f, 0.94f);
					} else if (i == nextIdx && n > 2) {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							1.0f, 0.85f, 0.20f, 0.82f);
					} else {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							0.72f, 0.42f, 1.0f, 0.36f);
					}
				}
			}
			if (lines && n >= 1) {
				RoutePoint cur = pts.get(curIdx);
				double curDistSq = distSqTo(cur, vx, vy, vz);
				if (curDistSq > 4.0) {
					GL11.glLineWidth(2.5f);
					drawLine3D(0.0, view.getEyeHeight() - 0.35, 0.0,
						cur.x + 0.5 - vx, cur.y + 0.5 - vy, cur.z + 0.5 - vz,
						0.15f, 0.95f, 1.0f, 0.92f);
				}
			}

			// 2. Standing pad 3D block outlines
			if (boxes && n > 0) {
				for (int i = 0; i < n; i++) {
					RoutePoint p = pts.get(i);
					double d2 = distSqTo(p, vx, vy, vz);
					boolean isCur = (i == curIdx);
					boolean isNext = (i == nextIdx && n > 1);
					boolean isLook2 = (i == look2Idx && n > 2);
					boolean isPrev = (i == prevIdx && n > 3);
					if (!isCur && !isNext && !isLook2 && d2 > 140.0 * 140.0) continue;

					double rx = p.x - vx;
					double ry = p.y - vy;
					double rz = p.z - vz;
					if (isCur) {
						drawFilledBox(rx, ry, rz, 0.10f, 0.92f, 1.0f, 0.24f);
						GL11.glLineWidth(2.6f);
						drawOutlineBox(rx, ry, rz, 0.10f, 0.98f, 1.0f, 0.98f);
					} else if (isNext) {
						drawFilledBox(rx, ry, rz, 0.20f, 1.0f, 0.30f, 0.20f);
						GL11.glLineWidth(2.2f);
						drawOutlineBox(rx, ry, rz, 0.25f, 1.0f, 0.35f, 0.95f);
					} else if (isLook2) {
						GL11.glLineWidth(1.8f);
						drawOutlineBox(rx, ry, rz, 1.0f, 0.85f, 0.20f, 0.82f);
					} else if (isPrev) {
						GL11.glLineWidth(1.5f);
						drawOutlineBox(rx, ry, rz, 1.0f, 0.55f, 0.15f, 0.65f);
					} else {
						GL11.glLineWidth(1.4f);
						drawOutlineBox(rx, ry, rz, 0.75f, 0.45f, 1.0f, 0.62f);
					}
				}
			}

			// 3. Bomb Throw Block Outlines ('B') — toggled independently by 'Bombs' ON/OFF!
			if (showBombs && !bombs.isEmpty()) {
				for (int i = 0; i < bombs.size(); i++) {
					RoutePoint b = bombs.get(i);
					double d2 = distSqTo(b, vx, vy, vz);
					if (d2 > 140.0 * 140.0) continue;
					double rx = b.x - vx;
					double ry = b.y - vy;
					double rz = b.z - vz;
					drawFilledBox(rx, ry, rz, 1.0f, 0.28f, 0.08f, 0.22f);
					GL11.glLineWidth(2.4f);
					drawOutlineBox(rx, ry, rz, 1.0f, 0.38f, 0.10f, 0.96f);
				}
			}
		} finally {
			GL11.glLineWidth(1.0f);
			GlStateManager.depthMask(true);
			GlStateManager.enableDepth();
			GlStateManager.enableCull();
			GlStateManager.enableTexture2D();
			GlStateManager.disableBlend();
			GlStateManager.color(1f, 1f, 1f, 1f);
			GlStateManager.popMatrix();
		}

		// 4. Floating pad numbers (#1, #2...)
		if (nums && n > 0) {
			for (int i = 0; i < n; i++) {
				RoutePoint p = pts.get(i);
				double d2 = distSqTo(p, vx, vy, vz);
				boolean isCur = (i == curIdx);
				boolean isNext = (i == nextIdx && n > 1);
				if (!isCur && !isNext && d2 > 80.0 * 80.0) continue;

				int dist = (int) Math.round(Math.sqrt(d2));
				String lbl;
				if (isCur) lbl = EnumChatFormatting.AQUA + "" + EnumChatFormatting.BOLD + "#" + (i + 1) + EnumChatFormatting.WHITE + " (" + dist + "m)";
				else if (isNext) lbl = EnumChatFormatting.GREEN + "#" + (i + 1) + EnumChatFormatting.GRAY + " (" + dist + "m)";
				else lbl = EnumChatFormatting.LIGHT_PURPLE + "#" + (i + 1);
				drawFloatingLabel(mc, lbl, p.x + 0.5 - vx, p.y + 1.45 - vy, p.z + 0.5 - vz, Math.sqrt(d2));
			}
		}

		// 5. Floating 'B' labels above Bomb Throw blocks
		if (showBombs && !bombs.isEmpty()) {
			for (int i = 0; i < bombs.size(); i++) {
				RoutePoint b = bombs.get(i);
				double d2 = distSqTo(b, vx, vy, vz);
				if (d2 > 90.0 * 90.0) continue;
				double dist = Math.sqrt(d2);
				String bLbl = EnumChatFormatting.RED + "" + EnumChatFormatting.BOLD + "B";
				drawFloatingLabel(mc, bLbl, b.x + 0.5 - vx, b.y + 1.38 - vy, b.z + 0.5 - vz, dist);
			}
		}
	}

	private static double distSqTo(RoutePoint p, double vx, double vy, double vz) {
		double dx = (p.x + 0.5) - vx;
		double dy = (p.y + 0.5) - vy;
		double dz = (p.z + 0.5) - vz;
		return dx * dx + dy * dy + dz * dz;
	}

	private static void drawLine3D(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a) {
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(r, g, b, a);
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
		wr.pos(x1, y1, z1).endVertex();
		wr.pos(x2, y2, z2).endVertex();
		tess.draw();
	}

	private static void drawOutlineBox(double x, double y, double z, float r, float g, float b, float a) {
		double x1 = x - 0.004, y1 = y - 0.004, z1 = z - 0.004;
		double x2 = x + 1.004, y2 = y + 1.004, z2 = z + 1.004;
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(r, g, b, a);
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
		// Bottom face
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x2, y1, z1).endVertex();
		wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y1, z2).endVertex();
		wr.pos(x2, y1, z2).endVertex(); wr.pos(x1, y1, z2).endVertex();
		wr.pos(x1, y1, z2).endVertex(); wr.pos(x1, y1, z1).endVertex();
		// Top face
		wr.pos(x1, y2, z1).endVertex(); wr.pos(x2, y2, z1).endVertex();
		wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y2, z2).endVertex();
		wr.pos(x2, y2, z2).endVertex(); wr.pos(x1, y2, z2).endVertex();
		wr.pos(x1, y2, z2).endVertex(); wr.pos(x1, y2, z1).endVertex();
		// Vertical edges
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x1, y2, z1).endVertex();
		wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y2, z1).endVertex();
		wr.pos(x2, y1, z2).endVertex(); wr.pos(x2, y2, z2).endVertex();
		wr.pos(x1, y1, z2).endVertex(); wr.pos(x1, y2, z2).endVertex();
		tess.draw();
	}

	private static void drawFilledBox(double x, double y, double z, float r, float g, float b, float a) {
		double x1 = x, y1 = y, z1 = z;
		double x2 = x + 1.0, y2 = y + 1.0, z2 = z + 1.0;
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(r, g, b, a);
		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
		// Bottom
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y1, z2).endVertex(); wr.pos(x1, y1, z2).endVertex();
		// Top
		wr.pos(x1, y2, z1).endVertex(); wr.pos(x1, y2, z2).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x2, y2, z1).endVertex();
		// North
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x1, y2, z1).endVertex(); wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y1, z1).endVertex();
		// South
		wr.pos(x1, y1, z2).endVertex(); wr.pos(x2, y1, z2).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x1, y2, z2).endVertex();
		// West
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x1, y1, z2).endVertex(); wr.pos(x1, y2, z2).endVertex(); wr.pos(x1, y2, z1).endVertex();
		// East
		wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x2, y1, z2).endVertex();
		tess.draw();
	}

	private static void drawFloatingLabel(Minecraft mc, String text, double x, double y, double z, double dist) {
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;
		float scale = (float) Math.max(0.022, Math.min(0.085, dist * 0.0024 + 0.018));

		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0f, 1.0f, 0.0f);
		GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0f, 0.0f, 0.0f);
		GlStateManager.scale(-scale, -scale, scale);

		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		int hw = fr.getStringWidth(text) / 2;
		GlStateManager.disableTexture2D();
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(0.0f, 0.0f, 0.0f, 0.45f);
		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
		wr.pos(-hw - 2, -2, 0.0).endVertex();
		wr.pos(-hw - 2, 10, 0.0).endVertex();
		wr.pos(hw + 2, 10, 0.0).endVertex();
		wr.pos(hw + 2, -2, 0.0).endVertex();
		tess.draw();
		GlStateManager.enableTexture2D();

		fr.drawStringWithShadow(text, -hw, 0, 0xFFFFFF);

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.disableBlend();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.popMatrix();
	}

	// --- Universal Waypoint Format Parser (Splits Standing Pads & 'B' Bomb Waypoints Automatically) ---

	private static boolean isBombWaypointLabel(String rawLabel) {
		if (rawLabel == null) return false;
		String clean = rawLabel.replaceAll("(?i)\u00a7.", "").trim().toLowerCase(Locale.US);
		return clean.equals("b") || clean.equals("bomb") || clean.equals("bobomb") || clean.equals("bob-omb")
			|| clean.startsWith("b ") || clean.startsWith("b#") || clean.startsWith("bomb");
	}

	public static ParseResult parseWaypointsFromString(String rawInput) {
		if (rawInput == null) return null;
		String text = rawInput.trim();
		if (text.isEmpty()) return null;

		// 1. Skytils V1 Format: <Skytils-Waypoint-Data>(V1):<base64-gzip-json>
		int v1Idx = text.indexOf("(V1):");
		if (v1Idx >= 0) {
			String payload = text.substring(v1Idx + 5).trim();
			String decoded = tryDecodeBase64MaybeGzip(payload);
			if (decoded != null) {
				ParseResult res = parseJsonWaypoints(decoded, "Skytils V1");
				if (res != null && (!res.pads.isEmpty() || !res.bombs.isEmpty())) return res;
			}
		}

		// 2. Direct JSON (Coleweight / Soopy / SkyHanni / Skytils JSON)
		if (text.startsWith("[") || text.startsWith("{")) {
			ParseResult res = parseJsonWaypoints(text, "Coleweight/Soopy JSON");
			if (res != null && (!res.pads.isEmpty() || !res.bombs.isEmpty())) return res;
		}

		// 3. Raw Base64 (possibly GZipped) without Skytils header
		String compact = text.replaceAll("\\s+", "");
		if (compact.length() >= 16 && compact.matches("^[A-Za-z0-9+/=_-]+$")) {
			String decoded = tryDecodeBase64MaybeGzip(compact);
			if (decoded != null) {
				String dTrim = decoded.trim();
				if (dTrim.startsWith("[") || dTrim.startsWith("{")) {
					ParseResult res = parseJsonWaypoints(dTrim, "Base64 Waypoints");
					if (res != null && (!res.pads.isEmpty() || !res.bombs.isEmpty())) return res;
				}
			}
		}

		// 4. Plain coordinate text list (supports '381, 57, 367' AND 'B: 384, 58, 366')
		ParseResult plainRes = parsePlainTextCoords(text);
		if (plainRes != null && (!plainRes.pads.isEmpty() || !plainRes.bombs.isEmpty())) return plainRes;

		return null;
	}

	private static String tryDecodeBase64MaybeGzip(String b64) {
		try {
			String clean = b64.replaceAll("\\s+", "").replace('-', '+').replace('_', '/');
			while (clean.length() % 4 != 0) clean += "=";
			byte[] raw = Base64.getDecoder().decode(clean);
			if (raw == null || raw.length < 2) return null;
			if ((raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
				GZIPInputStream gis = null;
				try {
					gis = new GZIPInputStream(new ByteArrayInputStream(raw));
					ByteArrayOutputStream baos = new ByteArrayOutputStream();
					byte[] buf = new byte[2048];
					int n;
					while ((n = gis.read(buf)) > 0) baos.write(buf, 0, n);
					return new String(baos.toByteArray(), StandardCharsets.UTF_8);
				} finally {
					if (gis != null) try { gis.close(); } catch (IOException ignored) {}
				}
			}
			return new String(raw, StandardCharsets.UTF_8);
		} catch (Throwable ignored) {
			return null;
		}
	}

	private static ParseResult parseJsonWaypoints(String jsonText, String formatLabel) {
		List<RoutePoint> pads = new ArrayList<RoutePoint>();
		List<RoutePoint> bombs = new ArrayList<RoutePoint>();
		try {
			JsonElement root = new JsonParser().parse(jsonText);
			if (root == null || root.isJsonNull()) return null;

			if (root.isJsonArray()) {
				extractPointsFromArray(root.getAsJsonArray(), pads, bombs);
			} else if (root.isJsonObject()) {
				JsonObject obj = root.getAsJsonObject();
				if (obj.has("categories") && obj.get("categories").isJsonArray()) {
					JsonArray cats = obj.getAsJsonArray("categories");
					for (int i = 0; i < cats.size(); i++) {
						JsonElement ce = cats.get(i);
						if (ce != null && ce.isJsonObject()) {
							JsonObject cat = ce.getAsJsonObject();
							if (cat.has("waypoints") && cat.get("waypoints").isJsonArray()) {
								extractPointsFromArray(cat.getAsJsonArray("waypoints"), pads, bombs);
							}
						}
					}
				} else if (obj.has("waypoints") && obj.get("waypoints").isJsonArray()) {
					extractPointsFromArray(obj.getAsJsonArray("waypoints"), pads, bombs);
				} else if (obj.has("route") && obj.get("route").isJsonArray()) {
					extractPointsFromArray(obj.getAsJsonArray("route"), pads, bombs);
				} else if (obj.has("x") && obj.has("y") && obj.has("z")) {
					classifyAndAddJsonPoint(obj, pads, bombs);
				}
			}
		} catch (Throwable ignored) {}

		sortByNumericNameIfApplicable(pads);
		return new ParseResult(pads, bombs, formatLabel);
	}

	private static void extractPointsFromArray(JsonArray arr, List<RoutePoint> pads, List<RoutePoint> bombs) {
		for (int i = 0; i < arr.size(); i++) {
			JsonElement el = arr.get(i);
			if (el == null || !el.isJsonObject()) continue;
			classifyAndAddJsonPoint(el.getAsJsonObject(), pads, bombs);
		}
	}

	private static void classifyAndAddJsonPoint(JsonObject obj, List<RoutePoint> pads, List<RoutePoint> bombs) {
		if (obj == null || !obj.has("x") || !obj.has("y") || !obj.has("z")) return;
		try {
			int x = (int) Math.floor(obj.get("x").getAsDouble());
			int y = (int) Math.floor(obj.get("y").getAsDouble());
			int z = (int) Math.floor(obj.get("z").getAsDouble());
			String name = "";
			if (obj.has("options") && obj.get("options").isJsonObject()) {
				JsonObject opts = obj.getAsJsonObject("options");
				if (opts.has("name") && !opts.get("name").isJsonNull()) {
					name = opts.get("name").getAsString().trim();
				}
			}
			if (name.isEmpty() && obj.has("name") && !obj.get("name").isJsonNull()) {
				name = obj.get("name").getAsString().trim();
			}
			if (isBombWaypointLabel(name)) {
				bombs.add(new RoutePoint(x, y, z, "B"));
			} else {
				if (name.isEmpty()) name = String.valueOf(pads.size() + 1);
				pads.add(new RoutePoint(x, y, z, name));
			}
		} catch (Throwable ignored) {}
	}

	private static void sortByNumericNameIfApplicable(List<RoutePoint> pts) {
		if (pts.size() < 2) return;
		final Map<RoutePoint, Integer> numMap = new LinkedHashMap<RoutePoint, Integer>();
		for (RoutePoint p : pts) {
			if (p.name == null) return;
			Matcher m = INTEGER_PATTERN.matcher(p.name.trim());
			if (!m.matches()) return;
			try {
				numMap.put(p, Integer.parseInt(m.group(1)));
			} catch (NumberFormatException e) {
				return;
			}
		}
		Collections.sort(pts, new Comparator<RoutePoint>() {
			@Override
			public int compare(RoutePoint a, RoutePoint b) {
				return numMap.get(a).compareTo(numMap.get(b));
			}
		});
	}

	private static ParseResult parsePlainTextCoords(String text) {
		List<RoutePoint> pads = new ArrayList<RoutePoint>();
		List<RoutePoint> bombs = new ArrayList<RoutePoint>();

		String[] chunks = text.split("[\\r\\n;|]+|->|→");
		for (String chunk : chunks) {
			String trimmed = chunk.trim();
			if (trimmed.isEmpty()) continue;

			boolean isBomb = false;
			String body = trimmed;
			Matcher bm = BOMB_LINE_PREFIX.matcher(trimmed);
			if (bm.matches()) {
				isBomb = true;
				body = bm.group(1).trim();
			} else {
				String low = trimmed.toLowerCase(Locale.US);
				if (low.startsWith("b ") || low.startsWith("bomb ")) {
					isBomb = true;
					body = trimmed.replaceFirst("(?i)^(?:b|bomb)\\s+", "").trim();
				}
			}

			String cleaned = body.replaceFirst("^\\s*(?:pad\\s*)?#?\\d+\\s*[:\\)\\.-]+\\s*", "").trim();
			Matcher lm = LABELED_XYZ_PATTERN.matcher(cleaned);
			if (lm.find()) {
				if (isBomb) addIfValidBomb(bombs, lm.group(1), lm.group(2), lm.group(3));
				else addIfValidPad(pads, lm.group(1), lm.group(2), lm.group(3));
				continue;
			}
			Matcher m = PLAIN_XYZ_PATTERN.matcher(cleaned);
			while (m.find()) {
				if (isBomb) addIfValidBomb(bombs, m.group(1), m.group(2), m.group(3));
				else addIfValidPad(pads, m.group(1), m.group(2), m.group(3));
			}
		}
		return new ParseResult(pads, bombs, "Plain Coords");
	}

	private static void addIfValidPad(List<RoutePoint> out, String xs, String ys, String zs) {
		try {
			int x = Integer.parseInt(xs);
			int y = Integer.parseInt(ys);
			int z = Integer.parseInt(zs);
			if (y < 0 || y > 256 || Math.abs(x) > 30000 || Math.abs(z) > 30000) return;
			out.add(new RoutePoint(x, y, z, String.valueOf(out.size() + 1)));
		} catch (NumberFormatException ignored) {}
	}

	private static void addIfValidBomb(List<RoutePoint> out, String xs, String ys, String zs) {
		try {
			int x = Integer.parseInt(xs);
			int y = Integer.parseInt(ys);
			int z = Integer.parseInt(zs);
			if (y < 0 || y > 256 || Math.abs(x) > 30000 || Math.abs(z) > 30000) return;
			out.add(new RoutePoint(x, y, z, "B"));
		} catch (NumberFormatException ignored) {}
	}

	// --- Helpers & Permanent Disk Persistence (Primary + Auto-Backup) ---

	private String findRouteKeyIgnoreCase(String name) {
		if (name == null || name.isEmpty()) return null;
		for (String k : store.routes.keySet()) {
			if (k.equalsIgnoreCase(name)) return k;
		}
		return null;
	}

	private static String sanitizeRouteName(String raw) {
		if (raw == null) return "";
		String s = raw.trim().replaceAll("[^a-zA-Z0-9_\\- ]", "").trim();
		s = s.replaceAll("\\s+", "_");
		if (s.length() > 24) s = s.substring(0, 24);
		return s;
	}

	private static String joinArgs(String[] args, int start) {
		StringBuilder sb = new StringBuilder();
		for (int i = start; i < args.length; i++) {
			if (i > start) sb.append(" ");
			sb.append(args[i]);
		}
		return sb.toString();
	}

	public synchronized void save() {
		if (routesFile == null) return;
		store.ensureInitialized();
		String json = GSON.toJson(store);
		writeStringToFile(routesFile, json);
		if (backupRoutesFile != null) {
			writeStringToFile(backupRoutesFile, json);
		}
	}

	private static void writeStringToFile(File target, String content) {
		BufferedWriter bw = null;
		try {
			if (target.getParentFile() != null && !target.getParentFile().exists()) {
				target.getParentFile().mkdirs();
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8));
			bw.write(content);
			bw.flush();
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private synchronized void load() {
		store = new RoutesStore();
		RoutesStore loaded = readStoreFromFile(routesFile);
		if (loaded == null && backupRoutesFile != null) {
			loaded = readStoreFromFile(backupRoutesFile);
			if (loaded != null && routesFile != null) {
				writeStringToFile(routesFile, GSON.toJson(loaded));
			}
		}
		if (loaded != null) {
			loaded.ensureInitialized();
			store = loaded;
		}
	}

	private static RoutesStore readStoreFromFile(File f) {
		if (f == null || !f.exists() || f.length() == 0L) return null;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
			RoutesStore loaded = GSON.fromJson(br, RoutesStore.class);
			if (loaded != null) {
				loaded.ensureInitialized();
				return loaded;
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
		return null;
	}

	// --- Forge Client Command: `/gr` & `/gemstoneroute` ---

	public static class GemstoneRouteCommand extends CommandBase {
		@Override
		public String getCommandName() {
			return "gr";
		}

		@Override
		public List<String> getCommandAliases() {
			return Arrays.asList("gemstoneroute", "groute");
		}

		@Override
		public String getCommandUsage(ICommandSender sender) {
			return "/gr [paste <name> | pastebombs | load <name> | add | addbomb | bombs | undobomb | undo | next | prev | nearest | list | export | off]";
		}

		@Override
		public int getRequiredPermissionLevel() {
			return 0;
		}

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			McQueenGemstoneRoute.getInstance().handleCommandArgs(args);
		}

		@Override
		public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos) {
			if (args.length == 1) {
				return getListOfStringsMatchingLastWord(args, "paste", "pastebombs", "load", "off", "on", "bombs", "hud", "add", "addbomb", "undo", "undobomb", "next", "prev", "nearest", "list", "export", "delete", "help");
			}
			if (args.length == 2 && (args[0].equalsIgnoreCase("load") || args[0].equalsIgnoreCase("delete"))) {
				return getListOfStringsMatchingLastWord(args, McQueenGemstoneRoute.getInstance().getRouteNames());
			}
			if (args.length == 2 && args[0].equalsIgnoreCase("bombs")) {
				return getListOfStringsMatchingLastWord(args, "on", "off");
			}
			return null;
		}
	}
}
