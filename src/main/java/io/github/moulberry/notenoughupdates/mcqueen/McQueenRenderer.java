package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.List;
import java.util.Locale;

public class McQueenRenderer {

	private final McQueenCrystalTracker tracker;
	private final McQueenPathfinder pathfinder;
	private final McQueenRoutes routes;
	private final McQueenGardenUtil garden;
	private final McQueenQolUtil qol;
	private final McQueenExtrasUtil extras;

	public McQueenRenderer(
		McQueenCrystalTracker tracker,
		McQueenPathfinder pathfinder,
		McQueenRoutes routes,
		McQueenGardenUtil garden,
		McQueenQolUtil qol,
		McQueenExtrasUtil extras
	) {
		this.tracker = tracker;
		this.pathfinder = pathfinder;
		this.routes = routes;
		this.garden = garden;
		this.qol = qol;
		this.extras = extras;
	}

	private McQueenHollowsConfig hCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenHollows; }
	private McQueenRoutesConfig rCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenRoutes; }
	private McQueenHudConfig hudCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenHud; }
	private McQueenQolConfig qCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenQol; }

	@SubscribeEvent
	public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
		if (event.target == null || event.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || event.player == null) return;
		BlockPos pos = event.target.getBlockPos();
		if (pos == null) return;

		Block block = mc.theWorld.getBlockState(pos).getBlock();
		if (block == null || block.getMaterial() == Material.air) return;

		double camX = event.player.lastTickPosX + (event.player.posX - event.player.lastTickPosX) * event.partialTicks;
		double camY = event.player.lastTickPosY + (event.player.posY - event.player.lastTickPosY) * event.partialTicks;
		double camZ = event.player.lastTickPosZ + (event.player.posZ - event.player.lastTickPosZ) * event.partialTicks;

		McQueenHollowsConfig c = hCfg();
		if (c != null && c.enabled && c.fullBlockGemstonePanes && tracker.isInCrystalHollows() && (block instanceof BlockStainedGlassPane)) {
			event.setCanceled(true);
			drawBoxOutline(
				(pos.getX() - 0.002) - camX,
				(pos.getY() - 0.002) - camY,
				(pos.getZ() - 0.002) - camZ,
				1.004, 0.25F, 0.95F, 1.0F, 0.90F, 2.0F, true
			);
			return;
		}

		McQueenQolConfig q = qCfg();
		if (q != null && q.customBlockOutlineEnabled) {
			event.setCanceled(true);
			block.setBlockBoundsBasedOnState(mc.theWorld, pos);
			AxisAlignedBB bb = block.getSelectedBoundingBox(mc.theWorld, pos);
			if (bb != null) {
				float[] rgb = getOutlineColor(q.blockOutlineColorIndex);
				drawAabbOutline(
					bb.minX - 0.002 - camX, bb.minY - 0.002 - camY, bb.minZ - 0.002 - camZ,
					bb.maxX + 0.002 - camX, bb.maxY + 0.002 - camY, bb.maxZ + 0.002 - camZ,
					rgb[0], rgb[1], rgb[2], 0.90F, Math.max(1.0F, q.blockOutlineThickness), true
				);
			}
		}
	}

	@SubscribeEvent
	public void onRenderWorldLast(RenderWorldLastEvent event) {
		McQueenHollowsConfig c = hCfg();
		if (c == null || !c.enabled) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null) return;
		Entity view = mc.getRenderViewEntity();
		if (view == null) return;

		float pt = event.partialTicks;
		double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
		double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
		double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

		List<McQueenCrystalTracker.Waypoint> active = tracker.getActiveWaypoints();
		McQueenCrystalTracker.Waypoint tracerTarget = null;
		double bestTracerDist = Double.MAX_VALUE;

		for (int i = 0; i < active.size(); i++) {
			McQueenCrystalTracker.Waypoint wp = active.get(i);
			double wx = wp.x + 0.5, wy = wp.y + 0.5, wz = wp.z + 0.5;
			double dist = McQueenCrystalTracker.distance3D(camX, camY, camZ, wx, wy, wz);
			float[] rgb = getWaypointColor(c, wp.name);

			if (!(c.hideNearEnabled && dist < 8.0)) {
				float radius = c.slimBeam ? 0.14F : 0.28F;
				drawBeam(wx - camX, 0.0 - camY, wz - camZ, 256.0, radius, rgb[0], rgb[1], rgb[2], 0.34F);
				drawBoxOutline(wp.x - camX, wp.y - camY, wp.z - camZ, 1.0, rgb[0], rgb[1], rgb[2], 0.85F, 2.0F, false);
			}

			if (!(c.hideNearEnabled && dist < 4.0)) {
				String line2 = c.showCoords
					? ((int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z) + " (" + (int) Math.round(dist) + "m)")
					: ((int) Math.round(dist) + "m");
				drawCleanFloatingLabel(mc, wp.name, line2, wx - camX, (wp.y + 2.2) - camY, wz - camZ, dist, rgbToInt(rgb[0], rgb[1], rgb[2]));
			}

			if (c.tracerEnabled && dist > 6.0) {
				double score = "Crystal Nucleus".equalsIgnoreCase(wp.name) ? (dist + 10000.0) : dist;
				if (score < bestTracerDist) {
					bestTracerDist = score;
					tracerTarget = wp;
				}
			}
		}

		if (c.tracerEnabled && tracerTarget != null) {
			float[] rgb = getWaypointColor(c, tracerTarget.name);
			Vec3 look = view.getLook(pt);
			drawSingleLine(look.xCoord * 1.5, view.getEyeHeight() + look.yCoord * 1.5, look.zCoord * 1.5,
				(tracerTarget.x + 0.5) - camX, (tracerTarget.y + 1.0) - camY, (tracerTarget.z + 0.5) - camZ,
				rgb[0], rgb[1], rgb[2], 0.72F, 1.6F);
		}

		// Strictly Open-Cave 3D Pathfinder (Depth-Tested by default, ZERO wall-piercing frontier line!)
		if (c.pathfinderEnabled && tracker.isInCrystalHollows() && pathfinder != null && pathfinder.isActive()) {
			renderVisualPathfinder(c.pathfinderDepthTest, camX, camY, camZ);
		}

		BlockPos treasure = tracker.getSolvedTreasurePos();
		if (treasure != null) {
			double tx = treasure.getX() + 0.5, ty = treasure.getY() + 0.5, tz = treasure.getZ() + 0.5;
			double dist = McQueenCrystalTracker.distance3D(camX, camY, camZ, tx, ty, tz);
			drawBeam(tx - camX, treasure.getY() - camY, tz - camZ, 24.0, 0.12F, 1.0F, 0.85F, 0.1F, 0.42F);
			drawFilledBox(treasure.getX() - camX, treasure.getY() - camY, treasure.getZ() - camZ, 1.0, 1.0F, 0.85F, 0.1F, 0.25F, false);
			drawBoxOutline(treasure.getX() - camX, treasure.getY() - camY, treasure.getZ() - camZ, 1.0, 1.0F, 0.92F, 0.2F, 0.95F, 2.5F, false);
			drawCleanFloatingLabel(mc, "Treasure!", (int) Math.round(dist) + "m", tx - camX, (treasure.getY() + 1.6) - camY, tz - camZ, dist, 0xFFFFD700);
		}

		List<BlockPos> chests = tracker.getHighlightedChests();
		for (int i = 0; i < chests.size(); i++) {
			BlockPos cp = chests.get(i);
			drawFilledBox(cp.getX() - camX, cp.getY() - camY, cp.getZ() - camZ, 1.0, 1.0F, 0.78F, 0.12F, 0.22F, true);
			drawBoxOutline(cp.getX() - camX, cp.getY() - camY, cp.getZ() - camZ, 1.0, 1.0F, 0.88F, 0.20F, 0.95F, 2.4F, true);
		}

		if (routes.isRecording()) {
			renderRecordingPath(mc, routes.getRecordingRoute(), camX, camY, camZ);
		}

		McQueenRoutesConfig rc = rCfg();
		if (rc != null && rc.routesRenderEnabled) {
			McQueenRoutes.SavedRoute activeRoute = routes.getActiveRoute();
			if (activeRoute != null && !activeRoute.nodes.isEmpty()) {
				boolean allow = (activeRoute.scope == McQueenRoutes.RouteScope.SKYBLOCK)
					|| (activeRoute.scope == McQueenRoutes.RouteScope.GARDEN)
					|| tracker.isInCrystalHollows();
				if (allow) {
					renderLoadedRoute(mc, c, rc, activeRoute, routes.getActiveNodeIndex(), routes.isActiveReversed(), camX, camY, camZ);
				}
			}
		}
	}

	private void renderVisualPathfinder(boolean depthTest, double camX, double camY, double camZ) {
		List<McQueenPathfinder.PathStep> steps = pathfinder.getCurrentPath();
		if (steps == null || steps.size() < 2) return;

		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		if (depthTest) {
			GlStateManager.enableDepth();
		} else {
			GlStateManager.disableDepth();
		}
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GL11.glLineWidth(2.8F);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

		for (int i = 0; i < steps.size() - 1; i++) {
			McQueenPathfinder.PathStep a = steps.get(i);
			McQueenPathfinder.PathStep b = steps.get(i + 1);
			addLine(wr,
				(a.x + 0.5) - camX, (a.y + 0.45) - camY, (a.z + 0.5) - camZ,
				(b.x + 0.5) - camX, (b.y + 0.45) - camY, (b.z + 0.5) - camZ,
				0.12F, 0.94F, 1.00F, 0.90F);
		}
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	@SubscribeEvent
	public void onRenderHud(RenderGameOverlayEvent.Text event) {
		McQueenHollowsConfig hc = hCfg();
		McQueenHudConfig hud = hudCfg();
		McQueenQolConfig qc = qCfg();
		if (hc == null || hud == null || !hc.enabled) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;

		boolean inCH = tracker.isInCrystalHollows();
		boolean inGarden = garden != null && garden.isInGarden();
		int x = hud.checklistX;
		int y = hud.checklistY;

		if (inCH) {
			if (hud.timerHudEnabled) {
				double left = tracker.getCooldownSecondsLeft();
				String txt = (left > 0.05)
					? (EnumChatFormatting.AQUA + "Compass: " + (left <= 5.0 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED) + String.format(Locale.US, "%.1fs", left))
					: (EnumChatFormatting.AQUA + "Compass: " + EnumChatFormatting.GREEN + "Ready!");
				fr.drawStringWithShadow(txt, hud.hudX, hud.hudY, 0xFFFFFF);
			}

			if (hud.lobbyDayEnabled) {
				int day = tracker.getLobbyDay();
				EnumChatFormatting dc = day < 10 ? EnumChatFormatting.GREEN : (day < 15 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
				String lob = tracker.getLobbyId();
				String lobTag = (lob != null && !lob.isEmpty()) ? (EnumChatFormatting.GRAY + "[" + lob + "] ") : "";
				String resetTag = tracker.getLobbyResetTag();
				String tpsTag = hud.showServerTps ? tracker.getTpsFormattedTag() : "";
				fr.drawStringWithShadow(lobTag + EnumChatFormatting.WHITE + "Day " + dc + day + resetTag + tpsTag, x, y, 0xFFFFFF);
				y += 10;
			}

			if (hud.nucleusRunHudEnabled && extras != null) {
				fr.drawStringWithShadow(extras.getNucleusTimerHudLine(), x, y, 0xFFFFFF);
				y += 10;
			}

			if (hud.checklistHudEnabled) {
				int done = countDoneCrystals();
				String line = EnumChatFormatting.GOLD + "Crystals (" + done + "/5): "
					+ colorCrystal("Jade", tracker.getJade()) + " "
					+ colorCrystal("Sapp", tracker.getSapphire()) + " "
					+ colorCrystal("Topz", tracker.getTopaz()) + " "
					+ colorCrystal("Amet", tracker.getAmethyst()) + " "
					+ colorCrystal("Ambr", tracker.getAmber());
				fr.drawStringWithShadow(line, x, y, 0xFFFFFF);
				y += 10;

				if (tracker.isInPrecursorRemnants()) {
					List<String> miss = tracker.getMissingAutomatonNames();
					if (miss.isEmpty()) {
						fr.drawStringWithShadow(EnumChatFormatting.GREEN + "Automaton: 6/6 Ready!", x, y, 0xFFFFFF);
					} else {
						StringBuilder sb = new StringBuilder();
						for (int i = 0; i < miss.size(); i++) {
							if (i > 0) sb.append(", ");
							sb.append(shortPart(miss.get(i)));
						}
						fr.drawStringWithShadow(EnumChatFormatting.AQUA + "Need (" + (6 - miss.size()) + "/6): " + EnumChatFormatting.RED + sb.toString(), x, y, 0xFFFFFF);
					}
					y += 10;
				}

				if (tracker.getCurrentZone().toLowerCase(Locale.US).contains("jungle")
					&& !tracker.isCrystalDone(tracker.getAmethyst())) {
					int k = tracker.getJungleKeyCount();
					fr.drawStringWithShadow(EnumChatFormatting.DARK_GREEN + "Jungle Keys: " + (k > 0 ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + k, x, y, 0xFFFFFF);
					y += 10;
				}
			}

			if (pathfinder != null && pathfinder.isActive() && !pathfinder.getActiveTargetLabel().isEmpty()) {
				fr.drawStringWithShadow(EnumChatFormatting.AQUA + "Path: " + EnumChatFormatting.WHITE + pathfinder.getActiveTargetLabel(), x, y, 0xFFFFFF);
				y += 10;
			}

			if (hud.miningTicksHudEnabled && extras != null) {
				String tickLine = extras.getCompactMiningTickHudLine();
				if (!tickLine.isEmpty()) {
					fr.drawStringWithShadow(tickLine, x, y, 0xFFFFFF);
					y += 10;
				}
			}

			if (hud.powderHudEnabled && garden != null && (garden.getPowderChestsOpened() > 0 || garden.getTotalMithrilPowder() > 0 || garden.getTotalGemstonePowder() > 0)) {
				String powLine = EnumChatFormatting.GOLD + "Chests: " + EnumChatFormatting.WHITE + garden.getPowderChestsOpened()
					+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.DARK_GREEN + formatCompact(garden.getMithrilPowderPerHour()) + "/h"
					+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.LIGHT_PURPLE + formatCompact(garden.getGemstonePowderPerHour()) + "/h";
				fr.drawStringWithShadow(powLine, x, y, 0xFFFFFF);
				y += 10;
			}
			y += 2;
		} else {
			x = hud.checklistX;
			y = hud.checklistY;
			if (hud.showServerTps && NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard()) {
				String tps = tracker.getTpsFormattedTag();
				if (!tps.isEmpty()) {
					fr.drawStringWithShadow(EnumChatFormatting.GRAY + "Server" + tps, x, y, 0xFFFFFF);
					y += 10;
				}
			}
		}

		if (hud.miningAbilityHudEnabled && garden != null) {
			String ab = garden.getMiningAbilityStatusText();
			if (!ab.isEmpty()) {
				fr.drawStringWithShadow(ab, x, y, 0xFFFFFF);
				y += 10;
			}
			String fuel = garden.getDrillFuelText();
			if (!fuel.isEmpty()) {
				fr.drawStringWithShadow(fuel, x, y, 0xFFFFFF);
				y += 10;
			}
		}

		if (hud.angleHudEnabled && inGarden) {
			float curY = McQueenGardenUtil.normalizeYaw(mc.thePlayer.rotationYaw);
			float curP = McQueenGardenUtil.clampPitch(mc.thePlayer.rotationPitch);
			String saverBadge = (garden != null && garden.isBatterySaverActive()) ? (EnumChatFormatting.GREEN + " [20FPS]") : "";
			fr.drawStringWithShadow(EnumChatFormatting.AQUA + String.format(Locale.US, "Yaw: %.1f  Pitch: %.1f", curY, curP) + saverBadge, x, y, 0xFFFFFF);
			y += 10;
		}

		if (inGarden && hud.farmingHudEnabled && garden != null && garden.getCropsBroken() > 0) {
			String rateLine = EnumChatFormatting.GREEN + String.format(Locale.US, "%.1f blk/s", garden.getCropsPerSecond())
				+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.YELLOW + formatCompact(garden.getCropsPerHour()) + " crops/h"
				+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GOLD + formatCompact(garden.getEstimatedCoinsPerHour()) + "/h";
			fr.drawStringWithShadow(rateLine, x, y, 0xFFFFFF);
			y += 10;
		}

		if (routes.isRecording()) {
			McQueenRoutes.SavedRoute rec = routes.getRecordingRoute();
			String st = routes.isPaused() ? (EnumChatFormatting.YELLOW + "PAUSED") : (EnumChatFormatting.RED + "REC");
			String sc = scopeHudTag(rec.scope);
			fr.drawStringWithShadow(st + " " + sc + " " + EnumChatFormatting.AQUA + rec.name + EnumChatFormatting.GRAY + " (" + rec.nodes.size() + " pts)", x, y, 0xFFFFFF);
			y += 10;
		}

		McQueenRoutesConfig rc = rCfg();
		if (rc != null && rc.routesRenderEnabled && routes.getActiveRoute() != null) {
			McQueenRoutes.SavedRoute act = routes.getActiveRoute();
			boolean allow = (act.scope == McQueenRoutes.RouteScope.SKYBLOCK)
				|| (act.scope == McQueenRoutes.RouteScope.GARDEN)
				|| inCH;
			if (allow && !act.nodes.isEmpty()) {
				int idx = routes.getActiveNodeIndex();
				String sc = scopeHudTag(act.scope);
				String dir = routes.isActiveReversed() ? (EnumChatFormatting.YELLOW + " <") : "";
				fr.drawStringWithShadow(EnumChatFormatting.GOLD + "Route " + sc + " " + EnumChatFormatting.AQUA + act.name
					+ EnumChatFormatting.GRAY + " (" + (idx + 1) + "/" + act.nodes.size() + ")" + dir, x, y, 0xFFFFFF);
			}
		}

		// Craft & Upgrade Goal Tracker HUD (independent draggable position)
		if (hud.goalHudEnabled && extras != null && extras.getActiveGoal() != null) {
			McQueenExtrasUtil.CraftGoal goal = extras.getActiveGoal();
			int gx = hud.goalHudX;
			int gy = hud.goalHudY;
			fr.drawStringWithShadow(EnumChatFormatting.GOLD + "Goal: " + EnumChatFormatting.AQUA + trimHud(goal.title, 22), gx, gy, 0xFFFFFF);
			gy += 10;
			for (McQueenExtrasUtil.GoalItem gi : goal.items) {
				boolean done = gi.currentQty >= gi.targetQty;
				EnumChatFormatting col = done ? EnumChatFormatting.GREEN : EnumChatFormatting.YELLOW;
				fr.drawStringWithShadow(EnumChatFormatting.GRAY + "- " + EnumChatFormatting.WHITE + trimHud(gi.name, 18)
					+ ": " + col + gi.currentQty + "/" + gi.targetQty, gx, gy, 0xFFFFFF);
				gy += 10;
			}
		}

		// Item & Powder Pickup Log HUD (independent draggable position)
		if (qc != null && qc.pickupLogEnabled && qol != null) {
			List<McQueenQolUtil.PickupEntry> log = qol.getActivePickupLog();
			if (!log.isEmpty()) {
				int px = hud.pickupHudX;
				int py = hud.pickupHudY;
				for (int i = 0; i < log.size(); i++) {
					fr.drawStringWithShadow(log.get(i).text, px, py, 0xFFFFFF);
					py += 10;
				}
			}
		}

		// Center Screen Alert Banners (Garden Alerts -> CH Rare Mob/Grotto/Reset -> Keyword Pings)
		String banner = "";
		if (garden != null) {
			banner = garden.getActiveGardenAlert();
		}
		if ((banner == null || banner.isEmpty()) && inCH) {
			banner = tracker.getActiveAlertText();
		}
		if ((banner == null || banner.isEmpty()) && extras != null) {
			banner = extras.getActivePingBanner();
		}
		if (banner != null && !banner.isEmpty()) {
			ScaledResolution sr = event.resolution;
			float scale = 1.55F;
			GlStateManager.pushMatrix();
			GlStateManager.scale(scale, scale, 1.0F);
			int w = fr.getStringWidth(banner);
			fr.drawStringWithShadow(banner, (sr.getScaledWidth() / (2.0F * scale)) - (w / 2.0F), (sr.getScaledHeight() * 0.22F) / scale, 0xFFFFFF);
			GlStateManager.popMatrix();
		}
	}

	private static String trimHud(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
	}

	private static String scopeHudTag(McQueenRoutes.RouteScope scope) {
		if (scope == McQueenRoutes.RouteScope.GARDEN) return EnumChatFormatting.GREEN + "[GDN]";
		if (scope == McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS) return EnumChatFormatting.LIGHT_PURPLE + "[CH]";
		return EnumChatFormatting.AQUA + "[SB]";
	}

	private static String formatCompact(long n) {
		if (n >= 1_000_000L) return String.format(Locale.US, "%.2fM", n / 1_000_000.0);
		if (n >= 1_000L) return String.format(Locale.US, "%.1fk", n / 1_000.0);
		return String.valueOf(n);
	}

	private void renderRecordingPath(Minecraft mc, McQueenRoutes.SavedRoute rec, double camX, double camY, double camZ) {
		if (rec == null || rec.nodes.isEmpty()) return;
		drawPathLineBatch(rec.nodes, false, camX, camY, camZ, 1.0F, 0.30F, 0.22F, 0.85F, 2.2F, true, mc.thePlayer.posX, mc.thePlayer.posY + 0.4, mc.thePlayer.posZ);
		int stopNum = 0;
		for (int i = 0; i < rec.nodes.size(); i++) {
			McQueenRoutes.PathNode n = rec.nodes.get(i);
			if (n.stopPoint) {
				stopNum++;
				double dist = McQueenCrystalTracker.distance3D(camX, camY, camZ, n.x, n.y, n.z);
				if (dist <= 90.0) {
					drawBoxOutline((n.x - 0.35) - camX, n.y - camY, (n.z - 0.35) - camZ, 0.7, 1.0F, 0.45F, 0.15F, 0.90F, 2.0F, false);
					if (dist <= 45.0) {
						drawCleanFloatingLabel(mc, "REC #" + stopNum, (int) Math.round(dist) + "m", n.x - camX, (n.y + 1.4) - camY, n.z - camZ, dist, 0xFFFF6644);
					}
				}
			}
		}
	}

	private void renderLoadedRoute(Minecraft mc, McQueenHollowsConfig hc, McQueenRoutesConfig rc, McQueenRoutes.SavedRoute route, int activeIdx, boolean reversed, double camX, double camY, double camZ) {
		List<McQueenRoutes.PathNode> nodes = route.nodes;
		int size = nodes.size();
		if (size == 0) return;

		int nextIdx = activeIdx;
		if (size > 1) {
			nextIdx = reversed
				? ((activeIdx > 0) ? (activeIdx - 1) : (route.loop ? size - 1 : 0))
				: ((activeIdx + 1 < size) ? (activeIdx + 1) : (route.loop ? 0 : size - 1));
		}

		if (rc.routeShowLines && size > 1) {
			float lr, lg, lb;
			if (route.scope == McQueenRoutes.RouteScope.GARDEN) {
				lr = 0.18F; lg = 0.95F; lb = 0.32F;
			} else if (route.scope == McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS) {
				lr = 0.85F; lg = 0.40F; lb = 1.00F;
			} else {
				lr = 0.20F; lg = 0.92F; lb = 0.82F;
			}
			drawPathLineBatch(nodes, route.loop, camX, camY, camZ, lr, lg, lb, 0.72F, 2.0F, false, 0, 0, 0);
		}

		for (int i = 0; i < size; i++) {
			McQueenRoutes.PathNode n = nodes.get(i);
			boolean isCur = (i == activeIdx);
			boolean isNxt = (i == nextIdx && size > 1 && nextIdx != activeIdx);
			if (!isCur && !isNxt && !n.stopPoint) continue;

			double dist = McQueenCrystalTracker.distance3D(camX, camY, camZ, n.x, n.y, n.z);
			if (!isCur && !isNxt && dist > 60.0) continue;

			if (isCur) {
				drawBoxOutline((n.x - 0.5) - camX, n.y - camY, (n.z - 0.5) - camZ, 1.0, 0.15F, 1.0F, 0.45F, 0.95F, 2.5F, false);
				if (!(hc.hideNearEnabled && dist < 5.0)) {
					drawBeam(n.x - camX, n.y - camY, n.z - camZ, 18.0, 0.10F, 0.15F, 1.0F, 0.45F, 0.30F);
				}
				drawCleanFloatingLabel(mc, route.name + " #" + (i + 1), (int) Math.round(dist) + "m", n.x - camX, (n.y + 1.6) - camY, n.z - camZ, dist, 0xFF33FF77);
			} else if (isNxt) {
				drawBoxOutline((n.x - 0.4) - camX, n.y - camY, (n.z - 0.4) - camZ, 0.8, 1.0F, 0.85F, 0.15F, 0.82F, 1.8F, false);
				if (dist <= 75.0) {
					drawCleanFloatingLabel(mc, "Next #" + (i + 1), (int) Math.round(dist) + "m", n.x - camX, (n.y + 1.4) - camY, n.z - camZ, dist, 0xFFFFD833);
				}
			} else {
				drawBoxOutline((n.x - 0.35) - camX, n.y - camY, (n.z - 0.35) - camZ, 0.7, 0.30F, 0.85F, 1.0F, 0.65F, 1.4F, false);
			}
		}
	}

	private void drawPathLineBatch(
		List<McQueenRoutes.PathNode> nodes, boolean closeLoop,
		double camX, double camY, double camZ,
		float r, float g, float b, float a, float width,
		boolean linkToPlayer, double px, double py, double pz
	) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GL11.glLineWidth(width);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i < nodes.size() - 1; i++) {
			McQueenRoutes.PathNode n1 = nodes.get(i), n2 = nodes.get(i + 1);
			addLine(wr, n1.x - camX, (n1.y + 0.4) - camY, n1.z - camZ, n2.x - camX, (n2.y + 0.4) - camY, n2.z - camZ, r, g, b, a);
		}
		if (closeLoop && nodes.size() > 2) {
			McQueenRoutes.PathNode last = nodes.get(nodes.size() - 1), first = nodes.get(0);
			addLine(wr, last.x - camX, (last.y + 0.4) - camY, last.z - camZ, first.x - camX, (first.y + 0.4) - camY, first.z - camZ, r, g, b, a * 0.65F);
		}
		if (linkToPlayer) {
			McQueenRoutes.PathNode last = nodes.get(nodes.size() - 1);
			addLine(wr, last.x - camX, (last.y + 0.4) - camY, last.z - camZ, px - camX, py - camY, pz - camZ, 1.0F, 0.80F, 0.20F, 0.90F);
		}
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static float[] getOutlineColor(int idx) {
		switch (idx) {
			case 1: return new float[]{0.95F, 0.95F, 1.0F};
			case 2: return new float[]{1.0F, 0.82F, 0.12F};
			case 3: return new float[]{0.22F, 0.95F, 0.38F};
			case 4: return new float[]{1.0F, 0.25F, 0.22F};
			case 5: return new float[]{0.75F, 0.35F, 1.0F};
			case 6: {
				int col = Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0F, 0.85F, 1.0F);
				return new float[]{((col >> 16) & 255) / 255.0F, ((col >> 8) & 255) / 255.0F, (col & 255) / 255.0F};
			}
			default: return new float[]{0.15F, 0.92F, 1.0F};
		}
	}

	private float[] getWaypointColor(McQueenHollowsConfig c, String name) {
		if (c.autoColorByStructure && name != null) {
			String n = name.toLowerCase(Locale.US);
			if (n.contains("divan")) return new float[]{1.0F, 0.82F, 0.12F};
			if (n.contains("bal") || n.contains("khazad")) return new float[]{1.0F, 0.25F, 0.18F};
			if (n.contains("grotto") || n.contains("fairy")) return new float[]{1.0F, 0.38F, 0.88F};
			if (n.contains("jungle") || n.contains("odawa") || n.contains("guardian")) return new float[]{0.22F, 0.95F, 0.38F};
			if (n.contains("precursor")) return new float[]{0.15F, 0.88F, 1.0F};
			if (n.contains("goblin") || n.contains("yolkar")) return new float[]{0.75F, 0.35F, 1.0F};
			if (n.contains("corleone")) return new float[]{1.0F, 0.55F, 0.12F};
			if (n.contains("nucleus")) return new float[]{0.95F, 0.95F, 1.0F};
		}
		switch (c.beamColorIndex) {
			case 1: return new float[]{0.22F, 0.95F, 0.38F};
			case 2: return new float[]{1.0F, 0.82F, 0.12F};
			case 3: return new float[]{1.0F, 0.25F, 0.22F};
			case 4: return new float[]{0.75F, 0.35F, 1.0F};
			case 5: return new float[]{1.0F, 0.42F, 0.85F};
			case 6: return new float[]{0.95F, 0.95F, 1.0F};
			case 7: {
				int col = Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000.0F, 0.85F, 1.0F);
				return new float[]{((col >> 16) & 255) / 255.0F, ((col >> 8) & 255) / 255.0F, (col & 255) / 255.0F};
			}
			default: return new float[]{0.15F, 0.90F, 1.0F};
		}
	}

	private int countDoneCrystals() {
		int n = 0;
		if (tracker.isCrystalDone(tracker.getJade())) n++;
		if (tracker.isCrystalDone(tracker.getSapphire())) n++;
		if (tracker.isCrystalDone(tracker.getTopaz())) n++;
		if (tracker.isCrystalDone(tracker.getAmethyst())) n++;
		if (tracker.isCrystalDone(tracker.getAmber())) n++;
		return n;
	}

	private static String colorCrystal(String shortName, McQueenCrystalTracker.CrystalStatus s) {
		if (s == McQueenCrystalTracker.CrystalStatus.PLACED) return EnumChatFormatting.GREEN + shortName;
		if (s == McQueenCrystalTracker.CrystalStatus.NOT_PLACED) return EnumChatFormatting.YELLOW + shortName;
		if (s == McQueenCrystalTracker.CrystalStatus.NOT_FOUND) return EnumChatFormatting.RED + shortName;
		return EnumChatFormatting.GRAY + shortName;
	}

	private static String shortPart(String full) {
		if (full.contains("Switch")) return "Switch";
		if (full.contains("Transmitter")) return "Transmitter";
		if (full.contains("FTX")) return "FTX";
		if (full.contains("Reflector")) return "Reflector";
		if (full.contains("Motor")) return "Motor";
		if (full.contains("Heart")) return "Heart";
		return full;
	}

	private static int rgbToInt(float r, float g, float b) {
		return (0xFF << 24) | (((int) (r * 255) & 255) << 16) | (((int) (g * 255) & 255) << 8) | ((int) (b * 255) & 255);
	}

	private void drawCleanFloatingLabel(Minecraft mc, String line1, String line2, double x, double y, double z, double dist, int nameColor) {
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;
		double renderDist = dist;
		if (dist > 60.0) {
			double ratio = 60.0 / dist;
			x *= ratio; y *= ratio; z *= ratio;
			renderDist = 60.0;
		}
		float scale = (float) (Math.max(renderDist, 6.0) * 0.0026 + 0.014);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GL11.glNormal3f(0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
		float pitchMult = (mc.gameSettings.thirdPersonView == 2) ? -1.0F : 1.0F;
		GlStateManager.rotate(mc.getRenderManager().playerViewX * pitchMult, 1.0F, 0.0F, 0.0F);
		GlStateManager.scale(-scale, -scale, scale);

		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.enableTexture2D();

		fr.drawStringWithShadow(line1, -fr.getStringWidth(line1) / 2.0F, -10.0F, nameColor);
		if (line2 != null && !line2.isEmpty()) {
			fr.drawStringWithShadow(line2, -fr.getStringWidth(line2) / 2.0F, 0.0F, 0xFFEFEFEF);
		}

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawBeam(double x, double y, double z, double height, float radius, float r, float g, float b, float a) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		double minX = x - radius, maxX = x + radius, minZ = z - radius, maxZ = z + radius, maxY = y + height;

		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(minX, y, minZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, y, minZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, maxY, minZ).color(r, g, b, a).endVertex();
		wr.pos(minX, maxY, minZ).color(r, g, b, a).endVertex();

		wr.pos(maxX, y, maxZ).color(r, g, b, a).endVertex();
		wr.pos(minX, y, maxZ).color(r, g, b, a).endVertex();
		wr.pos(minX, maxY, maxZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, maxY, maxZ).color(r, g, b, a).endVertex();

		wr.pos(minX, y, maxZ).color(r, g, b, a).endVertex();
		wr.pos(minX, y, minZ).color(r, g, b, a).endVertex();
		wr.pos(minX, maxY, minZ).color(r, g, b, a).endVertex();
		wr.pos(minX, maxY, maxZ).color(r, g, b, a).endVertex();

		wr.pos(maxX, y, minZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, y, maxZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, maxY, maxZ).color(r, g, b, a).endVertex();
		wr.pos(maxX, maxY, minZ).color(r, g, b, a).endVertex();
		tess.draw();

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawFilledBox(double x, double y, double z, double size, float r, float g, float b, float a, boolean useDepth) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		if (!useDepth) GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		double x2 = x + size, y2 = y + size, z2 = z + size;

		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(x, y, z).color(r, g, b, a).endVertex(); wr.pos(x2, y, z).color(r, g, b, a).endVertex(); wr.pos(x2, y, z2).color(r, g, b, a).endVertex(); wr.pos(x, y, z2).color(r, g, b, a).endVertex();
		wr.pos(x, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z).color(r, g, b, a).endVertex(); wr.pos(x, y2, z).color(r, g, b, a).endVertex();
		wr.pos(x, y, z).color(r, g, b, a).endVertex(); wr.pos(x, y2, z).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z).color(r, g, b, a).endVertex(); wr.pos(x2, y, z).color(r, g, b, a).endVertex();
		wr.pos(x2, y, z2).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x, y, z2).color(r, g, b, a).endVertex();
		wr.pos(x, y, z2).color(r, g, b, a).endVertex(); wr.pos(x, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x, y2, z).color(r, g, b, a).endVertex(); wr.pos(x, y, z).color(r, g, b, a).endVertex();
		wr.pos(x2, y, z).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z).color(r, g, b, a).endVertex(); wr.pos(x2, y2, z2).color(r, g, b, a).endVertex(); wr.pos(x2, y, z2).color(r, g, b, a).endVertex();
		tess.draw();

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawBoxOutline(double x, double y, double z, double size, float r, float g, float b, float a, float width, boolean useDepth) {
		drawAabbOutline(x, y, z, x + size, y + size, z + size, r, g, b, a, width, useDepth);
	}

	private void drawAabbOutline(double x, double y, double z, double x2, double y2, double z2, float r, float g, float b, float a, float width, boolean useDepth) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		if (!useDepth) GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GL11.glLineWidth(width);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		addLine(wr, x, y, z, x2, y, z, r, g, b, a); addLine(wr, x2, y, z, x2, y, z2, r, g, b, a); addLine(wr, x2, y, z2, x, y, z2, r, g, b, a); addLine(wr, x, y, z2, x, y, z, r, g, b, a);
		addLine(wr, x, y2, z, x2, y2, z, r, g, b, a); addLine(wr, x2, y2, z, x2, y2, z2, r, g, b, a); addLine(wr, x2, y2, z2, x, y2, z2, r, g, b, a); addLine(wr, x, y2, z2, x, y2, z, r, g, b, a);
		addLine(wr, x, y, z, x, y2, z, r, g, b, a); addLine(wr, x2, y, z, x2, y2, z, r, g, b, a); addLine(wr, x2, y, z2, x2, y2, z2, r, g, b, a); addLine(wr, x, y, z2, x, y2, z2, r, g, b, a);
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawSingleLine(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a, float width) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GL11.glLineWidth(width);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		addLine(wr, x1, y1, z1, x2, y2, z2, r, g, b, a);
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static void addLine(WorldRenderer wr, double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a) {
		wr.pos(x1, y1, z1).color(r, g, b, a).endVertex();
		wr.pos(x2, y2, z2).color(r, g, b, a).endVertex();
	}
}
