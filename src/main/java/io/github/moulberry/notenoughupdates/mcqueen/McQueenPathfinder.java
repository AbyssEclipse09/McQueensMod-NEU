package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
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
 * McQueen v10 Crystal Hollows 3D Visual Pathfinder:
 * - 100% visual-only, async background thread, zero packets/automation.
 * - Full user control: never hijacked by Fairy Grottos, chat coords, or compass clicks.
 * - Nucleus-ONLY by default: aims for the actual open biome entrance gate (~Y=120, plus Magma Fields lower gate).
 * - Strictly open caves ONLY: NEVER cuts through walls or draws straight wall-piercing frontier lines!
 * - Optional "Allow Non-Nucleus Targets" toggle (default OFF) unlocks /mq path <name> and /mq path next.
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

		public PathStep(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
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

	// Real open Crystal Nucleus entrance gates (~Y=120 per quadrant + Magma Fields lower gate)
	private static final GatePos GATE_JUNGLE = new GatePos("Nucleus Gate (Jungle)", 453, 121, 456);
	private static final GatePos GATE_MITHRIL = new GatePos("Nucleus Gate (Mithril)", 572, 121, 459);
	private static final GatePos GATE_PRECURSOR = new GatePos("Nucleus Gate (Precursor)", 569, 120, 564);
	private static final GatePos GATE_GOBLIN = new GatePos("Nucleus Gate (Goblin)", 456, 121, 565);
	private static final GatePos GATE_MAGMA = new GatePos("Nucleus Gate (Magma)", 555, 49, 575);

	private static final int MAX_EXPANSIONS = 7500;
	private static final int MAX_SEARCH_RADIUS = 112;
	private static final long RECALC_INTERVAL_MS = 1200L;

	private final McQueenCrystalTracker tracker;
	private final ExecutorService executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r, "McQueen-CH-Pathfinder-v10");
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

	private McQueenHollowsConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows : null;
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
		McQueenHollowsConfig c = cfg();
		if (c != null) c.pathfinderEnabled = true;
		mode = PathMode.NUCLEUS_GATE;
		customBeaconName = "";
		forceRecalculate();
		if (notify) {
			Minecraft mc = Minecraft.getMinecraft();
			GatePos g = selectNucleusGate(mc);
			activeTargetLabel = g.label;
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Pathing through open caves to "
				+ EnumChatFormatting.WHITE + g.label + EnumChatFormatting.GRAY + " (" + g.x + ", " + g.y + ", " + g.z + ")");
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
		McQueenHollowsConfig c = cfg();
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
		McQueenHollowsConfig c = cfg();
		if (c == null) return;
		String q = (query == null) ? "" : query.trim().toLowerCase(Locale.US);
		if (q.equals("cn") || q.equals("nucleus") || q.equals("crystal nucleus") || q.equals("gate")) {
			startNucleusPath(true);
			return;
		}
		if (!c.pathfinderAllowOtherTargets) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Pathfinder is locked to Crystal Nucleus Gate only! "
				+ EnumChatFormatting.GRAY + "Run " + EnumChatFormatting.AQUA + "/mq path other" + EnumChatFormatting.GRAY + " to allow other targets.");
			return;
		}
		McQueenCrystalTracker.Waypoint wp = tracker.findActiveWaypointMatching(q);
		if (wp == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No active beacon matched '" + query + "'.");
			return;
		}
		c.pathfinderEnabled = true;
		mode = PathMode.CUSTOM_BEACON;
		customBeaconName = wp.name;
		customTargetX = (int) Math.round(wp.x);
		customTargetY = (int) Math.round(wp.y);
		customTargetZ = (int) Math.round(wp.z);
		activeTargetLabel = wp.name;
		forceRecalculate();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Pathing through open caves to "
			+ EnumChatFormatting.GREEN + wp.name + EnumChatFormatting.GRAY + " (" + customTargetX + ", " + customTargetY + ", " + customTargetZ + ")");
	}

	public void cycleTarget() {
		McQueenHollowsConfig c = cfg();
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
			targetBeaconByName(wp.name);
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
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled || !c.pathfinderEnabled || !tracker.isInCrystalHollows()) {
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

		// If Non-Nucleus targets got turned OFF while pathing a custom beacon, respect lock immediately
		if (mode == PathMode.CUSTOM_BEACON && !c.pathfinderAllowOtherTargets) {
			mode = PathMode.NUCLEUS_GATE;
		}

		final int tx, ty, tz;
		if (mode == PathMode.NUCLEUS_GATE) {
			if (isInsideNucleus(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ)) {
				if (!currentPath.isEmpty()) clearPath();
				activeTargetLabel = "Inside Crystal Nucleus";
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

		double distToTarget = McQueenCrystalTracker.distance3D(
			mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
			tx + 0.5, ty + 0.5, tz + 0.5
		);
		if (distToTarget < 6.0) {
			clearPath();
			return;
		}

		long now = System.currentTimeMillis();
		boolean movedEnough = Double.isNaN(lastStartX)
			|| McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, lastStartX, lastStartY, lastStartZ) >= 2.2;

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

		// Clamp local A* goal toward target within loaded search radius (purely for heuristic steering)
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

		// Strictly 6-way + safe horizontal step-up/down (no corner-clipping diagonals!)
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

				// STRICT OPEN CAVE CHECK: BOTH foot and head blocks MUST be open air / non-solid (NEVER through walls!)
				if (!isOpenPassable(world, nx, ny, nz) || !isOpenPassable(world, nx, ny + 1, nz)) {
					continue;
				}
				// Step-up clearance: block above current head must also be clear so line never clips ledges!
				if (stepY > 0 && !isOpenPassable(world, cur.x, cur.y + 2, cur.z)) {
					continue;
				}
				// Step-down clearance: block at (nx, cur.y + 1, nz) must be clear so line never cuts through floor corners!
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

		List<PathStep> compact = simplifyCollinear(steps);
		if (myGen == generationId) {
			currentPath = compact;
		}
	}

	private static List<PathStep> simplifyCollinear(List<PathStep> in) {
		if (in.size() <= 3) return in;
		List<PathStep> out = new ArrayList<PathStep>();
		out.add(in.get(0));
		for (int i = 1; i < in.size() - 1; i++) {
			PathStep prev = out.get(out.size() - 1);
			PathStep cur = in.get(i);
			PathStep next = in.get(i + 1);
			int dx1 = cur.x - prev.x, dy1 = cur.y - prev.y, dz1 = cur.z - prev.z;
			int dx2 = next.x - cur.x, dy2 = next.y - cur.y, dz2 = next.z - cur.z;
			if (dx1 != dx2 || dy1 != dy2 || dz1 != dz2) {
				out.add(cur);
			}
		}
		out.add(in.get(in.size() - 1));
		return out;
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
