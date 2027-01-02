package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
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
 * Lightweight Video 1 Smooth 3D Cave-Curving Ribbon Engine (v1.2.5):
 * - Zero extra commands or menu bloat: automatically follows tracker.getCurrentNavigationTarget(mc)
 *   (Biome Auto-Tracer, Heat 90+ Nucleus Rescue, Crystal Collected -> Nucleus, Clickable [Nav], or /wp target).
 * - 100% visual-only async background thread, 3D clearance-checked string pulling + Catmull-Rom spline curves.
 * - Immediately shuts off & clears whenever Universal All Tracers is OFF or target is cleared.
 */
public class McQueenPathfinder {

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
		final int x, y, z;
		GatePos(int x, int y, int z) {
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

	private static final GatePos GATE_JUNGLE = new GatePos(453, 121, 456);
	private static final GatePos GATE_MITHRIL = new GatePos(572, 121, 459);
	private static final GatePos GATE_PRECURSOR = new GatePos(569, 120, 564);
	private static final GatePos GATE_GOBLIN = new GatePos(456, 121, 565);
	private static final GatePos GATE_MAGMA = new GatePos(555, 49, 575);

	private static final int MAX_EXPANSIONS = 7000;
	private static final int MAX_SEARCH_RADIUS = 112;
	private static final long RECALC_INTERVAL_MS = 850L;

	private final McQueenCrystalTracker tracker;
	private final ExecutorService executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r, "McQueen-Cave-Ribbon");
			t.setDaemon(true);
			return t;
		}
	});
	private final AtomicBoolean computing = new AtomicBoolean(false);

	private volatile List<PathStep> currentPath = Collections.emptyList();
	private volatile int generationId = 0;

	private long lastCalcMs = 0L;
	private double lastStartX = Double.NaN, lastStartY = Double.NaN, lastStartZ = Double.NaN;
	private int lastGoalX = Integer.MIN_VALUE, lastGoalY = Integer.MIN_VALUE, lastGoalZ = Integer.MIN_VALUE;

	public McQueenPathfinder(McQueenCrystalTracker tracker) {
		this.tracker = tracker;
	}

	private McQueenTracerConfig trCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints.tracer : null;
	}

	public List<PathStep> getCurrentPath() {
		return currentPath;
	}

	public void clearPath() {
		generationId++;
		currentPath = Collections.emptyList();
		lastStartX = Double.NaN;
		lastGoalX = Integer.MIN_VALUE;
	}

	public void onWorldUnload() {
		clearPath();
	}

	private GatePos selectNucleusGate(Minecraft mc) {
		if (mc == null || mc.thePlayer == null) return GATE_JUNGLE;
		double px = mc.thePlayer.posX;
		double py = mc.thePlayer.posY;
		double pz = mc.thePlayer.posZ;
		String z = tracker.getCurrentZone().toLowerCase(Locale.US);

		if (py <= 64.0 || z.contains("magma") || z.contains("khazad")) return GATE_MAGMA;
		if (px < 513.0 && pz < 513.0) return GATE_JUNGLE;
		if (px >= 513.0 && pz < 513.0) return GATE_MITHRIL;
		if (px >= 513.0 && pz >= 513.0) return GATE_PRECURSOR;
		return GATE_GOBLIN;
	}

	private static boolean isInsideNucleus(double x, double y, double z) {
		return x >= 464.0 && x <= 561.0 && z >= 464.0 && z <= 561.0 && y >= 64.0 && y <= 145.0;
	}

	public void onClientTick(Minecraft mc) {
		McQueenTracerConfig tr = trCfg();
		if (mc == null || mc.theWorld == null || mc.thePlayer == null || tr == null || !tr.allTracersEnabled) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}

		McQueenCrystalTracker.Waypoint navTarget = tracker.getCurrentNavigationTarget(mc);
		if (navTarget == null) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}

		final int tx, ty, tz;
		boolean isNucTarget = navTarget.name != null && navTarget.name.toLowerCase(Locale.US).startsWith("crystal nucleus");
		if (isNucTarget && tracker.isInCrystalHollows()) {
			if (isInsideNucleus(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ)) {
				if (!currentPath.isEmpty()) clearPath();
				return;
			}
			GatePos gate = selectNucleusGate(mc);
			tx = gate.x;
			ty = gate.y;
			tz = gate.z;
		} else {
			tx = (int) Math.round(navTarget.x);
			ty = (int) Math.round(navTarget.y);
			tz = (int) Math.round(navTarget.z);
		}

		double distToTarget = McQueenCrystalTracker.distance3D(
			mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
			tx + 0.5, ty + 0.5, tz + 0.5
		);
		if (distToTarget < 6.5) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}

		boolean targetChanged = (tx != lastGoalX || ty != lastGoalY || tz != lastGoalZ);
		if (targetChanged) {
			clearPath();
			lastGoalX = tx;
			lastGoalY = ty;
			lastGoalZ = tz;
		}

		long now = System.currentTimeMillis();
		boolean movedEnough = Double.isNaN(lastStartX)
			|| McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, lastStartX, lastStartY, lastStartZ) >= 1.8;

		if (!targetChanged && (!movedEnough || (now - lastCalcMs) < RECALC_INTERVAL_MS)) {
			return;
		}
		if (!computing.compareAndSet(false, true)) {
			return;
		}

		lastCalcMs = now;
		lastStartX = mc.thePlayer.posX;
		lastStartY = mc.thePlayer.posY;
		lastStartZ = mc.thePlayer.posZ;

		final int sx = MathHelper.floor_double(mc.thePlayer.posX);
		final int sy = MathHelper.floor_double(mc.thePlayer.posY);
		final int sz = MathHelper.floor_double(mc.thePlayer.posZ);
		final World world = mc.theWorld;
		final int myGen = generationId;
		final int minY = tracker.isInCrystalHollows() ? 30 : 4;
		final int maxY = tracker.isInCrystalHollows() ? 190 : 250;

		executor.submit(new Runnable() {
			@Override
			public void run() {
				try {
					computeOpenCavePathAsync(world, sx, sy, sz, tx, ty, tz, minY, maxY, myGen);
				} catch (Throwable ignored) {
				} finally {
					computing.set(false);
				}
			}
		});
	}

	private void computeOpenCavePathAsync(World world, int sx, int sy, int sz, int tx, int ty, int tz, int minY, int maxY, int myGen) {
		if (world == null || myGen != generationId) return;

		double dx = tx - sx;
		double dy = ty - sy;
		double dz = tz - sz;
		double fullDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
		boolean clamped = fullDist > MAX_SEARCH_RADIUS;
		int gx = clamped ? sx + (int) Math.round((dx / fullDist) * MAX_SEARCH_RADIUS) : tx;
		int gy = Math.max(minY + 2, Math.min(maxY - 2, clamped ? sy + (int) Math.round((dy / fullDist) * MAX_SEARCH_RADIUS) : ty));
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
				if (ny < minY || ny > maxY) continue;
				if (Math.abs(nx - sx) > MAX_SEARCH_RADIUS + 8 || Math.abs(nz - sz) > MAX_SEARCH_RADIUS + 8) continue;
				if (!isLoadedSafe(world, nx, ny, nz)) continue;

				if (!isOpenPassable(world, nx, ny, nz) || !isOpenPassable(world, nx, ny + 1, nz)) continue;
				if (stepY > 0 && !isOpenPassable(world, cur.x, cur.y + 2, cur.z)) continue;
				if (stepY < 0 && !isOpenPassable(world, nx, cur.y + 1, nz)) continue;

				double stepCost = (stepY != 0 ? 1.35 : 1.0);
				if (!hasFloorNearby(world, nx, ny, nz)) stepCost += 1.6;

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

		List<PathStep> pulled = stringPull3D(world, steps);
		List<PathStep> centered = centerControlPoints(world, pulled);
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
			if (!isPointClearlyOpen(world, a.dx + dx * t, a.dy + dy * t, a.dz + dz * t)) return false;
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
