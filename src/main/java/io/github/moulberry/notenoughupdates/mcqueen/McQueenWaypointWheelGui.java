package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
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
 * Clean Touch Radial Waypoint Selector (/wp or V key) with Universal All Tracers ON/OFF.
 */
public class McQueenWaypointWheelGui extends GuiScreen {

	private static class WheelEntry {
		final String label;
		final String sub;
		final McQueenCrystalTracker.Waypoint waypoint;
		final boolean isActive;
		int bx, by, pw, ph;
		String displayText;

		WheelEntry(String label, String sub, McQueenCrystalTracker.Waypoint wp, boolean active) {
			this.label = label;
			this.sub = sub;
			this.waypoint = wp;
			this.isActive = active;
		}
	}

	private boolean xyzModalOpen = false;
	private GuiTextField xField, yField, zField, nameField;
	private String xyzError = "";

	@Override
	public boolean doesGuiPauseGame() { return false; }

	private McQueenTracerConfig trCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints.tracer : null;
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

	private int ringRx() { return Math.min(138, Math.max(82, this.width / 2 - 64)); }
	private int ringRy() { return Math.min(72, Math.max(50, this.height / 2 - 48)); }

	private List<WheelEntry> buildLayoutEntries(int cx, int cy, int rx, int ry, int minY, int maxY) {
		List<WheelEntry> list = new ArrayList<WheelEntry>();
		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenCrystalTracker.Waypoint activeTarget = (tracker != null) ? tracker.getCurrentNavigationTarget(mc) : null;

		if (tracker != null) {
			List<McQueenCrystalTracker.Waypoint> wps = tracker.getNonNucleusActiveWaypoints();
			for (int i = 0; i < wps.size() && list.size() < 10; i++) {
				McQueenCrystalTracker.Waypoint wp = wps.get(i);
				String distStr = "";
				if (mc != null && mc.thePlayer != null) {
					int d = (int) Math.round(McQueenCrystalTracker.distance3D(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, wp.x + 0.5, wp.y + 0.5, wp.z + 0.5));
					distStr = d + "m";
				}
				boolean act = (activeTarget != null && wp.name != null && wp.name.equalsIgnoreCase(activeTarget.name));
				list.add(new WheelEntry(trimLabel(wp.name, 16), distStr, wp, act));
			}
		}

		int count = list.size();
		for (int i = 0; i < count; i++) {
			WheelEntry e = list.get(i);
			double ang = -Math.PI / 2.0 + (2.0 * Math.PI * i / count);
			int tx = cx + (int) Math.round(Math.cos(ang) * rx);
			int ty = cy + (int) Math.round(Math.sin(ang) * ry);
			String txt = (e.isActive ? EnumChatFormatting.GREEN : EnumChatFormatting.AQUA) + e.label
				+ (e.sub.isEmpty() ? "" : (EnumChatFormatting.GRAY + " " + e.sub));
			int pw = Math.min(122, Math.max(66, this.fontRendererObj.getStringWidth(txt) + 12));
			int ph = 18;
			e.displayText = trimToPx(txt, pw - 8);
			e.pw = pw;
			e.ph = ph;
			e.bx = Math.max(6, Math.min(this.width - pw - 6, tx - pw / 2));
			e.by = Math.max(minY, Math.min(maxY - ph, ty - ph / 2));
		}

		for (int pass = 0; pass < 4; pass++) {
			for (int i = 0; i < count; i++) {
				WheelEntry a = list.get(i);
				for (int j = i + 1; j < count; j++) {
					WheelEntry b = list.get(j);
					if (a.bx < b.bx + b.pw + 6 && a.bx + a.pw + 6 > b.bx
						&& a.by < b.by + b.ph + 6 && a.by + a.ph + 6 > b.by) {
						int push = (a.by + a.ph + 6 - b.by) / 2 + 1;
						a.by = Math.max(minY, a.by - push);
						b.by = Math.min(maxY - b.ph, b.by + push);
					}
				}
			}
		}
		return list;
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			if (xyzModalOpen) { xyzModalOpen = false; xyzError = ""; return; }
			this.mc.displayGuiScreen(null);
			return;
		}
		if (xyzModalOpen) {
			if (keyCode == Keyboard.KEY_RETURN) { submitXyzModal(); return; }
			if (nameField != null && nameField.isFocused()) nameField.textboxKeyTyped(typedChar, keyCode);
			else if (xField != null && xField.isFocused()) xField.textboxKeyTyped(typedChar, keyCode);
			else if (yField != null && yField.isFocused()) yField.textboxKeyTyped(typedChar, keyCode);
			else if (zField != null && zField.isFocused()) zField.textboxKeyTyped(typedChar, keyCode);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawRect(0, 0, this.width, this.height, 0x72060A12);
		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenTracerConfig tr = trCfg();
		boolean allTracersOn = (tr == null) || tr.allTracersEnabled;
		boolean paused = tracker != null && tracker.isNavigationPaused();

		int cx = this.width / 2;
		int cy = this.height / 2 - 4;
		int rx = ringRx();
		int ry = ringRy();
		int topY = 10;
		int botY = this.height - 24;

		this.drawCenteredString(this.fontRendererObj, buildHeader(tracker), cx, topY, 0xFFFFFF);
		drawEllipseOutline(cx, cy, rx, ry, 0.30f, 0.85f, 1.0f, 0.35f);

		List<WheelEntry> entries = buildLayoutEntries(cx, cy, rx, ry, topY + 14, botY - 8);
		for (int i = 0; i < entries.size(); i++) {
			WheelEntry e = entries.get(i);
			boolean hov = !xyzModalOpen && inRect(mouseX, mouseY, e.bx, e.by, e.pw, e.ph);
			int fill = e.isActive ? 0xCC163826 : (hov ? 0xCC1C2C44 : 0xB80E1420);
			int border = e.isActive ? 0xFF42F584 : (hov ? 0xFF5CEBFF : 0xAA6A7E96);
			drawPillBox(e.bx, e.by, e.pw, e.ph, fill, border);
			this.drawCenteredString(this.fontRendererObj, e.displayText, e.bx + e.pw / 2, e.by + 5, 0xFFFFFF);
		}

		drawPillBtn(cx - 48, cy - 18, 96, 16, EnumChatFormatting.WHITE + "Crystal Nucleus", mouseX, mouseY, !xyzModalOpen, 0xBB192338, 0xCC99AAEE);
		drawPillBtn(cx - 48, cy + 2, 96, 16, EnumChatFormatting.AQUA + "+ Custom XYZ...", mouseX, mouseY, !xyzModalOpen, 0xBB142A3A, 0xCC50D8FF);

		int totalW = 316;
		int bx = cx - totalW / 2;
		drawPillBtn(bx, botY, 48, 16, paused ? (EnumChatFormatting.GREEN + "Resume") : (EnumChatFormatting.YELLOW + "Pause"), mouseX, mouseY, !xyzModalOpen, 0xAA161C28, 0xAA6A7E96);
		drawPillBtn(bx + 52, botY, 42, 16, EnumChatFormatting.RED + "Stop", mouseX, mouseY, !xyzModalOpen, 0xAA3A1414, 0xAA9A4444);
		drawPillBtn(bx + 98, botY, 80, 16,
			allTracersOn ? (EnumChatFormatting.GREEN + "Tracers: ON") : (EnumChatFormatting.RED + "Tracers: OFF"),
			mouseX, mouseY, !xyzModalOpen, allTracersOn ? 0xAA143222 : 0xAA3E1414, allTracersOn ? 0xCC48E28A : 0xCCEE4444);
		drawPillBtn(bx + 182, botY, 68, 16, EnumChatFormatting.AQUA + "List (/wp l)", mouseX, mouseY, !xyzModalOpen, 0xAA142B3E, 0xCC4EC8F0);
		drawPillBtn(bx + 254, botY, 62, 16, EnumChatFormatting.LIGHT_PURPLE + "Routes", mouseX, mouseY, !xyzModalOpen, 0xAA261A3A, 0xCCBB77FF);

		if (xyzModalOpen) drawXyzModal(cx, cy, mouseX, mouseY);
		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawXyzModal(int cx, int cy, int mx, int my) {
		drawRect(0, 0, this.width, this.height, 0x88000000);
		drawPillBox(cx - 88, cy - 46, 176, 94, 0xEE0D121D, 0xFF5CEBFF);
		this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.AQUA + "Add Custom Waypoint", cx, cy - 40, 0xFFFFFF);
		drawFieldBox(nameField, "Name (optional)");
		drawFieldBox(xField, "X");
		drawFieldBox(yField, "Y");
		drawFieldBox(zField, "Z");
		if (!xyzError.isEmpty()) this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.RED + xyzError, cx, cy + 15, 0xFF5555);
		drawPillBtn(cx - 76, cy + 26, 72, 16, EnumChatFormatting.GREEN + "Navigate", mx, my, true, 0xCC163826, 0xFF42F584);
		drawPillBtn(cx + 4, cy + 26, 72, 16, EnumChatFormatting.RED + "Cancel", mx, my, true, 0xCC3A1616, 0xFFEE5555);
	}

	private void drawFieldBox(GuiTextField tf, String placeholder) {
		if (tf == null) return;
		drawPillBox(tf.xPosition - 2, tf.yPosition - 2, tf.width + 4, tf.height + 2, 0xCC090D14, tf.isFocused() ? 0xFF5CEBFF : 0x885C6C80);
		tf.drawTextBox();
		if (tf.getText().isEmpty() && !tf.isFocused()) {
			this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + placeholder, tf.xPosition + 2, tf.yPosition + 2, 0x777777);
		}
	}

	private void submitXyzModal() {
		try {
			double x = Double.parseDouble(xField.getText().trim());
			double y = Double.parseDouble(yField.getText().trim());
			double z = Double.parseDouble(zField.getText().trim());
			McQueenManager.getInstance().getTracker().setCustomTargetWaypoint(nameField.getText().trim(), x, y, z);
			xyzModalOpen = false;
			this.mc.displayGuiScreen(null);
		} catch (Exception e) {
			xyzError = "Enter valid X, Y, Z numbers!";
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int cx = this.width / 2;
		int cy = this.height / 2 - 4;
		if (xyzModalOpen) {
			if (nameField != null) nameField.mouseClicked(mouseX, mouseY, mouseButton);
			if (xField != null) xField.mouseClicked(mouseX, mouseY, mouseButton);
			if (yField != null) yField.mouseClicked(mouseX, mouseY, mouseButton);
			if (zField != null) zField.mouseClicked(mouseX, mouseY, mouseButton);
			if (inRect(mouseX, mouseY, cx - 76, cy + 26, 72, 16)) { submitXyzModal(); return; }
			if (inRect(mouseX, mouseY, cx + 4, cy + 26, 72, 16)) { xyzModalOpen = false; xyzError = ""; return; }
			return;
		}

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		int botY = this.height - 24;
		List<WheelEntry> entries = buildLayoutEntries(cx, cy, ringRx(), ringRy(), 24, botY - 8);
		for (int i = 0; i < entries.size(); i++) {
			WheelEntry e = entries.get(i);
			if (inRect(mouseX, mouseY, e.bx, e.by, e.pw, e.ph) && tracker != null) {
				tracker.toggleManualTargetWaypoint(e.waypoint, true);
				this.mc.displayGuiScreen(null);
				return;
			}
		}

		if (inRect(mouseX, mouseY, cx - 48, cy - 18, 96, 16) && tracker != null) {
			tracker.toggleManualTargetWaypoint(new McQueenCrystalTracker.Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false), true);
			this.mc.displayGuiScreen(null);
			return;
		}
		if (inRect(mouseX, mouseY, cx - 48, cy + 2, 96, 16)) {
			xyzModalOpen = true;
			xyzError = "";
			return;
		}

		int totalW = 316;
		int bx = cx - totalW / 2;
		if (inRect(mouseX, mouseY, bx, botY, 48, 16) && tracker != null) { tracker.toggleNavigationPaused(); return; }
		if (inRect(mouseX, mouseY, bx + 52, botY, 42, 16) && tracker != null) { tracker.stopNavigation(true); this.mc.displayGuiScreen(null); return; }
		if (inRect(mouseX, mouseY, bx + 98, botY, 80, 16)) {
			McQueenTracerConfig tr = trCfg();
			if (tr != null) {
				tr.allTracersEnabled = !tr.allTracersEnabled;
				NotEnoughUpdates.INSTANCE.saveConfig();
				McQueenCrystalTracker.sendChat("All Tracers: " + (tr.allTracersEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			}
			return;
		}
		if (inRect(mouseX, mouseY, bx + 182, botY, 68, 16)) { this.mc.displayGuiScreen(new McQueenWaypointListGui()); return; }
		if (inRect(mouseX, mouseY, bx + 254, botY, 62, 16)) { this.mc.displayGuiScreen(new McQueenGemstoneWheelGui()); }
	}

	private String buildHeader(McQueenCrystalTracker tracker) {
		if (tracker == null) return EnumChatFormatting.AQUA + "Waypoints";
		int day = tracker.getLobbyDay();
		String lob = tracker.getLobbyId();
		if (lob != null && !lob.isEmpty()) {
			return EnumChatFormatting.AQUA + lob + EnumChatFormatting.GRAY + " • " + EnumChatFormatting.WHITE + "Day " + day;
		}
		if (tracker.isInCrystalHollows()) {
			return EnumChatFormatting.AQUA + "Crystal Hollows" + EnumChatFormatting.GRAY + " • " + EnumChatFormatting.WHITE + "Day " + day;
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

	private static void drawEllipseOutline(int cx, int cy, int rx, int ry, float red, float grn, float blu, float alpha) {
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(red, grn, blu, alpha);
		GL11.glLineWidth(1.3f);
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION);
		for (int i = 0; i < 48; i++) {
			double a = 2.0 * Math.PI * i / 48.0;
			wr.pos(cx + Math.cos(a) * rx, cy + Math.sin(a) * ry, 0.0).endVertex();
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
