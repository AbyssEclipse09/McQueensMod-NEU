package io.github.moulberry.notenoughupdates.mcqueen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

public class McQueenGemstoneRouteGui extends GuiScreen {

	private GuiTextField routeNameInput;
	private String savedNameDraft = "";
	private int listScroll = 0;
	private int maxListScroll = 0;

	private int panelW() { return Math.min(364, Math.max(268, this.width - 12)); }
	private int panelH() { return Math.min(242, Math.max(198, this.height - 10)); }
	private int panelLeft() { return (this.width - panelW()) / 2; }
	private int panelTop() { return (this.height - panelH()) / 2; }

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void initGui() {
		super.initGui();
		Keyboard.enableRepeatEvents(true);
		McQueenGemstoneRoute.getInstance().ensureLoaded();
		int left = panelLeft();
		int top = panelTop();
		int pw = panelW();
		int inputW = pw - 172;
		this.routeNameInput = new GuiTextField(0, this.fontRendererObj, left + 12, top + 40, inputW - 8, 14);
		this.routeNameInput.setMaxStringLength(24);
		this.routeNameInput.setEnableBackgroundDrawing(false);
		this.routeNameInput.setTextColor(0xFFFFFF);
		this.routeNameInput.setText(savedNameDraft);
		this.routeNameInput.setFocused(false);
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		Keyboard.enableRepeatEvents(false);
		if (this.routeNameInput != null) {
			savedNameDraft = this.routeNameInput.getText();
		}
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (this.routeNameInput != null) {
			this.routeNameInput.updateCursorCounter();
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			listScroll += (wheel > 0) ? -1 : 1;
			if (listScroll < 0) listScroll = 0;
			if (listScroll > maxListScroll) listScroll = maxListScroll;
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(null);
			return;
		}
		if (this.routeNameInput != null && this.routeNameInput.isFocused()) {
			if (keyCode == Keyboard.KEY_RETURN || keyCode == 156) {
				doPasteClipboard();
				return;
			}
			this.routeNameInput.textboxKeyTyped(typedChar, keyCode);
			savedNameDraft = this.routeNameInput.getText();
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	private void doPasteClipboard() {
		String name = (this.routeNameInput != null) ? this.routeNameInput.getText().trim() : "";
		McQueenGemstoneRoute.getInstance().importFromClipboard(name, false);
		if (this.routeNameInput != null) {
			this.routeNameInput.setText("");
			savedNameDraft = "";
		}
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
		List<String> routeNames = gr.getRouteNames();
		String activeName = gr.getActiveRouteName();
		int activeSize = activeName.isEmpty() ? 0 : gr.getRouteSize(activeName);
		int activeBombs = activeName.isEmpty() ? 0 : gr.getRouteBombCount(activeName);

		drawBorderedBox(left, top, pw, ph, 0xCC10131C, 0xCC7B5EA7);

		// Header + ON/OFF + Close
		String header = EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + "Gemstone Route"
			+ EnumChatFormatting.RESET + EnumChatFormatting.GRAY + "  (Permanent)";
		this.fontRendererObj.drawStringWithShadow(header, left + 10, top + 7, 0xFFFFFF);

		boolean en = gr.isEnabled();
		drawSmallBtn(right - 72, top + 4, 46, 14,
			(en ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + (en ? "ON" : "OFF"),
			mouseX, mouseY, en ? 0xAA174428 : 0xAA4A1818);
		drawSmallBtn(right - 22, top + 4, 16, 14, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x993D161C);

		// Active Status Line
		String activeTxt = activeName.isEmpty()
			? (EnumChatFormatting.GRAY + "Active: " + EnumChatFormatting.WHITE + "None  " + EnumChatFormatting.DARK_GRAY + "(Copy coords -> Paste Route)")
			: (EnumChatFormatting.GOLD + "Active: " + EnumChatFormatting.AQUA + activeName
				+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.WHITE + "Pad #" + (gr.getCurrentIndex() + 1) + "/" + activeSize
				+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.RED + "B: " + EnumChatFormatting.WHITE + activeBombs);
		this.fontRendererObj.drawStringWithShadow(trimToPx(activeTxt, pw - 20), left + 10, top + 22, 0xFFFFFF);

		// Row 1: Route Name Input + Paste Route + Paste Bombs
		int r1Y = top + 36;
		int inputW = pw - 172;
		boolean foc = this.routeNameInput != null && this.routeNameInput.isFocused();
		drawBorderedBox(left + 8, r1Y, inputW, 18, 0xCC0B0E16, foc ? 0xEEB59AE8 : 0xAA5A4B7A);
		if (this.routeNameInput != null) {
			this.routeNameInput.xPosition = left + 12;
			this.routeNameInput.yPosition = r1Y + 5;
			this.routeNameInput.width = inputW - 8;
			this.routeNameInput.drawTextBox();
			restoreGl();
			if (this.routeNameInput.getText().isEmpty() && !foc) {
				String hint = EnumChatFormatting.DARK_GRAY + "Name (e.g. ruby)";
				this.fontRendererObj.drawStringWithShadow(trimToPx(hint, inputW - 10), left + 12, r1Y + 5, 0x888888);
			}
		}
		drawSmallBtn(left + 11 + inputW, r1Y, 76, 18, EnumChatFormatting.GREEN + "Paste Route", mouseX, mouseY, 0xBB194D2B);
		drawSmallBtn(left + 90 + inputW, r1Y, 74, 18, EnumChatFormatting.GOLD + "Paste Bombs", mouseX, mouseY, 0xBB4D2C12);

		// Row 2: Pad & Bomb ('B') Controls
		int r2Y = top + 58;
		drawSmallBtn(left + 8, r2Y, 44, 15, EnumChatFormatting.AQUA + "+ Pad", mouseX, mouseY, 0xAA14384D);
		drawSmallBtn(left + 55, r2Y, 54, 15, EnumChatFormatting.RED + "+ Bomb B", mouseX, mouseY, 0xAA4D1C12);
		drawSmallBtn(left + 112, r2Y, 42, 15, EnumChatFormatting.YELLOW + "Undo P", mouseX, mouseY, 0x88382F18);
		drawSmallBtn(left + 157, r2Y, 42, 15, EnumChatFormatting.GOLD + "Undo B", mouseX, mouseY, 0x883D2214);
		drawSmallBtn(left + 202, r2Y, 44, 15, EnumChatFormatting.WHITE + "Nearest", mouseX, mouseY, 0x88262E3D);
		drawSmallBtn(left + 249, r2Y, 30, 15, EnumChatFormatting.GRAY + "Next", mouseX, mouseY, 0x88242A36);
		drawSmallBtn(left + 282, r2Y, 40, 15, EnumChatFormatting.LIGHT_PURPLE + "Export", mouseX, mouseY, 0xAA3A1B4D);

		// Row 3: Visual Toggles (including dedicated 'Bombs' ON/OFF!)
		int r3Y = top + 77;
		drawToggleChip(left + 8, r3Y, 42, 14, "Boxes", gr.isShowBoxes(), mouseX, mouseY);
		drawToggleChip(left + 53, r3Y, 40, 14, "Lines", gr.isShowLines(), mouseX, mouseY);
		drawToggleChip(left + 96, r3Y, 48, 14, "Numbers", gr.isShowNumbers(), mouseX, mouseY);
		drawToggleChip(left + 147, r3Y, 52, 14, "Bombs B", gr.isShowBombs(), mouseX, mouseY);
		drawToggleChip(left + 202, r3Y, 34, 14, "HUD", gr.isShowHud(), mouseX, mouseY);
		drawToggleChip(left + 239, r3Y, 50, 14, "AutoNext", gr.isAutoAdvance(), mouseX, mouseY);
		drawToggleChip(left + 292, r3Y, 46, 14, "CH Only", gr.isOnlyInCrystalHollows(), mouseX, mouseY);

		// Saved Routes Scrollable Box
		int boxTop = top + 96;
		int boxH = Math.max(66, ph - 118);
		drawBorderedBox(left + 8, boxTop, pw - 16, boxH, 0x90141824, 0x885A4B7A);

		int rowH = 18;
		int maxVisible = Math.max(3, (boxH - 6) / rowH);
		maxListScroll = Math.max(0, routeNames.size() - maxVisible);
		if (listScroll > maxListScroll) listScroll = maxListScroll;

		if (routeNames.isEmpty()) {
			String empty1 = EnumChatFormatting.GRAY + "No permanent routes saved yet.";
			String empty2 = EnumChatFormatting.DARK_GRAY + "Copy route coords -> tap Paste Route (stays saved across quits!).";
			this.drawCenteredString(this.fontRendererObj, empty1, left + pw / 2, boxTop + boxH / 2 - 10, 0xAAAAAA);
			this.drawCenteredString(this.fontRendererObj, trimToPx(empty2, pw - 28), left + pw / 2, boxTop + boxH / 2 + 2, 0x777777);
		} else {
			int ry = boxTop + 4;
			for (int i = listScroll; i < Math.min(routeNames.size(), listScroll + maxVisible); i++) {
				String rn = routeNames.get(i);
				int cnt = gr.getRouteSize(rn);
				int bCnt = gr.getRouteBombCount(rn);
				boolean isAct = rn.equals(activeName);
				int rowFill = isAct ? 0x553B245E : 0x331D2230;
				drawRect(left + 11, ry, right - 12, ry + rowH - 2, rowFill);

				String rowLabel = (isAct ? (EnumChatFormatting.GREEN + "> " + EnumChatFormatting.AQUA) : EnumChatFormatting.WHITE)
					+ rn + EnumChatFormatting.GRAY + " (" + cnt + " pads, " + EnumChatFormatting.RED + bCnt + " B" + EnumChatFormatting.GRAY + ")";
				this.fontRendererObj.drawStringWithShadow(trimToPx(rowLabel, pw - 104), left + 15, ry + 4, 0xFFFFFF);

				drawSmallBtn(right - 74, ry + 1, 38, 14,
					isAct ? (EnumChatFormatting.GREEN + "Active") : (EnumChatFormatting.AQUA + "Load"),
					mouseX, mouseY, isAct ? 0xAA174428 : 0xAA14384D);
				drawSmallBtn(right - 33, ry + 1, 18, 14, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x883D1818);
				ry += rowH;
			}
		}

		// Bottom Status / Feedback Line
		String status = gr.getLastStatusMessage();
		String footer = (status != null && !status.isEmpty())
			? (EnumChatFormatting.YELLOW + status)
			: (EnumChatFormatting.DARK_GRAY + "Commands: /mq gr bombs | /mq gr addbomb | /mq gr paste <name>");
		this.fontRendererObj.drawStringWithShadow(trimToPx(footer, pw - 20), left + 10, top + ph - 15, 0xFFFFFF);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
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

		// Header ON/OFF & Close X
		if (inRect(mouseX, mouseY, right - 72, top + 4, 46, 14)) {
			gr.toggleEnabled();
			return;
		}
		if (inRect(mouseX, mouseY, right - 22, top + 4, 16, 14)) {
			this.mc.displayGuiScreen(null);
			return;
		}

		// Row 1: Route Name Input + Paste Route + Paste Bombs
		int r1Y = top + 36;
		int inputW = pw - 172;
		if (this.routeNameInput != null) {
			boolean hitInput = inRect(mouseX, mouseY, left + 8, r1Y, inputW, 18);
			this.routeNameInput.setFocused(hitInput);
			if (hitInput) {
				this.routeNameInput.mouseClicked(mouseX, mouseY, mouseButton);
				return;
			}
		}
		if (inRect(mouseX, mouseY, left + 11 + inputW, r1Y, 76, 18)) {
			doPasteClipboard();
			return;
		}
		if (inRect(mouseX, mouseY, left + 90 + inputW, r1Y, 74, 18)) {
			gr.pasteBombsFromClipboard(false);
			return;
		}

		// Row 2: Pad & Bomb controls
		int r2Y = top + 58;
		if (inRect(mouseX, mouseY, left + 8, r2Y, 44, 15)) { gr.addPadAtFeet(false); return; }
		if (inRect(mouseX, mouseY, left + 55, r2Y, 54, 15)) { gr.addBombAtCrosshairOrFeet(false); return; }
		if (inRect(mouseX, mouseY, left + 112, r2Y, 42, 15)) { gr.undoLastPad(false); return; }
		if (inRect(mouseX, mouseY, left + 157, r2Y, 42, 15)) { gr.undoLastBomb(false); return; }
		if (inRect(mouseX, mouseY, left + 202, r2Y, 44, 15)) { gr.snapToNearest(false); return; }
		if (inRect(mouseX, mouseY, left + 249, r2Y, 30, 15)) { gr.stepNext(false); return; }
		if (inRect(mouseX, mouseY, left + 282, r2Y, 40, 15)) { gr.exportActiveRouteToClipboard(false); return; }

		// Row 3: Visual toggles
		int r3Y = top + 77;
		if (inRect(mouseX, mouseY, left + 8, r3Y, 42, 14)) { gr.toggleBoxes(); return; }
		if (inRect(mouseX, mouseY, left + 53, r3Y, 40, 14)) { gr.toggleLines(); return; }
		if (inRect(mouseX, mouseY, left + 96, r3Y, 48, 14)) { gr.toggleNumbers(); return; }
		if (inRect(mouseX, mouseY, left + 147, r3Y, 52, 14)) { gr.toggleBombs(); return; }
		if (inRect(mouseX, mouseY, left + 202, r3Y, 34, 14)) { gr.toggleHud(); return; }
		if (inRect(mouseX, mouseY, left + 239, r3Y, 50, 14)) { gr.toggleAutoAdvance(); return; }
		if (inRect(mouseX, mouseY, left + 292, r3Y, 46, 14)) { gr.toggleOnlyInCrystalHollows(); return; }

		// Saved Routes List clicks
		List<String> routeNames = gr.getRouteNames();
		int boxTop = top + 96;
		int boxH = Math.max(66, ph - 118);
		int rowH = 18;
		int maxVisible = Math.max(3, (boxH - 6) / rowH);
		int ry = boxTop + 4;
		for (int i = listScroll; i < Math.min(routeNames.size(), listScroll + maxVisible); i++) {
			String rn = routeNames.get(i);
			if (inRect(mouseX, mouseY, right - 74, ry + 1, 38, 14)) {
				gr.loadRoute(rn, false);
				return;
			}
			if (inRect(mouseX, mouseY, right - 33, ry + 1, 18, 14)) {
				gr.deleteRoute(rn, false);
				return;
			}
			ry += rowH;
		}
	}

	private void drawToggleChip(int x, int y, int w, int h, String label, boolean on, int mx, int my) {
		String txt = (on ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + label;
		drawSmallBtn(x, y, w, h, txt, mx, my, on ? 0xAA174428 : 0x88242A36);
	}

	private void drawSmallBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		int bg = hov ? (baseBg | 0x222222) : baseBg;
		int border = hov ? 0xEEB59AE8 : 0xAA5A4B7A;
		drawBorderedBox(x, y, w, h, bg, border);
		this.drawCenteredString(this.fontRendererObj, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
	}

	private void drawBorderedBox(int x, int y, int w, int h, int fill, int border) {
		drawRect(x, y, x + w, y + h, fill);
		drawRect(x, y, x + w, y + 1, border);
		drawRect(x, y + h - 1, x + w, y + h, border);
		drawRect(x, y, x + 1, y + h, border);
		drawRect(x + w - 1, y, x + w, y + h, border);
		restoreGl();
	}

	private String trimToPx(String s, int maxPx) {
		if (this.fontRendererObj.getStringWidth(s) <= maxPx) return s;
		return this.fontRendererObj.trimStringToWidth(s, Math.max(12, maxPx - 8)) + "..";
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
