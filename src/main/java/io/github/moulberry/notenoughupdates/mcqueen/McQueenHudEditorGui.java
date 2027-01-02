package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGemstoneRoutesConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenMiningHudConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

/**
 * McQueen V2.0 Touch HUD Editor (/mq hud)
 * - Every one of the 11 HUDs (including the 4-Quadrant CH Map) is individually touch-draggable,
 *   individually resizable (50%-200%), toggleable ON/OFF, and adjustable with 2px pixel nudge arrows!
 */
public class McQueenHudEditorGui extends GuiScreen {

	private static final int BOX_TOPBAR = 0;
	private static final int BOX_CHMAP = 1;
	private static final int BOX_PET = 2;
	private static final int BOX_TARGET = 3;
	private static final int BOX_TIMER = 4;
	private static final int BOX_CHECKLIST = 5;
	private static final int BOX_MINING = 6;
	private static final int BOX_GR = 7;
	private static final int BOX_GOAL = 8;
	private static final int BOX_PICKUP = 9;
	private static final int BOX_GEMPROFIT = 10;
	private static final int BOX_NUCSPLITS = 11;
	private static final int BOX_FORGE = 12;
	private static final int BOX_SKYMALL = 13;
	private static final int BOX_COUNT = 14;

	private int selectedBox = BOX_CHMAP;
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

	private McQueenMiningHudConfig miningHud() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud : null;
	}

	private McQueenGemstoneRoutesConfig grCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenHollows.gemstoneRoutes : null;
	}

	@Override
	public void onGuiClosed() {
		super.onGuiClosed();
		if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
	}

	private String getBoxName(int id) {
		switch (id) {
			case BOX_TOPBAR: return "Top Status Bar";
			case BOX_CHMAP: return "4-Quadrant Map";
			case BOX_PET: return "Active Pet Badge";
			case BOX_TARGET: return "Target Distance";
			case BOX_TIMER: return "Compass Timer";
			case BOX_CHECKLIST: return "CH Checklist";
			case BOX_MINING: return "Mining / Powder";
			case BOX_GR: return "Gemstone Route";
			case BOX_GOAL: return "Craft Goal";
			case BOX_PICKUP: return "Pickup Log";
			case BOX_GEMPROFIT: return "Gemstone Profit";
			case BOX_NUCSPLITS: return "Nucleus Splits";
			case BOX_FORGE: return "Forge Countdown";
			case BOX_SKYMALL: return "Sky Mall Buff";
			default: return "HUD";
		}
	}

	private boolean isBoxEnabled(int id, McQueenHudConfig h) {
		McQueenMiningHudConfig mh = miningHud();
		McQueenGemstoneRoutesConfig gr = grCfg();
		switch (id) {
			case BOX_TOPBAR: return h.topBarEnabled;
			case BOX_CHMAP: return mh != null && mh.chMapEnabled;
			case BOX_PET: return h.petBadgeEnabled;
			case BOX_TARGET: return h.targetDistEnabled;
			case BOX_TIMER: return mh != null && mh.timerHudEnabled;
			case BOX_CHECKLIST: return mh != null && (mh.checklistHudEnabled || mh.lobbyDayEnabled || mh.nucleusRunHudEnabled);
			case BOX_MINING: return mh != null && mh.miningHudEnabled;
			case BOX_GR: return gr != null && gr.grHudEnabled;
			case BOX_GOAL: return h.goalHudEnabled;
			case BOX_PICKUP: return h.pickupLogEnabled;
			case BOX_GEMPROFIT: return mh != null && mh.gemstoneProfitHudEnabled;
			case BOX_NUCSPLITS: return mh != null && mh.nucleusSplitsHudEnabled;
			case BOX_FORGE: return mh != null && mh.forgeCountdownHudEnabled;
			case BOX_SKYMALL: return mh != null && mh.skyMallHudEnabled;
			default: return true;
		}
	}

	private void toggleBoxEnabled(int id, McQueenHudConfig h) {
		McQueenMiningHudConfig mh = miningHud();
		McQueenGemstoneRoutesConfig gr = grCfg();
		switch (id) {
			case BOX_TOPBAR: h.topBarEnabled = !h.topBarEnabled; break;
			case BOX_CHMAP: if (mh != null) mh.chMapEnabled = !mh.chMapEnabled; break;
			case BOX_PET: h.petBadgeEnabled = !h.petBadgeEnabled; break;
			case BOX_TARGET: h.targetDistEnabled = !h.targetDistEnabled; break;
			case BOX_TIMER: if (mh != null) mh.timerHudEnabled = !mh.timerHudEnabled; break;
			case BOX_CHECKLIST:
				if (mh != null) {
					boolean next = !(mh.checklistHudEnabled || mh.lobbyDayEnabled || mh.nucleusRunHudEnabled);
					mh.checklistHudEnabled = next;
					mh.lobbyDayEnabled = next;
					mh.nucleusRunHudEnabled = next;
				}
				break;
			case BOX_MINING: if (mh != null) mh.miningHudEnabled = !mh.miningHudEnabled; break;
			case BOX_GR: if (gr != null) gr.grHudEnabled = !gr.grHudEnabled; break;
			case BOX_GOAL: h.goalHudEnabled = !h.goalHudEnabled; break;
			case BOX_PICKUP: h.pickupLogEnabled = !h.pickupLogEnabled; break;
			case BOX_GEMPROFIT: if (mh != null) mh.gemstoneProfitHudEnabled = !mh.gemstoneProfitHudEnabled; break;
			case BOX_NUCSPLITS: if (mh != null) mh.nucleusSplitsHudEnabled = !mh.nucleusSplitsHudEnabled; break;
			case BOX_FORGE: if (mh != null) mh.forgeCountdownHudEnabled = !mh.forgeCountdownHudEnabled; break;
			case BOX_SKYMALL: if (mh != null) mh.skyMallHudEnabled = !mh.skyMallHudEnabled; break;
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	private int getBoxScale(int id, McQueenHudConfig h) {
		McQueenMiningHudConfig mh = miningHud();
		switch (id) {
			case BOX_TOPBAR: return clampScale(h.topBarScale);
			case BOX_CHMAP: return clampScale(mh != null ? mh.chMapScale : 85);
			case BOX_PET: return clampScale(h.petBadgeScale);
			case BOX_TARGET: return clampScale(h.targetDistScale);
			case BOX_TIMER: return clampScale(h.timerScale);
			case BOX_CHECKLIST: return clampScale(h.checklistScale);
			case BOX_MINING: return clampScale(h.miningHudScale);
			case BOX_GR: return clampScale(h.grHudScale);
			case BOX_GOAL: return clampScale(h.goalHudScale);
			case BOX_PICKUP: return clampScale(h.pickupHudScale);
			case BOX_GEMPROFIT: return clampScale(h.gemProfitHudScale);
			case BOX_NUCSPLITS: return clampScale(h.nucSplitsHudScale);
			case BOX_FORGE: return clampScale(h.forgeHudScale);
			case BOX_SKYMALL: return clampScale(h.skyMallHudScale);
			default: return 100;
		}
	}

	private void adjustBoxScale(int id, McQueenHudConfig h, int delta) {
		int v = clampScale(getBoxScale(id, h) + delta);
		McQueenMiningHudConfig mh = miningHud();
		switch (id) {
			case BOX_TOPBAR: h.topBarScale = v; break;
			case BOX_CHMAP: if (mh != null) mh.chMapScale = v; break;
			case BOX_PET: h.petBadgeScale = v; break;
			case BOX_TARGET: h.targetDistScale = v; break;
			case BOX_TIMER: h.timerScale = v; break;
			case BOX_CHECKLIST: h.checklistScale = v; break;
			case BOX_MINING: h.miningHudScale = v; break;
			case BOX_GR: h.grHudScale = v; break;
			case BOX_GOAL: h.goalHudScale = v; break;
			case BOX_PICKUP: h.pickupHudScale = v; break;
			case BOX_GEMPROFIT: h.gemProfitHudScale = v; break;
			case BOX_NUCSPLITS: h.nucSplitsHudScale = v; break;
			case BOX_FORGE: h.forgeHudScale = v; break;
			case BOX_SKYMALL: h.skyMallHudScale = v; break;
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	private int[] getBoxRect(int id, McQueenHudConfig h) {
		float sc = getBoxScale(id, h) / 100.0F;
		int x = 10, y = 10, bw = 100, bh = 16;
		switch (id) {
			case BOX_TOPBAR: x = h.topBarX; y = h.topBarY; bw = 236; bh = 13; break;
			case BOX_CHMAP: x = h.chMapX; y = h.chMapY; bw = 76; bh = 76; break;
			case BOX_PET: x = h.petBadgeX; y = h.petBadgeY; bw = 96; bh = 13; break;
			case BOX_TARGET: x = h.targetDistX; y = h.targetDistY; bw = 122; bh = 13; break;
			case BOX_TIMER: x = h.hudX; y = h.hudY; bw = 98; bh = 12; break;
			case BOX_CHECKLIST: x = h.checklistX; y = h.checklistY; bw = 168; bh = 36; break;
			case BOX_MINING: x = h.miningHudX; y = h.miningHudY; bw = 152; bh = 28; break;
			case BOX_GR: x = h.grHudX; y = h.grHudY; bw = 138; bh = 12; break;
			case BOX_GOAL: x = h.goalHudX; y = h.goalHudY; bw = 128; bh = 32; break;
			case BOX_PICKUP: x = h.pickupHudX; y = h.pickupHudY; bw = 124; bh = 30; break;
			case BOX_GEMPROFIT: x = h.gemProfitHudX; y = h.gemProfitHudY; bw = 144; bh = 22; break;
			case BOX_NUCSPLITS: x = h.nucSplitsHudX; y = h.nucSplitsHudY; bw = 154; bh = 22; break;
			case BOX_FORGE: x = h.forgeHudX; y = h.forgeHudY; bw = 134; bh = 12; break;
			case BOX_SKYMALL: x = h.skyMallHudX; y = h.skyMallHudY; bw = 138; bh = 12; break;
		}
		return new int[]{x, y, Math.max(24, Math.round(bw * sc)), Math.max(11, Math.round(bh * sc))};
	}

	private void setBoxPos(int id, McQueenHudConfig h, int nx, int ny) {
		int[] r = getBoxRect(id, h);
		int clampedX = Math.max(2, Math.min(Math.max(4, this.width - r[2] - 2), nx));
		int clampedY = Math.max(2, Math.min(Math.max(4, this.height - r[3] - 2), ny));
		switch (id) {
			case BOX_TOPBAR: h.topBarX = clampedX; h.topBarY = clampedY; break;
			case BOX_CHMAP: h.chMapX = clampedX; h.chMapY = clampedY; break;
			case BOX_PET: h.petBadgeX = clampedX; h.petBadgeY = clampedY; break;
			case BOX_TARGET: h.targetDistX = clampedX; h.targetDistY = clampedY; break;
			case BOX_TIMER: h.hudX = clampedX; h.hudY = clampedY; break;
			case BOX_CHECKLIST: h.checklistX = clampedX; h.checklistY = clampedY; break;
			case BOX_MINING: h.miningHudX = clampedX; h.miningHudY = clampedY; break;
			case BOX_GR: h.grHudX = clampedX; h.grHudY = clampedY; break;
			case BOX_GOAL: h.goalHudX = clampedX; h.goalHudY = clampedY; break;
			case BOX_PICKUP: h.pickupHudX = clampedX; h.pickupHudY = clampedY; break;
			case BOX_GEMPROFIT: h.gemProfitHudX = clampedX; h.gemProfitHudY = clampedY; break;
			case BOX_NUCSPLITS: h.nucSplitsHudX = clampedX; h.nucSplitsHudY = clampedY; break;
			case BOX_FORGE: h.forgeHudX = clampedX; h.forgeHudY = clampedY; break;
			case BOX_SKYMALL: h.skyMallHudX = clampedX; h.skyMallHudY = clampedY; break;
		}
	}

	private void nudgeSelected(McQueenHudConfig h, int dx, int dy) {
		int[] r = getBoxRect(selectedBox, h);
		setBoxPos(selectedBox, h, r[0] + dx, r[1] + dy);
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawRect(0, 0, this.width, this.height, 0x55060910);
		McQueenHudConfig h = hud();
		if (h == null) return;

		// Draw all 11 HUD previews at their live positions and scales
		drawSimpleHudBox(BOX_TOPBAR, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GOLD + "142.5M " + EnumChatFormatting.DARK_GRAY + "| " + EnumChatFormatting.AQUA + "4.2k Bits "
				+ EnumChatFormatting.DARK_GRAY + "| " + EnumChatFormatting.GREEN + "Magma Fields "
				+ EnumChatFormatting.DARK_GRAY + "| " + EnumChatFormatting.WHITE + "60fps D6"
		}, true);

		// 4-Quadrant Map actual scaled preview!
		drawMapHudBox(h, mouseX, mouseY);

		drawSimpleHudBox(BOX_PET, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "Pet: " + EnumChatFormatting.AQUA + "[Lvl 100] Bal"
		}, true);

		drawSimpleHudBox(BOX_TARGET, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.AQUA + "Crystal Nucleus " + EnumChatFormatting.GRAY + "~" + EnumChatFormatting.WHITE + "240m"
		}, true);

		drawSimpleHudBox(BOX_TIMER, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.AQUA + "Compass: " + EnumChatFormatting.GREEN + "Ready!"
		}, false);

		drawSimpleHudBox(BOX_CHECKLIST, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GRAY + "[ch-1] " + EnumChatFormatting.WHITE + "Day " + EnumChatFormatting.GREEN + "6" + EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GREEN + "19.8 TPS",
			EnumChatFormatting.LIGHT_PURPLE + "Nuc Runs: " + EnumChatFormatting.WHITE + "3 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.AQUA + "2:18",
			EnumChatFormatting.GOLD + "Crystals (3/5): " + EnumChatFormatting.GREEN + "Jade " + EnumChatFormatting.RED + "Sapp Topz"
		}, false);

		drawSimpleHudBox(BOX_MINING, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.DARK_AQUA + "MS 3400 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.RED + "Ruby 20t",
			EnumChatFormatting.GOLD + "Chests: " + EnumChatFormatting.WHITE + "42 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.LIGHT_PURPLE + "180k/h"
		}, false);

		drawSimpleHudBox(BOX_GEMPROFIT, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "Pristine: " + EnumChatFormatting.WHITE + "42 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.GOLD + "8.4M/h",
			EnumChatFormatting.GRAY + "Session: " + EnumChatFormatting.YELLOW + "2.1M NPC"
		}, false);

		drawSimpleHudBox(BOX_NUCSPLITS, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "Nuc Split " + EnumChatFormatting.WHITE + "1:42 " + EnumChatFormatting.GRAY + "| PB: " + EnumChatFormatting.YELLOW + "2:08",
			EnumChatFormatting.AQUA + "Jade " + EnumChatFormatting.GREEN + "0:32 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.AQUA + "Topz " + EnumChatFormatting.GREEN + "1:15"
		}, false);

		drawSimpleHudBox(BOX_FORGE, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GOLD + "Forge: " + EnumChatFormatting.AQUA + "Refined Mithril " + EnumChatFormatting.GREEN + "14m"
		}, false);

		drawSimpleHudBox(BOX_SKYMALL, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.AQUA + "Sky Mall: " + EnumChatFormatting.GREEN + "+15% Powder " + EnumChatFormatting.GRAY + "(" + EnumChatFormatting.YELLOW + "14:22" + EnumChatFormatting.GRAY + ")"
		}, false);

		drawSimpleHudBox(BOX_GR, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "Route: " + EnumChatFormatting.AQUA + "ruby1 " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.WHITE + "Pad #4/17 (8m)"
		}, false);

		drawSimpleHudBox(BOX_GOAL, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.GOLD + "Goal: " + EnumChatFormatting.AQUA + "Divan Armor",
			EnumChatFormatting.GRAY + "- Divan Frag: " + EnumChatFormatting.YELLOW + "4/6",
			EnumChatFormatting.GRAY + "- Gem Mix: " + EnumChatFormatting.GREEN + "10/10"
		}, false);

		drawSimpleHudBox(BOX_PICKUP, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.LIGHT_PURPLE + "+1,240 Gemstone Powder",
			EnumChatFormatting.GREEN + "+8 Flawed Ruby",
			EnumChatFormatting.GREEN + "+16 Rough Ruby"
		}, false);

		// Floating Bottom Touch Control Dock for the Selected HUD
		drawBottomControlDock(h, mouseX, mouseY);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawMapHudBox(McQueenHudConfig h, int mx, int my) {
		int[] r = getBoxRect(BOX_CHMAP, h);
		int x = r[0], y = r[1], w = r[2], bh = r[3];
		boolean sel = (selectedBox == BOX_CHMAP);
		boolean hov = inRect(mx, my, x, y, w, bh);
		boolean en = isBoxEnabled(BOX_CHMAP, h);

		McQueenCrystalTracker tracker = McQueenManager.getInstance().getTracker();
		McQueenRenderer.drawChMapWidget(this.fontRendererObj, tracker, this.mc, x, y, getBoxScale(BOX_CHMAP, h) / 100.0F, true);
		if (!en) drawRect(x, y, x + w, y + bh, 0x88200A0A);

		int border = sel ? 0xFF4BE8FF : (hov ? 0xEEFFFFFF : (en ? 0xAA6A7E96 : 0xAA883333));
		drawBorderOnly(x - 1, y - 1, w + 2, bh + 2, border);
		if (sel || hov) {
			String tag = EnumChatFormatting.AQUA + "Map " + (miningHud() != null ? miningHud().chMapScale : 85) + "%" + (en ? "" : (EnumChatFormatting.RED + " OFF"));
			this.fontRendererObj.drawStringWithShadow(tag, x, Math.max(2, y - 10), 0xFFFFFF);
		}
	}

	private void drawSimpleHudBox(int id, McQueenHudConfig h, int mx, int my, String[] lines, boolean pillBg) {
		int[] r = getBoxRect(id, h);
		int x = r[0], y = r[1], w = r[2], bh = r[3];
		boolean sel = (selectedBox == id);
		boolean hov = inRect(mx, my, x, y, w, bh);
		boolean en = isBoxEnabled(id, h);
		float sc = getBoxScale(id, h) / 100.0F;

		int fill = !en ? 0x77281010 : (sel ? 0xAA132A3E : (pillBg ? 0xB80C1018 : 0x770C1018));
		int border = sel ? 0xFF4BE8FF : (hov ? 0xEEFFFFFF : (en ? 0x996A7E96 : 0x99AA4444));
		drawFlatBox(x, y, w, bh, fill, border);

		GlStateManager.pushMatrix();
		GlStateManager.translate(x + 3, y + 2, 0.0F);
		GlStateManager.scale(sc, sc, 1.0F);
		int ly = 0;
		for (int i = 0; i < lines.length; i++) {
			this.fontRendererObj.drawStringWithShadow(lines[i], 0, ly, en ? 0xFFFFFF : 0x888888);
			ly += 10;
		}
		GlStateManager.popMatrix();

		if (sel || hov) {
			String tag = EnumChatFormatting.YELLOW + getBoxName(id) + EnumChatFormatting.GRAY + " (" + getBoxScale(id, h) + "%)"
				+ (en ? "" : (EnumChatFormatting.RED + " OFF"));
			this.fontRendererObj.drawStringWithShadow(tag, x, Math.max(2, y - 10), 0xFFFFFF);
		}
	}

	private boolean hasSubToggleRow() {
		return selectedBox == BOX_MINING || selectedBox == BOX_CHECKLIST;
	}

	private void drawBottomControlDock(McQueenHudConfig h, int mx, int my) {
		McQueenMiningHudConfig mh = miningHud();
		int dockW = Math.min(392, this.width - 10);
		boolean subRow = hasSubToggleRow();
		int dockH = subRow ? 58 : 40;
		int left = (this.width - dockW) / 2;
		int top = this.height - dockH - 4;
		int right = left + dockW;

		drawFlatBox(left, top, dockW, dockH, 0xE60B0F18, 0xCC6B7D96);

		boolean en = isBoxEnabled(selectedBox, h);
		int sc = getBoxScale(selectedBox, h);
		String selLabel = EnumChatFormatting.AQUA + getBoxName(selectedBox) + EnumChatFormatting.GRAY + " " + sc + "%";
		this.fontRendererObj.drawStringWithShadow(selLabel, left + 8, top + 5, 0xFFFFFF);

		// Row 1 right controls: ON/OFF | Scale - | Scale + | Next
		drawFlatBtn(right - 134, top + 3, 38, 14, en ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF"), mx, my, en ? 0xAA163E28 : 0xAA4A1818);
		drawFlatBtn(right - 93, top + 3, 24, 14, EnumChatFormatting.WHITE + "S-", mx, my, 0xAA1E2838);
		drawFlatBtn(right - 66, top + 3, 24, 14, EnumChatFormatting.WHITE + "S+", mx, my, 0xAA1E2838);
		drawFlatBtn(right - 39, top + 3, 33, 14, EnumChatFormatting.AQUA + "Next", mx, my, 0xAA1A2C42);

		// Row 2: 2px Pixel Nudge Arrows + Context Button + Reset Pos + Phone Safe + Save
		int r2Y = top + 21;
		drawFlatBtn(left + 8, r2Y, 18, 15, EnumChatFormatting.WHITE + "<", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 28, r2Y, 18, 15, EnumChatFormatting.WHITE + "^", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 48, r2Y, 18, 15, EnumChatFormatting.WHITE + "v", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 68, r2Y, 18, 15, EnumChatFormatting.WHITE + ">", mx, my, 0xAA1E2838);

		if (selectedBox == BOX_CHMAP && mh != null) {
			drawFlatBtn(left + 90, r2Y, 76, 15,
				(mh.chMapHideOutsideCh ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + "Hollows Only",
				mx, my, mh.chMapHideOutsideCh ? 0xAA163E28 : 0x881E2430);
		} else if ((selectedBox == BOX_CHECKLIST || selectedBox == BOX_MINING) && mh != null) {
			drawFlatBtn(left + 90, r2Y, 76, 15,
				(mh.autoPushMiningBelowChecklist ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + "Auto-Stack",
				mx, my, mh.autoPushMiningBelowChecklist ? 0xAA163E28 : 0x881E2430);
		} else {
			this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + "Drag / Nudge", left + 92, r2Y + 4, 0x777777);
		}

		drawFlatBtn(right - 186, r2Y, 54, 15, EnumChatFormatting.RED + "Reset Pos", mx, my, 0xAA4A1C1C);
		drawFlatBtn(right - 129, r2Y, 64, 15, EnumChatFormatting.YELLOW + "Phone Safe", mx, my, 0xAA423314);
		drawFlatBtn(right - 62, r2Y, 56, 15, EnumChatFormatting.GREEN + "Save & Exit", mx, my, 0xAA163E28);

		// Row 3: Independent Sub-Toggles for Mining and Checklist
		if (subRow) {
			int r3Y = top + 39;
			int subW = (dockW - 24) / 3;
			if (selectedBox == BOX_MINING && mh != null) {
				drawFlatBtn(left + 8, r3Y, subW, 14, (mh.miningTicksHudEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Mining Ticks", mx, my, mh.miningTicksHudEnabled ? 0xAA163E28 : 0xAA3A1818);
				drawFlatBtn(left + 12 + subW, r3Y, subW, 14, (mh.miningAbilityHudEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Ability & Fuel", mx, my, mh.miningAbilityHudEnabled ? 0xAA163E28 : 0xAA3A1818);
				drawFlatBtn(left + 16 + subW * 2, r3Y, subW, 14, (mh.powderHudEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Powder Rate", mx, my, mh.powderHudEnabled ? 0xAA163E28 : 0xAA3A1818);
			} else if (selectedBox == BOX_CHECKLIST && mh != null) {
				drawFlatBtn(left + 8, r3Y, subW, 14, (mh.checklistHudEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Crystal List", mx, my, mh.checklistHudEnabled ? 0xAA163E28 : 0xAA3A1818);
				drawFlatBtn(left + 12 + subW, r3Y, subW, 14, (mh.lobbyDayEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Lobby Day", mx, my, mh.lobbyDayEnabled ? 0xAA163E28 : 0xAA3A1818);
				drawFlatBtn(left + 16 + subW * 2, r3Y, subW, 14, (mh.nucleusRunHudEnabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED) + "Nucleus Runs", mx, my, mh.nucleusRunHudEnabled ? 0xAA163E28 : 0xAA3A1818);
			}
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(null);
			return;
		}
		McQueenHudConfig h = hud();
		if (h != null) {
			if (keyCode == Keyboard.KEY_LEFT) { nudgeSelected(h, -2, 0); return; }
			if (keyCode == Keyboard.KEY_RIGHT) { nudgeSelected(h, 2, 0); return; }
			if (keyCode == Keyboard.KEY_UP) { nudgeSelected(h, 0, -2); return; }
			if (keyCode == Keyboard.KEY_DOWN) { nudgeSelected(h, 0, 2); return; }
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;
		McQueenHudConfig h = hud();
		if (h == null) return;

		McQueenMiningHudConfig mh = miningHud();
		int dockW = Math.min(392, this.width - 10);
		boolean subRow = hasSubToggleRow();
		int dockH = subRow ? 58 : 40;
		int left = (this.width - dockW) / 2;
		int top = this.height - dockH - 4;
		int right = left + dockW;
		int r2Y = top + 21;

		// Bottom Dock Clicks
		if (inRect(mouseX, mouseY, left, top, dockW, dockH)) {
			if (inRect(mouseX, mouseY, right - 134, top + 3, 38, 14)) { toggleBoxEnabled(selectedBox, h); return; }
			if (inRect(mouseX, mouseY, right - 93, top + 3, 24, 14)) { adjustBoxScale(selectedBox, h, -10); return; }
			if (inRect(mouseX, mouseY, right - 66, top + 3, 24, 14)) { adjustBoxScale(selectedBox, h, 10); return; }
			if (inRect(mouseX, mouseY, right - 39, top + 3, 33, 14)) { selectedBox = (selectedBox + 1) % BOX_COUNT; return; }

			if (inRect(mouseX, mouseY, left + 8, r2Y, 18, 15)) { nudgeSelected(h, -2, 0); return; }
			if (inRect(mouseX, mouseY, left + 28, r2Y, 18, 15)) { nudgeSelected(h, 0, -2); return; }
			if (inRect(mouseX, mouseY, left + 48, r2Y, 18, 15)) { nudgeSelected(h, 0, 2); return; }
			if (inRect(mouseX, mouseY, left + 68, r2Y, 18, 15)) { nudgeSelected(h, 2, 0); return; }

			if (selectedBox == BOX_CHMAP && mh != null && inRect(mouseX, mouseY, left + 90, r2Y, 76, 15)) {
				mh.chMapHideOutsideCh = !mh.chMapHideOutsideCh;
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if ((selectedBox == BOX_CHECKLIST || selectedBox == BOX_MINING) && mh != null && inRect(mouseX, mouseY, left + 90, r2Y, 76, 15)) {
				mh.autoPushMiningBelowChecklist = !mh.autoPushMiningBelowChecklist;
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, right - 186, r2Y, 54, 15)) {
				h.resetDefaultPositions(false);
				return;
			}
			if (inRect(mouseX, mouseY, right - 129, r2Y, 64, 15)) {
				h.applyPhoneSafeLayout(this.width, this.height);
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, right - 62, r2Y, 56, 15)) {
				NotEnoughUpdates.INSTANCE.saveConfig();
				this.mc.displayGuiScreen(null);
				return;
			}
			if (subRow) {
				int r3Y = top + 39;
				int subW = (dockW - 24) / 3;
				if (selectedBox == BOX_MINING && mh != null) {
					if (inRect(mouseX, mouseY, left + 8, r3Y, subW, 14)) { mh.miningTicksHudEnabled = !mh.miningTicksHudEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
					if (inRect(mouseX, mouseY, left + 12 + subW, r3Y, subW, 14)) { mh.miningAbilityHudEnabled = !mh.miningAbilityHudEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
					if (inRect(mouseX, mouseY, left + 16 + subW * 2, r3Y, subW, 14)) { mh.powderHudEnabled = !mh.powderHudEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
				} else if (selectedBox == BOX_CHECKLIST && mh != null) {
					if (inRect(mouseX, mouseY, left + 8, r3Y, subW, 14)) { mh.checklistHudEnabled = !mh.checklistHudEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
					if (inRect(mouseX, mouseY, left + 12 + subW, r3Y, subW, 14)) { mh.lobbyDayEnabled = !mh.lobbyDayEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
					if (inRect(mouseX, mouseY, left + 16 + subW * 2, r3Y, subW, 14)) { mh.nucleusRunHudEnabled = !mh.nucleusRunHudEnabled; NotEnoughUpdates.INSTANCE.saveConfig(); return; }
				}
			}
			return;
		}

		// Check selected box first so overlapping elements drag reliably
		int[] selR = getBoxRect(selectedBox, h);
		if (inRect(mouseX, mouseY, selR[0], selR[1], selR[2], selR[3])) {
			draggingBox = selectedBox;
			dragOffX = mouseX - selR[0];
			dragOffY = mouseY - selR[1];
			return;
		}
		for (int id = BOX_COUNT - 1; id >= 0; id--) {
			int[] r = getBoxRect(id, h);
			if (inRect(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
				selectedBox = id;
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
			if (h != null) setBoxPos(draggingBox, h, mouseX - dragOffX, mouseY - dragOffY);
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		if (draggingBox >= 0) {
			draggingBox = -1;
			if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
		}
	}

	private static int clampScale(int v) {
		return Math.max(50, Math.min(200, v));
	}

	private void drawFlatBtn(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
		boolean hov = inRect(mx, my, x, y, w, h);
		drawFlatBox(x, y, w, h, hov ? (baseBg | 0x222222) : baseBg, hov ? 0xEE5CEBFF : 0xAA6A7C94);
		this.drawCenteredString(this.fontRendererObj, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
	}

	private void drawFlatBox(int x, int y, int w, int h, int fill, int border) {
		drawRect(x, y, x + w, y + h, fill);
		drawBorderOnly(x, y, w, h, border);
	}

	private void drawBorderOnly(int x, int y, int w, int h, int border) {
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
