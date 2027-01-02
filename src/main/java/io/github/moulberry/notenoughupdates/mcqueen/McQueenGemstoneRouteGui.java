package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGemstoneRoutesConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

/**
 * Unified Gemstone Route List & Settings GUI (/gr l), matching /wp l layout.
 */
public class McQueenGemstoneRouteGui extends GuiScreen {

	private int activeTab = 0; // 0 = Routes, 1 = Settings
	private int scroll = 0;
	private int maxScroll = 0;
	private GuiTextField nameField;

	private int panelW() { return Math.min(358, Math.max(264, this.width - 14)); }
	private int panelH() { return Math.min(234, Math.max(192, this.height - 14)); }
	private int panelLeft() { return (this.width - panelW()) / 2; }
	private int panelTop() { return (this.height - panelH()) / 2; }

	@Override
	public boolean doesGuiPauseGame() { return false; }

	private McQueenGemstoneRoutesConfig grCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.gemstoneRoutes : null;
	}

	private McQueenTracerConfig trCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints.tracer : null;
	}

	@Override
	public void initGui() {
		super.initGui();
		Keyboard.enableRepeatEvents(true);
		int left = panelLeft();
		int top = panelTop();
		this.nameField = new GuiTextField(0, this.fontRendererObj, left + 10, top + 31, Math.max(84, panelW() - 210), 13);
		this.nameField.setEnableBackgroundDrawing(false);
		this.nameField.setTextColor(0xFFFFFF);
		this.nameField.setMaxStringLength(24);
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		Keyboard.enableRepeatEvents(false);
		if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (nameField != null) nameField.updateCursorCounter();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int w = Mouse.getEventDWheel();
		if (w != 0 && activeTab == 0) {
			scroll += (w > 0) ? -1 : 1;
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
		if (activeTab == 0 && nameField != null && nameField.isFocused()) {
			if (keyCode == Keyboard.KEY_RETURN) {
				McQueenGemstoneRoute.getInstance().importFromClipboard(nameField.getText().trim(), true);
				nameField.setText("");
				return;
			}
			nameField.textboxKeyTyped(typedChar, keyCode);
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

		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();

		drawFlatBox(left, top, pw, ph, 0xD80D111A, 0xCC7B6B9E);

		drawFlatBtn(left + 8, top + 6, 54, 14,
			(activeTab == 0 ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.GRAY) + "Routes",
			mouseX, mouseY, activeTab == 0 ? 0xCC2A1D42 : 0x88161C26);
		drawFlatBtn(left + 65, top + 6, 56, 14,
			(activeTab == 1 ? EnumChatFormatting.LIGHT_PURPLE : EnumChatFormatting.GRAY) + "Settings",
			mouseX, mouseY, activeTab == 1 ? 0xCC2A1D42 : 0x88161C26);

		String act = gr.getActiveRouteName();
		String tag = (act != null && !act.isEmpty())
			? (act + " #" + (gr.getCurrentIndex() + 1) + "/" + Math.max(1, gr.getActivePoints().size()))
			: "Gemstone Routes";
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.GRAY + trimToPx(tag, pw - 210), left + 126, top + 9, 0xCCCCCC);

		drawFlatBtn(right - 66, top + 6, 40, 14, EnumChatFormatting.AQUA + "Wheel", mouseX, mouseY, 0xAA162B3D);
		drawFlatBtn(right - 22, top + 6, 15, 14, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x993D1818);
		drawRect(left + 1, top + 24, right - 1, top + 25, 0x667B6B9E);

		if (activeTab == 0) drawRoutesTab(left, top + 28, pw, ph - 32, mouseX, mouseY, gr);
		else drawSettingsTab(left, top + 28, pw, ph - 32, mouseX, mouseY, gr);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawRoutesTab(int left, int top, int pw, int areaH, int mx, int my, McQueenGemstoneRoute gr) {
		int right = left + pw;
		int fieldW = Math.max(76, pw - 216);
		if (nameField != null) {
			nameField.xPosition = left + 10;
			nameField.yPosition = top + 3;
			nameField.width = fieldW;
		}
		drawFlatBox(left + 8, top, fieldW + 4, 15, 0xAA0A0E16, (nameField != null && nameField.isFocused()) ? 0xFFCC77FF : 0x885A6A82);
		if (nameField != null) {
			nameField.drawTextBox();
			if (nameField.getText().isEmpty() && !nameField.isFocused()) {
				this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + "Route name...", left + 12, top + 4, 0x777777);
			}
		}

		int bx = left + fieldW + 16;
		drawFlatBtn(bx, top, 46, 15, EnumChatFormatting.GREEN + "Paste", mx, my, 0xAA163420);
		drawFlatBtn(bx + 50, top, 46, 15, EnumChatFormatting.AQUA + "Copy", mx, my, 0xAA162E3C);
		drawFlatBtn(bx + 100, top, 44, 15, EnumChatFormatting.YELLOW + "+ Pad", mx, my, 0xAA322914);
		drawFlatBtn(bx + 148, top, 44, 15, gr.isEnabled() ? (EnumChatFormatting.RED + "Off") : (EnumChatFormatting.GREEN + "On"), mx, my, 0xAA3A1818);

		List<String> names = gr.getRouteNames();
		String active = gr.getActiveRouteName();
		int listTop = top + 20;
		int rowH = 22;
		int visibleRows = Math.max(3, (areaH - 36) / (rowH + 3));
		maxScroll = Math.max(0, names.size() - visibleRows);
		if (scroll > maxScroll) scroll = maxScroll;

		if (names.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "Copy a Skytils/Coleweight/Soopy route and tap Paste!", left + pw / 2, listTop + 26, 0xAAAAAA);
		} else {
			for (int i = 0; i < visibleRows && (scroll + i) < names.size(); i++) {
				String rn = names.get(scroll + i);
				boolean isAct = rn.equals(active) && gr.isEnabled();
				int ry = listTop + i * (rowH + 3);
				drawFlatBox(left + 8, ry, pw - 16, rowH, isAct ? 0xBB183226 : 0x99121824, isAct ? 0xFF48E28A : 0x885C6C80);
				String title = (isAct ? EnumChatFormatting.GREEN + "▶ " : EnumChatFormatting.LIGHT_PURPLE + "") + trimToPx(rn, pw - 166)
					+ EnumChatFormatting.GRAY + " (" + gr.getRouteSize(rn) + " pads)";
				this.fontRendererObj.drawStringWithShadow(title, left + 14, ry + 7, 0xFFFFFF);

				drawFlatBtn(right - 134, ry + 3, 42, 16, isAct ? (EnumChatFormatting.YELLOW + "Hide") : (EnumChatFormatting.GREEN + "Load"), mx, my, isAct ? 0xAA332912 : 0xAA163322);
				drawFlatBtn(right - 88, ry + 3, 40, 16, EnumChatFormatting.AQUA + "Copy", mx, my, 0xAA162E3C);
				drawFlatBtn(right - 44, ry + 3, 32, 16, EnumChatFormatting.RED + "Del", mx, my, 0xAA3E1818);
			}
		}

		String st = gr.getLastStatusMessage();
		if (st != null && !st.isEmpty()) {
			this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.GRAY + trimToPx(st, pw - 16), left + 8, top + areaH - 11, 0xAAAAAA);
		}
	}

	private void drawSettingsTab(int left, int top, int pw, int areaH, int mx, int my, McQueenGemstoneRoute gr) {
		McQueenGemstoneRoutesConfig grc = grCfg();
		McQueenTracerConfig tr = trCfg();
		int colW = (pw - 24) / 2;
		int x1 = left + 8;
		int x2 = left + 16 + colW;
		int y = top + 4;

		drawToggleRow(x1, y, colW, 18, "All Tracers (Master)", tr == null || tr.allTracersEnabled, mx, my);
		drawToggleRow(x2, y, colW, 18, "Route Overlay", gr.isEnabled(), mx, my);
		y += 22;

		drawToggleRow(x1, y, colW, 18, "Show Route Lines", gr.isShowLines(), mx, my);
		drawToggleRow(x2, y, colW, 18, "Through-Walls Lines", grc != null && grc.routeThroughWalls, mx, my);
		y += 22;

		drawToggleRow(x1, y, colW, 18, "Show Pad Boxes", gr.isShowBoxes(), mx, my);
		drawToggleRow(x2, y, colW, 18, "Show Pad Numbers", gr.isShowNumbers(), mx, my);
		y += 22;

		drawToggleRow(x1, y, colW, 18, "Auto-Advance Pads", gr.isAutoAdvance(), mx, my);
		drawToggleRow(x2, y, colW, 18, "Only In CH", gr.isOnlyInCrystalHollows(), mx, my);
		y += 22;

		drawToggleRow(x1, y, colW, 18, "Route HUD", gr.isShowHud(), mx, my);
		drawToggleRow(x2, y, colW, 18, "Setup Mode (LOS)", gr.isSetupMode(), mx, my);
		y += 22;
		drawFlatBtn(x1, y, pw - 16, 18, EnumChatFormatting.AQUA + "Snap To Nearest Pad", mx, my, 0xAA162E3C);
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
		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();

		if (inRect(mouseX, mouseY, left + 8, top + 6, 54, 14)) { activeTab = 0; return; }
		if (inRect(mouseX, mouseY, left + 65, top + 6, 56, 14)) { activeTab = 1; return; }
		if (inRect(mouseX, mouseY, right - 66, top + 6, 40, 14)) { this.mc.displayGuiScreen(new McQueenGemstoneWheelGui()); return; }
		if (inRect(mouseX, mouseY, right - 22, top + 6, 15, 14)) { this.mc.displayGuiScreen(null); return; }

		int bodyTop = top + 28;
		int areaH = ph - 32;

		if (activeTab == 0) {
			if (nameField != null) nameField.mouseClicked(mouseX, mouseY, mouseButton);
			int fieldW = Math.max(76, pw - 216);
			int bx = left + fieldW + 16;
			if (inRect(mouseX, mouseY, bx, bodyTop, 46, 15)) {
				gr.importFromClipboard(nameField != null ? nameField.getText().trim() : "", true);
				if (nameField != null) nameField.setText("");
				return;
			}
			if (inRect(mouseX, mouseY, bx + 50, bodyTop, 46, 15)) { gr.exportActiveRouteToClipboard(true); return; }
			if (inRect(mouseX, mouseY, bx + 100, bodyTop, 44, 15)) { gr.addPadAtFeet(true); return; }
			if (inRect(mouseX, mouseY, bx + 148, bodyTop, 44, 15)) { gr.toggleEnabled(); return; }

			List<String> names = gr.getRouteNames();
			String active = gr.getActiveRouteName();
			int listTop = bodyTop + 20;
			int rowH = 22;
			int visibleRows = Math.max(3, (areaH - 36) / (rowH + 3));
			for (int i = 0; i < visibleRows && (scroll + i) < names.size(); i++) {
				String rn = names.get(scroll + i);
				boolean isAct = rn.equals(active) && gr.isEnabled();
				int ry = listTop + i * (rowH + 3);
				if (inRect(mouseX, mouseY, right - 134, ry + 3, 42, 16)) {
					if (isAct) gr.setEnabled(false);
					else gr.loadRoute(rn, true);
					return;
				}
				if (inRect(mouseX, mouseY, right - 88, ry + 3, 40, 16)) {
					String prev = gr.getActiveRouteName();
					gr.loadRoute(rn, false);
					gr.exportActiveRouteToClipboard(true);
					if (prev != null && !prev.isEmpty() && !prev.equals(rn)) gr.loadRoute(prev, false);
					return;
				}
				if (inRect(mouseX, mouseY, right - 44, ry + 3, 32, 16)) {
					gr.deleteRoute(rn, true);
					return;
				}
			}
		} else {
			McQueenGemstoneRoutesConfig grc = grCfg();
			McQueenTracerConfig tr = trCfg();
			int colW = (pw - 24) / 2;
			int x1 = left + 8;
			int x2 = left + 16 + colW;
			int y = bodyTop + 4;

			if (inRect(mouseX, mouseY, x1, y, colW, 18) && tr != null) { tr.allTracersEnabled = !tr.allTracersEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 18)) { gr.toggleEnabled(); return; }
			y += 22;
			if (inRect(mouseX, mouseY, x1, y, colW, 18)) { gr.toggleLines(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 18) && grc != null) { grc.routeThroughWalls = !grc.routeThroughWalls; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
			y += 22;
			if (inRect(mouseX, mouseY, x1, y, colW, 18)) { gr.toggleBoxes(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 18)) { gr.toggleNumbers(); return; }
			y += 22;
			if (inRect(mouseX, mouseY, x1, y, colW, 18)) { gr.toggleAutoAdvance(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 18)) { gr.toggleOnlyInCrystalHollows(); return; }
			y += 22;
			if (inRect(mouseX, mouseY, x1, y, colW, 18)) { gr.toggleHud(); return; }
			if (inRect(mouseX, mouseY, x2, y, colW, 18)) { gr.toggleSetupMode(); return; }
			y += 22;
			if (inRect(mouseX, mouseY, x1, y, pw - 16, 18)) { gr.snapToNearest(true); }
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
