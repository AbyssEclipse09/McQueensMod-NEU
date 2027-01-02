package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenBeaconStyleConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

/**
 * Clean Waypoint List & Quick Settings GUI (/wp l).
 */
public class McQueenWaypointListGui extends GuiScreen {

	private int activeTab = 0; // 0 = Results, 1 = Settings
	private int scroll = 0;
	private int maxScroll = 0;
	private boolean shareAllToParty = false;
	private boolean draggingSlider = false;

	private int panelW() { return Math.min(358, Math.max(264, this.width - 14)); }
	private int panelH() { return Math.min(234, Math.max(192, this.height - 14)); }
	private int panelLeft() { return (this.width - panelW()) / 2; }
	private int panelTop() { return (this.height - panelH()) / 2; }

	@Override
	public boolean doesGuiPauseGame() { return false; }

	private McQueenNavigationConfig navCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints : null;
	}

	private McQueenBeaconStyleConfig bsCfg() {
		McQueenNavigationConfig n = navCfg();
		return (n != null) ? n.beacons : null;
	}

	private McQueenTracerConfig trCfg() {
		McQueenNavigationConfig n = navCfg();
		return (n != null) ? n.tracer : null;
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

		drawFlatBox(left, top, pw, ph, 0xD80D111A, 0xCC6B7D96);

		drawFlatBtn(left + 8, top + 6, 54, 14,
			(activeTab == 0 ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY) + "Results",
			mouseX, mouseY, activeTab == 0 ? 0xCC182D45 : 0x88161C26);
		drawFlatBtn(left + 65, top + 6, 56, 14,
			(activeTab == 1 ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY) + "Settings",
			mouseX, mouseY, activeTab == 1 ? 0xCC182D45 : 0x88161C26);

		String lob = (tracker != null && tracker.getLobbyId() != null && !tracker.getLobbyId().isEmpty())
			? (tracker.getLobbyId() + " • Day " + tracker.getLobbyDay())
			: (tracker != null && tracker.isInCrystalHollows() ? ("CH • Day " + tracker.getLobbyDay()) : "Waypoints");
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.GRAY + trimToPx(lob, pw - 210), left + 128, top + 9, 0xCCCCCC);

		drawFlatBtn(right - 66, top + 6, 40, 14, EnumChatFormatting.LIGHT_PURPLE + "Wheel", mouseX, mouseY, 0xAA281D3E);
		drawFlatBtn(right - 22, top + 6, 15, 14, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x993D1818);
		drawRect(left + 1, top + 24, right - 1, top + 25, 0x666B7D96);

		if (activeTab == 0) drawResultsTab(left, top + 28, pw, ph - 32, mouseX, mouseY, tracker);
		else drawSettingsTab(left, top + 28, pw, ph - 32, mouseX, mouseY);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawResultsTab(int left, int top, int pw, int areaH, int mx, int my, McQueenCrystalTracker tracker) {
		int right = left + pw;
		McQueenTracerConfig tr = trCfg();
		boolean allTracersOn = (tr == null) || tr.allTracersEnabled;

		drawFlatBtn(left + 8, top, 54, 15, EnumChatFormatting.GREEN + "Share All", mx, my, 0xAA163422);
		drawFlatBtn(left + 65, top, 40, 15,
			shareAllToParty ? (EnumChatFormatting.LIGHT_PURPLE + "Party") : (EnumChatFormatting.AQUA + "All"),
			mx, my, shareAllToParty ? 0xAA2B183E : 0xAA162E3C);
		drawFlatBtn(left + 109, top, 46, 15, EnumChatFormatting.YELLOW + "+ Here", mx, my, 0xAA302814);
		drawFlatBtn(left + 159, top, 76, 15,
			allTracersOn ? (EnumChatFormatting.GREEN + "Tracers: ON") : (EnumChatFormatting.RED + "Tracers: OFF"),
			mx, my, allTracersOn ? 0xAA143222 : 0xAA3E1414);
		drawFlatBtn(right - 48, top, 40, 15, EnumChatFormatting.RED + "Reset", mx, my, 0xAA3D1818);

		List<McQueenCrystalTracker.Waypoint> allWps = (tracker != null) ? tracker.getAllLobbyWaypointsForList() : java.util.Collections.<McQueenCrystalTracker.Waypoint>emptyList();
		int listTop = top + 20;
		int rowH = 22;
		int visibleRows = Math.max(3, (areaH - 24) / (rowH + 3));
		maxScroll = Math.max(0, allWps.size() - visibleRows);
		if (scroll > maxScroll) scroll = maxScroll;

		if (allWps.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "No waypoints discovered in this lobby yet.", left + pw / 2, listTop + 26, 0xAAAAAA);
			return;
		}

		for (int i = 0; i < visibleRows && (scroll + i) < allWps.size(); i++) {
			McQueenCrystalTracker.Waypoint wp = allWps.get(scroll + i);
			int ry = listTop + i * (rowH + 3);
			boolean isNav = tracker.isTargetedWaypoint(wp) && !tracker.isNavigationPaused();
			boolean isDone = tracker.isWaypointCrystalFinished(wp);

			drawFlatBox(left + 8, ry, pw - 16, rowH,
				wp.hidden ? 0x77121218 : (isNav ? 0xBB163226 : 0x99121824),
				isNav ? 0xFF48E28A : (wp.hidden ? 0x66555566 : 0x885C6C80));

			String tag = (wp.hidden ? (EnumChatFormatting.DARK_GRAY + "[Hidden] ") : "")
				+ (isDone ? (EnumChatFormatting.GREEN + "[Done] ") : "")
				+ (wp.hidden ? EnumChatFormatting.GRAY : EnumChatFormatting.WHITE) + wp.name
				+ EnumChatFormatting.GRAY + " (" + (int) Math.round(wp.x) + " " + (int) Math.round(wp.y) + " " + (int) Math.round(wp.z) + ")";
			this.fontRendererObj.drawStringWithShadow(trimToPx(tag, pw - 164), left + 13, ry + 7, 0xFFFFFF);

			drawFlatBtn(right - 144, ry + 3, 34, 16, isNav ? (EnumChatFormatting.YELLOW + "Stop") : (EnumChatFormatting.GREEN + "Nav"), mx, my, isNav ? 0xAA332912 : 0xAA163322);
			drawFlatBtn(right - 107, ry + 3, 38, 16, EnumChatFormatting.AQUA + "Share", mx, my, 0xAA162E3C);
			drawFlatBtn(right - 66, ry + 3, 34, 16, wp.hidden ? (EnumChatFormatting.GREEN + "Show") : (EnumChatFormatting.GRAY + "Hide"), mx, my, 0xAA1C202A);
			drawFlatBtn(right - 29, ry + 3, 18, 16, EnumChatFormatting.RED + "X", mx, my, 0xAA3E1818);
		}
	}

	private void drawSettingsTab(int left, int top, int pw, int areaH, int mx, int my) {
		McQueenNavigationConfig nav = navCfg();
		McQueenBeaconStyleConfig bs = bsCfg();
		McQueenTracerConfig tr = trCfg();
		if (nav == null || bs == null || tr == null) return;

		int colW = (pw - 24) / 2;
		int x1 = left + 8;
		int x2 = left + 16 + colW;
		int y = top + 2;

		drawToggleRow(x1, y, colW, 16, "All Tracers (Master)", tr.allTracersEnabled, mx, my);
		drawToggleRow(x2, y, colW, 16, "Biome Auto-Tracer", tr.autoBiomeTracer, mx, my);
		y += 20;

		drawToggleRow(x1, y, colW, 16, "Through-Walls Line", tr.tracerThroughWalls, mx, my);
		drawToggleRow(x2, y, colW, 16, "Show Collected Beacons", !bs.autoHideFinished, mx, my);
		y += 20;

		drawToggleRow(x1, y, colW, 16, "Enable Beacons", bs.beaconsEnabled, mx, my);
		drawChoiceRow(x2, y, colW, 16, "Beacon Style", beaconStyleLabel(bs.beaconStyleIndex), mx, my);
		y += 20;

		drawToggleRow(x1, y, colW, 16, "Nucleus Beacon", bs.nucleusEnabled, mx, my);
		drawToggleRow(x2, y, colW, 16, "Clean Pill Labels", nav.cleanPillWaypoints, mx, my);
		y += 20;

		drawToggleRow(x1, y, colW, 16, "Show Coordinates", nav.showCoords, mx, my);
		drawChoiceRow(x2, y, colW, 16, "Tracer Color", colorLabel(tr.tracerColorIndex), mx, my);
		y += 24;

		int sx = left + 8;
		int sw = pw - 16;
		if (draggingSlider) {
			float pct = Math.max(0.0f, Math.min(1.0f, (mx - sx) / (float) sw));
			nav.waypointSizePercent = 50 + Math.round(pct * 20.0f) * 10;
		}
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.WHITE + "Label Size: " + EnumChatFormatting.AQUA + nav.waypointSizePercent + "%", sx, y, 0xFFFFFF);
		y += 12;
		drawFlatBox(sx, y, sw, 10, 0xAA0C1018, 0xAA6A7C94);
		float ratio = Math.max(0.0f, Math.min(1.0f, (nav.waypointSizePercent - 50) / 200.0f));
		int knobX = sx + Math.round(ratio * (sw - 8));
		drawRect(sx + 1, y + 1, knobX + 4, y + 9, 0xAA38A8D8);
		drawRect(knobX, y - 1, knobX + 8, y + 11, 0xFF5CEBFF);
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

		if (inRect(mouseX, mouseY, left + 8, top + 6, 54, 14)) { activeTab = 0; return; }
		if (inRect(mouseX, mouseY, left + 65, top + 6, 56, 14)) { activeTab = 1; return; }
		if (inRect(mouseX, mouseY, right - 66, top + 6, 40, 14)) { this.mc.displayGuiScreen(new McQueenWaypointWheelGui()); return; }
		if (inRect(mouseX, mouseY, right - 22, top + 6, 15, 14)) { this.mc.displayGuiScreen(null); return; }

		int bodyTop = top + 28;
		int areaH = ph - 32;
		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();

		if (activeTab == 0) {
			if (inRect(mouseX, mouseY, left + 8, bodyTop, 54, 15) && tracker != null) { tracker.shareAllWaypoints(shareAllToParty); return; }
			if (inRect(mouseX, mouseY, left + 65, bodyTop, 40, 15)) { shareAllToParty = !shareAllToParty; return; }
			if (inRect(mouseX, mouseY, left + 109, bodyTop, 46, 15) && tracker != null) { tracker.addManualWaypoint("Custom"); return; }
			if (inRect(mouseX, mouseY, left + 159, bodyTop, 76, 15)) {
				McQueenTracerConfig tr = trCfg();
				if (tr != null) { tr.allTracersEnabled = !tr.allTracersEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); }
				return;
			}
			if (inRect(mouseX, mouseY, right - 48, bodyTop, 40, 15) && tracker != null) { tracker.resetCurrentLobby(true); return; }

			if (tracker == null) return;
			List<McQueenCrystalTracker.Waypoint> allWps = tracker.getAllLobbyWaypointsForList();
			int listTop = bodyTop + 20;
			int rowH = 22;
			int visibleRows = Math.max(3, (areaH - 24) / (rowH + 3));
			for (int i = 0; i < visibleRows && (scroll + i) < allWps.size(); i++) {
				McQueenCrystalTracker.Waypoint wp = allWps.get(scroll + i);
				int ry = listTop + i * (rowH + 3);
				if (inRect(mouseX, mouseY, right - 144, ry + 3, 34, 16)) { tracker.toggleManualTargetWaypoint(wp, true); return; }
				if (inRect(mouseX, mouseY, right - 107, ry + 3, 38, 16)) { tracker.shareWaypointToChat(wp); return; }
				if (inRect(mouseX, mouseY, right - 66, ry + 3, 34, 16)) { tracker.toggleHideWaypoint(wp); return; }
				if (inRect(mouseX, mouseY, right - 29, ry + 3, 18, 16)) { tracker.deleteWaypointPermanently(wp); return; }
			}
		} else {
			McQueenNavigationConfig nav = navCfg();
			McQueenBeaconStyleConfig bs = bsCfg();
			McQueenTracerConfig tr = trCfg();
			if (nav == null || bs == null || tr == null) return;
			int colW = (pw - 24) / 2;
			int x1 = left + 8;
			int x2 = left + 16 + colW;
			int y = bodyTop + 2;

			if (inRect(mouseX, mouseY, x1, y, colW, 16)) { tr.allTracersEnabled = !tr.allTracersEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 16)) { tr.autoBiomeTracer = !tr.autoBiomeTracer; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 20;
			if (inRect(mouseX, mouseY, x1, y, colW, 16)) { tr.tracerThroughWalls = !tr.tracerThroughWalls; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 16)) { bs.autoHideFinished = !bs.autoHideFinished; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 20;
			if (inRect(mouseX, mouseY, x1, y, colW, 16)) { bs.beaconsEnabled = !bs.beaconsEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 16)) { bs.beaconStyleIndex = (bs.beaconStyleIndex + 1) % 4; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 20;
			if (inRect(mouseX, mouseY, x1, y, colW, 16)) { bs.nucleusEnabled = !bs.nucleusEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 16)) { nav.cleanPillWaypoints = !nav.cleanPillWaypoints; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 20;
			if (inRect(mouseX, mouseY, x1, y, colW, 16)) { nav.showCoords = !nav.showCoords; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 16)) { tr.tracerColorIndex = (tr.tracerColorIndex + 1) % 5; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 36;
			if (inRect(mouseX, mouseY, left + 8, y - 4, pw - 16, 18)) { draggingSlider = true; }
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		if (draggingSlider) {
			draggingSlider = false;
			if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	private static String beaconStyleLabel(int idx) {
		switch (idx) {
			case 1: return EnumChatFormatting.LIGHT_PURPLE + "Orbital";
			case 2: return EnumChatFormatting.GRAY + "Vanilla";
			case 3: return EnumChatFormatting.RED + "Laser";
			default: return EnumChatFormatting.AQUA + "Radiant";
		}
	}

	private static String colorLabel(int idx) {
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
		this.fontRendererObj.drawStringWithShadow(state, x + w - this.fontRendererObj.getStringWidth(state) - 6, ty, 0xFFFFFF);
	}

	private void drawChoiceRow(int x, int y, int w, int h, String label, String val, int mx, int my) {
		boolean hov = inRect(mx, my, x, y, w, h);
		drawFlatBox(x, y, w, h, hov ? 0xBB1A2434 : 0x99121824, hov ? 0xEE5CEBFF : 0xAA6A7C94);
		int ty = y + (h - 8) / 2;
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.WHITE + label, x + 6, ty, 0xFFFFFF);
		this.fontRendererObj.drawStringWithShadow(val, x + w - this.fontRendererObj.getStringWidth(val) - 6, ty, 0xFFFFFF);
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
