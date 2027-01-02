package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGemstoneRoutesConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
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
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * McQueen's Mod V2.0 - Permanent Gemstone Route (100% Visual & Safe)
 * - Every route and standing pad (#1, #2, #3...) persists permanently in mcqueen_gemstone_routes.json
 *   with automatic mirror backup (mcqueen_gemstone_routes_backup.json).
 * - Universal clipboard importer: Skytils V1 (Base64/GZip), Coleweight/Soopy/SkyHanni JSON, Base64, Plain Coords.
 * - Clean Outlined Waypoint Pills synced with Waypoint Size (%) slider, 2-pad lookahead lines,
 *   and fully movable/resizable HUD via /mq hud.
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
		public String activeRouteName = "";
		public boolean enabled = true;
		public boolean showBoxes = true;
		public boolean showLines = true;
		public boolean showNumbers = true;
		public boolean autoAdvance = true;
		public boolean onlyInCrystalHollows = false;

		public void ensureInitialized() {
			if (routes == null) routes = new LinkedHashMap<String, List<RoutePoint>>();
			if (activeRouteName == null) activeRouteName = "";
		}
	}

	public static class ParseResult {
		public final List<RoutePoint> pads;
		public final String formatLabel;

		public ParseResult(List<RoutePoint> pads, String formatLabel) {
			this.pads = (pads != null) ? pads : new ArrayList<RoutePoint>();
			this.formatLabel = formatLabel;
		}
	}

	private static final McQueenGemstoneRoute INSTANCE = new McQueenGemstoneRoute();
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern PLAIN_XYZ_PATTERN = Pattern.compile("(-?\\d{1,5})\\s*[,\\s]\\s*(-?\\d{1,3})\\s*[,\\s]\\s*(-?\\d{1,5})");
	private static final Pattern LABELED_XYZ_PATTERN = Pattern.compile("x\\s*[:=]?\\s*(-?\\d{1,5})\\D+y\\s*[:=]?\\s*(-?\\d{1,3})\\D+z\\s*[:=]?\\s*(-?\\d{1,5})", Pattern.CASE_INSENSITIVE);
	private static final Pattern INTEGER_PATTERN = Pattern.compile("^#?(\\d+)$");

	private File routesFile = null;
	private File backupRoutesFile = null;
	private RoutesStore store = new RoutesStore();
	private int currentIndex = 0;
	private long lastAdvanceMs = 0L;
	private boolean hooksRegistered = false;
	private boolean loadedOnce = false;
	private volatile String lastStatusMessage = "";
	private int lastBlockedCount = 0;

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

	private McQueenNavigationConfig navCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints : null;
	}

	private McQueenGemstoneRoutesConfig grCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.gemstoneRoutes : null;
	}

	private McQueenHudConfig hudCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHud : null;
	}

	// --- Public Getters & Toggles ---

	public synchronized boolean isEnabled() {
		ensureLoaded();
		McQueenGemstoneRoutesConfig gc = grCfg();
		return (gc != null) ? gc.enabled : store.enabled;
	}
	public synchronized boolean isShowBoxes() { ensureLoaded(); return store.showBoxes; }
	public synchronized boolean isShowLines() { ensureLoaded(); return store.showLines; }
	public synchronized boolean isShowNumbers() { ensureLoaded(); return store.showNumbers; }
	public synchronized boolean isAutoAdvance() { ensureLoaded(); return store.autoAdvance; }
	public synchronized boolean isOnlyInCrystalHollows() { ensureLoaded(); return store.onlyInCrystalHollows; }
	public synchronized String getActiveRouteName() { ensureLoaded(); return store.activeRouteName; }
	public synchronized int getCurrentIndex() { return currentIndex; }
	public String getLastStatusMessage() { return lastStatusMessage; }

	public synchronized boolean isShowHud() {
		McQueenGemstoneRoutesConfig gc = grCfg();
		return gc == null || gc.grHudEnabled;
	}

	public synchronized void toggleHud() {
		McQueenGemstoneRoutesConfig gc = grCfg();
		if (gc != null) {
			gc.grHudEnabled = !gc.grHudEnabled;
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	public synchronized void setEnabled(boolean val) {
		ensureLoaded();
		store.enabled = val;
		McQueenGemstoneRoutesConfig gc = grCfg();
		if (gc != null) {
			gc.enabled = val;
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
		save();
	}

	public synchronized void toggleEnabled() {
		ensureLoaded();
		boolean next = !isEnabled();
		setEnabled(next);
		setStatus("Gemstone Mining Route " + (next ? "ON" : "OFF"));
	}

	public synchronized void toggleBoxes() { ensureLoaded(); store.showBoxes = !store.showBoxes; save(); }
	public synchronized void toggleLines() { ensureLoaded(); store.showLines = !store.showLines; save(); }
	public synchronized void toggleNumbers() { ensureLoaded(); store.showNumbers = !store.showNumbers; save(); }
	public synchronized void toggleAutoAdvance() { ensureLoaded(); store.autoAdvance = !store.autoAdvance; save(); }
	public synchronized void toggleOnlyInCrystalHollows() { ensureLoaded(); store.onlyInCrystalHollows = !store.onlyInCrystalHollows; save(); }

	public boolean isSetupMode() {
		McQueenGemstoneRoutesConfig gc = grCfg();
		return gc != null && gc.setupMode;
	}

	public void toggleSetupMode() {
		McQueenGemstoneRoutesConfig gc = grCfg();
		if (gc != null) {
			gc.setupMode = !gc.setupMode;
			NotEnoughUpdates.INSTANCE.saveConfig();
			chat("Route Setup Mode (LOS Helper): " + (gc.setupMode ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF")));
		}
	}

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

	public synchronized List<RoutePoint> getActivePoints() {
		ensureLoaded();
		store.ensureInitialized();
		if (store.activeRouteName == null || store.activeRouteName.isEmpty()) return Collections.emptyList();
		List<RoutePoint> pts = store.routes.get(store.activeRouteName);
		return (pts != null) ? pts : Collections.<RoutePoint>emptyList();
	}

	public synchronized String getActiveTargetDistanceText(Minecraft mc) {
		ensureLoaded();
		if (!isEnabled() || mc == null || mc.thePlayer == null) return "";
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return "";
		List<RoutePoint> pts = getActivePoints();
		if (pts.isEmpty()) return "";
		if (currentIndex < 0 || currentIndex >= pts.size()) currentIndex = 0;
		RoutePoint cur = pts.get(currentIndex);
		double dx = (cur.x + 0.5) - mc.thePlayer.posX;
		double dy = (cur.y + 1.0) - mc.thePlayer.posY;
		double dz = (cur.z + 0.5) - mc.thePlayer.posZ;
		int dist = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
		return EnumChatFormatting.LIGHT_PURPLE + store.activeRouteName + EnumChatFormatting.GRAY + " Pad #" + (currentIndex + 1)
			+ EnumChatFormatting.WHITE + " ~" + dist + "m";
	}

	private void setStatus(String msg) {
		this.lastStatusMessage = (msg != null) ? msg : "";
	}

	private void chat(String msg) {
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "[Gemstone Route] " + EnumChatFormatting.WHITE + msg);
	}

	// --- Route Operations ---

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
		if (parsed == null || parsed.pads.isEmpty()) {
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

		store.routes.put(name, parsed.pads);
		store.activeRouteName = name;
		store.enabled = true; if (grCfg() != null) { grCfg().enabled = true; NotEnoughUpdates.INSTANCE.saveConfig(); }
		currentIndex = 0;
		snapToNearestInternal();
		save();

		String ok = "Permanently saved '" + name + "' (" + parsed.pads.size() + " pads, " + parsed.formatLabel + ")!";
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
		store.enabled = true; if (grCfg() != null) { grCfg().enabled = true; NotEnoughUpdates.INSTANCE.saveConfig(); }
		currentIndex = 0;
		snapToNearestInternal();
		save();
		String ok = "Loaded '" + found + "' (" + getRouteSize(found) + " pads) -> Pad #" + (currentIndex + 1);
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
		store.enabled = true; if (grCfg() != null) { grCfg().enabled = true; NotEnoughUpdates.INSTANCE.saveConfig(); }
		currentIndex = pts.size() - 1;
		save();

		String ok = "Saved Pad #" + num + " (" + bx + ", " + by + ", " + bz + ") to '" + target + "'.";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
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
		if (pts.isEmpty()) {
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
		try {
			GuiScreen.setClipboardString(arr.toString());
		} catch (Throwable ignored) {}
		String ok = "Copied '" + store.activeRouteName + "' (" + pts.size() + " pads) to clipboard!";
		setStatus(ok);
		if (announceChat) chat(EnumChatFormatting.GREEN + ok);
		return ok;
	}

	// --- Command Dispatcher (Handles BOTH `/mq gr ...` and `/gr ...`) ---

	public boolean handleCommandArgs(String[] args) {
		ensureLoaded();
		if (args == null || args.length == 0) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneWheelGui();
			return true;
		}
		String sub = args[0].toLowerCase(Locale.US).trim();
		if (sub.equals("l") || sub.equals("list") || sub.equals("gui") || sub.equals("menu") || sub.equals("open")) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();
			return true;
		}
		if (sub.equals("wheel") || sub.equals("w")) {
			NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneWheelGui();
			return true;
		}
		if (sub.equals("paste") || sub.equals("import")) {
			String name = (args.length >= 2) ? joinArgs(args, 1) : "";
			importFromClipboard(name, true);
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
		if (sub.equals("setup") || sub.equals("los") || sub.equals("tunnel")) {
			toggleSetupMode();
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
		if (sub.equals("undo") || sub.equals("pop")) {
			undoLastPad(true);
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
						.append(EnumChatFormatting.GRAY).append("(").append(getRouteSize(n)).append(")");
				}
				chat(sb.toString());
			}
			return true;
		}
		if (sub.equals("help")) {
			chat(EnumChatFormatting.AQUA + "/mq gr" + EnumChatFormatting.GRAY + " (GUI) | "
				+ EnumChatFormatting.AQUA + "paste <name>" + EnumChatFormatting.GRAY + " | "
				+ EnumChatFormatting.AQUA + "load <name>" + EnumChatFormatting.GRAY + " | "
				+ EnumChatFormatting.AQUA + "add / undo / next / prev / nearest / export / off");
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
		if (!isEnabled() || !store.autoAdvance) return;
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

	// --- Movable & Resizable Gemstone Route HUD (Controlled in /mq hud!) ---

	@SubscribeEvent
	public void onRenderGameOverlayText(RenderGameOverlayEvent.Text event) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null || mc.gameSettings.showDebugInfo) return;
		McQueenHudConfig hc = hudCfg();
		McQueenGemstoneRoutesConfig gc = grCfg();
		if (!isEnabled() || (hc != null && !hc.enabled) || (gc != null && !gc.grHudEnabled)) return;
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return;

		String routeName;
		int padNum, padTotal, distMeters;
		synchronized (this) {
			routeName = store.activeRouteName;
			if (routeName == null || routeName.isEmpty()) return;
			List<RoutePoint> pts = getActivePoints();
			if (pts.isEmpty()) return;
			padTotal = pts.size();
			if (currentIndex < 0 || currentIndex >= padTotal) currentIndex = 0;
			padNum = currentIndex + 1;
			RoutePoint cur = pts.get(currentIndex);
			double dx = (cur.x + 0.5) - mc.thePlayer.posX;
			double dy = (cur.y + 1.0) - mc.thePlayer.posY;
			double dz = (cur.z + 0.5) - mc.thePlayer.posZ;
			distMeters = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
		}

		String losTag = isSetupMode()
			? (lastBlockedCount > 0
				? (EnumChatFormatting.GRAY + " | " + EnumChatFormatting.RED + "BLOCKED (" + lastBlockedCount + ")")
				: (EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GREEN + "LOS CLEAR"))
			: "";
		String hudText = EnumChatFormatting.LIGHT_PURPLE + "Route: " + EnumChatFormatting.AQUA + routeName
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.WHITE + "Pad #" + padNum + "/" + padTotal
			+ EnumChatFormatting.GRAY + " (" + distMeters + "m)" + losTag;

		int hx = (hc != null) ? hc.grHudX : 160;
		int hy = (hc != null) ? hc.grHudY : 30;
		float sc = (hc != null) ? (Math.max(50, Math.min(200, hc.grHudScale)) / 100.0f) : 0.95f;
		boolean bossActive = (BossStatus.bossName != null && BossStatus.statusBarTime > 0);
		if (bossActive && hy < 22) {
			hy = 22;
		}

		GlStateManager.pushMatrix();
		GlStateManager.translate(hx, hy, 0.0f);
		GlStateManager.scale(sc, sc, 1.0f);
		mc.fontRendererObj.drawStringWithShadow(hudText, 0, 0, 0xFFFFFF);
		GlStateManager.popMatrix();
	}

	// --- Lightweight GL4ES Plus-Safe 3D Waypoint, 2-Pad Lookahead & Clean Pill Renderer ---

	@SubscribeEvent
	public void onRenderWorldLast(RenderWorldLastEvent event) {
		ensureLoaded();
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null || mc.theWorld == null) return;
		if (!isEnabled()) return;
		if (store.onlyInCrystalHollows && !isInCrystalHollows()) return;

		List<RoutePoint> pts;
		int curIdx;
		boolean boxes, lines, nums;
		synchronized (this) {
			List<RoutePoint> active = getActivePoints();
			if (active.isEmpty()) return;
			pts = new ArrayList<RoutePoint>(active);
			if (currentIndex < 0 || currentIndex >= pts.size()) currentIndex = 0;
			curIdx = currentIndex;
			boxes = store.showBoxes;
			lines = store.showLines;
			nums = store.showNumbers;
		}

		McQueenNavigationConfig nav = navCfg();
		boolean cleanPill = (nav == null) || nav.cleanPillWaypoints;
		float sizeMult = (nav != null) ? (Math.max(50, Math.min(300, nav.waypointSizePercent)) / 100.0f) : 0.60f;

		Entity view = mc.getRenderViewEntity();
		if (view == null) view = mc.thePlayer;
		double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
		double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
		double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;

		int n = pts.size();
		int nextIdx = (curIdx + 1) % n;
		int look2Idx = (curIdx + 2) % n;
		int prevIdx = (curIdx - 1 + n) % n;

		McQueenGemstoneRoutesConfig grc = grCfg();
		boolean routeThroughWalls = (grc != null && grc.routeThroughWalls);
		boolean allTracersOn = (nav == null || nav.tracer == null) || nav.tracer.allTracersEnabled;
		if (!allTracersOn) lines = false;

		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		if (routeThroughWalls) {
			GlStateManager.disableDepth();
			GL11.glDisable(GL11.GL_DEPTH_TEST);
		} else {
			GlStateManager.enableDepth();
			GlStateManager.depthFunc(GL11.GL_LEQUAL);
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthFunc(GL11.GL_LEQUAL);
		}
		GlStateManager.depthMask(false);

		try {
			// 1. Ordered loop lines with 2-pad lookahead (Cyan -> Lime Green -> Gold)
			if (lines && n > 1) {
				GL11.glLineWidth(1.8f);
				for (int i = 0; i < n; i++) {
					RoutePoint a = pts.get(i);
					RoutePoint b = pts.get((i + 1) % n);
					double distSq = distSqTo(a, vx, vy, vz);
					if (distSq > 196.0 * 196.0 && i != curIdx && i != nextIdx) continue;
					if (i == curIdx) {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							0.25f, 1.0f, 0.35f, 0.92f);
					} else if (i == nextIdx && n > 2) {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							1.0f, 0.85f, 0.20f, 0.80f);
					} else {
						drawLine3D(a.x + 0.5 - vx, a.y + 0.5 - vy, a.z + 0.5 - vz,
							b.x + 0.5 - vx, b.y + 0.5 - vy, b.z + 0.5 - vz,
							0.72f, 0.42f, 1.0f, 0.34f);
					}
				}
			}
			if (lines && n >= 1) {
				RoutePoint cur = pts.get(curIdx);
				double curDistSq = distSqTo(cur, vx, vy, vz);
				if (curDistSq > 4.0) {
					GL11.glLineWidth(2.0f);
					drawLine3D(0.0, view.getEyeHeight() - 0.35, 0.0,
						cur.x + 0.5 - vx, cur.y + 0.5 - vy, cur.z + 0.5 - vz,
						0.15f, 0.95f, 1.0f, 0.88f);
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
						drawFilledBox(rx, ry, rz, 0.10f, 0.92f, 1.0f, 0.22f);
						GL11.glLineWidth(2.4f);
						drawOutlineBox(rx, ry, rz, 0.10f, 0.98f, 1.0f, 0.98f);
					} else if (isNext) {
						drawFilledBox(rx, ry, rz, 0.20f, 1.0f, 0.30f, 0.18f);
						GL11.glLineWidth(2.0f);
						drawOutlineBox(rx, ry, rz, 0.25f, 1.0f, 0.35f, 0.94f);
					} else if (isLook2) {
						GL11.glLineWidth(1.7f);
						drawOutlineBox(rx, ry, rz, 1.0f, 0.85f, 0.20f, 0.80f);
					} else if (isPrev) {
						GL11.glLineWidth(1.4f);
						drawOutlineBox(rx, ry, rz, 1.0f, 0.55f, 0.15f, 0.62f);
					} else {
						GL11.glLineWidth(1.3f);
						drawOutlineBox(rx, ry, rz, 0.75f, 0.45f, 1.0f, 0.60f);
					}
				}
			}

			// 2b. Setup Mode: Line-of-Sight Tunnel Blocker Highlighting (cur -> next & next -> look2)
			if (grc != null && grc.setupMode && n > 1) {
				Set<BlockPos> blockers = new LinkedHashSet<BlockPos>();
				collectSegmentBlockers(mc, pts.get(curIdx), pts.get(nextIdx), blockers, 36);
				if (n > 2 && blockers.size() < 48) {
					collectSegmentBlockers(mc, pts.get(nextIdx), pts.get(look2Idx), blockers, 48);
				}
				lastBlockedCount = blockers.size();
				if (!blockers.isEmpty()) {
					GlStateManager.disableDepth();
					GL11.glDisable(GL11.GL_DEPTH_TEST);
					GL11.glLineWidth(2.2f);
					for (BlockPos bp : blockers) {
						double bx = bp.getX() - vx, by = bp.getY() - vy, bz = bp.getZ() - vz;
						drawFilledBox(bx, by, bz, 1.0f, 0.18f, 0.12f, 0.30f);
						drawOutlineBox(bx, by, bz, 1.0f, 0.35f, 0.15f, 0.96f);
					}
				}
			} else {
				lastBlockedCount = 0;
			}
		} finally {
			GL11.glLineWidth(1.0f);
			GlStateManager.depthMask(true);
			GlStateManager.enableDepth();
			GlStateManager.depthFunc(GL11.GL_LEQUAL);
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthFunc(GL11.GL_LEQUAL);
			GlStateManager.enableCull();
			GlStateManager.enableTexture2D();
			GlStateManager.disableBlend();
			GlStateManager.color(1f, 1f, 1f, 1f);
			GlStateManager.popMatrix();
		}

		// 3. Clean Outlined Pill Labels (#1 14m, #2 22m...) synced with Waypoint Size (%)
		if (nums && n > 0) {
			for (int i = 0; i < n; i++) {
				RoutePoint p = pts.get(i);
				double d2 = distSqTo(p, vx, vy, vz);
				boolean isCur = (i == curIdx);
				boolean isNext = (i == nextIdx && n > 1);
				if (!isCur && !isNext && d2 > 80.0 * 80.0) continue;

				double dist = Math.sqrt(d2);
				int distInt = (int) Math.round(dist);
				String lbl;
				float br, bg, bb;
				if (isCur) {
					lbl = EnumChatFormatting.AQUA + "" + EnumChatFormatting.BOLD + "#" + (i + 1) + EnumChatFormatting.WHITE + " " + distInt + "m";
					br = 0.25f; bg = 0.92f; bb = 1.0f;
				} else if (isNext) {
					lbl = EnumChatFormatting.GREEN + "#" + (i + 1) + EnumChatFormatting.GRAY + " " + distInt + "m";
					br = 0.30f; bg = 0.96f; bb = 0.42f;
				} else {
					lbl = EnumChatFormatting.LIGHT_PURPLE + "#" + (i + 1);
					br = 0.70f; bg = 0.76f; bb = 0.86f;
				}
				drawCleanPillLabel(mc, lbl, p.x + 0.5 - vx, p.y + 1.45 - vy, p.z + 0.5 - vz, dist, sizeMult, cleanPill, br, bg, bb);
			}
		}
	}

	private static double distSqTo(RoutePoint p, double vx, double vy, double vz) {
		double dx = (p.x + 0.5) - vx;
		double dy = (p.y + 0.5) - vy;
		double dz = (p.z + 0.5) - vz;
		return dx * dx + dy * dy + dz * dz;
	}

	private static void collectSegmentBlockers(Minecraft mc, RoutePoint a, RoutePoint b, Set<BlockPos> out, int cap) {
		if (mc == null || mc.theWorld == null || a == null || b == null || out.size() >= cap) return;
		double sx = a.x + 0.5, sy = a.y + 2.1, sz = a.z + 0.5;
		double ex = b.x + 0.5, ey = b.y + 1.4, ez = b.z + 0.5;
		double dx = ex - sx, dy = ey - sy, dz = ez - sz;
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1.5 || len > 72.0) return;
		int steps = Math.min(96, Math.max(4, (int) Math.ceil(len / 0.55)));
		for (int i = 1; i < steps && out.size() < cap; i++) {
			double frac = i / (double) steps;
			int bx = (int) Math.floor(sx + dx * frac);
			int by = (int) Math.floor(sy + dy * frac);
			int bz = (int) Math.floor(sz + dz * frac);
			if ((bx == a.x && by <= a.y && bz == a.z) || (bx == b.x && by <= b.y && bz == b.z)) continue;
			BlockPos bp = new BlockPos(bx, by, bz);
			if (out.contains(bp) || !mc.theWorld.isBlockLoaded(bp)) continue;
			Block blk = mc.theWorld.getBlockState(bp).getBlock();
			if (blk == null || blk.getMaterial() == Material.air || !blk.getMaterial().blocksMovement()) continue;
			if (blk instanceof BlockStainedGlass || blk instanceof BlockStainedGlassPane) continue;
			out.add(bp);
		}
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
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x2, y1, z1).endVertex();
		wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y1, z2).endVertex();
		wr.pos(x2, y1, z2).endVertex(); wr.pos(x1, y1, z2).endVertex();
		wr.pos(x1, y1, z2).endVertex(); wr.pos(x1, y1, z1).endVertex();
		wr.pos(x1, y2, z1).endVertex(); wr.pos(x2, y2, z1).endVertex();
		wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y2, z2).endVertex();
		wr.pos(x2, y2, z2).endVertex(); wr.pos(x1, y2, z2).endVertex();
		wr.pos(x1, y2, z2).endVertex(); wr.pos(x1, y2, z1).endVertex();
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
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y1, z2).endVertex(); wr.pos(x1, y1, z2).endVertex();
		wr.pos(x1, y2, z1).endVertex(); wr.pos(x1, y2, z2).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x2, y2, z1).endVertex();
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x1, y2, z1).endVertex(); wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y1, z1).endVertex();
		wr.pos(x1, y1, z2).endVertex(); wr.pos(x2, y1, z2).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x1, y2, z2).endVertex();
		wr.pos(x1, y1, z1).endVertex(); wr.pos(x1, y1, z2).endVertex(); wr.pos(x1, y2, z2).endVertex(); wr.pos(x1, y2, z1).endVertex();
		wr.pos(x2, y1, z1).endVertex(); wr.pos(x2, y2, z1).endVertex(); wr.pos(x2, y2, z2).endVertex(); wr.pos(x2, y1, z2).endVertex();
		tess.draw();
	}

	private static void drawCleanPillLabel(Minecraft mc, String text, double x, double y, double z, double dist, float sizeMult, boolean outlinedPill, float br, float bg, float bb) {
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;
		float baseScale = (float) Math.max(0.022, Math.min(0.085, dist * 0.0024 + 0.018));
		float scale = baseScale * sizeMult;

		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0f, 1.0f, 0.0f);
		float pitchMult = (mc.gameSettings.thirdPersonView == 2) ? -1.0f : 1.0f;
		GlStateManager.rotate(mc.getRenderManager().playerViewX * pitchMult, 1.0f, 0.0f, 0.0f);
		GlStateManager.scale(-scale, -scale, scale);

		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		int hw = fr.getStringWidth(text) / 2;
		double lx = -hw - 4;
		double rx = hw + 4;
		double ty = -3;
		double by = 11;

		GlStateManager.disableTexture2D();
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(0.05f, 0.07f, 0.11f, outlinedPill ? 0.72f : 0.45f);
		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
		wr.pos(lx, ty, 0.0).endVertex();
		wr.pos(lx, by, 0.0).endVertex();
		wr.pos(rx, by, 0.0).endVertex();
		wr.pos(rx, ty, 0.0).endVertex();
		tess.draw();

		if (outlinedPill) {
			GL11.glLineWidth(1.2f);
			GlStateManager.color(br, bg, bb, 0.85f);
			wr.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION);
			wr.pos(lx, ty, 0.0).endVertex();
			wr.pos(rx, ty, 0.0).endVertex();
			wr.pos(rx, by, 0.0).endVertex();
			wr.pos(lx, by, 0.0).endVertex();
			tess.draw();
			GL11.glLineWidth(1.0f);
		}
		GlStateManager.enableTexture2D();

		fr.drawStringWithShadow(text, -hw, 0, 0xFFFFFF);

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.disableBlend();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.popMatrix();
	}

	// --- Universal Waypoint Format Parser ---

	public static ParseResult parseWaypointsFromString(String rawInput) {
		if (rawInput == null) return null;
		String text = rawInput.trim();
		if (text.isEmpty()) return null;

		int v1Idx = text.indexOf("(V1):");
		if (v1Idx >= 0) {
			String payload = text.substring(v1Idx + 5).trim();
			String decoded = tryDecodeBase64MaybeGzip(payload);
			if (decoded != null) {
				ParseResult res = parseJsonWaypoints(decoded, "Skytils V1");
				if (res != null && !res.pads.isEmpty()) return res;
			}
		}

		if (text.startsWith("[") || text.startsWith("{")) {
			ParseResult res = parseJsonWaypoints(text, "Coleweight/Soopy JSON");
			if (res != null && !res.pads.isEmpty()) return res;
		}

		String compact = text.replaceAll("\\s+", "");
		if (compact.length() >= 16 && compact.matches("^[A-Za-z0-9+/=_-]+$")) {
			String decoded = tryDecodeBase64MaybeGzip(compact);
			if (decoded != null) {
				String dTrim = decoded.trim();
				if (dTrim.startsWith("[") || dTrim.startsWith("{")) {
					ParseResult res = parseJsonWaypoints(dTrim, "Base64 Waypoints");
					if (res != null && !res.pads.isEmpty()) return res;
				}
			}
		}

		ParseResult plainRes = parsePlainTextCoords(text);
		if (plainRes != null && !plainRes.pads.isEmpty()) return plainRes;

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
		try {
			JsonElement root = new JsonParser().parse(jsonText);
			if (root == null || root.isJsonNull()) return null;

			if (root.isJsonArray()) {
				extractPointsFromArray(root.getAsJsonArray(), pads);
			} else if (root.isJsonObject()) {
				JsonObject obj = root.getAsJsonObject();
				if (obj.has("categories") && obj.get("categories").isJsonArray()) {
					JsonArray cats = obj.getAsJsonArray("categories");
					for (int i = 0; i < cats.size(); i++) {
						JsonElement ce = cats.get(i);
						if (ce != null && ce.isJsonObject()) {
							JsonObject cat = ce.getAsJsonObject();
							if (cat.has("waypoints") && cat.get("waypoints").isJsonArray()) {
								extractPointsFromArray(cat.getAsJsonArray("waypoints"), pads);
							}
						}
					}
				} else if (obj.has("waypoints") && obj.get("waypoints").isJsonArray()) {
					extractPointsFromArray(obj.getAsJsonArray("waypoints"), pads);
				} else if (obj.has("route") && obj.get("route").isJsonArray()) {
					extractPointsFromArray(obj.getAsJsonArray("route"), pads);
				} else if (obj.has("x") && obj.has("y") && obj.has("z")) {
					addJsonPoint(obj, pads);
				}
			}
		} catch (Throwable ignored) {}

		sortByNumericNameIfApplicable(pads);
		return new ParseResult(pads, formatLabel);
	}

	private static void extractPointsFromArray(JsonArray arr, List<RoutePoint> pads) {
		for (int i = 0; i < arr.size(); i++) {
			JsonElement el = arr.get(i);
			if (el == null || !el.isJsonObject()) continue;
			addJsonPoint(el.getAsJsonObject(), pads);
		}
	}

	private static void addJsonPoint(JsonObject obj, List<RoutePoint> pads) {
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
			if (name.isEmpty()) name = String.valueOf(pads.size() + 1);
			pads.add(new RoutePoint(x, y, z, name));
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
		String[] chunks = text.split("[\\r\\n;|]+|->|→");
		for (String chunk : chunks) {
			String trimmed = chunk.trim();
			if (trimmed.isEmpty()) continue;
			String cleaned = trimmed.replaceFirst("^\\s*(?:pad\\s*)?#?\\d+\\s*[:\\)\\.-]+\\s*", "").trim();
			Matcher lm = LABELED_XYZ_PATTERN.matcher(cleaned);
			if (lm.find()) {
				addIfValidPad(pads, lm.group(1), lm.group(2), lm.group(3));
				continue;
			}
			Matcher m = PLAIN_XYZ_PATTERN.matcher(cleaned);
			while (m.find()) {
				addIfValidPad(pads, m.group(1), m.group(2), m.group(3));
			}
		}
		return new ParseResult(pads, "Plain Coords");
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
			return "/gr [paste <name> | load <name> | add | undo | next | prev | nearest | list | export | hud | off]";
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
				return getListOfStringsMatchingLastWord(args, "paste", "load", "off", "on", "hud", "add", "undo", "next", "prev", "nearest", "list", "export", "delete", "help");
			}
			if (args.length == 2 && (args[0].equalsIgnoreCase("load") || args[0].equalsIgnoreCase("delete"))) {
				return getListOfStringsMatchingLastWord(args, McQueenGemstoneRoute.getInstance().getRouteNames());
			}
			return null;
		}
	}
}
