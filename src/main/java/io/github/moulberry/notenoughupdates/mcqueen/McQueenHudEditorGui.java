package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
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
	private static final int BOX_FARM = 7;
	private static final int BOX_GR = 8;
	private static final int BOX_GOAL = 9;
	private static final int BOX_PICKUP = 10;
	private static final int BOX_COUNT = 11;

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

	private McQueenQolConfig qol() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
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
			case BOX_FARM: return "Farming / Angle";
			case BOX_GR: return "Gemstone Route";
			case BOX_GOAL: return "Craft Goal";
			case BOX_PICKUP: return "Pickup Log";
			default: return "HUD";
		}
	}

	private boolean isBoxEnabled(int id, McQueenHudConfig h) {
		switch (id) {
			case BOX_TOPBAR: return h.topBarEnabled;
			case BOX_CHMAP: return h.chMapEnabled;
			case BOX_PET: return h.petBadgeEnabled;
			case BOX_TARGET: return h.targetDistEnabled;
			case BOX_TIMER: return h.timerHudEnabled;
			case BOX_CHECKLIST: return h.checklistHudEnabled || h.lobbyDayEnabled || h.nucleusRunHudEnabled;
			case BOX_MINING: return h.miningHudEnabled;
			case BOX_FARM: return h.farmingHudEnabled || h.angleHudEnabled;
			case BOX_GR: return h.grHudEnabled;
			case BOX_GOAL: return h.goalHudEnabled;
			case BOX_PICKUP: {
				McQueenQolConfig q = qol();
				return q != null && q.pickupLogEnabled;
			}
			default: return true;
		}
	}

	private void toggleBoxEnabled(int id, McQueenHudConfig h) {
		switch (id) {
			case BOX_TOPBAR: h.topBarEnabled = !h.topBarEnabled; break;
			case BOX_CHMAP: h.chMapEnabled = !h.chMapEnabled; break;
			case BOX_PET: h.petBadgeEnabled = !h.petBadgeEnabled; break;
			case BOX_TARGET: h.targetDistEnabled = !h.targetDistEnabled; break;
			case BOX_TIMER: h.timerHudEnabled = !h.timerHudEnabled; break;
			case BOX_CHECKLIST: h.checklistHudEnabled = !h.checklistHudEnabled; break;
			case BOX_MINING: h.miningHudEnabled = !h.miningHudEnabled; break;
			case BOX_FARM: h.farmingHudEnabled = !h.farmingHudEnabled; h.angleHudEnabled = h.farmingHudEnabled; break;
			case BOX_GR: h.grHudEnabled = !h.grHudEnabled; break;
			case BOX_GOAL: h.goalHudEnabled = !h.goalHudEnabled; break;
			case BOX_PICKUP: {
				McQueenQolConfig q = qol();
				if (q != null) q.pickupLogEnabled = !q.pickupLogEnabled;
				break;
			}
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	private int getBoxScale(int id, McQueenHudConfig h) {
		switch (id) {
			case BOX_TOPBAR: return clampScale(h.topBarScale);
			case BOX_CHMAP: return clampScale(h.chMapScale);
			case BOX_PET: return clampScale(h.petBadgeScale);
			case BOX_TARGET: return clampScale(h.targetDistScale);
			case BOX_TIMER: return clampScale(h.timerScale);
			case BOX_CHECKLIST: return clampScale(h.checklistScale);
			case BOX_MINING: return clampScale(h.miningHudScale);
			case BOX_FARM: return clampScale(h.farmHudScale);
			case BOX_GR: return clampScale(h.grHudScale);
			case BOX_GOAL: return clampScale(h.goalHudScale);
			case BOX_PICKUP: return clampScale(h.pickupHudScale);
			default: return 100;
		}
	}

	private void adjustBoxScale(int id, McQueenHudConfig h, int delta) {
		int v = clampScale(getBoxScale(id, h) + delta);
		switch (id) {
			case BOX_TOPBAR: h.topBarScale = v; break;
			case BOX_CHMAP: h.chMapScale = v; break;
			case BOX_PET: h.petBadgeScale = v; break;
			case BOX_TARGET: h.targetDistScale = v; break;
			case BOX_TIMER: h.timerScale = v; break;
			case BOX_CHECKLIST: h.checklistScale = v; break;
			case BOX_MINING: h.miningHudScale = v; break;
			case BOX_FARM: h.farmHudScale = v; break;
			case BOX_GR: h.grHudScale = v; break;
			case BOX_GOAL: h.goalHudScale = v; break;
			case BOX_PICKUP: h.pickupHudScale = v; break;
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
			case BOX_FARM: x = h.farmHudX; y = h.farmHudY; bw = 148; bh = 22; break;
			case BOX_GR: x = h.grHudX; y = h.grHudY; bw = 138; bh = 12; break;
			case BOX_GOAL: x = h.goalHudX; y = h.goalHudY; bw = 128; bh = 32; break;
			case BOX_PICKUP: x = h.pickupHudX; y = h.pickupHudY; bw = 124; bh = 30; break;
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
			case BOX_FARM: h.farmHudX = clampedX; h.farmHudY = clampedY; break;
			case BOX_GR: h.grHudX = clampedX; h.grHudY = clampedY; break;
			case BOX_GOAL: h.goalHudX = clampedX; h.goalHudY = clampedY; break;
			case BOX_PICKUP: h.pickupHudX = clampedX; h.pickupHudY = clampedY; break;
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

		drawSimpleHudBox(BOX_FARM, h, mouseX, mouseY, new String[]{
			EnumChatFormatting.AQUA + "Yaw: 90.0  Pitch: 0.0",
			EnumChatFormatting.GREEN + "19.8 blk/s " + EnumChatFormatting.GRAY + "| " + EnumChatFormatting.GOLD + "12.4M/h"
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
			String tag = EnumChatFormatting.AQUA + "Map " + h.chMapScale + "%" + (en ? "" : (EnumChatFormatting.RED + " OFF"));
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

	private void drawBottomControlDock(McQueenHudConfig h, int mx, int my) {
		int dockW = Math.min(358, this.width - 10);
		int dockH = 40;
		int left = (this.width - dockW) / 2;
		int top = this.height - dockH - 4;
		int right = left + dockW;

		drawFlatBox(left, top, dockW, dockH, 0xE60B0F18, 0xCC6B7D96);

		boolean en = isBoxEnabled(selectedBox, h);
		int sc = getBoxScale(selectedBox, h);
		String selLabel = EnumChatFormatting.AQUA + getBoxName(selectedBox) + EnumChatFormatting.GRAY + " " + sc + "%";
		this.fontRendererObj.drawStringWithShadow(selLabel, left + 8, top + 5, 0xFFFFFF);

		// Row 1 right controls: ON/OFF | Scale - | Scale + | Hide Outside CH (for Map)
		drawFlatBtn(right - 134, top + 3, 38, 14, en ? (EnumChatFormatting.GREEN + "ON") : (EnumChatFormatting.RED + "OFF"), mx, my, en ? 0xAA163E28 : 0xAA4A1818);
		drawFlatBtn(right - 93, top + 3, 24, 14, EnumChatFormatting.WHITE + "S-", mx, my, 0xAA1E2838);
		drawFlatBtn(right - 66, top + 3, 24, 14, EnumChatFormatting.WHITE + "S+", mx, my, 0xAA1E2838);
		drawFlatBtn(right - 39, top + 3, 33, 14, EnumChatFormatting.AQUA + "Next", mx, my, 0xAA1A2C42);

		// Row 2: 2px Pixel Nudge Arrows (← ↑ ↓ →) + Map CH-Only toggle + Phone Safe + Save
		int r2Y = top + 21;
		drawFlatBtn(left + 8, r2Y, 20, 15, EnumChatFormatting.WHITE + "<", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 30, r2Y, 20, 15, EnumChatFormatting.WHITE + "^", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 52, r2Y, 20, 15, EnumChatFormatting.WHITE + "v", mx, my, 0xAA1E2838);
		drawFlatBtn(left + 74, r2Y, 20, 15, EnumChatFormatting.WHITE + ">", mx, my, 0xAA1E2838);

		if (selectedBox == BOX_CHMAP) {
			drawFlatBtn(left + 99, r2Y, 82, 15,
				(h.chMapHideOutsideCh ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + "CH-Only Map",
				mx, my, h.chMapHideOutsideCh ? 0xAA163E28 : 0x881E2430);
		} else if (selectedBox == BOX_CHECKLIST || selectedBox == BOX_MINING) {
			drawFlatBtn(left + 99, r2Y, 82, 15,
				(h.autoPushMiningBelowChecklist ? EnumChatFormatting.GREEN : EnumChatFormatting.GRAY) + "Auto-Stack",
				mx, my, h.autoPushMiningBelowChecklist ? 0xAA163E28 : 0x881E2430);
		} else {
			this.fontRendererObj.drawStringWithShadow(EnumChatFormatting.DARK_GRAY + "2px Nudge / Drag", left + 99, r2Y + 4, 0x777777);
		}

		drawFlatBtn(right - 134, r2Y, 66, 15, EnumChatFormatting.YELLOW + "Phone Safe", mx, my, 0xAA423314);
		drawFlatBtn(right - 64, r2Y, 58, 15, EnumChatFormatting.GREEN + "Save & Exit", mx, my, 0xAA163E28);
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

		int dockW = Math.min(358, this.width - 10);
		int dockH = 40;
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

			if (inRect(mouseX, mouseY, left + 8, r2Y, 20, 15)) { nudgeSelected(h, -2, 0); return; }
			if (inRect(mouseX, mouseY, left + 30, r2Y, 20, 15)) { nudgeSelected(h, 0, -2); return; }
			if (inRect(mouseX, mouseY, left + 52, r2Y, 20, 15)) { nudgeSelected(h, 0, 2); return; }
			if (inRect(mouseX, mouseY, left + 74, r2Y, 20, 15)) { nudgeSelected(h, 2, 0); return; }

			if (selectedBox == BOX_CHMAP && inRect(mouseX, mouseY, left + 99, r2Y, 82, 15)) {
				h.chMapHideOutsideCh = !h.chMapHideOutsideCh;
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if ((selectedBox == BOX_CHECKLIST || selectedBox == BOX_MINING) && inRect(mouseX, mouseY, left + 99, r2Y, 82, 15)) {
				h.autoPushMiningBelowChecklist = !h.autoPushMiningBelowChecklist;
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, right - 134, r2Y, 66, 15)) {
				h.applyPhoneSafeLayout(this.width, this.height);
				NotEnoughUpdates.INSTANCE.saveConfig();
				return;
			}
			if (inRect(mouseX, mouseY, right - 64, r2Y, 58, 15)) {
				NotEnoughUpdates.INSTANCE.saveConfig();
				this.mc.displayGuiScreen(null);
				return;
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
