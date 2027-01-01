package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * McQueen v1.2.2 Crystal Hollows Smooth 3D Visual Pathfinder:
 * - 100% visual-only, async background thread, zero packets/automation.
 * - Directly syncs with /mq wp Radial Wheel and /mq wp list waypoint selection.
 * - 3D Line-of-Sight String-Pulling + Catmull-Rom Spline Curves for a smooth Video 1 flowing ribbon.
 * - Auto-clears cleanly when arriving within 8 blocks of the target.
 */
public class McQueenPathfinder {

	public enum PathMode {
		OFF,
		NUCLEUS_GATE,
		CUSTOM_BEACON
	}

	public static class PathStep {
		public final int x;
		public final int y;
		public final int z;
		public final double dx;
		public final double dy;
		public final double dz;

		public PathStep(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.dx = x + 0.5;
			this.dy = y + 0.55;
			this.dz = z + 0.5;
		}

		public PathStep(double dx, double dy, double dz) {
			this.dx = dx;
			this.dy = dy;
			this.dz = dz;
			this.x = MathHelper.floor_double(dx);
			this.y = MathHelper.floor_double(dy);
			this.z = MathHelper.floor_double(dz);
		}
	}

	private static class GatePos {
		final String label;
		final int x, y, z;

		GatePos(String label, int x, int y, int z) {
			this.label = label;
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	private static class AStarNode {
		final int x, y, z;
		final long key;
		double g;
		double f;
		AStarNode parent;

		AStarNode(int x, int y, int z, long key, double g, double f, AStarNode parent) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.key = key;
			this.g = g;
			this.f = f;
			this.parent = parent;
		}
	}

	private static final GatePos GATE_JUNGLE = new GatePos("Nucleus Gate (Jungle)", 453, 121, 456);
	private static final GatePos GATE_MITHRIL = new GatePos("Nucleus Gate (Mithril)", 572, 121, 459);
	private static final GatePos GATE_PRECURSOR = new GatePos("Nucleus Gate (Precursor)", 569, 120, 564);
	private static final GatePos GATE_GOBLIN = new GatePos("Nucleus Gate (Goblin)", 456, 121, 565);
	private static final GatePos GATE_MAGMA = new GatePos("Nucleus Gate (Magma)", 555, 49, 575);

	private static final int MAX_EXPANSIONS = 7500;
	private static final int MAX_SEARCH_RADIUS = 112;
	private static final long RECALC_INTERVAL_MS = 1000L;

	private final McQueenCrystalTracker tracker;
	private final ExecutorService executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r, "McQueen-CH-Pathfinder-v2");
			t.setDaemon(true);
			return t;
		}
	});
	private final AtomicBoolean computing = new AtomicBoolean(false);

	private volatile PathMode mode = PathMode.OFF;
	private volatile List<PathStep> currentPath = Collections.emptyList();
	private volatile String activeTargetLabel = "";
	private volatile String customBeaconName = "";
	private volatile int customTargetX = 0, customTargetY = 0, customTargetZ = 0;
	private volatile int generationId = 0;

	private long lastCalcMs = 0L;
	private double lastStartX = Double.NaN, lastStartY = Double.NaN, lastStartZ = Double.NaN;
	private boolean forceNext = false;
	private int cycleIndex = 0;

	public McQueenPathfinder(McQueenCrystalTracker tracker) {
		this.tracker = tracker;
	}

	private McQueenNavigationConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.navigation : null;
	}

	public List<PathStep> getCurrentPath() { return currentPath; }
	public PathMode getMode() { return mode; }
	public String getActiveTargetLabel() { return activeTargetLabel; }
	public boolean isActive() { return mode != PathMode.OFF; }

	public void forceRecalculate() {
		forceNext = true;
		lastCalcMs = 0L;
	}

	public void clearPath() {
		generationId++;
		currentPath = Collections.emptyList();
		lastStartX = Double.NaN;
	}

	public void stopPath(boolean notify) {
		mode = PathMode.OFF;
		activeTargetLabel = "";
		customBeaconName = "";
		clearPath();
		if (notify) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "3D Pathfinder stopped.");
		}
	}

	public void startNucleusPath(boolean notify) {
		McQueenNavigationConfig c = cfg();
		if (c != null) c.pathfinderEnabled = true;
		mode = PathMode.NUCLEUS_GATE;
		customBeaconName = "";
		clearPath();
		forceRecalculate();
		if (notify) {
			Minecraft mc = Minecraft.getMinecraft();
			GatePos g = selectNucleusGate(mc);
			activeTargetLabel = g.label;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Pathing smoothly to "
				+ EnumChatFormatting.WHITE + g.label + EnumChatFormatting.GRAY + " (" + g.x + ", " + g.y + ", " + g.z + ")");
		}
	}

	/**
	 * Directly retargets the smooth 3D pathfinder to ANY waypoint selected from /mq wp or /mq wp list!
	 */
	public void startWaypointPath(McQueenCrystalTracker.Waypoint wp, boolean notify) {
		if (wp == null) return;
		if ("Crystal Nucleus".equalsIgnoreCase(wp.name)) {
			startNucleusPath(notify);
			return;
		}
		McQueenNavigationConfig c = cfg();
		if (c != null) {
			c.pathfinderEnabled = true;
			c.pathfinderAllowOtherTargets = true;
		}
		mode = PathMode.CUSTOM_BEACON;
		customBeaconName = wp.name;
		customTargetX = (int) Math.round(wp.x);
		customTargetY = (int) Math.round(wp.y);
		customTargetZ = (int) Math.round(wp.z);
		activeTargetLabel = wp.name;
		clearPath();
		forceRecalculate();
		if (notify) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Pathing smoothly to "
				+ EnumChatFormatting.GREEN + wp.name + EnumChatFormatting.GRAY + " (" + customTargetX + ", " + customTargetY + ", " + customTargetZ + ")");
		}
	}

	public void toggleMain() {
		if (mode == PathMode.OFF) {
			startNucleusPath(true);
		} else {
			stopPath(true);
		}
	}

	public void toggleAllowOtherTargets() {
		McQueenNavigationConfig c = cfg();
		if (c == null) return;
		c.pathfinderAllowOtherTargets = !c.pathfinderAllowOtherTargets;
		if (!c.pathfinderAllowOtherTargets && mode == PathMode.CUSTOM_BEACON) {
			startNucleusPath(false);
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Allow Non-Nucleus Path Targets: "
			+ (c.pathfinderAllowOtherTargets ? EnumChatFormatting.GREEN + "ON" + EnumChatFormatting.GRAY + " (use /mq path <name>)"
			: EnumChatFormatting.RED + "OFF" + EnumChatFormatting.GRAY + " (Nucleus Gate ONLY)"));
	}

	public void targetBeaconByName(String query) {
		McQueenNavigationConfig c = cfg();
		if (c == null) return;
		String q = (query == null) ? "" : query.trim().toLowerCase(Locale.US);
		if (q.equals("cn") || q.equals("nucleus") || q.equals("crystal nucleus") || q.equals("gate")) {
			startNucleusPath(true);
			return;
		}
		McQueenCrystalTracker.Waypoint wp = tracker.findActiveWaypointMatching(q);
		if (wp == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No active beacon matched '" + query + "'.");
			return;
		}
		startWaypointPath(wp, true);
	}

	public void cycleTarget() {
		McQueenNavigationConfig c = cfg();
		if (c == null || !c.pathfinderAllowOtherTargets) {
			startNucleusPath(true);
			return;
		}
		List<McQueenCrystalTracker.Waypoint> others = tracker.getNonNucleusActiveWaypoints();
		int total = others.size() + 1;
		cycleIndex = (cycleIndex + 1) % total;
		if (cycleIndex == 0) {
			startNucleusPath(true);
		} else {
			McQueenCrystalTracker.Waypoint wp = others.get(cycleIndex - 1);
			startWaypointPath(wp, true);
		}
	}

	public void onWorldUnload() {
		stopPath(false);
	}

	private GatePos selectNucleusGate(Minecraft mc) {
		if (mc == null || mc.thePlayer == null) return GATE_JUNGLE;
		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;
		String z = tracker.getCurrentZone().toLowerCase(Locale.US);

		if (py <= 64.0 || z.contains("magma") || z.contains("khazad")) {
			return GATE_MAGMA;
		}
		if (px < 513.0 && pz < 513.0) return GATE_JUNGLE;
		if (px >= 513.0 && pz < 513.0) return GATE_MITHRIL;
		if (px >= 513.0 && pz >= 513.0) return GATE_PRECURSOR;
		return GATE_GOBLIN;
	}

	private static boolean isInsideNucleus(double x, double y, double z) {
		return x >= 464.0 && x <= 561.0 && z >= 464.0 && z <= 561.0 && y >= 64.0 && y <= 145.0;
	}

	public void onClientTick(Minecraft mc) {
		McQueenNavigationConfig c = cfg();
		if (c == null || !c.pathfinderEnabled || !tracker.isInCrystalHollows()) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}
		if (tracker.isNavigationPaused()) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;

		if (mode == PathMode.OFF) {
			if (c.pathfinderAutoNucleus) {
				mode = PathMode.NUCLEUS_GATE;
			} else {
				if (!currentPath.isEmpty()) clearPath();
				return;
			}
		}

		final int tx, ty, tz;
		if (mode == PathMode.NUCLEUS_GATE) {
			if (isInsideNucleus(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ)) {
				stopPath(false);
				return;
			}
			GatePos gate = selectNucleusGate(mc);
			tx = gate.x;
			ty = gate.y;
			tz = gate.z;
			activeTargetLabel = gate.label;
		} else {
			tx = customTargetX;
			ty = customTargetY;
			tz = customTargetZ;
			activeTargetLabel = customBeaconName;
		}

		// Auto-Hide & Clear Path cleanly once player arrives within 8 blocks of target!
		double distToTarget = McQueenCrystalTracker.distance3D(
			mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
			tx + 0.5, ty + 0.5, tz + 0.5
		);
		if (distToTarget < 8.0) {
			stopPath(false);
			return;
		}

		long now = System.currentTimeMillis();
		boolean movedEnough = Double.isNaN(lastStartX)
			|| McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, lastStartX, lastStartY, lastStartZ) >= 2.0;

		if (!forceNext && (!movedEnough || (now - lastCalcMs) < RECALC_INTERVAL_MS)) {
			return;
		}
		if (!computing.compareAndSet(false, true)) {
			return;
		}

		forceNext = false;
		lastCalcMs = now;
		lastStartX = mc.thePlayer.posX;
		lastStartY = mc.thePlayer.posY;
		lastStartZ = mc.thePlayer.posZ;

		final int sx = MathHelper.floor_double(mc.thePlayer.posX);
		final int sy = MathHelper.floor_double(mc.thePlayer.posY);
		final int sz = MathHelper.floor_double(mc.thePlayer.posZ);
		final World world = mc.theWorld;
		final int myGen = generationId;

		executor.submit(new Runnable() {
			@Override
			public void run() {
				try {
					computeOpenCavePathAsync(world, sx, sy, sz, tx, ty, tz, myGen);
				} catch (Throwable ignored) {
				} finally {
					computing.set(false);
				}
			}
		});
	}

	private void computeOpenCavePathAsync(World world, int sx, int sy, int sz, int tx, int ty, int tz, int myGen) {
		if (world == null || myGen != generationId) return;

		double dx = tx - sx;
		double dy = ty - sy;
		double dz = tz - sz;
		double fullDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
		boolean clamped = fullDist > MAX_SEARCH_RADIUS;
		int gx = clamped ? sx + (int) Math.round((dx / fullDist) * MAX_SEARCH_RADIUS) : tx;
		int gy = Math.max(32, Math.min(188, clamped ? sy + (int) Math.round((dy / fullDist) * MAX_SEARCH_RADIUS) : ty));
		int gz = clamped ? sz + (int) Math.round((dz / fullDist) * MAX_SEARCH_RADIUS) : tz;

		PriorityQueue<AStarNode> open = new PriorityQueue<AStarNode>(512, new Comparator<AStarNode>() {
			@Override
			public int compare(AStarNode a, AStarNode b) {
				return Double.compare(a.f, b.f);
			}
		});
		Map<Long, Double> bestG = new HashMap<Long, Double>(2048);

		long startKey = pack(sx, sy, sz);
		double startH = heuristic(sx, sy, sz, gx, gy, gz);
		AStarNode startNode = new AStarNode(sx, sy, sz, startKey, 0.0, startH, null);
		open.add(startNode);
		bestG.put(startKey, 0.0);

		AStarNode bestProgress = startNode;
		double bestProgressH = startH;
		AStarNode reached = null;

		int[][] dirs = {
			{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
			{1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1},
			{1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1},
			{0, 1, 0}, {0, -1, 0}
		};

		int expanded = 0;
		while (!open.isEmpty() && expanded < MAX_EXPANSIONS) {
			if (myGen != generationId) return;
			AStarNode cur = open.poll();
			Double knownG = bestG.get(cur.key);
			if (knownG != null && cur.g > knownG + 0.01) continue;
			expanded++;

			double hCur = heuristic(cur.x, cur.y, cur.z, gx, gy, gz);
			if (hCur < bestProgressH) {
				bestProgressH = hCur;
				bestProgress = cur;
			}
			if (hCur <= 3.0) {
				reached = cur;
				break;
			}

			for (int i = 0; i < dirs.length; i++) {
				int stepX = dirs[i][0];
				int stepY = dirs[i][1];
				int stepZ = dirs[i][2];
				int nx = cur.x + stepX;
				int ny = cur.y + stepY;
				int nz = cur.z + stepZ;
				if (ny < 30 || ny > 190) continue;
				if (Math.abs(nx - sx) > MAX_SEARCH_RADIUS + 8 || Math.abs(nz - sz) > MAX_SEARCH_RADIUS + 8) continue;
				if (!isLoadedSafe(world, nx, ny, nz)) continue;

				if (!isOpenPassable(world, nx, ny, nz) || !isOpenPassable(world, nx, ny + 1, nz)) {
					continue;
				}
				if (stepY > 0 && !isOpenPassable(world, cur.x, cur.y + 2, cur.z)) {
					continue;
				}
				if (stepY < 0 && !isOpenPassable(world, nx, cur.y + 1, nz)) {
					continue;
				}

				double stepCost = (stepY != 0 ? 1.35 : 1.0);
				if (!hasFloorNearby(world, nx, ny, nz)) {
					stepCost += 1.6;
				}

				long nKey = pack(nx, ny, nz);
				double ng = cur.g + stepCost;
				Double prevG = bestG.get(nKey);
				if (prevG == null || ng < prevG) {
					bestG.put(nKey, ng);
					double nf = ng + heuristic(nx, ny, nz, gx, gy, gz) * 1.35;
					open.add(new AStarNode(nx, ny, nz, nKey, ng, nf, cur));
				}
			}
		}

		AStarNode endNode = (reached != null) ? reached : bestProgress;
		List<PathStep> steps = new ArrayList<PathStep>();
		AStarNode p = endNode;
		while (p != null) {
			steps.add(new PathStep(p.x, p.y, p.z));
			p = p.parent;
		}
		Collections.reverse(steps);

		// 1. Strict Clearance-Checked 3D String-Pulling (never clips corners of blocks!)
		List<PathStep> pulled = stringPull3D(world, steps);
		// 2. Center slightly away from adjacent walls & lift gently off floor (verified open air)
		List<PathStep> centered = centerControlPoints(world, pulled);
		// 3. Block-Validated Catmull-Rom Spline (smooth ribbon that NEVER bends into solid blocks!)
		List<PathStep> smooth = buildCatmullRomSpline(world, centered);

		if (myGen == generationId) {
			currentPath = smooth;
		}
	}

	private static List<PathStep> stringPull3D(World world, List<PathStep> raw) {
		if (raw.size() <= 2) return raw;
		List<PathStep> out = new ArrayList<PathStep>();
		int i = 0;
		out.add(raw.get(0));
		int n = raw.size();
		while (i < n - 1) {
			int best = i + 1;
			int maxLook = Math.min(n - 1, i + 16);
			for (int j = maxLook; j > i + 1; j--) {
				if (hasClearLineOfSight(world, raw.get(i), raw.get(j))) {
					best = j;
					break;
				}
			}
			out.add(raw.get(best));
			i = best;
		}
		return out;
	}

	private static boolean isPointClearlyOpen(World world, double px, double py, double pz) {
		double m = 0.28;
		int by = MathHelper.floor_double(py);
		int byHead = MathHelper.floor_double(py + 0.55);
		double[][] offsets = {{0, 0}, {m, 0}, {-m, 0}, {0, m}, {0, -m}};
		for (int i = 0; i < offsets.length; i++) {
			int bx = MathHelper.floor_double(px + offsets[i][0]);
			int bz = MathHelper.floor_double(pz + offsets[i][1]);
			if (!isLoadedSafe(world, bx, by, bz)) return false;
			if (!isOpenPassable(world, bx, by, bz)) return false;
			if (byHead != by && !isOpenPassable(world, bx, byHead, bz)) return false;
		}
		return true;
	}

	private static boolean hasClearLineOfSight(World world, PathStep a, PathStep b) {
		double dx = b.dx - a.dx;
		double dy = b.dy - a.dy;
		double dz = b.dz - a.dz;
		double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (dist < 0.7) return true;
		int samples = Math.max(3, (int) Math.ceil(dist * 3.0));
		for (int s = 1; s < samples; s++) {
			double t = s / (double) samples;
			if (!isPointClearlyOpen(world, a.dx + dx * t, a.dy + dy * t, a.dz + dz * t)) {
				return false;
			}
		}
		return true;
	}

	private static List<PathStep> centerControlPoints(World world, List<PathStep> pts) {
		if (pts.size() <= 2) return pts;
		List<PathStep> out = new ArrayList<PathStep>(pts.size());
		for (int i = 0; i < pts.size(); i++) {
			PathStep p = pts.get(i);
			if (i == 0 || i == pts.size() - 1) {
				out.add(new PathStep(p.dx, p.dy + 0.15, p.dz));
				continue;
			}
			double ox = 0.0, oz = 0.0;
			boolean pxOpen = isOpenPassable(world, p.x + 1, p.y, p.z);
			boolean nxOpen = isOpenPassable(world, p.x - 1, p.y, p.z);
			boolean pzOpen = isOpenPassable(world, p.x, p.y, p.z + 1);
			boolean nzOpen = isOpenPassable(world, p.x, p.y, p.z - 1);
			if (pxOpen && !nxOpen) ox += 0.20;
			else if (!pxOpen && nxOpen) ox -= 0.20;
			if (pzOpen && !nzOpen) oz += 0.20;
			else if (!pzOpen && nzOpen) oz -= 0.20;
			PathStep shifted = new PathStep(p.dx + ox, p.dy + 0.18, p.dz + oz);
			PathStep fallback = new PathStep(p.dx, p.dy + 0.15, p.dz);
			PathStep prevPt = out.get(out.size() - 1);
			PathStep nextPt = pts.get(i + 1);
			// Re-verify BOTH the shifted point AND both connecting chords so corners never clip!
			if (isPointClearlyOpen(world, shifted.dx, shifted.dy, shifted.dz)
				&& hasClearLineOfSight(world, prevPt, shifted)
				&& hasClearLineOfSight(world, shifted, nextPt)) {
				out.add(shifted);
			} else if (isPointClearlyOpen(world, fallback.dx, fallback.dy, fallback.dz)
				&& hasClearLineOfSight(world, prevPt, fallback)) {
				out.add(fallback);
			} else {
				out.add(p);
			}
		}
		return out;
	}

	private static List<PathStep> buildCatmullRomSpline(World world, List<PathStep> ctrl) {
		int n = ctrl.size();
		if (n <= 2) return ctrl;
		List<PathStep> smooth = new ArrayList<PathStep>(n * 5);
		for (int i = 0; i < n - 1; i++) {
			PathStep p0 = ctrl.get(Math.max(0, i - 1));
			PathStep p1 = ctrl.get(i);
			PathStep p2 = ctrl.get(i + 1);
			PathStep p3 = ctrl.get(Math.min(n - 1, i + 2));

			double segLen = McQueenCrystalTracker.distance3D(p1.dx, p1.dy, p1.dz, p2.dx, p2.dy, p2.dz);
			int subdivs = Math.max(3, Math.min(7, (int) Math.round(segLen * 0.9)));
			for (int k = 0; k < subdivs; k++) {
				double t = k / (double) subdivs;
				double x = catmullRom(p0.dx, p1.dx, p2.dx, p3.dx, t);
				double y = catmullRom(p0.dy, p1.dy, p2.dy, p3.dy, t);
				double z = catmullRom(p0.dz, p1.dz, p2.dz, p3.dz, t);
				// Never allow spline overshoot or segment midpoint to touch a solid block!
				boolean ok = isPointClearlyOpen(world, x, y, z);
				if (ok && !smooth.isEmpty()) {
					PathStep last = smooth.get(smooth.size() - 1);
					if (!isPointClearlyOpen(world, (last.dx + x) * 0.5, (last.dy + y) * 0.5, (last.dz + z) * 0.5)) {
						ok = false;
					}
				}
				if (!ok) {
					x = p1.dx + (p2.dx - p1.dx) * t;
					y = p1.dy + (p2.dy - p1.dy) * t;
					z = p1.dz + (p2.dz - p1.dz) * t;
				}
				smooth.add(new PathStep(x, y, z));
				if (smooth.size() >= 180) {
					smooth.add(ctrl.get(n - 1));
					return smooth;
				}
			}
		}
		smooth.add(ctrl.get(n - 1));
		return smooth;
	}

	private static double catmullRom(double v0, double v1, double v2, double v3, double t) {
		double t2 = t * t;
		double t3 = t2 * t;
		return 0.5 * (
			(2.0 * v1)
			+ (-v0 + v2) * t
			+ (2.0 * v0 - 5.0 * v1 + 4.0 * v2 - v3) * t2
			+ (-v0 + 3.0 * v1 - 3.0 * v2 + v3) * t3
		);
	}

	private static boolean isLoadedSafe(World world, int x, int y, int z) {
		try {
			return world.isBlockLoaded(new BlockPos(x, y, z));
		} catch (Throwable t) {
			return false;
		}
	}

	private static boolean hasFloorNearby(World world, int x, int y, int z) {
		try {
			for (int dy = 1; dy <= 3; dy++) {
				Block b = world.getBlockState(new BlockPos(x, y - dy, z)).getBlock();
				if (b != null && b.getMaterial().isSolid()) return true;
			}
		} catch (Throwable ignored) {}
		return false;
	}

	private static boolean isOpenPassable(World world, int x, int y, int z) {
		try {
			Block b = world.getBlockState(new BlockPos(x, y, z)).getBlock();
			if (b == null || b == Blocks.air) return true;
			Material m = b.getMaterial();
			if (m == Material.lava || b == Blocks.lava || b == Blocks.flowing_lava || b == Blocks.fire) return false;
			return !m.blocksMovement();
		} catch (Throwable t) {
			return false;
		}
	}

	private static double heuristic(int x1, int y1, int z1, int x2, int y2, int z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private static long pack(int x, int y, int z) {
		return (((long) (x & 0x3FFFFFF)) << 38) | (((long) (y & 0xFFF)) << 26) | ((long) (z & 0x3FFFFFF));
	}
}
