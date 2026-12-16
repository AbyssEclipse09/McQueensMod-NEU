package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;

public class McQueenRouteBrowserGui extends GuiScreen {

	private static final int PANEL_W = 320;
	private static final int PANEL_H = 216;
	private static final int ROWS_PER_PAGE = 7;

	private int page = 0;
	private String pendingDeleteKey = null;
	private long pendingDeleteTime = 0L;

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

		// Transparent dark minimalist panel
		drawBorderedBox(left, top, PANEL_W, PANEL_H, 0xB810131A, 0xCC4A5266);

		McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
		McQueenGardenUtil garden = McQueenManager.getInstance().getGarden();
		List<McQueenRoutes.SavedRoute> all = routes.getAllSavedRoutes();

		int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) ROWS_PER_PAGE));
		if (page >= totalPages) page = totalPages - 1;
		if (page < 0) page = 0;

		String title = EnumChatFormatting.GOLD + "McQueen Saved Routes " + EnumChatFormatting.GRAY
			+ "(" + all.size() + " saved - Page " + (page + 1) + "/" + totalPages + ")";
		this.drawCenteredString(this.fontRendererObj, title, left + PANEL_W / 2, top + 8, 0xFFFFFF);

		// Active status line
		McQueenRoutes.SavedRoute active = routes.getActiveRoute();
		String status;
		if (routes.isRecording()) {
			status = EnumChatFormatting.RED + "REC: " + EnumChatFormatting.AQUA + routes.getRecordingRoute().name
				+ EnumChatFormatting.GRAY + " (" + routes.getRecordingRoute().nodes.size() + " pts)";
		} else if (active != null) {
			status = EnumChatFormatting.GREEN + "Loaded: " + EnumChatFormatting.AQUA + active.name
				+ EnumChatFormatting.GRAY + " [" + scopeShort(active.scope) + "]";
		} else {
			status = EnumChatFormatting.GRAY + "No route loaded";
		}
		this.fontRendererObj.drawStringWithShadow(status, left + 10, top + 22, 0xFFFFFF);

		// Divider
		drawRect(left + 6, top + 34, right - 6, top + 35, 0x804A5266);

		// Route rows
		if (all.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "No saved routes yet.", left + PANEL_W / 2, top + 88, 0xAAAAAA);
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.YELLOW + "Tap '+ Rec Garden' or use /mq r start <name>", left + PANEL_W / 2, top + 102, 0xFFFF55);
		} else {
			int start = page * ROWS_PER_PAGE;
			int end = Math.min(all.size(), start + ROWS_PER_PAGE);
			for (int i = start; i < end; i++) {
				McQueenRoutes.SavedRoute r = all.get(i);
				int rowIdx = i - start;
				int ry = top + 39 + rowIdx * 21;
				boolean isActive = (r == active);

				int rowBg = isActive ? 0x901A3326 : 0x66161B24;
				int rowBorder = isActive ? 0xCC33CC66 : 0x663A4254;
				drawBorderedBox(left + 8, ry, PANEL_W - 16, 18, rowBg, rowBorder);

				String tag = scopeBadge(r.scope);
				String label = tag + " " + EnumChatFormatting.WHITE + trimName(r.name, 16)
					+ EnumChatFormatting.GRAY + " (" + r.nodes.size() + ")";
				this.fontRendererObj.drawStringWithShadow(label, left + 13, ry + 5, 0xFFFFFF);

				// Buttons on the right side of each row
				int delX = right - 44;
				int farmX = right - 88;
				int loadX = (r.scope == McQueenRoutes.RouteScope.GARDEN) ? (right - 138) : (right - 94);
				int loadW = 46;

				// Load / Unload button
				String loadLbl = isActive ? (EnumChatFormatting.YELLOW + "Unload") : (EnumChatFormatting.GREEN + "Load");
				drawSmallButton(loadX, ry + 2, loadW, 14, loadLbl, mouseX, mouseY, isActive ? 0xAA4D3E12 : 0xAA174428);

				// Farm button (Garden routes only)
				if (r.scope == McQueenRoutes.RouteScope.GARDEN) {
					boolean farmingThis = isActive && garden != null && (garden.isAutoFollowActive() || garden.isAutoMelonActive());
					String farmLbl = farmingThis ? (EnumChatFormatting.RED + "Stop") : (EnumChatFormatting.AQUA + "Farm");
					drawSmallButton(farmX, ry + 2, 40, 14, farmLbl, mouseX, mouseY, farmingThis ? 0xAA5A1818 : 0xAA14384D);
				}

				// Delete button (2-tap confirm)
				String key = r.scope.name() + ":" + r.name;
				boolean confirm = key.equals(pendingDeleteKey) && (System.currentTimeMillis() - pendingDeleteTime < 3500L);
				String delLbl = confirm ? (EnumChatFormatting.RED + "Sure?") : (EnumChatFormatting.RED + "Del");
				drawSmallButton(delX, ry + 2, 34, 14, delLbl, mouseX, mouseY, confirm ? 0xCC7A1414 : 0x99421818);
			}
		}

		// Bottom action bar
		int barY = bottom - 26;
		drawRect(left + 6, barY - 4, right - 6, barY - 3, 0x804A5266);

		if (routes.isRecording()) {
			drawSmallButton(left + 8, barY, 74, 18, EnumChatFormatting.GREEN + "Stop & Save", mouseX, mouseY, 0xAA174428);
			drawSmallButton(left + 86, barY, 54, 18, EnumChatFormatting.RED + "Cancel", mouseX, mouseY, 0xAA5A1818);
		} else {
			drawSmallButton(left + 8, barY, 78, 18, EnumChatFormatting.GREEN + "+ Rec Garden", mouseX, mouseY, 0xAA174428);
			drawSmallButton(left + 90, barY, 58, 18, EnumChatFormatting.YELLOW + "Unload", mouseX, mouseY, 0xAA4D3E12);
		}

		// Pagination + Close
		drawSmallButton(right - 134, barY, 38, 18, EnumChatFormatting.WHITE + "< Prev", mouseX, mouseY, 0x88242A36);
		drawSmallButton(right - 92, barY, 38, 18, EnumChatFormatting.WHITE + "Next >", mouseX, mouseY, 0x88242A36);
		drawSmallButton(right - 48, barY, 40, 18, EnumChatFormatting.GRAY + "Close", mouseX, mouseY, 0x88242A36);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		int left = panelLeft();
		int top = panelTop();
		int right = left + PANEL_W;
		int bottom = top + PANEL_H;

		McQueenRoutes routes = McQueenManager.getInstance().getRoutes();
		McQueenGardenUtil garden = McQueenManager.getInstance().getGarden();
		List<McQueenRoutes.SavedRoute> all = routes.getAllSavedRoutes();
		int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) ROWS_PER_PAGE));

		// Check row buttons
		int start = page * ROWS_PER_PAGE;
		int end = Math.min(all.size(), start + ROWS_PER_PAGE);
		for (int i = start; i < end; i++) {
			McQueenRoutes.SavedRoute r = all.get(i);
			int ry = top + 39 + (i - start) * 21;
			boolean isActive = (r == routes.getActiveRoute());

			int delX = right - 44;
			int farmX = right - 88;
			int loadX = (r.scope == McQueenRoutes.RouteScope.GARDEN) ? (right - 138) : (right - 94);

			if (inRect(mouseX, mouseY, loadX, ry + 2, 46, 14)) {
				if (isActive) routes.unloadRoute();
				else routes.loadRoute(r);
				return;
			}
			if (r.scope == McQueenRoutes.RouteScope.GARDEN && inRect(mouseX, mouseY, farmX, ry + 2, 40, 14)) {
				boolean farmingThis = isActive && garden != null && (garden.isAutoFollowActive() || garden.isAutoMelonActive());
				if (farmingThis) {
					garden.stopAllAutomation("Stopped from Routes GUI", false);
				} else if (garden != null) {
					garden.startGardenRouteFarm(r);
					this.mc.displayGuiScreen(null);
				}
				return;
			}
			if (inRect(mouseX, mouseY, delX, ry + 2, 34, 14)) {
				String key = r.scope.name() + ":" + r.name;
				if (key.equals(pendingDeleteKey) && (System.currentTimeMillis() - pendingDeleteTime < 3500L)) {
					routes.deleteRoute(r);
					pendingDeleteKey = null;
				} else {
					pendingDeleteKey = key;
					pendingDeleteTime = System.currentTimeMillis();
				}
				return;
			}
		}

		// Bottom action bar clicks
		int barY = bottom - 26;
		if (routes.isRecording()) {
			if (inRect(mouseX, mouseY, left + 8, barY, 74, 18)) {
				routes.stopRecording(true);
				return;
			}
			if (inRect(mouseX, mouseY, left + 86, barY, 54, 18)) {
				routes.stopRecording(false);
				return;
			}
		} else {
			if (inRect(mouseX, mouseY, left + 8, barY, 78, 18)) {
				String name = (NotEnoughUpdates.INSTANCE.config.mcqueenRoutes != null)
					? NotEnoughUpdates.INSTANCE.config.mcqueenRoutes.nextRouteName : "";
				routes.startRecording(name, McQueenRoutes.RouteScope.GARDEN);
				if (NotEnoughUpdates.INSTANCE.config.mcqueenRoutes != null) {
					NotEnoughUpdates.INSTANCE.config.mcqueenRoutes.nextRouteName = "";
				}
				this.mc.displayGuiScreen(null);
				return;
			}
			if (inRect(mouseX, mouseY, left + 90, barY, 58, 18)) {
				routes.unloadRoute();
				return;
			}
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

	private void drawSmallButton(int x, int y, int w, int h, String label, int mx, int my, int baseBg) {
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

	private static String scopeBadge(McQueenRoutes.RouteScope s) {
		if (s == McQueenRoutes.RouteScope.GARDEN) return EnumChatFormatting.GREEN + "[GDN]";
		if (s == McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS) return EnumChatFormatting.LIGHT_PURPLE + "[CH]";
		return EnumChatFormatting.AQUA + "[SB]";
	}

	private static String scopeShort(McQueenRoutes.RouteScope s) {
		if (s == McQueenRoutes.RouteScope.GARDEN) return "Garden";
		if (s == McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS) return "CH";
		return "SkyBlock";
	}

	private static String trimName(String s, int max) {
		if (s == null) return "";
		return s.length() <= max ? s : (s.substring(0, max - 2) + "..");
	}
}
