package io.github.moulberry.notenoughupdates.mcqueen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class McQueenAssistantGui extends GuiScreen {

	private GuiTextField chatInput;
	private String savedDraft = "";
	private int threadScroll = 0;
	private int maxThreadScroll = 0;
	private boolean stickToBottom = true;
	private boolean draggingScroll = false;
	private int lastDragY = 0;

	private int panelW() { return Math.min(368, Math.max(260, this.width - 12)); }
	private int panelH() { return Math.min(242, Math.max(196, this.height - 10)); }
	private int panelLeft() { return (this.width - panelW()) / 2; }
	private int panelTop() { return (this.height - panelH()) / 2; }

	private int chatBoxTop() { return panelTop() + 92; }
	private int chatBoxHeight() { return Math.max(64, panelH() - 124); }
	private int inputBarY() { return panelTop() + panelH() - 25; }

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void initGui() {
		super.initGui();
		Keyboard.enableRepeatEvents(true);
		int left = panelLeft();
		int pw = panelW();
		int iy = inputBarY();
		int inputW = pw - 66;
		this.chatInput = new GuiTextField(0, this.fontRendererObj, left + 9, iy + 1, inputW, 16);
		this.chatInput.setMaxStringLength(256);
		this.chatInput.setEnableBackgroundDrawing(false);
		this.chatInput.setTextColor(0xFFFFFF);
		this.chatInput.setDisabledTextColour(0x999999);
		this.chatInput.setText(savedDraft);
		this.chatInput.setFocused(true);
		this.stickToBottom = true;
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		Keyboard.enableRepeatEvents(false);
		if (this.chatInput != null) {
			savedDraft = this.chatInput.getText();
		}
	}

	@Override
	public void updateScreen() {
		super.updateScreen();
		if (this.chatInput != null) {
			this.chatInput.updateCursorCounter();
		}
	}

	public void onNewMessageArrived() {
		this.stickToBottom = true;
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			stickToBottom = false;
			threadScroll += (wheel > 0) ? -2 : 2;
			if (threadScroll < 0) threadScroll = 0;
			if (threadScroll >= maxThreadScroll) {
				threadScroll = maxThreadScroll;
				stickToBottom = true;
			}
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(null);
			return;
		}
		if (this.chatInput != null && this.chatInput.isFocused()) {
			if (keyCode == Keyboard.KEY_RETURN || keyCode == 156) {
				submitChatInput();
				return;
			}
			this.chatInput.textboxKeyTyped(typedChar, keyCode);
			savedDraft = this.chatInput.getText();
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	private void submitChatInput() {
		if (this.chatInput == null) return;
		String msg = this.chatInput.getText().trim();
		if (msg.isEmpty()) return;
		this.chatInput.setText("");
		savedDraft = "";
		stickToBottom = true;
		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		if (ai != null) {
			ai.askQuestion(msg, true);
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

		drawBorderedBox(left, top, pw, ph, 0xD80D111A, 0xCC6B7D96);

		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		McQueenAssistant.ProfileSnapshot s = ai.getCurrentSnapshot();
		int mp = ai.getEffectiveMagicalPower(s);
		double sa = ai.getSkillAverage();
		String saText = (sa > 0.0) ? String.format(Locale.US, "%.1f", sa) : (s.skills.isEmpty() ? "--" : String.valueOf(s.skills.size()));

		// Header + Top-Right Close Button
		String modeBadge = s.ironman
			? (EnumChatFormatting.AQUA + "[Ironman]")
			: (EnumChatFormatting.GREEN + "[Main]");
		String title = EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + ai.getAiName()
			+ EnumChatFormatting.RESET + EnumChatFormatting.GRAY + " - SkyBlock Assistant  " + modeBadge
			+ EnumChatFormatting.WHITE + " " + s.profileName;
		this.drawCenteredString(this.fontRendererObj, trimToPx(title, pw - 42), left + (pw - 14) / 2, top + 7, 0xFFFFFF);
		drawSmallBtn(right - 22, top + 4, 16, 13, EnumChatFormatting.RED + "X", mouseX, mouseY, 0x993D161C);

		// Live Snapshot Bar (Authoritative MP + Personal/Co-op Bank + Real Skill Average)
		String mpTag = mp + (s.authoritativeMp > 0 ? "" : "*");
		String statsLine = EnumChatFormatting.GOLD + "Purse: " + EnumChatFormatting.WHITE + s.purse
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GOLD + "Bank: " + EnumChatFormatting.WHITE + s.bank
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.AQUA + "MP: " + EnumChatFormatting.WHITE + mpTag
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.YELLOW + "Mayor: " + EnumChatFormatting.WHITE + s.mayorName;
		this.fontRendererObj.drawStringWithShadow(trimToPx(statsLine, pw - 18), left + 9, top + 20, 0xFFFFFF);

		String activeModelName = !ai.getLastSuccessfulModel().isEmpty() ? ai.getLastSuccessfulModel() : ai.getConfiguredModelId();
		String modelBadge = ai.isUsingBackupModel()
			? (EnumChatFormatting.GOLD + "Backup: " + EnumChatFormatting.YELLOW + trimChars(activeModelName, 18))
			: (EnumChatFormatting.AQUA + trimChars(activeModelName, 18) + (ai.isAutoModelFailoverEnabled() ? "" : (EnumChatFormatting.GRAY + " [Lock]")));
		String statsLine2 = EnumChatFormatting.DARK_AQUA + "HotM: " + EnumChatFormatting.WHITE + s.hotmTier
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.RED + "Cata: " + EnumChatFormatting.WHITE + s.catacombsLevel
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GREEN + "SA: " + EnumChatFormatting.WHITE + saText
			+ EnumChatFormatting.GRAY + " | " + modelBadge;
		this.fontRendererObj.drawStringWithShadow(trimToPx(statsLine2, pw - 18), left + 9, top + 31, 0xFFFFFF);

		drawRect(left + 6, top + 42, right - 6, top + 43, 0x666B7D96);

		// Row 1: 1-Tap Mode & Companion Controls
		int r1Y = top + 46;
		boolean directOn = ai.isDirectChatMode();
		boolean quietOn = ai.isQuietModeActive();
		drawSmallBtn(left + 8, r1Y, 72, 14,
			(directOn ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + "Direct: " + (directOn ? "ON" : "OFF"),
			mouseX, mouseY, directOn ? 0xAA174428 : 0x88242A36);
		drawSmallBtn(left + 83, r1Y, 64, 14,
			(quietOn ? EnumChatFormatting.YELLOW : EnumChatFormatting.GRAY) + "Quiet: " + (quietOn ? "ON" : "OFF"),
			mouseX, mouseY, quietOn ? 0xAA4D3B12 : 0x88242A36);
		drawSmallBtn(left + 150, r1Y, 68, 14, EnumChatFormatting.AQUA + "Check Held", mouseX, mouseY, 0xAA14384D);
		drawSmallBtn(left + 221, r1Y, 44, 14, EnumChatFormatting.WHITE + "Status", mouseX, mouseY, 0x88262E3D);
		drawSmallBtn(left + 268, r1Y, 42, 14, EnumChatFormatting.RED + "Clear", mouseX, mouseY, 0x883D1818);

		// Row 2: Quick-Ask Chips
		int r2Y = top + 62;
		drawSmallBtn(left + 8, r2Y, 58, 14, EnumChatFormatting.LIGHT_PURPLE + "What now?", mouseX, mouseY, 0xAA3A1B4D);
		drawSmallBtn(left + 69, r2Y, 48, 14, EnumChatFormatting.GOLD + "Money?", mouseX, mouseY, 0xAA4D3B12);
		drawSmallBtn(left + 120, r2Y, 48, 14, EnumChatFormatting.AQUA + "Mining?", mouseX, mouseY, 0xAA14384D);
		drawSmallBtn(left + 171, r2Y, 52, 14, EnumChatFormatting.RED + "Slayers?", mouseX, mouseY, 0xAA4D1818);
		drawSmallBtn(left + 226, r2Y, 58, 14, EnumChatFormatting.GREEN + "Dungeons?", mouseX, mouseY, 0xAA174428);

		// Compact Top Priority Line
		List<String> prios = ai.buildRankedPriorities();
		String topPrio = prios.isEmpty() ? "" : (EnumChatFormatting.GOLD + "Next: " + EnumChatFormatting.WHITE + prios.get(0));
		this.fontRendererObj.drawStringWithShadow(trimToPx(topPrio, pw - 18), left + 9, top + 80, 0xFFFFFF);

		// Live Scrollable Multi-Turn Chat Thread Box
		int boxTop = chatBoxTop();
		int boxH = chatBoxHeight();
		drawBorderedBox(left + 8, boxTop, pw - 16, boxH, 0x990A0E16, 0x775A6B82);

		List<String> threadLines = buildThreadLines(ai, pw - 30);
		int lineStep = 10;
		int maxVisible = Math.max(4, (boxH - 8) / lineStep);
		maxThreadScroll = Math.max(0, threadLines.size() - maxVisible);
		if (stickToBottom) {
			threadScroll = maxThreadScroll;
		} else if (threadScroll > maxThreadScroll) {
			threadScroll = maxThreadScroll;
		}

		int ty = boxTop + 5;
		for (int i = threadScroll; i < Math.min(threadLines.size(), threadScroll + maxVisible); i++) {
			this.fontRendererObj.drawStringWithShadow(threadLines.get(i), left + 13, ty, 0xFFFFFF);
			ty += lineStep;
		}

		// Compact Scrollbar Indicator
		if (maxThreadScroll > 0) {
			int trackX = right - 12;
			int trackTop = boxTop + 4;
			int trackH = boxH - 8;
			drawRect(trackX, trackTop, trackX + 2, trackTop + trackH, 0x44FFFFFF);
			int thumbH = Math.max(12, (trackH * maxVisible) / Math.max(1, threadLines.size()));
			int thumbY = trackTop + ((trackH - thumbH) * threadScroll) / Math.max(1, maxThreadScroll);
			drawRect(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xCC9D7AE0);
		}

		// Bottom Search-Bar Style Direct Chat Input + Send Button
		int iy = inputBarY();
		int inputW = pw - 64;
		boolean focused = this.chatInput != null && this.chatInput.isFocused();
		drawBorderedBox(left + 8, iy, inputW, 18, 0xDD080B12, focused ? 0xFF4BE8FF : 0xAA5A6B82);
		if (this.chatInput != null) {
			this.chatInput.xPosition = left + 12;
			this.chatInput.yPosition = iy + 5;
			this.chatInput.width = inputW - 8;
			this.chatInput.drawTextBox();
			restoreGl();
			if (this.chatInput.getText().isEmpty() && !focused) {
				String hint = EnumChatFormatting.DARK_GRAY + "Message " + ai.getAiName() + "... (Enter or Send)";
				this.fontRendererObj.drawStringWithShadow(trimToPx(hint, inputW - 10), left + 12, iy + 5, 0x888888);
			}
		}
		drawSmallBtn(left + 11 + inputW, iy, 45, 18, EnumChatFormatting.LIGHT_PURPLE + "Send", mouseX, mouseY, 0xBB4B2366);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private List<String> buildThreadLines(McQueenAssistant ai, int maxWidth) {
		List<String> out = new ArrayList<String>();
		List<McQueenAssistant.ChatTurn> turns = ai.getChatHistorySnapshot();
		String name = ai.getAiName();

		if (turns.isEmpty() && !ai.isThinking()) {
			String welcome = ai.isHinglish()
				? "Hey! Neeche chat box mein kuch bhi likho ya upar ke buttons tap karo~ (/c, @" + name + ", aur /mq ask bhi hamesha kaam karenge!)"
				: "Hey! Type anything in the chat bar below or tap a quick button above~ (/c, @" + name + ", and /mq ask still work anytime too!)";
			addWrappedPrefixed(out, EnumChatFormatting.LIGHT_PURPLE + name + ": " + EnumChatFormatting.WHITE, welcome, maxWidth);
			return out;
		}

		for (McQueenAssistant.ChatTurn t : turns) {
			if (t == null) continue;
			if (t.userQuestion != null && !t.userQuestion.isEmpty()) {
				addWrappedPrefixed(out, EnumChatFormatting.AQUA + "You: " + EnumChatFormatting.GRAY, t.userQuestion, maxWidth);
			}
			if (t.assistantReply != null && !t.assistantReply.isEmpty()) {
				String cleanReply = t.assistantReply.replace("\r", "").replace("**", "").replace("*", "");
				addWrappedPrefixed(out, EnumChatFormatting.LIGHT_PURPLE + name + ": " + EnumChatFormatting.WHITE, cleanReply, maxWidth);
			}
		}

		if (ai.isThinking()) {
			String q = ai.getLastQuestion();
			if (q != null && !q.isEmpty()) {
				addWrappedPrefixed(out, EnumChatFormatting.AQUA + "You: " + EnumChatFormatting.GRAY, q, maxWidth);
			}
			out.add(EnumChatFormatting.YELLOW + name + " is thinking...");
		}
		return out;
	}

	private void addWrappedPrefixed(List<String> out, String prefix, String text, int maxWidth) {
		String[] paras = text.split("\n");
		for (int p = 0; p < paras.length; p++) {
			String para = paras[p].trim();
			if (para.isEmpty()) continue;
			String full = (p == 0) ? (prefix + para) : ("  " + EnumChatFormatting.WHITE + para);
			out.addAll(this.fontRendererObj.listFormattedStringToWidth(full, maxWidth));
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int left = panelLeft();
		int top = panelTop();
		int pw = panelW();
		int right = left + pw;
		int iy = inputBarY();
		int inputW = pw - 64;

		// Input bar click / focus
		if (this.chatInput != null) {
			boolean hitInput = inRect(mouseX, mouseY, left + 8, iy, inputW, 18);
			this.chatInput.setFocused(hitInput);
			if (hitInput) {
				this.chatInput.mouseClicked(mouseX, mouseY, mouseButton);
				return;
			}
		}

		// Send button
		if (inRect(mouseX, mouseY, left + 11 + inputW, iy, 45, 18)) {
			submitChatInput();
			return;
		}

		// Top-Right Close X
		if (inRect(mouseX, mouseY, right - 22, top + 4, 16, 13)) {
			this.mc.displayGuiScreen(null);
			return;
		}

		// Touch drag-scroll inside chat box
		int boxTop = chatBoxTop();
		int boxH = chatBoxHeight();
		if (inRect(mouseX, mouseY, left + 8, boxTop, pw - 16, boxH)) {
			draggingScroll = true;
			lastDragY = mouseY;
			return;
		}

		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		int r1Y = top + 46;
		if (inRect(mouseX, mouseY, left + 8, r1Y, 72, 14)) {
			ai.toggleDirectChatMode();
			return;
		} else if (inRect(mouseX, mouseY, left + 83, r1Y, 64, 14)) {
			ai.toggleQuietMode();
			return;
		} else if (inRect(mouseX, mouseY, left + 150, r1Y, 68, 14)) {
			stickToBottom = true;
			ai.askQuestion("Check my currently held item NBT and tell me what upgrades or enchants I am missing.", true);
			return;
		} else if (inRect(mouseX, mouseY, left + 221, r1Y, 44, 14)) {
			stickToBottom = true;
			ai.askQuestion("status", true);
			return;
		} else if (inRect(mouseX, mouseY, left + 268, r1Y, 42, 14)) {
			ai.clearChatMemory();
			threadScroll = 0;
			stickToBottom = true;
			return;
		}

		int r2Y = top + 62;
		if (inRect(mouseX, mouseY, left + 8, r2Y, 58, 14)) {
			stickToBottom = true;
			ai.askQuestion("What should I do right now based on my profile and mayor?", true);
		} else if (inRect(mouseX, mouseY, left + 69, r2Y, 48, 14)) {
			stickToBottom = true;
			ai.askQuestion("What is the best money making method for my current gear and budget?", true);
		} else if (inRect(mouseX, mouseY, left + 120, r2Y, 48, 14)) {
			stickToBottom = true;
			ai.askQuestion("What should I focus on for Mining and HotM progression?", true);
		} else if (inRect(mouseX, mouseY, left + 171, r2Y, 52, 14)) {
			stickToBottom = true;
			ai.askQuestion("Which Slayer should I grind and what do I need?", true);
		} else if (inRect(mouseX, mouseY, left + 226, r2Y, 58, 14)) {
			stickToBottom = true;
			ai.askQuestion("How should I progress in Dungeons with my stats and budget?", true);
		}
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
		if (draggingScroll && clickedMouseButton == 0) {
			int dy = mouseY - lastDragY;
			if (Math.abs(dy) >= 8) {
				int deltaLines = dy / 8;
				lastDragY = mouseY;
				stickToBottom = false;
				threadScroll -= deltaLines;
				if (threadScroll < 0) threadScroll = 0;
				if (threadScroll >= maxThreadScroll) {
					threadScroll = maxThreadScroll;
					stickToBottom = true;
				}
			}
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		draggingScroll = false;
	}

	private String trimToPx(String s, int maxPx) {
		if (this.fontRendererObj.getStringWidth(s) <= maxPx) return s;
		return this.fontRendererObj.trimStringToWidth(s, Math.max(12, maxPx - 8)) + "..";
	}

	private static String trimChars(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
	}

	private void drawSmallBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		int bg = hov ? (baseBg | 0x222222) : baseBg;
		int border = hov ? 0xEE5CEBFF : 0xAA6A7C94;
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
