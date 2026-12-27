package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

public class McQueenHudEditorGui extends GuiScreen {

	private static final int BOX_TIMER = 0;
	private static final int BOX_MAIN = 1;
	private static final int BOX_GOAL = 2;
	private static final int BOX_PICKUP = 3;

	private int draggingBox = -1;
	private int dragOffX = 0;
	private int dragOffY = 0;

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	private McQueenHudConfig hud() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHud : null;
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		if (NotEnoughUpdates.INSTANCE != null) {
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	private int[] getBoxRect(int id, McQueenHudConfig h) {
		switch (id) {
			case BOX_TIMER: return new int[]{h.hudX, h.hudY, 108, 16};
			case BOX_MAIN: return new int[]{h.checklistX, h.checklistY, 198, 66};
			case BOX_GOAL: return new int[]{h.goalHudX, h.goalHudY, 160, 44};
			case BOX_PICKUP: return new int[]{h.pickupHudX, h.pickupHudY, 146, 42};
			default: return new int[]{10, 10, 100, 20};
		}
	}

	private void setBoxPos(int id, McQueenHudConfig h, int nx, int ny) {
		int[] r = getBoxRect(id, h);
		int clampedX = Math.max(2, Math.min(Math.max(4, this.width - r[2] - 2), nx));
		int clampedY = Math.max(2, Math.min(Math.max(4, this.height - r[3] - 2), ny));
		switch (id) {
			case BOX_TIMER:
				h.hudX = clampedX;
				h.hudY = clampedY;
				break;
			case BOX_MAIN:
				h.checklistX = clampedX;
				h.checklistY = clampedY;
				break;
			case BOX_GOAL:
				h.goalHudX = clampedX;
				h.goalHudY = clampedY;
				break;
			case BOX_PICKUP:
				h.pickupHudX = clampedX;
				h.pickupHudY = clampedY;
				break;
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		McQueenHudConfig h = hud();
		if (h == null) return;

		this.drawCenteredString(this.fontRendererObj,
			EnumChatFormatting.GOLD + "McQueen Touch HUD Editor v1.0 " + EnumChatFormatting.GRAY + "- Drag any box to move",
			this.width / 2, 8, 0xFFFFFF);

		drawHudBox(BOX_TIMER, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.AQUA + "Compass: " + EnumChatFormatting.GREEN + "Ready!"
		}, "Compass Timer");

		drawHudBox(BOX_MAIN, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GRAY + "[ch-3] " + EnumChatFormatting.WHITE + "Day " + EnumChatFormatting.GREEN + "6" + EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GREEN + "19.8 TPS",
			EnumChatFormatting.LIGHT_PURPLE + "Nuc Runs: " + EnumChatFormatting.WHITE + "3 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.AQUA + "2:18",
			EnumChatFormatting.GOLD + "Crystals (3/5): " + EnumChatFormatting.GREEN + "Jade " + EnumChatFormatting.RED + "Sapp Topz",
			EnumChatFormatting.DARK_AQUA + "MS 3400 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.RED + "Ruby 20t (+120)",
			EnumChatFormatting.GOLD + "Route " + EnumChatFormatting.LIGHT_PURPLE + "[CH] " + EnumChatFormatting.AQUA + "Ruby (1/12)"
		}, "Main CH / TPS / Mining / Farm HUD");

		drawHudBox(BOX_GOAL, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GOLD + "Goal: " + EnumChatFormatting.AQUA + "Divan Armor",
			EnumChatFormatting.WHITE + "- Divan Fragment: " + EnumChatFormatting.YELLOW + "4/6",
			EnumChatFormatting.WHITE + "- Gemstone Mixture: " + EnumChatFormatting.GREEN + "10/10"
		}, "Craft Goal HUD");

		drawHudBox(BOX_PICKUP, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "+1,240 Gemstone Powder",
			EnumChatFormatting.GREEN + "+8 Flawed Topaz",
			EnumChatFormatting.GREEN + "+16 Rough Ruby"
		}, "Pickup Log");

		int btnY = this.height - 26;
		int cx = this.width / 2;
		drawSmallBtn(cx - 88, btnY, 80, 18, EnumChatFormatting.YELLOW + "Reset Pos", mouseX, mouseY, 0xAA4D3E12);
		drawSmallBtn(cx + 8, btnY, 80, 18, EnumChatFormatting.GREEN + "Save & Close", mouseX, mouseY, 0xAA174428);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawHudBox(int id, McQueenHudConfig h, int mx, int my, String[] lines, String title) {
		int[] r = getBoxRect(id, h);
		int x = r[0], y = r[1], w = r[2], bh = r[3];
		boolean sel = (draggingBox == id);
		boolean hov = inRect(mx, my, x, y, w, bh);

		int fill = sel ? 0xAA1A4430 : (hov ? 0x991C2638 : 0x8010141C);
		int border = sel ? 0xFF33FF88 : (hov ? 0xEE66CCFF : 0xAA4A5266);
		drawBorderedBox(x, y, w, bh, fill, border);

		int ly = y + 3;
		for (int i = 0; i < lines.length; i++) {
			this.fontRendererObj.drawStringWithShadow(lines[i], x + 4, ly, 0xFFFFFF);
			ly += 10;
		}
		String tag = EnumChatFormatting.GRAY + title + " (" + x + ", " + y + ")";
		int tagY = (y > 14) ? (y - 10) : (y + bh + 2);
		this.fontRendererObj.drawStringWithShadow(tag, x, tagY, 0xCCCCCC);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;
		McQueenHudConfig h = hud();
		if (h == null) return;

		int btnY = this.height - 26;
		int cx = this.width / 2;
		if (inRect(mouseX, mouseY, cx - 88, btnY, 80, 18)) {
			h.hudX = 10; h.hudY = 10;
			h.checklistX = 10; h.checklistY = 24;
			h.goalHudX = 10; h.goalHudY = 120;
			h.pickupHudX = 10; h.pickupHudY = 190;
			NotEnoughUpdates.INSTANCE.saveConfig();
			return;
		}
		if (inRect(mouseX, mouseY, cx + 8, btnY, 80, 18)) {
			NotEnoughUpdates.INSTANCE.saveConfig();
			this.mc.displayGuiScreen(null);
			return;
		}

		for (int id = BOX_PICKUP; id >= BOX_TIMER; id--) {
			int[] r = getBoxRect(id, h);
			if (inRect(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
				draggingBox = id;
				dragOffX = mouseX - r[0];
				dragOffY = mouseY - r[1];
				return;
			}
		}
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
		if (draggingBox >= 0 && clickedMouseButton == 0) {
			McQueenHudConfig h = hud();
			if (h != null) {
				setBoxPos(draggingBox, h, mouseX - dragOffX, mouseY - dragOffY);
			}
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		if (draggingBox >= 0) {
			draggingBox = -1;
			NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	private void drawSmallBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		int bg = hov ? (baseBg | 0x222222) : baseBg;
		int border = hov ? 0xEE8FA4CC : 0xAA4A5266;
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
