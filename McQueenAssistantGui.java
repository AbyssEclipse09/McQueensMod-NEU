package io.github.moulberry.notenoughupdates.mcqueen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class McQueenAssistantGui extends GuiScreen {

	private static final int PANEL_W = 344;
	private static final int PANEL_H = 228;
	private int replyScroll = 0;

	private int panelLeft() { return (this.width - PANEL_W) / 2; }
	private int panelTop() { return (this.height - PANEL_H) / 2; }

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			replyScroll += (wheel > 0) ? -1 : 1;
			if (replyScroll < 0) replyScroll = 0;
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		int left = panelLeft();
		int top = panelTop();
		int right = left + PANEL_W;
		int bottom = top + PANEL_H;

		drawBorderedBox(left, top, PANEL_W, PANEL_H, 0xC210131C, 0xCC7B5EA7);

		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		McQueenAssistant.ProfileSnapshot s = ai.getCurrentSnapshot();

		String modeBadge = s.ironman
			? (EnumChatFormatting.AQUA + "[Ironman]")
			: (EnumChatFormatting.GREEN + "[Main]");
		String title = EnumChatFormatting.LIGHT_PURPLE + "" + EnumChatFormatting.BOLD + ai.getAiName()
			+ EnumChatFormatting.RESET + EnumChatFormatting.GRAY + " - SkyBlock Assistant  " + modeBadge
			+ EnumChatFormatting.WHITE + " " + s.profileName;
		this.drawCenteredString(this.fontRendererObj, title, left + PANEL_W / 2, top + 8, 0xFFFFFF);

		// Compact Live Snapshot Bar
		String statsLine = EnumChatFormatting.GOLD + "Purse: " + EnumChatFormatting.WHITE + s.purse
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GOLD + "Bank: " + EnumChatFormatting.WHITE + s.bank
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.AQUA + "MP: " + EnumChatFormatting.WHITE + s.magicalPower
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.YELLOW + "Mayor: " + EnumChatFormatting.WHITE + s.mayorName;
		this.fontRendererObj.drawStringWithShadow(trimToPx(statsLine, PANEL_W - 18), left + 9, top + 22, 0xFFFFFF);

		String statsLine2 = EnumChatFormatting.DARK_AQUA + "HotM: " + EnumChatFormatting.WHITE + s.hotmTier
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.RED + "Cata: " + EnumChatFormatting.WHITE + s.catacombsLevel
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GREEN + "Skills: " + EnumChatFormatting.WHITE + s.skills.size()
			+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.LIGHT_PURPLE + "Pet: " + EnumChatFormatting.WHITE + trimChars(s.activePet, 16);
		this.fontRendererObj.drawStringWithShadow(trimToPx(statsLine2, PANEL_W - 18), left + 9, top + 33, 0xFFFFFF);

		drawRect(left + 6, top + 45, right - 6, top + 46, 0x805A4B7A);

		// Section 1: Ranked Next Priorities
		this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.GOLD + "Top Priorities Right Now:", left + 9, top + 50, 0xFFFFFF);
		List<String> prios = ai.buildRankedPriorities();
		int py = top + 62;
		for (int i = 0; i < Math.min(3, prios.size()); i++) {
			String pLine = EnumChatFormatting.YELLOW + "" + (i + 1) + ". " + EnumChatFormatting.WHITE + prios.get(i);
			this.fontRendererObj.drawStringWithShadow(trimToPx(pLine, PANEL_W - 20), left + 10, py, 0xFFFFFF);
			py += 11;
		}

		// Section 2: Scrollable Companion Reply Box
		int boxTop = top + 98;
		int boxH = 92;
		drawBorderedBox(left + 8, boxTop, PANEL_W - 16, boxH, 0x80161924, 0x885A4B7A);

		String header = ai.isThinking()
			? (EnumChatFormatting.YELLOW + ai.getAiName() + " is thinking...")
			: (ai.getLastQuestion().isEmpty()
				? (EnumChatFormatting.GRAY + "Tap a quick button below or run /mq ask <question>")
				: (EnumChatFormatting.AQUA + "Q: " + EnumChatFormatting.WHITE + trimChars(ai.getLastQuestion(), 44)));
		this.fontRendererObj.drawStringWithShadow(header, left + 13, boxTop + 4, 0xFFFFFF);

		String reply = ai.getLastReply();
		if (reply == null || reply.isEmpty()) {
			reply = ai.isHinglish()
				? "Hey! Neeche kisi bhi button pe tap karo ya chat mein '/mq ask <sawaaal>' likho~ Naam badalne ke liye '/mq ai name <NewName>' use karo!"
				: "Hey! Tap any quick button below or type '/mq ask <question>' in chat~ Rename me anytime with '/mq ai name <NewName>'!";
		}
		List<String> wrapped = new ArrayList<String>();
		for (String para : reply.replace("\r", "").split("\n")) {
			wrapped.addAll(this.fontRendererObj.listFormattedStringToWidth(para, PANEL_W - 30));
		}
		int maxVisible = 7;
		int maxScroll = Math.max(0, wrapped.size() - maxVisible);
		if (replyScroll > maxScroll) replyScroll = maxScroll;

		int ry = boxTop + 17;
		for (int i = replyScroll; i < Math.min(wrapped.size(), replyScroll + maxVisible); i++) {
			this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.WHITE + wrapped.get(i), left + 13, ry, 0xFFFFFF);
			ry += 10;
		}

		// Bottom Quick-Ask Bar (Mobile 1-Tap!)
		int barY = bottom - 26;
		drawSmallBtn(left + 8, barY, 54, 18, EnumChatFormatting.LIGHT_PURPLE + "What now?", mouseX, mouseY, 0xAA3A1B4D);
		drawSmallBtn(left + 65, barY, 46, 18, EnumChatFormatting.GOLD + "Money?", mouseX, mouseY, 0xAA4D3B12);
		drawSmallBtn(left + 114, barY, 46, 18, EnumChatFormatting.AQUA + "Mining?", mouseX, mouseY, 0xAA14384D);
		drawSmallBtn(left + 163, barY, 50, 18, EnumChatFormatting.RED + "Slayers?", mouseX, mouseY, 0xAA4D1818);
		drawSmallBtn(left + 216, barY, 56, 18, EnumChatFormatting.GREEN + "Dungeons?", mouseX, mouseY, 0xAA174428);
		drawSmallBtn(right - 46, barY, 38, 18, EnumChatFormatting.GRAY + "Close", mouseX, mouseY, 0x88242A36);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int left = panelLeft();
		int right = left + PANEL_W;
		int bottom = panelTop() + PANEL_H;
		int barY = bottom - 26;

		McQueenAssistant ai = McQueenManager.getInstance().getAssistant();
		if (inRect(mouseX, mouseY, left + 8, barY, 54, 18)) {
			replyScroll = 0;
			ai.askQuestion("What should I do right now based on my profile and mayor?", true);
		} else if (inRect(mouseX, mouseY, left + 65, barY, 46, 18)) {
			replyScroll = 0;
			ai.askQuestion("What is the best money making method for my current gear and profile?", true);
		} else if (inRect(mouseX, mouseY, left + 114, barY, 46, 18)) {
			replyScroll = 0;
			ai.askQuestion("What should I focus on for Mining and HotM progression?", true);
		} else if (inRect(mouseX, mouseY, left + 163, barY, 50, 18)) {
			replyScroll = 0;
			ai.askQuestion("Which Slayer should I grind and what do I need?", true);
		} else if (inRect(mouseX, mouseY, left + 216, barY, 56, 18)) {
			replyScroll = 0;
			ai.askQuestion("How should I progress in Dungeons with my stats?", true);
		} else if (inRect(mouseX, mouseY, right - 46, barY, 38, 18)) {
			this.mc.displayGuiScreen(null);
		}
	}

	private String trimToPx(String s, int maxPx) {
		if (this.fontRendererObj.getStringWidth(s) <= maxPx) return s;
		return this.fontRendererObj.trimStringToWidth(s, maxPx - 8) + "..";
	}

	private static String trimChars(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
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
