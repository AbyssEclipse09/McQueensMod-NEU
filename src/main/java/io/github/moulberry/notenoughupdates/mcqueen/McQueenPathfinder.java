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
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;

public class McQueenPathfinder {

	public static class PathStep {
		public final int x;
		public final int y;
		public final int z;
		public final boolean digThrough;

		public PathStep(int x, int y, int z, boolean digThrough) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.digThrough = digThrough;
		}
	}

	private static class AStarNode {
		final int x, y, z;
		final long key;
		final boolean dig;
		double g;
		double f;
		AStarNode parent;

		AStarNode(int x, int y, int z, long key, boolean dig, double g, double f, AStarNode parent) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.key = key;
			this.dig = dig;
			this.g = g;
			this.f = f;
			this.parent = parent;
		}
	}

	private static final int MAX_EXPANSIONS = 3200;
	private static final int MAX_SEARCH_RADIUS = 96;
	private static final long RECALC_INTERVAL_MS = 1500L;

	private final McQueenCrystalTracker tracker;
	private final ExecutorService executor = Executors.newSingleThreadExecutor(new ThreadFactory() {
		@Override
		public Thread newThread(Runnable r) {
			Thread t = new Thread(r, "McQueen-CH-Pathfinder");
			t.setDaemon(true);
			return t;
		}
	});
	private final AtomicBoolean computing = new AtomicBoolean(false);

	private volatile List<PathStep> currentPath = Collections.emptyList();
	private volatile McQueenCrystalTracker.Waypoint currentTarget = null;
	private volatile boolean frontierPartial = false;
	private volatile int generationId = 0;

	private long lastCalcMs = 0L;
	private double lastStartX = Double.NaN, lastStartY = Double.NaN, lastStartZ = Double.NaN;
	private boolean forceNext = false;

	public McQueenPathfinder(McQueenCrystalTracker tracker) {
		this.tracker = tracker;
	}

	private McQueenHollowsConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows : null;
	}

	public List<PathStep> getCurrentPath() { return currentPath; }
	public McQueenCrystalTracker.Waypoint getCurrentTarget() { return currentTarget; }
	public boolean isFrontierPartial() { return frontierPartial; }

	public void forceRecalculate() {
		forceNext = true;
		lastCalcMs = 0L;
	}

	public void clearPath() {
		generationId++;
		currentPath = Collections.emptyList();
		currentTarget = null;
		frontierPartial = false;
		lastStartX = Double.NaN;
	}

	public void toggleEnabled() {
		McQueenHollowsConfig c = cfg();
		if (c == null) return;
		c.pathfinderEnabled = !c.pathfinderEnabled;
		if (!c.pathfinderEnabled) {
			clearPath();
		} else {
			forceRecalculate();
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("CH Visual 3D Pathfinder: "
			+ (c.pathfinderEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	}

	public void onWorldUnload() {
		clearPath();
	}

	public void onClientTick(Minecraft mc) {
		McQueenHollowsConfig c = cfg();
		if (c == null || !c.enabled || !c.pathfinderEnabled || !tracker.isInCrystalHollows()) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;

		McQueenCrystalTracker.Waypoint target = c.pathfinderAutoTarget
			? tracker.pickPathfinderTarget(mc)
			: currentTarget;

		if (target == null) {
			if (!currentPath.isEmpty()) clearPath();
			return;
		}

		double distToTarget = McQueenCrystalTracker.distance3D(
			mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ,
			target.x + 0.5, target.y + 0.5, target.z + 0.5
		);
		if (distToTarget < 6.0) {
			clearPath();
			return;
		}

		long now = System.currentTimeMillis();
		boolean movedEnough = Double.isNaN(lastStartX)
			|| McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, lastStartX, lastStartY, lastStartZ) >= 2.5;
		boolean targetChanged = (target != currentTarget);

		if (!forceNext && !targetChanged && (!movedEnough || (now - lastCalcMs) < RECALC_INTERVAL_MS)) {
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
		currentTarget = target;

		final int sx = MathHelper.floor_double(mc.thePlayer.posX);
		final int sy = MathHelper.floor_double(mc.thePlayer.posY);
		final int sz = MathHelper.floor_double(mc.thePlayer.posZ);
		final int tx = (int) Math.round(target.x);
		final int ty = (int) Math.round(target.y);
		final int tz = (int) Math.round(target.z);
		final boolean allowDig = c.pathfinderAllowDig;
		final World world = mc.theWorld;
		final int myGen = generationId;

		executor.submit(new Runnable() {
			@Override
			public void run() {
				try {
					computeAsync(world, sx, sy, sz, tx, ty, tz, allowDig, myGen);
				} catch (Throwable ignored) {
				} finally {
					computing.set(false);
				}
			}
		});
	}

	private void computeAsync(World world, int sx, int sy, int sz, int tx, int ty, int tz, boolean allowDig, int myGen) {
		if (world == null || myGen != generationId) return;

		double dx = tx - sx;
		double dy = ty - sy;
		double dz = tz - sz;
		double fullDist = Math.sqrt(dx * dx + dy * dy + dz * dz);
		boolean clamped = fullDist > MAX_SEARCH_RADIUS;
		int gx = clamped ? sx + (int) Math.round((dx / fullDist) * MAX_SEARCH_RADIUS) : tx;
		int gy = Math.max(32, Math.min(188, clamped ? sy + (int) Math.round((dy / fullDist) * MAX_SEARCH_RADIUS) : ty));
		int gz = clamped ? sz + (int) Math.round((dz / fullDist) * MAX_SEARCH_RADIUS) : tz;

		PriorityQueue<AStarNode> open = new PriorityQueue<AStarNode>(256, new Comparator<AStarNode>() {
			@Override
			public int compare(AStarNode a, AStarNode b) {
				return Double.compare(a.f, b.f);
			}
		});
		Map<Long, Double> bestG = new HashMap<Long, Double>(1024);

		long startKey = pack(sx, sy, sz);
		double startH = heuristic(sx, sy, sz, gx, gy, gz);
		AStarNode startNode = new AStarNode(sx, sy, sz, startKey, false, 0.0, startH, null);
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
				int nx = cur.x + dirs[i][0];
				int ny = cur.y + dirs[i][1];
				int nz = cur.z + dirs[i][2];
				if (ny < 30 || ny > 190) continue;
				if (Math.abs(nx - sx) > MAX_SEARCH_RADIUS + 8 || Math.abs(nz - sz) > MAX_SEARCH_RADIUS + 8) continue;

				if (!isLoadedSafe(world, nx, ny, nz)) continue;

				int footCost = blockTraversalCost(world, nx, ny, nz, allowDig);
				if (footCost < 0) continue;
				int headCost = blockTraversalCost(world, nx, ny + 1, nz, allowDig);
				if (headCost < 0) continue;

				boolean needsDig = (footCost > 1) || (headCost > 1);
				double stepCost = (dirs[i][1] != 0 ? 1.35 : 1.0) + (needsDig ? (footCost + headCost) * 3.5 : 0.0);

				if (!needsDig && !hasFloorNearby(world, nx, ny, nz)) {
					stepCost += 1.4;
				}

				long nKey = pack(nx, ny, nz);
				double ng = cur.g + stepCost;
				Double prevG = bestG.get(nKey);
				if (prevG == null || ng < prevG) {
					bestG.put(nKey, ng);
					double nf = ng + heuristic(nx, ny, nz, gx, gy, gz) * 1.25;
					open.add(new AStarNode(nx, ny, nz, nKey, needsDig, ng, nf, cur));
				}
			}
		}

		AStarNode endNode = (reached != null) ? reached : bestProgress;
		List<PathStep> steps = new ArrayList<PathStep>();
		AStarNode p = endNode;
		while (p != null) {
			steps.add(new PathStep(p.x, p.y, p.z, p.dig));
			p = p.parent;
		}
		Collections.reverse(steps);

		List<PathStep> compact = simplifyPath(steps);

		if (myGen == generationId) {
			currentPath = compact;
			frontierPartial = clamped || (reached == null);
		}
	}

	private static List<PathStep> simplifyPath(List<PathStep> in) {
		if (in.size() <= 3) return in;
		List<PathStep> out = new ArrayList<PathStep>();
		out.add(in.get(0));
		for (int i = 1; i < in.size() - 1; i++) {
			PathStep prev = out.get(out.size() - 1);
			PathStep cur = in.get(i);
			PathStep next = in.get(i + 1);
			if (cur.digThrough != prev.digThrough || cur.digThrough != next.digThrough) {
				out.add(cur);
				continue;
			}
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

	private static int blockTraversalCost(World world, int x, int y, int z, boolean allowDig) {
		try {
			Block b = world.getBlockState(new BlockPos(x, y, z)).getBlock();
			if (b == null || b == Blocks.air) return 1;
			Material m = b.getMaterial();
			if (m == Material.lava || b == Blocks.lava || b == Blocks.flowing_lava || b == Blocks.fire) return -1;
			if (!m.blocksMovement()) return 1;
			if (!allowDig) return -1;
			if (b == Blocks.bedrock || b == Blocks.barrier) return -1;
			if (b == Blocks.stone || b == Blocks.cobblestone || b == Blocks.dirt || b == Blocks.gravel
				|| b == Blocks.coal_ore || b == Blocks.iron_ore || b == Blocks.gold_ore || b == Blocks.redstone_ore
				|| b == Blocks.lapis_ore || b == Blocks.diamond_ore || b == Blocks.emerald_ore) {
				return 2;
			}
			return -1;
		} catch (Throwable t) {
			return -1;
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
