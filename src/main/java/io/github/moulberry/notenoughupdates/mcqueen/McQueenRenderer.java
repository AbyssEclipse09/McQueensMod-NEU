package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenBeaconStyleConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenMiningHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenScannersConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class McQueenRenderer {

	private static final ResourceLocation BEACON_BEAM_TEX = new ResourceLocation("textures/entity/beacon_beam.png");

	private final McQueenCrystalTracker tracker;
	private final McQueenPathfinder pathfinder;
	private final McQueenGardenUtil garden;
	private final McQueenQolUtil qol;
	private final McQueenExtrasUtil extras;

	public McQueenRenderer(
		McQueenCrystalTracker tracker,
		McQueenPathfinder pathfinder,
		McQueenGardenUtil garden,
		McQueenQolUtil qol,
		McQueenExtrasUtil extras
	) {
		this.tracker = tracker;
		this.pathfinder = pathfinder;
		this.garden = garden;
		this.qol = qol;
		this.extras = extras;
	}

	private McQueenHollowsConfig hCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenHollows; }
	private McQueenScannersConfig scCfg() { return (hCfg() != null) ? hCfg().scanners : null; }
	private McQueenMiningHudConfig mhCfg() { return (hCfg() != null) ? hCfg().miningHud : null; }
	private McQueenNavigationConfig navCfg() { return NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints; }
	private McQueenBeaconStyleConfig bsCfg() { return (navCfg() != null) ? navCfg().beacons : null; }
	private McQueenTracerConfig trCfg() { return (navCfg() != null) ? navCfg().tracer : null; }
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

		McQueenScannersConfig sc = scCfg();
		if (sc != null && sc.fullBlockGemstonePanes && tracker.isInCrystalHollows() && (block instanceof BlockStainedGlassPane)) {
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
		McQueenNavigationConfig nav = navCfg();
		McQueenBeaconStyleConfig bs = bsCfg();
		McQueenTracerConfig tr = trCfg();
		if (nav == null || bs == null || tr == null) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null) return;
		Entity view = mc.getRenderViewEntity();
		if (view == null) return;

		float pt = event.partialTicks;
		double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
		double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
		double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;

		float sizeMult = Math.max(50, Math.min(300, nav.waypointSizePercent)) / 100.0F;
		boolean cleanPill = nav.cleanPillWaypoints;

		List<McQueenCrystalTracker.Waypoint> active = tracker.getActiveWaypoints();
		McQueenCrystalTracker.Waypoint navTarget = tracker.getCurrentNavigationTarget(mc);

		float masterOpacity = Math.max(0.20F, Math.min(1.0F, bs.beaconOpacity / 100.0F));
		float coreAlpha = Math.max(0.15F, Math.min(1.0F, bs.beaconCoreDensity / 100.0F)) * masterOpacity;
		float outerAlpha = Math.max(0.0F, Math.min(0.85F, bs.beaconOuterDensity / 100.0F)) * masterOpacity;

		// PASS 1: Strict Depth-Tested World Geometry FIRST (Video 1 Cave-Curving Ribbon + Powder Chests)
		List<McQueenPathfinder.PathStep> ribbonSteps = (pathfinder != null) ? pathfinder.getCurrentPath() : null;
		boolean hasRibbon = (ribbonSteps != null && ribbonSteps.size() >= 2);
		boolean heatRescue = tracker.isHeatRescueActive(mc);

		if (tr.allTracersEnabled && navTarget != null && !tr.tracerThroughWalls && !heatRescue && hasRibbon) {
			float[] prgb = getTracerColor(tr.tracerColorIndex);
			float baseW = Math.max(1.0F, Math.min(5.0F, tr.tracerThickness));
			float baseA = Math.max(0.20F, Math.min(1.0F, tr.tracerOpacity / 100.0F));
			drawCaveGlowRibbon(ribbonSteps, camX, camY, camZ, prgb[0], prgb[1], prgb[2], baseA, baseW, true);
		}

		List<BlockPos> chests = tracker.getHighlightedChests();
		for (int i = 0; i < chests.size(); i++) {
			BlockPos cp = chests.get(i);
			drawFilledBox(cp.getX() - camX, cp.getY() - camY, cp.getZ() - camZ, 1.0, 1.0F, 0.78F, 0.12F, 0.22F, true);
			drawBoxOutline(cp.getX() - camX, cp.getY() - camY, cp.getZ() - camZ, 1.0, 1.0F, 0.88F, 0.20F, 0.95F, 2.4F, true);
		}

		// PASS 2: Full-ESP Through-Walls Cave Ribbon (when Through-Walls X-Ray is ON or Heat 90+ Rescue!)
		if (tr.allTracersEnabled && navTarget != null && (tr.tracerThroughWalls || heatRescue)) {
			float[] prgb = heatRescue ? new float[]{1.00F, 0.20F, 0.16F} : getTracerColor(tr.tracerColorIndex);
			float baseW = Math.max(1.0F, Math.min(5.0F, tr.tracerThickness));
			float baseA = Math.max(0.20F, Math.min(1.0F, tr.tracerOpacity / 100.0F));
			if (heatRescue) { baseW = Math.max(2.6F, baseW); baseA = 0.95F; }
			if (hasRibbon) {
				drawCaveGlowRibbon(ribbonSteps, camX, camY, camZ, prgb[0], prgb[1], prgb[2], baseA, baseW, false);
			} else {
				double tDist = McQueenCrystalTracker.distance3D(camX, camY, camZ, navTarget.x + 0.5, navTarget.y + 0.5, navTarget.z + 0.5);
				if (tDist > 6.0) {
					Vec3 look = view.getLook(pt);
					double sx = look.xCoord * 1.6, sy = view.getEyeHeight() + look.yCoord * 1.6, sz = look.zCoord * 1.6;
					double ex = (navTarget.x + 0.5) - camX, ey = (navTarget.y + 1.0) - camY, ez = (navTarget.z + 0.5) - camZ;
					drawEspGlowTracer(sx, sy, sz, ex, ey, ez, prgb[0], prgb[1], prgb[2], baseA, baseW);
				}
			}
		}

		// PASS 3: Full-ESP Volumetric Cinematic Beacons, Boxes & Labels
		if (nav.waypointsEnabled || bs.beaconsEnabled) {
			float widthMult;
			switch (bs.beamWidthIndex) {
				case 0: widthMult = 0.72F; break;
				case 2: widthMult = 1.32F; break;
				case 3: widthMult = 1.68F; break;
				default: widthMult = 1.00F; break;
			}
			float speedMult = Math.max(0.0F, Math.min(2.0F, bs.animationSpeed / 100.0F));
			int style = bs.beaconStyleIndex; // 0=Radiant Pillar, 1=Orbital Pulse, 2=Vanilla Clean, 3=Laser Core
			boolean isLaser = (style == 3);
			boolean isVanilla = (style == 2);

			for (int i = 0; i < active.size(); i++) {
				McQueenCrystalTracker.Waypoint wp = active.get(i);
				double wx = wp.x + 0.5, wy = wp.y + 0.5, wz = wp.z + 0.5;
				double dist = McQueenCrystalTracker.distance3D(camX, camY, camZ, wx, wy, wz);
				float[] rgb = getWaypointColor(bs, wp.name);
				boolean isNavTarget = (navTarget != null && wp.name != null && wp.name.equalsIgnoreCase(navTarget.name));

				if ((wp.manual || bs.beaconsEnabled) && !(bs.hideNearEnabled && dist < 8.0)) {
					float innerRad = (isLaser ? 0.09F : 0.16F) * widthMult;
					float outerRad = (isLaser ? 0.17F : 0.28F) * widthMult;
					float targetBoost = isNavTarget ? 1.0F : 0.90F;
					boolean useWhiteCore = bs.whiteHotCore && !isVanilla;
					drawVolumetricBeaconBeam(mc, wx - camX, 0.0 - camY, wz - camZ, 256.0, innerRad, outerRad,
						rgb[0], rgb[1], rgb[2], Math.min(1.0F, coreAlpha * targetBoost), outerAlpha, useWhiteCore, speedMult, pt);
					if (!isVanilla && dist < 170.0) {
						drawCinematicVolumetricFX(mc, wx - camX, wp.y - camY, wz - camZ, rgb[0], rgb[1], rgb[2],
							masterOpacity, widthMult, speedMult, style, bs.groundHaloRing, bs.risingEnergyRings, pt);
					}
					drawBoxOutline(wp.x - camX, wp.y - camY, wp.z - camZ, 1.0, rgb[0], rgb[1], rgb[2], (isNavTarget ? 0.96F : 0.78F) * masterOpacity, isNavTarget ? 2.4F : 1.7F, false);
				}

				if (nav.waypointsEnabled && !(bs.hideNearEnabled && dist < 4.0)) {
					int distInt = (int) Math.round(dist);
					if (cleanPill) {
						String pillText = EnumChatFormatting.GRAY + "[" + (i + 1) + "] "
							+ EnumChatFormatting.RESET + wp.name + " "
							+ EnumChatFormatting.WHITE + distInt + "m";
						String coordsLine = nav.showCoords
							? (EnumChatFormatting.GRAY + "" + (int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z))
							: "";
						drawOutlinedPillLabel(mc, pillText, coordsLine, wx - camX, (wp.y + 2.2) - camY, wz - camZ, dist, sizeMult,
							isNavTarget ? 0.30F : rgb[0], isNavTarget ? 0.94F : rgb[1], isNavTarget ? 1.0F : rgb[2], rgbToInt(rgb[0], rgb[1], rgb[2]));
					} else {
						String line2 = nav.showCoords
							? ((int) Math.round(wp.x) + ", " + (int) Math.round(wp.y) + ", " + (int) Math.round(wp.z) + " (" + distInt + "m)")
							: (distInt + "m");
						drawCleanFloatingLabel(mc, wp.name, line2, wx - camX, (wp.y + 2.2) - camY, wz - camZ, dist, sizeMult, rgbToInt(rgb[0], rgb[1], rgb[2]));
					}
				}
			}
		}
	}

	private static float[] getTracerColor(int idx) {
		switch (idx) {
			case 1: return new float[]{0.30F, 0.95F, 1.00F};
			case 2: return new float[]{1.00F, 0.86F, 0.22F};
			case 3: return new float[]{0.35F, 1.00F, 0.50F};
			case 4: return new float[]{1.00F, 0.55F, 0.90F};
			default: return new float[]{1.00F, 1.00F, 1.00F};
		}
	}

	/**
	 * Smooth Dual-Layer ESP Glow Tracer (outer neon aura + crisp inner core, zero wall-clipping).
	 */
	/**
	 * Video 1 Curving Cave Spline Ribbon rendered with v1.2.5 Dual-Layer Neon Glow Look
	 * (soft outer halo pass + bright luminous inner core, 100% GL4ES Plus safe).
	 */
	private void drawCaveGlowRibbon(
		List<McQueenPathfinder.PathStep> steps, double camX, double camY, double camZ,
		float r, float g, float b, float a, float width, boolean useDepth
	) {
		if (steps == null || steps.size() < 2) return;
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		if (useDepth) {
			GlStateManager.enableDepth();
			GlStateManager.depthFunc(GL11.GL_LEQUAL);
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthFunc(GL11.GL_LEQUAL);
		} else {
			GlStateManager.disableDepth();
			GL11.glDisable(GL11.GL_DEPTH_TEST);
		}
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();

		// Pass 1: Soft luminous outer aura along the entire curving spline
		GL11.glLineWidth(width * 2.35F);
		wr.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i < steps.size(); i++) {
			McQueenPathfinder.PathStep s = steps.get(i);
			wr.pos(s.dx - camX, s.dy - camY, s.dz - camZ).color(r, g, b, a * 0.28F).endVertex();
		}
		tess.draw();

		// Pass 2: Crisp bright inner spline core
		float cr = Math.min(1.0F, r + 0.14F);
		float cg = Math.min(1.0F, g + 0.14F);
		float cb = Math.min(1.0F, b + 0.14F);
		GL11.glLineWidth(width);
		wr.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i < steps.size(); i++) {
			McQueenPathfinder.PathStep s = steps.get(i);
			wr.pos(s.dx - camX, s.dy - camY, s.dz - camZ).color(cr, cg, cb, a).endVertex();
		}
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawEspGlowTracer(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a, float width) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();

		GL11.glLineWidth(width * 2.4F);
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		addLine(wr, x1, y1, z1, x2, y2, z2, r, g, b, a * 0.28F);
		tess.draw();

		GL11.glLineWidth(width);
		wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		addLine(wr, x1, y1, z1, x2, y2, z2, Math.min(1.0F, r + 0.15F), Math.min(1.0F, g + 0.15F), Math.min(1.0F, b + 0.15F), a);
		tess.draw();

		GL11.glLineWidth(1.0F);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	/**
	 * Smooth Layered-Quad Volumetric Cinematic Beacon Effects (0 FPS hit, GL4ES Plus safe):
	 * - Translucent radial-gradient Ground Halo Ring disc
	 * - 3 Smooth Rising Energy Ring bands gliding upward and dissolving cleanly
	 * - Dual counter-rotating tilted Orbital Pulse bands (Orbital Pulse style)
	 */
	private void drawCinematicVolumetricFX(
		Minecraft mc, double x, double baseY, double z,
		float r, float g, float b, float opacityMult, float widthMult, float speedMult,
		int style, boolean showHalo, boolean showRisingRings, float partialTicks
	) {
		if (mc == null || mc.theWorld == null) return;
		if (!showHalo && !showRisingRings && style != 1) return;

		double t = ((double) mc.theWorld.getTotalWorldTime() + (double) partialTicks) * Math.max(0.0D, speedMult);
		final int segs = 28;

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, baseY, z);
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.disableDepth();
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();

		if (showHalo) {
			double pulse = 0.5D + 0.5D * Math.sin(t * 0.12D);
			double rIn = (0.30D + pulse * 0.08D) * widthMult;
			double rOut = (style == 3 ? 0.95D : 1.45D) * widthMult + pulse * 0.25D;
			float innerA = (float) ((0.44D + 0.16D * (1.0D - pulse)) * opacityMult);
			drawGradientFlatRing(wr, tess, segs, 0.08D, rIn, rOut, r, g, b, innerA, 0.0F);
			drawGradientFlatRing(wr, tess, segs, 0.09D, 0.05D, rIn * 1.15D, 1.0F, 1.0F, 1.0F, innerA * 0.65F, 0.0F);
		}

		if (showRisingRings && style != 3) {
			int ringCount = (style == 1) ? 4 : 3;
			for (int k = 0; k < ringCount; k++) {
				double raw = (t * 0.018D + k / (double) ringCount);
				double frac = raw - Math.floor(raw);
				double ry = 0.35D + frac * 18.0D;
				float fade = (float) (Math.sin(frac * Math.PI) * 0.48D * opacityMult);
				if (fade <= 0.02F) continue;
				double bandRad = (0.38D + (1.0D - frac) * 0.32D) * widthMult;
				drawVerticalGlowBand(wr, tess, segs, ry, 0.42D, bandRad, r, g, b, fade);
			}
		}

		if (style == 1) {
			float orbA = 0.42F * opacityMult;
			GlStateManager.pushMatrix();
			GlStateManager.translate(0.0D, 1.3D, 0.0D);
			GlStateManager.rotate((float) (t * 2.4D % 360.0D), 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(24.0F, 1.0F, 0.0F, 0.0F);
			drawGradientFlatRing(wr, tess, segs, 0.0D, 0.65D * widthMult, 1.05D * widthMult, r, g, b, orbA, 0.0F);
			GlStateManager.popMatrix();

			GlStateManager.pushMatrix();
			GlStateManager.translate(0.0D, 1.3D, 0.0D);
			GlStateManager.rotate((float) (-t * 1.9D % 360.0D), 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(-26.0F, 0.0F, 0.0F, 1.0F);
			drawGradientFlatRing(wr, tess, segs, 0.0D, 0.55D * widthMult, 0.92D * widthMult, 1.0F, 1.0F, 1.0F, orbA * 0.72F, 0.0F);
			GlStateManager.popMatrix();
		}

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static void drawGradientFlatRing(WorldRenderer wr, Tessellator tess, int segs, double y, double rIn, double rOut, float r, float g, float b, float aIn, float aOut) {
		wr.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i <= segs; i++) {
			double ang = (2.0D * Math.PI * i) / segs;
			double c = Math.cos(ang), s = Math.sin(ang);
			wr.pos(c * rIn, y, s * rIn).color(r, g, b, aIn).endVertex();
			wr.pos(c * rOut, y, s * rOut).color(r, g, b, aOut).endVertex();
		}
		tess.draw();
	}

	private static void drawVerticalGlowBand(WorldRenderer wr, Tessellator tess, int segs, double yCenter, double halfH, double rad, float r, float g, float b, float alpha) {
		wr.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i <= segs; i++) {
			double ang = (2.0D * Math.PI * i) / segs;
			double cx = Math.cos(ang) * rad, cz = Math.sin(ang) * rad;
			wr.pos(cx, yCenter - halfH, cz).color(r, g, b, 0.0F).endVertex();
			wr.pos(cx, yCenter, cz).color(r, g, b, alpha).endVertex();
		}
		tess.draw();
		wr.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
		for (int i = 0; i <= segs; i++) {
			double ang = (2.0D * Math.PI * i) / segs;
			double cx = Math.cos(ang) * rad, cz = Math.sin(ang) * rad;
			wr.pos(cx, yCenter, cz).color(r, g, b, alpha).endVertex();
			wr.pos(cx, yCenter + halfH, cz).color(r, g, b, 0.0F).endVertex();
		}
		tess.draw();
	}

	// =========================================================================
	// v1.2.2 Clean Phone UI & All Individually Movable / Scalable HUDs
	// =========================================================================

	@SubscribeEvent
	public void onRenderHud(RenderGameOverlayEvent.Text event) {
		McQueenMiningHudConfig mh = mhCfg();
		McQueenHudConfig hud = hudCfg();
		if (mh == null || hud == null || !hud.enabled) return;

		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;

		boolean inCH = tracker.isInCrystalHollows();
		if (mh.hideNeuDuplicateChOverlay && mh.checklistHudEnabled
			&& NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null
			&& NotEnoughUpdates.INSTANCE.config.mining != null
			&& NotEnoughUpdates.INSTANCE.config.mining.crystalHollowOverlay) {
			NotEnoughUpdates.INSTANCE.config.mining.crystalHollowOverlay = false;
		}
		boolean inSB = NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.hasSkyblockScoreboard();
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		McQueenAssistant.ProfileSnapshot snap = (ai != null) ? ai.getCurrentSnapshot() : null;

		// 1. Slim Top Status Bar
		if (hud.topBarEnabled && (inSB || inCH)) {
			String barText = buildTopStatusBarText(mc, snap, inCH);
			if (!barText.isEmpty()) {
				float tbScale = clampScale(hud.topBarScale);
				int drawTopY = hud.topBarY;
				boolean bossActive = (BossStatus.bossName != null && BossStatus.statusBarTime > 0);
				if (bossActive && drawTopY < 19 && event.resolution != null) {
					int barW = Math.round((fr.getStringWidth(barText) + 8) * tbScale);
					int sw = event.resolution.getScaledWidth();
					int bossLeft = (sw / 2) - 96;
					int bossRight = (sw / 2) + 96;
					if ((hud.topBarX + barW) > bossLeft && hud.topBarX < bossRight) {
						drawTopY = 19;
					}
				}
				drawScaledPillBar(fr, barText, hud.topBarX, drawTopY, tbScale, 0xB80C1018, 0xAA6A7E96);
			}
		}

		// 2. Compact 4-Quadrant Crystal Hollows Map
		if (mh.chMapEnabled && (inCH || !mh.chMapHideOutsideCh)) {
			drawChMapWidget(fr, tracker, mc, hud.chMapX, hud.chMapY, clampScale(mh.chMapScale), false);
		}

		// 3. Active Pet Badge
		if (hud.petBadgeEnabled && snap != null && snap.activePet != null && !snap.activePet.isEmpty() && !"None".equalsIgnoreCase(snap.activePet)) {
			String petTxt = EnumChatFormatting.LIGHT_PURPLE + "Pet: " + EnumChatFormatting.AQUA + trimHud(snap.activePet, 22);
			drawScaledPillBar(fr, petTxt, hud.petBadgeX, hud.petBadgeY, clampScale(hud.petBadgeScale), 0xB80C1018, 0xAA7866A8);
		}

		// 4. Target Distance Bar
		if (hud.targetDistEnabled) {
			String targetLine = "";
			McQueenCrystalTracker.Waypoint nav = tracker.getCurrentNavigationTarget(mc);
			if (nav != null && (inCH || nav.manual)) {
				int d = (int) Math.round(McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, nav.x + 0.5, nav.y + 0.5, nav.z + 0.5));
				EnumChatFormatting col = tracker.isHeatRescueActive(mc) ? EnumChatFormatting.RED : EnumChatFormatting.AQUA;
				targetLine = col + nav.name + EnumChatFormatting.GRAY + " ~" + EnumChatFormatting.WHITE + d + "m";
			} else {
				targetLine = McQueenGemstoneRoute.getInstance().getActiveTargetDistanceText(mc);
			}
			if (!targetLine.isEmpty()) {
				drawScaledPillBar(fr, targetLine, hud.targetDistX, hud.targetDistY, clampScale(hud.targetDistScale), 0xB40C1018, 0xAA4EC8F0);
			}
		}

		// 5. Compass Cooldown Timer
		if (inCH && mh.timerHudEnabled) {
			double left = tracker.getCooldownSecondsLeft();
			String txt = (left > 0.05)
				? (EnumChatFormatting.AQUA + "Compass: " + (left <= 5.0 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED) + String.format(Locale.US, "%.1fs", left))
				: (EnumChatFormatting.AQUA + "Compass: " + EnumChatFormatting.GREEN + "Ready!");
			drawScaledShadowLines(fr, java.util.Collections.singletonList(txt), hud.hudX, hud.hudY, clampScale(hud.timerScale));
		}

		// 6. Crystal Checklist / Lobby Day / TPS / Nucleus Run Counter
		List<String> checkLines = new ArrayList<String>();
		if (inCH) {
			if (mh.lobbyDayEnabled) {
				int day = tracker.getLobbyDay();
				EnumChatFormatting dc = day < 10 ? EnumChatFormatting.GREEN : (day < 15 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
				String lob = tracker.getLobbyId();
				String lobTag = (lob != null && !lob.isEmpty()) ? (EnumChatFormatting.GRAY + "[" + lob + "] ") : "";
				String resetTag = tracker.getLobbyResetTag();
				String tpsTag = hud.showServerTps ? tracker.getTpsFormattedTag() : "";
				checkLines.add(lobTag + EnumChatFormatting.WHITE + "Day " + dc + day + resetTag + tpsTag);
			}
			if (mh.nucleusRunHudEnabled && extras != null) {
				checkLines.add(extras.getNucleusTimerHudLine());
			}
			if (mh.checklistHudEnabled) {
				int done = countDoneCrystals();
				checkLines.add(EnumChatFormatting.GOLD + "Crystals (" + done + "/5): "
					+ colorCrystal("Jade", tracker.getJade()) + " "
					+ colorCrystal("Sapp", tracker.getSapphire()) + " "
					+ colorCrystal("Topz", tracker.getTopaz()) + " "
					+ colorCrystal("Amet", tracker.getAmethyst()) + " "
					+ colorCrystal("Ambr", tracker.getAmber()));
				if (tracker.isInPrecursorRemnants()) {
					List<String> miss = tracker.getMissingAutomatonNames();
					if (miss.isEmpty()) {
						checkLines.add(EnumChatFormatting.GREEN + "Automaton: 6/6 Ready!");
					} else {
						StringBuilder sb = new StringBuilder();
						for (int i = 0; i < miss.size(); i++) {
							if (i > 0) sb.append(", ");
							sb.append(shortPart(miss.get(i)));
						}
						checkLines.add(EnumChatFormatting.AQUA + "Need (" + (6 - miss.size()) + "/6): " + EnumChatFormatting.RED + sb.toString());
					}
				}
				if (tracker.getCurrentZone().toLowerCase(Locale.US).contains("jungle")
					&& !tracker.isCrystalDone(tracker.getAmethyst())) {
					int k = tracker.getJungleKeyCount();
					checkLines.add(EnumChatFormatting.DARK_GREEN + "Jungle Keys: " + (k > 0 ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + k);
				}
			}
		} else if (hud.showServerTps && inSB) {
			String tps = tracker.getTpsFormattedTag();
			if (!tps.isEmpty()) checkLines.add(EnumChatFormatting.GRAY + "Server" + tps);
		}
		int checklistBottomY = hud.checklistY;
		if (!checkLines.isEmpty()) {
			float cScale = clampScale(hud.checklistScale);
			drawScaledShadowLines(fr, checkLines, hud.checklistX, hud.checklistY, cScale);
			checklistBottomY = hud.checklistY + Math.round(checkLines.size() * 10.0F * cScale);
		}

		// 7. Mining Speed / Ability / Drill Fuel / Powder HUD
		if (mh.miningHudEnabled) {
			List<String> mineLines = new ArrayList<String>();
			if (inCH && mh.miningTicksHudEnabled && extras != null) {
				String tickLine = extras.getCompactMiningTickHudLine();
				if (!tickLine.isEmpty()) mineLines.add(tickLine);
			}
			if (inCH && mh.powderHudEnabled && garden != null
				&& (garden.getPowderChestsOpened() > 0 || garden.getTotalMithrilPowder() > 0 || garden.getTotalGemstonePowder() > 0)) {
				mineLines.add(EnumChatFormatting.GOLD + "Chests: " + EnumChatFormatting.WHITE + garden.getPowderChestsOpened()
					+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.DARK_GREEN + formatCompact(garden.getMithrilPowderPerHour()) + "/h"
					+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.LIGHT_PURPLE + formatCompact(garden.getGemstonePowderPerHour()) + "/h");
			}
			if (mh.miningAbilityHudEnabled && garden != null) {
				String ab = garden.getMiningAbilityStatusText();
				if (!ab.isEmpty()) mineLines.add(ab);
				String fuel = garden.getDrillFuelText();
				if (!fuel.isEmpty()) mineLines.add(fuel);
			}
			if (!mineLines.isEmpty()) {
				int drawMineY = hud.miningHudY;
				if (mh.autoPushMiningBelowChecklist && !checkLines.isEmpty() && Math.abs(hud.miningHudX - hud.checklistX) < 110) {
					drawMineY = Math.max(drawMineY, checklistBottomY + 4);
				}
				drawScaledShadowLines(fr, mineLines, hud.miningHudX, drawMineY, clampScale(hud.miningHudScale));
			}
		}

		// 8. Gemstone Profit & Pristine Counter HUD
		if (inCH && mh.gemstoneProfitHudEnabled && garden != null && garden.hasGemstoneProfitData()) {
			List<String> gpLines = new ArrayList<String>();
			gpLines.add(EnumChatFormatting.LIGHT_PURPLE + "Pristine: " + EnumChatFormatting.WHITE + garden.getPristineProcs()
				+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GOLD + formatCompact(garden.getGemstoneCoinsPerHour()) + "/h");
			gpLines.add(EnumChatFormatting.GRAY + "Session: " + EnumChatFormatting.YELLOW + formatCompact(garden.getGemstoneNpcCoins()) + " NPC");
			drawScaledShadowLines(fr, gpLines, hud.gemProfitHudX, hud.gemProfitHudY, clampScale(hud.gemProfitHudScale));
		}

		// 9. Nucleus Run Splits & Personal Best HUD
		if (inCH && mh.nucleusSplitsHudEnabled && extras != null) {
			List<String> spLines = extras.getNucleusSplitsHudLines();
			if (!spLines.isEmpty()) {
				drawScaledShadowLines(fr, spLines, hud.nucSplitsHudX, hud.nucSplitsHudY, clampScale(hud.nucSplitsHudScale));
			}
		}

		// 10. Compact Forge Countdown Line
		if (inSB && mh.forgeCountdownHudEnabled && snap != null && snap.forgeSlots != null && !snap.forgeSlots.isEmpty()) {
			String forgeLine = buildSoonestForgeLine(snap);
			if (!forgeLine.isEmpty()) {
				drawScaledShadowLines(fr, java.util.Collections.singletonList(forgeLine), hud.forgeHudX, hud.forgeHudY, clampScale(hud.forgeHudScale));
			}
		}

		// 10b. Sky Mall Buff Countdown Line (Movable + ON/OFF)
		if (inSB && mh.skyMallHudEnabled && garden != null) {
			String smLine = garden.getSkyMallHudLine();
			if (!smLine.isEmpty()) {
				drawScaledShadowLines(fr, java.util.Collections.singletonList(smLine), hud.skyMallHudX, hud.skyMallHudY, clampScale(hud.skyMallHudScale));
			}
		}

		// 11. Multi-Goal Queue Craft Tracker HUD (Inv + Sack + E-Chest synced)
		if (hud.goalHudEnabled && extras != null && extras.getActiveGoal() != null) {
			McQueenExtrasUtil.CraftGoal goal = extras.getActiveGoal();
			int qSize = extras.getGoalQueueSize();
			String qTag = (qSize > 1) ? (EnumChatFormatting.GRAY + " [" + (extras.getActiveGoalIndex() + 1) + "/" + qSize + "]") : "";
			List<String> goalLines = new ArrayList<String>();
			goalLines.add(EnumChatFormatting.GOLD + "Goal: " + EnumChatFormatting.AQUA + trimHud(goal.title, 22) + qTag);
			for (McQueenExtrasUtil.GoalItem gi : goal.items) {
				boolean done = gi.currentQty >= gi.targetQty;
				EnumChatFormatting col = done ? EnumChatFormatting.GREEN : EnumChatFormatting.YELLOW;
				goalLines.add(EnumChatFormatting.GRAY + "- " + EnumChatFormatting.WHITE + trimHud(gi.name, 18) + ": " + col + gi.currentQty + "/" + gi.targetQty);
			}
			drawScaledShadowLines(fr, goalLines, hud.goalHudX, hud.goalHudY, clampScale(hud.goalHudScale));
		}

		// 12. Item & Powder Pickup Log HUD
		if (hud.pickupLogEnabled && qol != null) {
			List<McQueenQolUtil.PickupEntry> log = qol.getActivePickupLog();
			if (!log.isEmpty()) {
				List<String> pLines = new ArrayList<String>();
				for (int i = 0; i < log.size(); i++) pLines.add(log.get(i).text);
				drawScaledShadowLines(fr, pLines, hud.pickupHudX, hud.pickupHudY, clampScale(hud.pickupHudScale));
			}
		}

		// Center Screen Alert Banners
		String banner = inCH ? tracker.getActiveAlertText() : "";
		if ((banner == null || banner.isEmpty()) && extras != null) banner = extras.getActivePingBanner();
		if (banner != null && !banner.isEmpty()) {
			ScaledResolution sr = event.resolution;
			float scale = 1.50F;
			GlStateManager.pushMatrix();
			GlStateManager.scale(scale, scale, 1.0F);
			int w = fr.getStringWidth(banner);
			fr.drawStringWithShadow(banner, (sr.getScaledWidth() / (2.0F * scale)) - (w / 2.0F), (sr.getScaledHeight() * 0.22F) / scale, 0xFFFFFF);
			GlStateManager.popMatrix();
		}
	}

	private static String buildSoonestForgeLine(McQueenAssistant.ProfileSnapshot snap) {
		long now = System.currentTimeMillis();
		McQueenAssistant.ForgeJob soonest = null;
		long minRem = Long.MAX_VALUE;
		for (McQueenAssistant.ForgeJob j : snap.forgeSlots.values()) {
			if (j == null || j.finishAtMs <= 0L) continue;
			long rem = Math.max(0L, j.finishAtMs - now);
			if (rem < minRem) {
				minRem = rem;
				soonest = j;
			}
		}
		if (soonest == null) return "";
		String name = trimHud(soonest.itemName.isEmpty() ? "Forge Item" : soonest.itemName, 18);
		if (minRem <= 0L) {
			return EnumChatFormatting.GOLD + "Forge: " + EnumChatFormatting.AQUA + name + " " + EnumChatFormatting.GREEN + "" + EnumChatFormatting.BOLD + "READY!";
		}
		long mins = (minRem + 59999L) / 60000L;
		String timeStr = (mins >= 60L) ? ((mins / 60L) + "h " + (mins % 60L) + "m") : (mins + "m");
		return EnumChatFormatting.GOLD + "Forge: " + EnumChatFormatting.AQUA + name + " " + EnumChatFormatting.YELLOW + timeStr;
	}

	private String buildTopStatusBarText(Minecraft mc, McQueenAssistant.ProfileSnapshot snap, boolean inCH) {
		StringBuilder sb = new StringBuilder();
		if (snap != null && snap.purse != null && !snap.purse.isEmpty()) {
			sb.append(EnumChatFormatting.GOLD).append(snap.purse);
		}
		if (snap != null && snap.bits != null && !snap.bits.isEmpty() && !"0".equals(snap.bits)) {
			if (sb.length() > 0) sb.append(EnumChatFormatting.DARK_GRAY).append(" | ");
			sb.append(EnumChatFormatting.AQUA).append(snap.bits).append(" Bits");
		}
		String zone = !tracker.getCurrentZone().isEmpty()
			? tracker.getCurrentZone()
			: ((snap != null && snap.currentZone != null) ? snap.currentZone : "");
		if (!zone.isEmpty()) {
			if (sb.length() > 0) sb.append(EnumChatFormatting.DARK_GRAY).append(" | ");
			sb.append(EnumChatFormatting.GREEN).append(trimHud(zone, 18));
		}
		int fps = Minecraft.getDebugFPS();
		int ping = getLivePingMs(mc);
		if (sb.length() > 0) sb.append(EnumChatFormatting.DARK_GRAY).append(" | ");
		sb.append(EnumChatFormatting.WHITE).append(fps).append("fps");
		if (ping > 0) sb.append(EnumChatFormatting.GRAY).append(" ").append(ping).append("ms");
		if (inCH) {
			int day = tracker.getLobbyDay();
			EnumChatFormatting dc = day < 10 ? EnumChatFormatting.GREEN : (day < 15 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
			sb.append(EnumChatFormatting.DARK_GRAY).append(" | ").append(EnumChatFormatting.WHITE).append("D").append(dc).append(day);
		}
		return sb.toString();
	}

	private static int getLivePingMs(Minecraft mc) {
		try {
			if (mc != null && mc.thePlayer != null && mc.getNetHandler() != null) {
				NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
				if (info != null) return Math.max(0, info.getResponseTime());
			}
		} catch (Throwable ignored) {}
		return 0;
	}

	/**
	 * Reusable Compact 4-Quadrant Crystal Hollows Map Widget (used in live HUD & /mq hud preview!).
	 * Plots Jungle, Mithril Deposits, Goblin Holdout, Precursor Remnants, center Nucleus,
	 * synced colored structure pins/initials, and a live rotated player marker.
	 */
	public static void drawChMapWidget(FontRenderer fr, McQueenCrystalTracker tracker, Minecraft mc, int x, int y, float scale, boolean previewMode) {
		final int mapSize = 76;
		final int half = mapSize / 2;

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);

		// Background & 4 Biome Quadrants (CH X:202..823, Z:202..823)
		Gui.drawRect(0, 0, mapSize, mapSize, 0xCC0A0E16);
		Gui.drawRect(1, 1, half, half, 0x66226630);               // NW: Jungle
		Gui.drawRect(half, 1, mapSize - 1, half, 0x661C636E);     // NE: Mithril Deposits
		Gui.drawRect(1, half, half, mapSize - 1, 0x6670481A);     // SW: Goblin Holdout
		Gui.drawRect(half, half, mapSize - 1, mapSize - 1, 0x66263D6E); // SE: Precursor Remnants

		// Center Nucleus box
		int nucMin = half - 6;
		int nucMax = half + 6;
		Gui.drawRect(nucMin, nucMin, nucMax, nucMax, 0x995A2E82);
		Gui.drawRect(nucMin, nucMin, nucMax, nucMin + 1, 0xCCB88CFF);
		Gui.drawRect(nucMin, nucMax - 1, nucMax, nucMax, 0xCCB88CFF);
		Gui.drawRect(nucMin, nucMin, nucMin + 1, nucMax, 0xCCB88CFF);
		Gui.drawRect(nucMax - 1, nucMin, nucMax, nucMax, 0xCCB88CFF);

		// Quadrant divider lines & crisp 1px outer border
		Gui.drawRect(half, 1, half + 1, mapSize - 1, 0x44FFFFFF);
		Gui.drawRect(1, half, mapSize - 1, half + 1, 0x44FFFFFF);
		Gui.drawRect(0, 0, mapSize, 1, 0xCC7B92AE);
		Gui.drawRect(0, mapSize - 1, mapSize, mapSize, 0xCC7B92AE);
		Gui.drawRect(0, 0, 1, mapSize, 0xCC7B92AE);
		Gui.drawRect(mapSize - 1, 0, mapSize, mapSize, 0xCC7B92AE);

		// Subtle corner zone letters
		if (fr != null) {
			GlStateManager.pushMatrix();
			GlStateManager.scale(0.60F, 0.60F, 1.0F);
			fr.drawStringWithShadow(EnumChatFormatting.GREEN + "J", 4, 4, 0xAAFFFFFF);
			fr.drawStringWithShadow(EnumChatFormatting.AQUA + "M", (int) ((mapSize - 8) / 0.60F), 4, 0xAAFFFFFF);
			fr.drawStringWithShadow(EnumChatFormatting.GOLD + "G", 4, (int) ((mapSize - 8) / 0.60F), 0xAAFFFFFF);
			fr.drawStringWithShadow(EnumChatFormatting.BLUE + "P", (int) ((mapSize - 8) / 0.60F), (int) ((mapSize - 8) / 0.60F), 0xAAFFFFFF);
			GlStateManager.popMatrix();
		}

		// Synced colored structure pins from Crystal Tracker!
		if (tracker != null) {
			List<McQueenCrystalTracker.Waypoint> wps = tracker.getActiveWaypoints();
			for (int i = 0; i < wps.size(); i++) {
				McQueenCrystalTracker.Waypoint wp = wps.get(i);
				if (wp == null || "Crystal Nucleus".equalsIgnoreCase(wp.name)) continue;
				int px = mapCoord(wp.x, mapSize);
				int py = mapCoord(wp.z, mapSize);
				int pinColor = structurePinColor(wp.name);
				Gui.drawRect(px - 2, py - 2, px + 2, py + 2, 0xFF0A0D14);
				Gui.drawRect(px - 1, py - 1, px + 1, py + 1, pinColor);
				if (fr != null) {
					String tag = structureInitial(wp.name);
					GlStateManager.pushMatrix();
					GlStateManager.translate(px + 2.5F, py - 2.5F, 0.0F);
					GlStateManager.scale(0.58F, 0.58F, 1.0F);
					fr.drawStringWithShadow(tag, 0, 0, pinColor);
					GlStateManager.popMatrix();
				}
			}
		}

		// Live Player Arrow / Marker (or center preview dot in /mq hud)
		int plX = half;
		int plY = half;
		float yaw = 0.0F;
		if (!previewMode && mc != null && mc.thePlayer != null) {
			plX = mapCoord(mc.thePlayer.posX, mapSize);
			plY = mapCoord(mc.thePlayer.posZ, mapSize);
			yaw = mc.thePlayer.rotationYaw;
		}
		drawPlayerArrow(plX, plY, yaw);

		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static int mapCoord(double worldCoord, int mapSize) {
		double t = (worldCoord - 202.0) / 621.0;
		t = Math.max(0.03, Math.min(0.97, t));
		return (int) Math.round(t * (mapSize - 2)) + 1;
	}

	private static void drawPlayerArrow(int px, int py, float yawDeg) {
		GlStateManager.pushMatrix();
		GlStateManager.translate(px, py, 0.0F);
		GlStateManager.rotate(yawDeg + 180.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		// Crisp white directional pointer with dark tip outline
		GlStateManager.color(0.05F, 0.08F, 0.12F, 0.95F);
		wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION);
		wr.pos(0.0, -4.4, 0.0).endVertex();
		wr.pos(-3.2, 3.2, 0.0).endVertex();
		wr.pos(3.2, 3.2, 0.0).endVertex();
		tess.draw();

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION);
		wr.pos(0.0, -3.4, 0.0).endVertex();
		wr.pos(-2.2, 2.4, 0.0).endVertex();
		wr.pos(2.2, 2.4, 0.0).endVertex();
		tess.draw();

		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static int structurePinColor(String name) {
		if (name == null) return 0xFF5CEBFF;
		String n = name.toLowerCase(Locale.US);
		if (n.contains("divan")) return 0xFFFFD428;
		if (n.contains("bal") || n.contains("khazad")) return 0xFFFF4A38;
		if (n.contains("grotto") || n.contains("fairy")) return 0xFFFF66E6;
		if (n.contains("jungle") || n.contains("odawa") || n.contains("guardian")) return 0xFF44FF68;
		if (n.contains("precursor")) return 0xFF33E4FF;
		if (n.contains("goblin") || n.contains("yolkar") || n.contains("queen")) return 0xFFC266FF;
		if (n.contains("corleone")) return 0xFFFF9224;
		return 0xFFFFFFFF;
	}

	private static String structureInitial(String name) {
		if (name == null) return "*";
		String n = name.toLowerCase(Locale.US);
		if (n.contains("divan")) return "D";
		if (n.contains("bal") || n.contains("khazad")) return "B";
		if (n.contains("grotto") || n.contains("fairy")) return "FG";
		if (n.contains("temple")) return "T";
		if (n.contains("odawa")) return "O";
		if (n.contains("queen")) return "Q";
		if (n.contains("yolkar")) return "Y";
		if (n.contains("precursor")) return "P";
		if (n.contains("corleone")) return "C";
		if (n.contains("guardian")) return "K";
		return "*";
	}

	public static void drawScaledPillBar(FontRenderer fr, String text, int x, int y, float scale, int fill, int border) {
		if (fr == null || text == null || text.isEmpty()) return;
		int tw = fr.getStringWidth(text);
		int bw = tw + 8;
		int bh = 12;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);
		Gui.drawRect(0, 0, bw, bh, fill);
		Gui.drawRect(0, 0, bw, 1, border);
		Gui.drawRect(0, bh - 1, bw, bh, border);
		Gui.drawRect(0, 0, 1, bh, border);
		Gui.drawRect(bw - 1, 0, bw, bh, border);
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		fr.drawStringWithShadow(text, 4, 2, 0xFFFFFF);
		GlStateManager.popMatrix();
	}

	private static void drawScaledShadowLines(FontRenderer fr, List<String> lines, int x, int y, float scale) {
		if (fr == null || lines == null || lines.isEmpty()) return;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);
		int ly = 0;
		for (int i = 0; i < lines.size(); i++) {
			String s = lines.get(i);
			if (s != null && !s.isEmpty()) {
				fr.drawStringWithShadow(s, 0, ly, 0xFFFFFF);
				ly += 10;
			}
		}
		GlStateManager.popMatrix();
	}

	private static float clampScale(int pct) {
		return Math.max(50, Math.min(200, pct)) / 100.0F;
	}

	private static String trimHud(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
	}

	private static String formatCompact(long n) {
		if (n >= 1_000_000L) return String.format(Locale.US, "%.2fM", n / 1_000_000.0);
		if (n >= 1_000L) return String.format(Locale.US, "%.1fk", n / 1_000.0);
		return String.valueOf(n);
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

	private float[] getWaypointColor(McQueenBeaconStyleConfig c, String name) {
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

	/**
	 * Video 1 Style Clean Outlined Waypoint Pill (dark translucent box + thin 1px light border).
	 */
	private void drawOutlinedPillLabel(Minecraft mc, String line1, String line2, double x, double y, double z, double dist, float sizeMult, float br, float bg, float bb, int nameColor) {
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;
		double renderDist = dist;
		if (dist > 60.0) {
			double ratio = 60.0 / dist;
			x *= ratio; y *= ratio; z *= ratio;
			renderDist = 60.0;
		}
		float scale = (float) ((Math.max(renderDist, 6.0) * 0.0026 + 0.015) * sizeMult);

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

		boolean hasLine2 = line2 != null && !line2.isEmpty();
		int w1 = fr.getStringWidth(line1);
		int w2 = hasLine2 ? fr.getStringWidth(line2) : 0;
		int hw = Math.max(w1, w2) / 2;

		double lx = -hw - 5.0;
		double rx = hw + 5.0;
		double ty = -12.0;
		double by = hasLine2 ? 11.0 : 1.0;

		GlStateManager.disableTexture2D();
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(0.05F, 0.07F, 0.11F, 0.76F);
		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
		wr.pos(lx, ty, 0.0).endVertex();
		wr.pos(lx, by, 0.0).endVertex();
		wr.pos(rx, by, 0.0).endVertex();
		wr.pos(rx, ty, 0.0).endVertex();
		tess.draw();

		GL11.glLineWidth(1.2F);
		GlStateManager.color(br, bg, bb, 0.86F);
		wr.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION);
		wr.pos(lx, ty, 0.0).endVertex();
		wr.pos(rx, ty, 0.0).endVertex();
		wr.pos(rx, by, 0.0).endVertex();
		wr.pos(lx, by, 0.0).endVertex();
		tess.draw();
		GL11.glLineWidth(1.0F);
		GlStateManager.enableTexture2D();

		fr.drawStringWithShadow(line1, -w1 / 2.0F, -9.0F, nameColor);
		if (hasLine2) {
			fr.drawStringWithShadow(line2, -w2 / 2.0F, 1.0F, 0xFFEFEFEF);
		}

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawCleanFloatingLabel(Minecraft mc, String line1, String line2, double x, double y, double z, double dist, float sizeMult, int nameColor) {
		FontRenderer fr = mc.fontRendererObj;
		if (fr == null) return;
		double renderDist = dist;
		if (dist > 60.0) {
			double ratio = 60.0 / dist;
			x *= ratio; y *= ratio; z *= ratio;
			renderDist = 60.0;
		}
		float scale = (float) ((Math.max(renderDist, 6.0) * 0.0026 + 0.014) * sizeMult);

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
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	/**
	 * Renders a true animated 2-layer vanilla Minecraft beacon beam (dense rotating inner core
	 * + softer transparent outer glow sleeve + continuous upward scroll) with full through-wall ESP.
	 * 100% GL4ES Plus safe (uses built-in textures/entity/beacon_beam.png, zero custom shaders).
	 */
	/**
	 * Renders a true volumetric 3-layer animated ESP beacon beam (optional white-hot inner filament
	 * + rotating colored mid-core + soft wide outer glow sleeve) with configurable animation speed.
	 */
	private void drawVolumetricBeaconBeam(
		Minecraft mc, double x, double y, double z, double height,
		float coreRadius, float outerRadius,
		float r, float g, float b, float coreAlpha, float outerAlpha,
		boolean whiteHotCore, float speedMult, float partialTicks
	) {
		if (mc == null || mc.theWorld == null) return;
		double totalTime = ((double) mc.theWorld.getTotalWorldTime() + (double) partialTicks) * Math.max(0.0D, speedMult);
		double scrollRaw = -totalTime * 0.2D;
		double vOffset = scrollRaw - Math.floor(scrollRaw);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, z);
		GlStateManager.enableTexture2D();
		mc.getTextureManager().bindTexture(BEACON_BEAM_TEX);
		GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
		GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.disableDepth();
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();

		double angle = (totalTime * 2.25D) * Math.PI / 180.0D;
		double cosA = Math.cos(angle);
		double sinA = Math.sin(angle);
		double v1 = -1.0D + vOffset;

		double cr = coreRadius;
		double x1 = -cr * cosA + cr * sinA, z1 = -cr * sinA - cr * cosA;
		double x2 =  cr * cosA + cr * sinA, z2 =  cr * sinA - cr * cosA;
		double x3 =  cr * cosA - cr * sinA, z3 =  cr * sinA + cr * cosA;
		double x4 = -cr * cosA - cr * sinA, z4 = -cr * sinA + cr * cosA;
		double v2Core = height * (0.5D / Math.max(0.05D, cr)) + v1;

		wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		addBeaconQuad(wr, x1, z1, x2, z2, 0.0D, height, v1, v2Core, r, g, b, coreAlpha);
		addBeaconQuad(wr, x2, z2, x3, z3, 0.0D, height, v1, v2Core, r, g, b, coreAlpha);
		addBeaconQuad(wr, x3, z3, x4, z4, 0.0D, height, v1, v2Core, r, g, b, coreAlpha);
		addBeaconQuad(wr, x4, z4, x1, z1, 0.0D, height, v1, v2Core, r, g, b, coreAlpha);
		tess.draw();

		if (whiteHotCore) {
			double wrad = cr * 0.48D;
			double wx1 = -wrad * cosA + wrad * sinA, wz1 = -wrad * sinA - wrad * cosA;
			double wx2 =  wrad * cosA + wrad * sinA, wz2 =  wrad * sinA - wrad * cosA;
			double wx3 =  wrad * cosA - wrad * sinA, wz3 =  wrad * sinA + wrad * cosA;
			double wx4 = -wrad * cosA - wrad * sinA, wz4 = -wrad * sinA + wrad * cosA;
			float wrCol = Math.min(1.0F, 0.78F + r * 0.22F);
			float wgCol = Math.min(1.0F, 0.78F + g * 0.22F);
			float wbCol = Math.min(1.0F, 0.78F + b * 0.22F);
			float wAlpha = Math.min(1.0F, coreAlpha * 0.92F);
			wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			addBeaconQuad(wr, wx1, wz1, wx2, wz2, 0.0D, height, v1, v2Core, wrCol, wgCol, wbCol, wAlpha);
			addBeaconQuad(wr, wx2, wz2, wx3, wz3, 0.0D, height, v1, v2Core, wrCol, wgCol, wbCol, wAlpha);
			addBeaconQuad(wr, wx3, wz3, wx4, wz4, 0.0D, height, v1, v2Core, wrCol, wgCol, wbCol, wAlpha);
			addBeaconQuad(wr, wx4, wz4, wx1, wz1, 0.0D, height, v1, v2Core, wrCol, wgCol, wbCol, wAlpha);
			tess.draw();
		}

		if (outerAlpha > 0.01F && outerRadius > coreRadius) {
			double or = outerRadius;
			double v2Outer = height + v1;
			wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			addBeaconQuad(wr, -or, -or,  or, -or, 0.0D, height, v1, v2Outer, r, g, b, outerAlpha);
			addBeaconQuad(wr,  or, -or,  or,  or, 0.0D, height, v1, v2Outer, r, g, b, outerAlpha);
			addBeaconQuad(wr,  or,  or, -or,  or, 0.0D, height, v1, v2Outer, r, g, b, outerAlpha);
			addBeaconQuad(wr, -or,  or, -or, -or, 0.0D, height, v1, v2Outer, r, g, b, outerAlpha);
			tess.draw();
		}

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static void addBeaconQuad(
		WorldRenderer wr, double ax, double az, double bx, double bz,
		double minY, double maxY, double vStart, double vEnd,
		float r, float g, float b, float a
	) {
		wr.pos(ax, maxY, az).tex(1.0D, vEnd).color(r, g, b, a).endVertex();
		wr.pos(ax, minY, az).tex(1.0D, vStart).color(r, g, b, a).endVertex();
		wr.pos(bx, minY, bz).tex(0.0D, vStart).color(r, g, b, a).endVertex();
		wr.pos(bx, maxY, bz).tex(0.0D, vEnd).color(r, g, b, a).endVertex();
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
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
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
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
		GlStateManager.enableTexture2D();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private void drawSingleLine(double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a, float width, boolean useDepth) {
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		if (useDepth) {
			GlStateManager.enableDepth();
			GlStateManager.depthFunc(GL11.GL_LEQUAL);
			GL11.glEnable(GL11.GL_DEPTH_TEST);
			GL11.glDepthFunc(GL11.GL_LEQUAL);
		} else {
			GlStateManager.disableDepth();
			GL11.glDisable(GL11.GL_DEPTH_TEST);
		}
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
		GL11.glEnable(GL11.GL_DEPTH_TEST);
		GL11.glDepthFunc(GL11.GL_LEQUAL);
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
