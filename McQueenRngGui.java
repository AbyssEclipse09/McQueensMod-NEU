package io.github.moulberry.notenoughupdates.mcqueen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

public class McQueenRngGui extends GuiScreen {

	private static final int PANEL_W = 336;
	private static final int PANEL_H = 216;
	private static final int ROWS_PER_PAGE = 7;

	private int page = 0;
	private boolean onlyCurrentProfile = true;
	private long confirmClearUntilMs = 0L;

	private int panelLeft() { return (this.width - PANEL_W) / 2; }
	private int panelTop() { return (this.height - PANEL_H) / 2; }

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();

		int left = panelLeft();
		int top = panelTop();
		int right = left + PANEL_W;
		int bottom = top + PANEL_H;

		drawBorderedBox(left, top, PANEL_W, PANEL_H, 0xC010131A, 0xCC99722E);

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		List<McQueenExtrasUtil.RngDropEntry> drops = ex.getRngDrops(onlyCurrentProfile);
		int totalPages = Math.max(1, (int) Math.ceil(drops.size() / (double) ROWS_PER_PAGE));
		if (page >= totalPages) page = totalPages - 1;
		if (page < 0) page = 0;

		String scope = onlyCurrentProfile ? ex.getActiveProfileKey() : "All Profiles";
		String title = EnumChatFormatting.GOLD + "" + EnumChatFormatting.BOLD + "Personal RNG Drop Journal "
			+ EnumChatFormatting.RESET + EnumChatFormatting.GRAY + "(" + scope + " - " + (page + 1) + "/" + totalPages + ")";
		this.drawCenteredString(this.fontRendererObj, title, left + PANEL_W / 2, top + 8, 0xFFFFFF);

		drawRect(left + 6, top + 22, right - 6, top + 23, 0x8099722E);

		if (drops.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "No RNG drops logged yet for " + scope + ".", left + PANEL_W / 2, top + 88, 0xAAAAAA);
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.YELLOW + "Rare Nucleus, Slayer, Dungeon & Scatha drops auto-log here!", left + PANEL_W / 2, top + 102, 0xFFFF55);
		} else {
			int start = page * ROWS_PER_PAGE;
			int end = Math.min(drops.size(), start + ROWS_PER_PAGE);
			for (int i = start; i < end; i++) {
				McQueenExtrasUtil.RngDropEntry e = drops.get(i);
				int ry = top + 29 + (i - start) * 21;
				drawBorderedBox(left + 8, ry, PANEL_W - 16, 18, 0x66161B24, 0x664A5266);

				String leftTxt = EnumChatFormatting.GOLD + trimChars(e.itemName, 22)
					+ EnumChatFormatting.GREEN + " x" + e.count
					+ EnumChatFormatting.GRAY + " [" + e.source + "]";
				this.fontRendererObj.drawStringWithShadow(leftTxt, left + 13, ry + 5, 0xFFFFFF);

				String rightTxt = EnumChatFormatting.AQUA + e.profile + EnumChatFormatting.GRAY + " " + e.date;
				int rw = this.fontRendererObj.getStringWidth(rightTxt);
				this.fontRendererObj.drawStringWithShadow(rightTxt, right - 14 - rw, ry + 5, 0xFFFFFF);
			}
		}

		int barY = bottom - 26;
		drawRect(left + 6, barY - 4, right - 6, barY - 3, 0x8099722E);

		String filterLbl = onlyCurrentProfile ? (EnumChatFormatting.AQUA + "Show: Profile") : (EnumChatFormatting.GREEN + "Show: All");
		drawSmallBtn(left + 8, barY, 74, 18, filterLbl, mouseX, mouseY, 0xAA14384D);

		boolean confirm = System.currentTimeMillis() < confirmClearUntilMs;
		drawSmallBtn(left + 86, barY, 54, 18, confirm ? (EnumChatFormatting.RED + "Sure?") : (EnumChatFormatting.RED + "Clear"), mouseX, mouseY, confirm ? 0xCC7A1414 : 0x99421818);

		drawSmallBtn(right - 134, barY, 38, 18, EnumChatFormatting.WHITE + "< Prev", mouseX, mouseY, 0x88242A36);
		drawSmallBtn(right - 92, barY, 38, 18, EnumChatFormatting.WHITE + "Next >", mouseX, mouseY, 0x88242A36);
		drawSmallBtn(right - 48, barY, 40, 18, EnumChatFormatting.GRAY + "Close", mouseX, mouseY, 0x88242A36);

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

		McQueenExtrasUtil ex = McQueenManager.getInstance().getExtras();
		List<McQueenExtrasUtil.RngDropEntry> drops = ex.getRngDrops(onlyCurrentProfile);
		int totalPages = Math.max(1, (int) Math.ceil(drops.size() / (double) ROWS_PER_PAGE));

		if (inRect(mouseX, mouseY, left + 8, barY, 74, 18)) {
			onlyCurrentProfile = !onlyCurrentProfile;
			page = 0;
			return;
		}
		if (inRect(mouseX, mouseY, left + 86, barY, 54, 18)) {
			if (System.currentTimeMillis() < confirmClearUntilMs) {
				ex.clearRngJournal();
				confirmClearUntilMs = 0L;
			} else {
				confirmClearUntilMs = System.currentTimeMillis() + 3500L;
			}
			return;
		}
		if (inRect(mouseX, mouseY, right - 134, barY, 38, 18)) {
			if (page > 0) page--;
			return;
		}
		if (inRect(mouseX, mouseY, right - 92, barY, 38, 18)) {
			if (page + 1 < totalPages) page++;
			return;
		}
		if (inRect(mouseX, mouseY, right - 48, barY, 40, 18)) {
			this.mc.displayGuiScreen(null);
		}
	}

	private static String trimChars(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
	}

	private void drawSmallBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		int bg = hov ? (baseBg | 0x222222) : baseBg;
		int border = hov ? 0xEECCAA66 : 0xAA665230;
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
