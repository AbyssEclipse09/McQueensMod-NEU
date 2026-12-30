package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Video 1 Style Radial Quick-Nav Waypoint Selector (/mq wp, /mq nav, or V keybind).
 * - Opens cleanly over the live world with NO heavy dark backdrop.
 * - Shows active lobby tag (ch-1 • Day 6) in header.
 * - Circular ring of dark outlined pills for discovered CH structures + saved Gemstone Routes.
 * - Center quick buttons: 'Nucleus' & 'XYZ...' (inline custom coordinate prompt).
 * - Bottom control strip: 'Pause', 'Stop', and 'Waypoints & Routes'.
 */
public class McQueenWaypointWheelGui extends GuiScreen {

	private static class WheelEntry {
		final String label;
		final String sub;
		final McQueenCrystalTracker.Waypoint waypoint;
		final String gemstoneRouteName;
		final boolean isActive;

		WheelEntry(String label, String sub, McQueenCrystalTracker.Waypoint wp, String grName, boolean active) {
			this.label = label;
			this.sub = sub;
			this.waypoint = wp;
			this.gemstoneRouteName = grName;
			this.isActive = active;
		}
	}

	private boolean xyzModalOpen = false;
	private GuiTextField xField;
	private GuiTextField yField;
	private GuiTextField zField;
	private GuiTextField nameField;
	private String xyzError = "";

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void initGui() {
		super.initGui();
		Keyboard.enableRepeatEvents(true);
		int cx = this.width / 2;
		int cy = this.height / 2;
		this.nameField = new GuiTextField(0, this.fontRendererObj, cx - 76, cy - 26, 152, 14);
		this.xField = new GuiTextField(1, this.fontRendererObj, cx - 76, cy - 2, 46, 14);
		this.yField = new GuiTextField(2, this.fontRendererObj, cx - 23, cy - 2, 46, 14);
		this.zField = new GuiTextField(3, this.fontRendererObj, cx + 30, cy - 2, 46, 14);
		for (GuiTextField tf : new GuiTextField[]{nameField, xField, yField, zField}) {
			tf.setEnableBackgroundDrawing(false);
			tf.setTextColor(0xFFFFFF);
			tf.setMaxStringLength(22);
		}
		if (mc != null && mc.thePlayer != null) {
			xField.setText(String.valueOf((int) Math.floor(mc.thePlayer.posX)));
			yField.setText(String.valueOf((int) Math.floor(mc.thePlayer.posY)));
			zField.setText(String.valueOf((int) Math.floor(mc.thePlayer.posZ)));
		}
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (xyzModalOpen) {
			if (nameField != null) nameField.updateCursorCounter();
			if (xField != null) xField.updateCursorCounter();
			if (yField != null) yField.updateCursorCounter();
			if (zField != null) zField.updateCursorCounter();
		}
	}

	private List<WheelEntry> buildEntries() {
		List<WheelEntry> list = new ArrayList<WheelEntry>();
		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenCrystalTracker.Waypoint activeTarget = (tracker != null) ? tracker.getLastTargetedWaypoint() : null;

		if (tracker != null) {
			List<McQueenCrystalTracker.Waypoint> wps = tracker.getNonNucleusActiveWaypoints();
			for (int i = 0; i < wps.size() && list.size() < 8; i++) {
				McQueenCrystalTracker.Waypoint wp = wps.get(i);
				String distStr = "";
				if (mc != null && mc.thePlayer != null) {
					int d = (int) Math.round(McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, wp.x + 0.5, wp.y + 0.5, wp.z + 0.5));
					distStr = d + "m";
				}
				boolean act = (activeTarget != null && wp.name != null && wp.name.equalsIgnoreCase(activeTarget.name));
				list.add(new WheelEntry(trimLabel(wp.name, 16), distStr, wp, null, act));
			}
		}

		// Also include up to 4 saved Gemstone Routes directly on the Radial Wheel!
		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();
		List<String> grNames = gr.getRouteNames();
		String activeGr = gr.getActiveRouteName();
		for (int i = 0; i < grNames.size() && list.size() < 10; i++) {
			String rn = grNames.get(i);
			boolean act = gr.isEnabled() && rn.equalsIgnoreCase(activeGr);
			list.add(new WheelEntry("GR: " + trimLabel(rn, 12), gr.getRouteSize(rn) + " pads", null, rn, act));
		}
		return list;
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		int cx = this.width / 2;
		int cy = this.height / 2 - 4;
		int ringR = Math.min(82, Math.max(54, Math.min(this.width, this.height) / 3 - 10));

		// Top Lobby Tag Header (ch-1 • Day 6)
		String lobbyTag = buildLobbyHeader(tracker);
		int lw = this.fontRendererObj.getStringWidth(lobbyTag);
		drawPillBox(cx - lw / 2 - 7, Math.max(6, cy - ringR - 30), lw + 14, 15, 0xCC0D111A, 0xCC7098B8);
		this.fontRendererObj.drawStringWithShadow(lobbyTag, cx - lw / 2, Math.max(6, cy - ringR - 30) + 4, 0xFFFFFF);

		// Minimal translucent ring guide
		drawCircleOutline(cx, cy, ringR, 0.72f, 0.85f, 0.96f, 0.48f);
		drawCircleOutline(cx, cy, 34, 0.55f, 0.72f, 0.88f, 0.35f);

		List<WheelEntry> entries = buildEntries();
		int count = entries.size();
		if (count == 0) {
			String empty = EnumChatFormatting.GRAY + "No CH structures found yet";
			int ew = this.fontRendererObj.getStringWidth(empty);
			drawPillBox(cx - ew / 2 - 6, cy - ringR - 10, ew + 12, 14, 0xB80E121B, 0x99607085);
			this.fontRendererObj.drawStringWithShadow(empty, cx - ew / 2, cy - ringR - 7, 0xCCCCCC);
		} else {
			for (int i = 0; i < count; i++) {
				WheelEntry e = entries.get(i);
				double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / count);
				int px = (int) Math.round(cx + Math.cos(angle) * ringR);
				int py = (int) Math.round(cy + Math.sin(angle) * ringR);

				String txt = (e.gemstoneRouteName != null ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.WHITE)
					+ e.label + (e.sub.isEmpty() ? "" : (" " + EnumChatFormatting.GRAY + e.sub));
				int pw = Math.min(118, Math.max(58, this.fontRendererObj.getStringWidth(txt) + 12));
				int ph = 15;
				int bx = px - pw / 2;
				int by = py - ph / 2;
				boolean hov = !xyzModalOpen && inRect(mouseX, mouseY, bx, by, pw, ph);

				int fill = hov ? 0xDD1A2C42 : (e.isActive ? 0xCC163326 : 0xBF0E121B);
				int border = hov ? 0xFF4BE8FF : (e.isActive ? 0xEE44EE88 : 0xAA8A9AB0);
				drawPillBox(bx, by, pw, ph, fill, border);
				this.drawCenteredString(this.fontRendererObj, trimToPx(txt, pw - 6), bx + pw / 2, by + 4, 0xFFFFFF);
			}
		}

		// Center Quick Buttons: Nucleus + XYZ...
		drawPillBtn(cx - 28, cy - 16, 56, 14, EnumChatFormatting.LIGHT_PURPLE + "Nucleus", mouseX, mouseY, !xyzModalOpen, 0xCC1B1633, 0xCC9A7AE6);
		drawPillBtn(cx - 28, cy + 2, 56, 14, EnumChatFormatting.AQUA + "XYZ...", mouseX, mouseY, !xyzModalOpen, 0xCC122634, 0xCC58BFE6);

		// Bottom Control Strip: Pause | Stop | Waypoints & Routes
		int stripY = Math.min(this.height - 24, cy + ringR + 20);
		boolean paused = (tracker != null && tracker.isNavigationPaused());
		drawPillBtn(cx - 98, stripY, 48, 15,
			(paused ? EnumChatFormatting.GREEN + "Resume" : EnumChatFormatting.YELLOW + "Pause"),
			mouseX, mouseY, !xyzModalOpen, paused ? 0xCC173D26 : 0xCC3B3014, 0xAAA0B0C4);
		drawPillBtn(cx - 46, stripY, 40, 15, EnumChatFormatting.RED + "Stop", mouseX, mouseY, !xyzModalOpen, 0xCC3D1818, 0xAAA0B0C4);
		drawPillBtn(cx - 2, stripY, 100, 15, EnumChatFormatting.WHITE + "Waypoints & Routes", mouseX, mouseY, !xyzModalOpen, 0xCC162030, 0xAAA0B0C4);

		// Inline XYZ Coordinate Modal
		if (xyzModalOpen) {
			drawXyzModal(cx, this.height / 2, mouseX, mouseY);
		}

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawXyzModal(int cx, int cy, int mx, int my) {
		int mw = 176, mh = 92;
		int left = cx - mw / 2;
		int top = cy - mh / 2;
		drawPillBox(left, top, mw, mh, 0xEE0C1018, 0xEE58C8F5);
		this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.AQUA + "" + EnumChatFormatting.BOLD + "Navigate to Custom XYZ", cx, top + 6, 0xFFFFFF);

		// Name field
		drawFieldBox(cx - 78, cy - 28, 156, 15, nameField, "Label (optional)");
		// X, Y, Z fields
		drawFieldBox(cx - 78, cy - 4, 48, 15, xField, "X");
		drawFieldBox(cx - 25, cy - 4, 48, 15, yField, "Y");
		drawFieldBox(cx + 28, cy - 4, 48, 15, zField, "Z");

		if (!xyzError.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.RED + xyzError, cx, cy + 14, 0xFF5555);
		}
		drawPillBtn(cx - 72, top + mh - 20, 68, 15, EnumChatFormatting.GREEN + "Navigate", mx, my, true, 0xCC164028, 0xCC4BE68A);
		drawPillBtn(cx + 4, top + mh - 20, 68, 15, EnumChatFormatting.GRAY + "Cancel", mx, my, true, 0xCC242936, 0xAA8A9AB0);
	}

	private void drawFieldBox(int x, int y, int w, int h, GuiTextField tf, String hint) {
		boolean foc = tf != null && tf.isFocused();
		drawPillBox(x, y, w, h, 0xEE080B12, foc ? 0xFF4BE8FF : 0xAA5A6B82);
		if (tf != null) {
			tf.xPosition = x + 4;
			tf.yPosition = y + 4;
			tf.width = w - 8;
			tf.drawTextBox();
			restoreGl();
			if (tf.getText().isEmpty() && !foc) {
				this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + hint, x + 4, y + 4, 0x777777);
			}
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			if (xyzModalOpen) {
				xyzModalOpen = false;
				xyzError = "";
				return;
			}
			this.mc.displayGuiScreen(null);
			return;
		}
		if (xyzModalOpen) {
			if (keyCode == Keyboard.KEY_RETURN || keyCode == 156) {
				submitCustomXyz();
				return;
			}
			if (nameField != null && nameField.isFocused()) nameField.textboxKeyTyped(typedChar, keyCode);
			else if (xField != null && xField.isFocused()) xField.textboxKeyTyped(typedChar, keyCode);
			else if (yField != null && yField.isFocused()) yField.textboxKeyTyped(typedChar, keyCode);
			else if (zField != null && zField.isFocused()) zField.textboxKeyTyped(typedChar, keyCode);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int cx = this.width / 2;
		int cy = this.height / 2 - 4;

		if (xyzModalOpen) {
			int my = this.height / 2;
			int mh = 92;
			int top = my - mh / 2;
			focusFieldOnClick(nameField, mouseX, mouseY, cx - 78, my - 28, 156, 15, mouseButton);
			focusFieldOnClick(xField, mouseX, mouseY, cx - 78, my - 4, 48, 15, mouseButton);
			focusFieldOnClick(yField, mouseX, mouseY, cx - 25, my - 4, 48, 15, mouseButton);
			focusFieldOnClick(zField, mouseX, mouseY, cx + 28, my - 4, 48, 15, mouseButton);

			if (inRect(mouseX, mouseY, cx - 72, top + mh - 20, 68, 15)) {
				submitCustomXyz();
				return;
			}
			if (inRect(mouseX, mouseY, cx + 4, top + mh - 20, 68, 15)) {
				xyzModalOpen = false;
				xyzError = "";
				return;
			}
			return;
		}

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		int ringR = Math.min(82, Math.max(54, Math.min(this.width, this.height) / 3 - 10));

		// Center Nucleus & XYZ...
		if (inRect(mouseX, mouseY, cx - 28, cy - 16, 56, 14)) {
			if (tracker != null) {
				tracker.setManualTargetWaypoint(new McQueenCrystalTracker.Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false), true);
			}
			this.mc.displayGuiScreen(null);
			return;
		}
		if (inRect(mouseX, mouseY, cx - 28, cy + 2, 56, 14)) {
			xyzModalOpen = true;
			xyzError = "";
			if (xField != null) xField.setFocused(true);
			return;
		}

		// Bottom Strip: Pause | Stop | Waypoints & Routes
		int stripY = Math.min(this.height - 24, cy + ringR + 20);
		if (inRect(mouseX, mouseY, cx - 98, stripY, 48, 15)) {
			if (tracker != null) tracker.toggleNavigationPaused();
			return;
		}
		if (inRect(mouseX, mouseY, cx - 46, stripY, 40, 15)) {
			if (tracker != null) tracker.stopNavigation(true);
			this.mc.displayGuiScreen(null);
			return;
		}
		if (inRect(mouseX, mouseY, cx - 2, stripY, 100, 15)) {
			this.mc.displayGuiScreen(new McQueenWaypointListGui());
			return;
		}

		// Radial Slices
		List<WheelEntry> entries = buildEntries();
		int count = entries.size();
		for (int i = 0; i < count; i++) {
			WheelEntry e = entries.get(i);
			double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / count);
			int px = (int) Math.round(cx + Math.cos(angle) * ringR);
			int py = (int) Math.round(cy + Math.sin(angle) * ringR);
			String txt = (e.gemstoneRouteName != null ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.WHITE)
				+ e.label + (e.sub.isEmpty() ? "" : (" " + EnumChatFormatting.GRAY + e.sub));
			int pw = Math.min(118, Math.max(58, this.fontRendererObj.getStringWidth(txt) + 12));
			int ph = 15;
			int bx = px - pw / 2;
			int by = py - ph / 2;
			if (inRect(mouseX, mouseY, bx, by, pw, ph)) {
				if (e.waypoint != null && tracker != null) {
					tracker.setManualTargetWaypoint(e.waypoint, true);
				} else if (e.gemstoneRouteName != null) {
					McQueenGemstoneRoute.getInstance().loadRoute(e.gemstoneRouteName, true);
				}
				this.mc.displayGuiScreen(null);
				return;
			}
		}
	}

	private void focusFieldOnClick(GuiTextField tf, int mx, int my, int x, int y, int w, int h, int btn) {
		if (tf == null) return;
		boolean hit = inRect(mx, my, x, y, w, h);
		tf.setFocused(hit);
		if (hit) tf.mouseClicked(mx, my, btn);
	}

	private void submitCustomXyz() {
		try {
			double x = Double.parseDouble(xField.getText().trim());
			double y = Double.parseDouble(yField.getText().trim());
			double z = Double.parseDouble(zField.getText().trim());
			String lbl = (nameField != null) ? nameField.getText().trim() : "";
			McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
			if (tracker != null) {
				tracker.setCustomTargetWaypoint(lbl, x, y, z);
			}
			xyzModalOpen = false;
			this.mc.displayGuiScreen(null);
		} catch (Exception ex) {
			xyzError = "Enter valid numbers for X, Y, Z";
		}
	}

	private static String buildLobbyHeader(McQueenCrystalTracker tracker) {
		if (tracker == null) return EnumChatFormatting.AQUA + "Quick-Nav";
		String lid = tracker.getLobbyId();
		int day = tracker.getLobbyDay();
		if (lid != null && !lid.isEmpty()) {
			return EnumChatFormatting.AQUA + lid + EnumChatFormatting.GRAY + " \u2022 " + EnumChatFormatting.WHITE + "Day " + day;
		}
		if (tracker.isInCrystalHollows()) {
			return EnumChatFormatting.AQUA + "Crystal Hollows" + EnumChatFormatting.GRAY + " \u2022 " + EnumChatFormatting.WHITE + "Day " + day;
		}
		return EnumChatFormatting.AQUA + "Quick-Nav Waypoints";
	}

	private void drawPillBtn(int x, int y, int w, int h, String label, int mx, int my, boolean allowHover, int fill, int border) {
		boolean hov = allowHover && inRect(mx, my, x, y, w, h);
		drawPillBox(x, y, w, h, hov ? (fill | 0x222222) : fill, hov ? 0xFF5CEBFF : border);
		this.drawCenteredString(this.fontRendererObj, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
	}

	private void drawPillBox(int x, int y, int w, int h, int fill, int border) {
		drawRect(x, y, x + w, y + h, fill);
		drawRect(x, y, x + w, y + 1, border);
		drawRect(x, y + h - 1, x + w, y + h, border);
		drawRect(x, y, x + 1, y + h, border);
		drawRect(x + w - 1, y, x + w, y + h, border);
		restoreGl();
	}

	private static void drawCircleOutline(int cx, int cy, int r, float red, float grn, float blu, float alpha) {
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(red, grn, blu, alpha);
		GL11.glLineWidth(1.4f);
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION);
		int segs = 44;
		for (int i = 0; i < segs; i++) {
			double a = 2.0 * Math.PI * i / segs;
			wr.pos(cx + Math.cos(a) * r, cy + Math.sin(a) * r, 0.0).endVertex();
		}
		tess.draw();
		GL11.glLineWidth(1.0f);
		restoreGl();
	}

	private String trimToPx(String s, int maxPx) {
		if (this.fontRendererObj.getStringWidth(s) <= maxPx) return s;
		return this.fontRendererObj.trimStringToWidth(s, Math.max(12, maxPx - 6)) + "..";
	}

	private static String trimLabel(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 1) + ".");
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
