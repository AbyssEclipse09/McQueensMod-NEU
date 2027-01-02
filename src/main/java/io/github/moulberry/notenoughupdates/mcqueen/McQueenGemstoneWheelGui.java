package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
import net.minecraft.client.gui.GuiScreen;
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
 * Touch-friendly Gemstone Route Radial Quick-Nav Panel (/gr), matching /wp Wheel style.
 */
public class McQueenGemstoneWheelGui extends GuiScreen {

	private static class RoutePill {
		final String routeName;
		final int pads;
		final boolean active;
		int bx, by, pw, ph;
		String displayText;

		RoutePill(String name, int pads, boolean active) {
			this.routeName = name;
			this.pads = pads;
			this.active = active;
		}
	}

	@Override
	public boolean doesGuiPauseGame() { return false; }

	private McQueenTracerConfig trCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenWaypoints.tracer : null;
	}

	private int ringRx() { return Math.min(138, Math.max(82, this.width / 2 - 64)); }
	private int ringRy() { return Math.min(72, Math.max(50, this.height / 2 - 48)); }

	private List<RoutePill> buildLayout(int cx, int cy, int rx, int ry, int minY, int maxY) {
		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();
		List<String> names = gr.getRouteNames();
		String active = gr.getActiveRouteName();
		List<RoutePill> list = new ArrayList<RoutePill>();
		for (int i = 0; i < names.size() && list.size() < 10; i++) {
			String n = names.get(i);
			list.add(new RoutePill(n, gr.getRouteSize(n), n.equals(active) && gr.isEnabled()));
		}
		int count = list.size();
		for (int i = 0; i < count; i++) {
			RoutePill rp = list.get(i);
			double ang = -Math.PI / 2.0 + (2.0 * Math.PI * i / count);
			int tx = cx + (int) Math.round(Math.cos(ang) * rx);
			int ty = cy + (int) Math.round(Math.sin(ang) * ry);
			String txt = (rp.active ? EnumChatFormatting.GREEN : EnumChatFormatting.LIGHT_PURPLE) + trimLabel(rp.routeName, 14)
				+ EnumChatFormatting.GRAY + " (" + rp.pads + ")";
			int pw = Math.min(116, Math.max(66, this.fontRendererObj.getStringWidth(txt) + 12));
			int ph = 18;
			rp.displayText = trimToPx(txt, pw - 8);
			rp.pw = pw;
			rp.ph = ph;
			rp.bx = Math.max(6, Math.min(this.width - pw - 6, tx - pw / 2));
			rp.by = Math.max(minY, Math.min(maxY - ph, ty - ph / 2));
		}
		for (int pass = 0; pass < 4; pass++) {
			for (int i = 0; i < count; i++) {
				RoutePill a = list.get(i);
				for (int j = i + 1; j < count; j++) {
					RoutePill b = list.get(j);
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
			this.mc.displayGuiScreen(null);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawRect(0, 0, this.width, this.height, 0x72060A12);
		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();
		McQueenTracerConfig tr = trCfg();
		boolean allTracersOn = (tr == null) || tr.allTracersEnabled;

		int cx = this.width / 2;
		int cy = this.height / 2 - 4;
		int rx = ringRx();
		int ry = ringRy();
		int topY = 10;
		int botY = this.height - 24;

		String actName = gr.getActiveRouteName();
		String header = (actName != null && !actName.isEmpty() && gr.isEnabled())
			? (EnumChatFormatting.LIGHT_PURPLE + "Gemstone Route: " + EnumChatFormatting.AQUA + actName
				+ EnumChatFormatting.GRAY + " • Pad #" + (gr.getCurrentIndex() + 1) + "/" + Math.max(1, gr.getActivePoints().size()))
			: (EnumChatFormatting.LIGHT_PURPLE + "Gemstone Routes " + EnumChatFormatting.GRAY + "(Tap a route or Paste)");
		this.drawCenteredString(this.fontRendererObj, header, cx, topY, 0xFFFFFF);

		drawEllipseOutline(cx, cy, rx, ry, 0.72f, 0.42f, 1.0f, 0.35f);

		List<RoutePill> pills = buildLayout(cx, cy, rx, ry, topY + 14, botY - 8);
		if (pills.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + "No saved routes yet — tap Paste below!", cx, cy - 34, 0xCCCCCC);
		} else {
			for (int i = 0; i < pills.size(); i++) {
				RoutePill rp = pills.get(i);
				boolean hov = inRect(mouseX, mouseY, rp.bx, rp.by, rp.pw, rp.ph);
				int fill = rp.active ? 0xCC183A26 : (hov ? 0xCC241C38 : 0xB80E1420);
				int border = rp.active ? 0xFF42F584 : (hov ? 0xFFCC77FF : 0xAA6A7E96);
				drawPillBox(rp.bx, rp.by, rp.pw, rp.ph, fill, border);
				this.drawCenteredString(this.fontRendererObj, rp.displayText, rp.bx + rp.pw / 2, rp.by + 5, 0xFFFFFF);
			}
		}

		drawPillBtn(cx - 50, cy - 20, 48, 16, EnumChatFormatting.GREEN + "Next", mouseX, mouseY, 0xBB163222, 0xCC48E28A);
		drawPillBtn(cx + 2, cy - 20, 48, 16, EnumChatFormatting.AQUA + "Nearest", mouseX, mouseY, 0xBB142A3A, 0xCC50D8FF);
		drawPillBtn(cx - 50, cy + 2, 48, 16, EnumChatFormatting.YELLOW + "+ Pad", mouseX, mouseY, 0xBB322A12, 0xCCF5C842);
		drawPillBtn(cx + 2, cy + 2, 48, 16, EnumChatFormatting.GOLD + "Paste", mouseX, mouseY, 0xBB322214, 0xCCFFAA33);

		boolean setupOn = gr.isSetupMode();
		int totalW = 352;
		int bx = cx - totalW / 2;
		drawPillBtn(bx, botY, 38, 16, EnumChatFormatting.WHITE + "Prev", mouseX, mouseY, 0xAA161C28, 0xAA6A7E96);
		drawPillBtn(bx + 41, botY, 38, 16, EnumChatFormatting.YELLOW + "Undo", mouseX, mouseY, 0xAA2A2212, 0xAA9A8240);
		drawPillBtn(bx + 82, botY, 66, 16,
			setupOn ? (EnumChatFormatting.RED + "LOS: ON") : (EnumChatFormatting.GRAY + "LOS: OFF"),
			mouseX, mouseY, setupOn ? 0xAA3E1818 : 0xAA161C28, setupOn ? 0xCCFF5533 : 0xAA6A7E96);
		drawPillBtn(bx + 151, botY, 72, 16,
			(allTracersOn ? EnumChatFormatting.GREEN + "Tracers: ON" : EnumChatFormatting.RED + "Tracers: OFF"),
			mouseX, mouseY, allTracersOn ? 0xAA143222 : 0xAA3A1414, allTracersOn ? 0xCC48E28A : 0xCCEE4444);
		drawPillBtn(bx + 226, botY, 56, 16,
			gr.isEnabled() ? (EnumChatFormatting.GREEN + "Show: ON") : (EnumChatFormatting.RED + "Show: OFF"),
			mouseX, mouseY, gr.isEnabled() ? 0xAA142A38 : 0xAA3A1414, 0xAA6A7E96);
		drawPillBtn(bx + 285, botY, 67, 16, EnumChatFormatting.LIGHT_PURPLE + "List (/gr l)", mouseX, mouseY, 0xAA261A3A, 0xCCBB77FF);

		restoreGl();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) return;

		McQueenGemstoneRoute gr = McQueenGemstoneRoute.getInstance();
		int cx = this.width / 2;
		int cy = this.height / 2 - 4;
		int rx = ringRx();
		int ry = ringRy();
		int botY = this.height - 24;

		List<RoutePill> pills = buildLayout(cx, cy, rx, ry, 24, botY - 8);
		for (int i = 0; i < pills.size(); i++) {
			RoutePill rp = pills.get(i);
			if (inRect(mouseX, mouseY, rp.bx, rp.by, rp.pw, rp.ph)) {
				if (rp.active) gr.setEnabled(false);
				else gr.loadRoute(rp.routeName, true);
				this.mc.displayGuiScreen(null);
				return;
			}
		}

		if (inRect(mouseX, mouseY, cx - 50, cy - 20, 48, 16)) { gr.stepNext(true); return; }
		if (inRect(mouseX, mouseY, cx + 2, cy - 20, 48, 16)) { gr.snapToNearest(true); return; }
		if (inRect(mouseX, mouseY, cx - 50, cy + 2, 48, 16)) { gr.addPadAtFeet(true); return; }
		if (inRect(mouseX, mouseY, cx + 2, cy + 2, 48, 16)) { gr.importFromClipboard("", true); return; }

		int totalW = 352;
		int bx = cx - totalW / 2;
		if (inRect(mouseX, mouseY, bx, botY, 38, 16)) { gr.stepPrev(true); return; }
		if (inRect(mouseX, mouseY, bx + 41, botY, 38, 16)) { gr.undoLastPad(true); return; }
		if (inRect(mouseX, mouseY, bx + 82, botY, 66, 16)) { gr.toggleSetupMode(); return; }
		if (inRect(mouseX, mouseY, bx + 151, botY, 72, 16)) {
			McQueenTracerConfig tr = trCfg();
			if (tr != null) {
				tr.allTracersEnabled = !tr.allTracersEnabled;
				NotEnoughUpdates.INSTANCE.saveConfig();
				McQueenCrystalTracker.sendChat("All Tracers: " + (tr.allTracersEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			}
			return;
		}
		if (inRect(mouseX, mouseY, bx + 226, botY, 56, 16)) { gr.toggleEnabled(); return; }
		if (inRect(mouseX, mouseY, bx + 285, botY, 67, 16)) {
			this.mc.displayGuiScreen(new McQueenGemstoneRouteGui());
		}
	}

	private void drawPillBtn(int x, int y, int w, int h, String label, int mx, int my, int fill, int border) {
		boolean hov = inRect(mx, my, x, y, w, h);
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
