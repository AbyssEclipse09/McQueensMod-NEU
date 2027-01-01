package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

/**
 * Video 1 Style Flat Outlined Waypoints & Settings GUI (/mq wp list).
 * - Results tab: active lobby tag, Reset Lobby, + Here, Wheel, full-width dark rows with
 *   inline Navigate, Share (1-tap chat/clipboard), and Dismiss buttons, plus saved Gemstone Routes.
 * - Settings tab: Waypoints ON/OFF, Clean Pill Style, Nucleus Beacon, Show Coords, Tracer Line,
 *   and draggable Waypoint Size slider (50%-300%, default 60%) with Live Preview Pill!
 */
public class McQueenWaypointListGui extends GuiScreen {

	private int activeTab = 0; // 0 = Results, 1 = Settings
	private int scroll = 0;
	private int maxScroll = 0;
	private boolean draggingSlider = false;

	private int panelW() { return Math.min(358, Math.max(264, this.width - 14)); }
	private int panelH() { return Math.min(234, Math.max(192, this.height - 14)); }
	private int panelLeft() { return (this.width - panelW()) / 2; }
	private int panelTop() { return (this.height - panelH()) / 2; }

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	private McQueenHollowsConfig hCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows : null;
	}

	private McQueenNavigationConfig navCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.navigation : null;
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && activeTab == 0) {
			scroll += (wheel > 0) ? -1 : 1;
			if (scroll < 0) scroll = 0;
			if (scroll > maxScroll) scroll = maxScroll;
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(null);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		int left = panelLeft();
		int top = panelTop();
		int pw = panelW();
		int ph = panelH();
		int right = left + pw;

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenHollowsConfig hc = hCfg();

		drawFlatBox(left, top, pw, ph, 0xD80D111A, 0xCC6B7D96);

		// Header: Tabs (Results | Settings) + Lobby Tag + Wheel + X
		drawFlatBtn(left + 8, top + 6, 54, 14,
			(activeTab == 0 ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY) + "Results",
			mouseX, mouseY, activeTab == 0 ? 0xCC182D45 : 0x88161C26);
		drawFlatBtn(left + 65, top + 6, 56, 14,
			(activeTab == 1 ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY) + "Settings",
			mouseX, mouseY, activeTab == 1 ? 0xCC182D45 : 0x88161C26);

		String lob = (tracker != null && tracker.getLobbyId() != null && !tracker.getLobbyId().isEmpty())
			? (tracker.getLobbyId() + " \u2022 Day " + tracker.getLobbyDay())
			: (tracker != null && tracker.isInCrystalHollows() ? ("CH \u2022 Day " + tracker.getLobbyDay()) : "Waypoints");
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.GRAY + trimToPx(lob, pw - 210), left + 128, top + 9, 0xCCCCCC);

		drawFlatBtn(right - 66, top + 6, 40, 14, EnumChatFormatting.LIGHT_PURPLE + "Wheel", mouseX, mouseY, 0xAA281D3E);
		drawFlatBtn(right - 22, top + 6, 15, 14, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x993D1818);

		drawRect(left + 1, top + 24, right - 1, top + 25, 0x666B7D96);

		if (activeTab == 0) {
			drawResultsTab(left, top + 28, pw, ph - 32, mouseX, mouseY, tracker);
		} else {
			drawSettingsTab(left, top + 28, pw, ph - 32, mouseX, mouseY, hc);
		}

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawResultsTab(int left, int top, int pw, int areaH, int mx, int my, McQueenCrystalTracker tracker) {
		int right = left + pw;

		// Action Strip: + Here | Gemstone Routes | Reset Lobby
		drawFlatBtn(left + 8, top + 2, 54, 15, EnumChatFormatting.GREEN + "+ Here", mx, my, 0xAA163E28);
		drawFlatBtn(left + 66, top + 2, 92, 15, EnumChatFormatting.LIGHT_PURPLE + "Gemstone Routes", mx, my, 0xAA2C1A42);
		drawFlatBtn(right - 78, top + 2, 70, 15, EnumChatFormatting.YELLOW + "Reset Lobby", mx, my, 0xAA4A3312);

		int listTop = top + 22;
		int listH = Math.max(60, areaH - 26);
		drawFlatBox(left + 8, listTop, pw - 16, listH, 0x990A0E16, 0x775A6B82);

		List<McQueenCrystalTracker.Waypoint> wps = (tracker != null) ? tracker.getAllLobbyWaypointsForList() : java.util.Collections.<McQueenCrystalTracker.Waypoint>emptyList();
		McQueenCrystalTracker.Waypoint curTarget = (tracker != null && !tracker.isNavigationPaused()) ? tracker.getLastTargetedWaypoint() : null;

		int rowH = 19;
		int maxVis = Math.max(3, (listH - 6) / rowH);
		maxScroll = Math.max(0, wps.size() - maxVis);
		if (scroll > maxScroll) scroll = maxScroll;

		if (wps.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "No waypoints in this lobby yet.", left + pw / 2, listTop + listH / 2 - 8, 0xAAAAAA);
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.DARK_GRAY + "Use a Wishing Compass, walk into a structure, or tap + Here.", left + pw / 2, listTop + listH / 2 + 4, 0x777777);
		} else {
			int ry = listTop + 4;
			for (int i = scroll; i < Math.min(wps.size(), scroll + maxVis); i++) {
				McQueenCrystalTracker.Waypoint wp = wps.get(i);
				boolean isTarget = (!wp.hidden && curTarget != null && wp.name != null && wp.name.equalsIgnoreCase(curTarget.name));
				int dist = (mc != null && mc.thePlayer != null)
					? (int) Math.round(McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, wp.x + 0.5, wp.y + 0.5, wp.z + 0.5))
					: 0;

				int rowBg = wp.hidden ? 0x55101218 : (isTarget ? 0x88153348 : 0x66141A24);
				int rowBd = wp.hidden ? 0x55444A58 : (isTarget ? 0xCC48D8FF : 0x66506078);
				drawFlatBox(left + 11, ry, pw - 22, rowH - 2, rowBg, rowBd);
				String nameCol = wp.hidden ? (EnumChatFormatting.DARK_GRAY + "") : (isTarget ? (EnumChatFormatting.AQUA + "") : (EnumChatFormatting.WHITE + ""));
				String rowText = EnumChatFormatting.GRAY + "[" + (i + 1) + "] " + nameCol + wp.name
					+ (wp.hidden ? (EnumChatFormatting.DARK_GRAY + " [Hid]") : (EnumChatFormatting.GRAY + " " + dist + "m"));
				this.fontRendererObj.drawStringWithShadow(trimToPx(rowText, pw - 190), left + 15, ry + 5, 0xFFFFFF);

				drawFlatBtn(right - 166, ry + 2, 36, 13, isTarget ? (EnumChatFormatting.GREEN + "On") : (EnumChatFormatting.AQUA + "Nav"), mx, my, isTarget ? 0xAA174428 : 0xAA14344A);
				drawFlatBtn(right - 128, ry + 2, 28, 13, EnumChatFormatting.GOLD + "Copy", mx, my, 0xAA423012);
				drawFlatBtn(right - 98, ry + 2, 28, 13, EnumChatFormatting.YELLOW + "Chat", mx, my, 0xAA3A2E14);
				drawFlatBtn(right - 68, ry + 2, 34, 13, wp.hidden ? (EnumChatFormatting.GREEN + "Show") : (EnumChatFormatting.GRAY + "Hide"), mx, my, wp.hidden ? 0xAA163E28 : 0xAA242C3A);
				drawFlatBtn(right - 32, ry + 2, 20, 13, EnumChatFormatting.RED + "Del", mx, my, 0xAA4A1616);
				ry += rowH;
			}
		}
	}

	private void drawSettingsTab(int left, int top, int pw, int areaH, int mx, int my, McQueenHollowsConfig hc) {
		McQueenNavigationConfig nav = navCfg();
		if (hc == null || nav == null) return;
		int y = top + 6;
		int colW = (pw - 24) / 2;

		drawToggleRow(left + 8, y, colW, 16, "Waypoints", nav.waypointsEnabled, mx, my);
		drawToggleRow(left + 14 + colW, y, colW, 16, "Clean Pill Style", nav.cleanPillWaypoints, mx, my);
		y += 19;
		drawToggleRow(left + 8, y, colW, 16, "Nucleus Beacon", hc.nucleusEnabled, mx, my);
		drawToggleRow(left + 14 + colW, y, colW, 16, "Show Coords", nav.showCoords, mx, my);
		y += 19;
		drawToggleRow(left + 8, y, colW, 16, "Through-Walls Line", nav.tracerThroughWalls, mx, my);
		drawChoiceRow(left + 14 + colW, y, colW, 16, "Path Color", pathColorLabel(nav.pathfinderColorIndex), mx, my);
		y += 19;
		drawToggleRow(left + 8, y, colW, 16, "Auto-Hide Finished", hc.autoHideFinished, mx, my);
		drawToggleRow(left + 14 + colW, y, colW, 16, "Heat >= 85 Alarm", hc.heatAlarmEnabled, mx, my);
		y += 22;

		// Waypoint Size Slider (50% - 300%, default 60%)
		int pct = clampPct(nav.waypointSizePercent);
		this.fontRendererObj.drawStringWithShadow(
			EnumChatFormatting.WHITE + "Waypoint Size: " + EnumChatFormatting.AQUA + pct + "%"
				+ EnumChatFormatting.GRAY + "  (CH Structures & Gemstone Route)",
			left + 10, y, 0xFFFFFF);
		y += 13;

		int barX = left + 30;
		int barW = pw - 60;
		if (draggingSlider) {
			updateSliderFromMouse(mx, barX, barW, nav);
			pct = clampPct(nav.waypointSizePercent);
		}
		drawFlatBtn(left + 8, y - 2, 18, 14, EnumChatFormatting.WHITE + "-", mx, my, 0xAA202838);
		drawFlatBtn(left + pw - 26, y - 2, 18, 14, EnumChatFormatting.WHITE + "+", mx, my, 0xAA202838);

		drawFlatBox(barX, y + 1, barW, 8, 0xCC090D14, 0xAA6A7C94);
		float ratio = (pct - 50.0f) / 250.0f;
		int fillW = Math.max(4, Math.round(barW * ratio));
		drawRect(barX + 1, y + 2, barX + fillW - 1, y + 7, 0xEE3CC8FF);
		int knobX = barX + Math.max(2, Math.min(barW - 6, Math.round(barW * ratio) - 2));
		drawRect(knobX, y - 1, knobX + 4, y + 10, 0xFFFFFFFF);
		y += 20;

		// Live Preview Pill Box (matching Video 1 preview!)
		int prevH = Math.max(42, top + areaH - y - 6);
		drawFlatBox(left + 8, y, pw - 16, prevH, 0x88080B12, 0x775A6B82);
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + "Live Preview", left + 14, y + 4, 0x777777);

		float previewScale = Math.max(0.55f, Math.min(1.65f, pct / 100.0f));
		String sample = EnumChatFormatting.GRAY + "[1] " + EnumChatFormatting.AQUA + "Mines of Divan " + EnumChatFormatting.WHITE + "208m";
		int sw = this.fontRendererObj.getStringWidth(sample);
		int pillW = sw + 10;
		int pillH = 13;

		GlStateManager.pushMatrix();
		GlStateManager.translate(left + pw / 2.0f, y + prevH / 2.0f + 3.0f, 0.0f);
		GlStateManager.scale(previewScale, previewScale, 1.0f);
		drawFlatBox(-pillW / 2, -pillH / 2, pillW, pillH, 0xCC0D111A, 0xEE8CA4BE);
		this.fontRendererObj.drawStringWithShadow(sample, -sw / 2, -4, 0xFFFFFF);
		GlStateManager.popMatrix();
	}

	private void updateSliderFromMouse(int mx, int barX, int barW, McQueenNavigationConfig nav) {
		float t = Math.max(0.0f, Math.min(1.0f, (mx - barX) / (float) Math.max(1, barW)));
		int val = 50 + Math.round((t * 250.0f) / 5.0f) * 5;
		nav.waypointSizePercent = clampPct(val);
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		if (draggingSlider) {
			draggingSlider = false;
			if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int left = panelLeft();
		int top = panelTop();
		int pw = panelW();
		int ph = panelH();
		int right = left + pw;

		// Header tabs & buttons
		if (inRect(mouseX, mouseY, left + 8, top + 6, 54, 14)) { activeTab = 0; return; }
		if (inRect(mouseX, mouseY, left + 65, top + 6, 56, 14)) { activeTab = 1; return; }
		if (inRect(mouseX, mouseY, right - 66, top + 6, 40, 14)) { this.mc.displayGuiScreen(new McQueenWaypointWheelGui()); return; }
		if (inRect(mouseX, mouseY, right - 22, top + 6, 15, 14)) { this.mc.displayGuiScreen(null); return; }

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenHollowsConfig hc = hCfg();
		int bodyTop = top + 28;
		int areaH = ph - 32;

		if (activeTab == 0) {
			if (inRect(mouseX, mouseY, left + 8, bodyTop + 2, 54, 15)) {
				if (tracker != null) tracker.addManualWaypoint("Saved Spot");
				return;
			}
			if (inRect(mouseX, mouseY, left + 66, bodyTop + 2, 92, 15)) {
				this.mc.displayGuiScreen(new McQueenGemstoneRouteGui());
				return;
			}
			if (inRect(mouseX, mouseY, right - 78, bodyTop + 2, 70, 15)) {
				if (tracker != null) tracker.resetCurrentLobby(true);
				return;
			}

			int listTop = bodyTop + 22;
			int listH = Math.max(60, areaH - 26);
			List<McQueenCrystalTracker.Waypoint> wps = (tracker != null) ? tracker.getAllLobbyWaypointsForList() : java.util.Collections.<McQueenCrystalTracker.Waypoint>emptyList();
			int rowH = 19;
			int maxVis = Math.max(3, (listH - 6) / rowH);
			int ry = listTop + 4;
			for (int i = scroll; i < Math.min(wps.size(), scroll + maxVis); i++) {
				McQueenCrystalTracker.Waypoint wp = wps.get(i);
				if (inRect(mouseX, mouseY, right - 166, ry + 2, 36, 13)) {
					if (tracker != null) tracker.toggleManualTargetWaypoint(wp, true);
					return;
				}
				if (inRect(mouseX, mouseY, right - 128, ry + 2, 28, 13)) {
					if (tracker != null) tracker.copyWaypointToClipboard(wp);
					return;
				}
				if (inRect(mouseX, mouseY, right - 98, ry + 2, 28, 13)) {
					if (tracker != null) {
						String txt = tracker.formatWaypointCoordsText(wp);
						if (!txt.isEmpty()) this.mc.displayGuiScreen(new GuiChat(txt));
					}
					return;
				}
				if (inRect(mouseX, mouseY, right - 68, ry + 2, 34, 13)) {
					if (tracker != null) tracker.toggleHideWaypoint(wp);
					return;
				}
				if (inRect(mouseX, mouseY, right - 32, ry + 2, 20, 13)) {
					if (tracker != null) tracker.deleteWaypointPermanently(wp);
					return;
				}
				ry += rowH;
			}
		} else if (hc != null && navCfg() != null) {
			McQueenNavigationConfig nav = navCfg();
			int y = bodyTop + 6;
			int colW = (pw - 24) / 2;
			if (inRect(mouseX, mouseY, left + 8, y, colW, 16)) { nav.waypointsEnabled = !nav.waypointsEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, left + 14 + colW, y, colW, 16)) { nav.cleanPillWaypoints = !nav.cleanPillWaypoints; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 19;
			if (inRect(mouseX, mouseY, left + 8, y, colW, 16)) { hc.nucleusEnabled = !hc.nucleusEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, left + 14 + colW, y, colW, 16)) { nav.showCoords = !nav.showCoords; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 19;
			if (inRect(mouseX, mouseY, left + 8, y, colW, 16)) { nav.tracerThroughWalls = !nav.tracerThroughWalls; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, left + 14 + colW, y, colW, 16)) { nav.pathfinderColorIndex = (nav.pathfinderColorIndex + 1) % 5; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 19;
			if (inRect(mouseX, mouseY, left + 8, y, colW, 16)) { hc.autoHideFinished = !hc.autoHideFinished; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, left + 14 + colW, y, colW, 16)) { hc.heatAlarmEnabled = !hc.heatAlarmEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 35;

			int barX = left + 30;
			int barW = pw - 60;
			if (inRect(mouseX, mouseY, left + 8, y - 2, 18, 14)) {
				nav.waypointSizePercent = clampPct(nav.waypointSizePercent - 10);
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, left + pw - 26, y - 2, 18, 14)) {
				nav.waypointSizePercent = clampPct(nav.waypointSizePercent + 10);
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, barX - 2, y - 3, barW + 4, 16)) {
				draggingSlider = true;
				updateSliderFromMouse(mouseX, barX, barW, nav);
				NotEnoughUpdates.INSTANCE.saveConfig();
			}
		}
	}

	private static int clampPct(int v) {
		return Math.max(50, Math.min(300, v));
	}

	private static String pathColorLabel(int idx) {
		switch (idx) {
			case 1: return EnumChatFormatting.AQUA + "Cyan";
			case 2: return EnumChatFormatting.GOLD + "Gold";
			case 3: return EnumChatFormatting.GREEN + "Green";
			case 4: return EnumChatFormatting.LIGHT_PURPLE + "Pink";
			default: return EnumChatFormatting.WHITE + "White";
		}
	}

	private void drawToggleRow(int x, int y, int w, int h, String label, boolean on, int mx, int my) {
		boolean hov = inRect(mx, my, x, y, w, h);
		drawFlatBox(x, y, w, h, hov ? 0xBB1A2434 : 0x99121824, on ? 0xCC48E28A : 0x885C6C80);
		int ty = y + (h - 8) / 2;
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.WHITE + label, x + 6, ty, 0xFFFFFF);
		String state = on ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF");
		int sw = this.fontRendererObj.getStringWidth(state);
		this.fontRendererObj.drawStringWithShadow(state, x + w - sw - 6, ty, 0xFFFFFF);
	}

	private void drawChoiceRow(int x, int y, int w, int h, String label, String val, int mx, int my) {
		boolean hov = inRect(mx, my, x, y, w, h);
		drawFlatBox(x, y, w, h, hov ? 0xBB1A2434 : 0x99121824, hov ? 0xEE5CEBFF : 0xAA6A7C94);
		int ty = y + (h - 8) / 2;
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.WHITE + label, x + 6, ty, 0xFFFFFF);
		int sw = this.fontRendererObj.getStringWidth(val);
		this.fontRendererObj.drawStringWithShadow(val, x + w - sw - 6, ty, 0xFFFFFF);
	}

	private void drawFlatBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		drawFlatBox(x, y, w, h, hov ? (baseBg | 0x222222) : baseBg, hov ? 0xEE5CEBFF : 0xAA6A7C94);
		this.drawCenteredString(this.fontRendererObj, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
	}

	private void drawFlatBox(int x, int y, int w, int h, int fill, int border) {
		drawRect(x, y, x + w, y + h, fill);
		drawRect(x, y, x + w, y + 1, border);
		drawRect(x, y + h - 1, x + w, y + h, border);
		drawRect(x, y, x + 1, y + h, border);
		drawRect(x + w - 1, y, x + w, y + h, border);
		restoreGl();
	}

	private String trimToPx(String s, int maxPx) {
		if (this.fontRendererObj.getStringWidth(s) <= maxPx) return s;
		return this.fontRendererObj.trimStringToWidth(s, Math.max(12, maxPx - 6)) + "..";
	}

	private static void restoreGl() {
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.enableAlpha();
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
