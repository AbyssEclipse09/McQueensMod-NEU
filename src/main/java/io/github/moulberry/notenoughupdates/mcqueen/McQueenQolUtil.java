package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class McQueenQolUtil {

	public static class ForgeSlot {
		public int slotNumber;
		public String itemName;
		public long finishTimeMs;
		public boolean readyAlerted;

		public ForgeSlot(int slotNumber, String itemName, long finishTimeMs, boolean readyAlerted) {
			this.slotNumber = slotNumber;
			this.itemName = itemName;
			this.finishTimeMs = finishTimeMs;
			this.readyAlerted = readyAlerted;
		}
	}

	public static class PickupEntry {
		public final String text;
		public final long expireMs;

		public PickupEntry(String text, long expireMs) {
			this.text = text;
			this.expireMs = expireMs;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Pattern TIME_LEFT_PATTERN = Pattern.compile("time remaining:\s*(.+)", Pattern.CASE_INSENSITIVE);
	private static final Pattern TIME_PART_PATTERN = Pattern.compile("(\d+)\s*([dhms])", Pattern.CASE_INSENSITIVE);
	private static final Pattern DAMAGE_PATTERN = Pattern.compile("^([^0-9]*)([0-9,]{4,})([^0-9]*)$");

	private final File forgeFile;
	private final Map<Integer, ForgeSlot> forgeSlots = new HashMap<Integer, ForgeSlot>();
	private final List<PickupEntry> pickupLog = new ArrayList<PickupEntry>();
	private final Map<String, Integer> prevInvCounts = new HashMap<String, Integer>();
	private boolean invBaselineReady = false;

	private static final int COMPACT_CHAT_LINE_ID = 774201;
	private String lastCompactClean = "";
	private int lastCompactCount = 1;
	private long lastCompactMs = 0L;

	private final Set<Integer> formattedDamageEntities = new HashSet<Integer>();
	private int qolTick = 0;

	public McQueenQolUtil(File neuDir) {
		this.forgeFile = (neuDir != null) ? new File(neuDir, "mcqueen_forge.json") : null;
		loadForgeSlots();
	}

	private McQueenQolConfig cfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
	}

	public List<ForgeSlot> getForgeSlotsSorted() {
		List<ForgeSlot> list = new ArrayList<ForgeSlot>(forgeSlots.values());
		list.sort((a, b) -> Integer.compare(a.slotNumber, b.slotNumber));
		return list;
	}

	public List<PickupEntry> getActivePickupLog() {
		long now = System.currentTimeMillis();
		Iterator<PickupEntry> it = pickupLog.iterator();
		while (it.hasNext()) {
			if (now > it.next().expireMs) it.remove();
		}
		return pickupLog;
	}

	public void pushPickupEntry(String text) {
		McQueenQolConfig c = cfg();
		if (c == null || !c.pickupLogEnabled || text == null || text.isEmpty()) return;
		pickupLog.add(0, new PickupEntry(text, System.currentTimeMillis() + 6500L));
		while (pickupLog.size() > 6) {
			pickupLog.remove(pickupLog.size() - 1);
		}
	}

	public void clearForgeSlots() {
		forgeSlots.clear();
		saveForgeSlots();
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Cleared saved Forge countdown slots.");
	}

	public void onWorldUnload() {
		formattedDamageEntities.clear();
		prevInvCounts.clear();
		invBaselineReady = false;
	}

	public void onClientTick(Minecraft mc) {
		McQueenQolConfig c = cfg();
		if (c == null || mc == null || mc.theWorld == null || mc.thePlayer == null) return;
		qolTick++;

		if (c.clientTimeModeIndex > 0) {
			long targetTime = getClientTimeTicks(c.clientTimeModeIndex);
			if (targetTime >= 0L) {
				mc.theWorld.setWorldTime(targetTime);
			}
		}
		if (c.disableWeather) {
			mc.theWorld.setRainStrength(0.0F);
			mc.theWorld.setThunderStrength(0.0F);
		}

		if (c.compactDamageNumbers && qolTick % 2 == 0) {
			compactNearbyDamageStands(mc);
		}

		if (c.forgeHudEnabled && qolTick % 10 == 0) {
			scanOpenForgeMenu(mc);
			checkForgeReadyAlerts(mc);
		}

		if (c.pickupLogEnabled && qolTick % 12 == 0) {
			scanInventoryPickups(mc);
		}
	}

	public static long getClientTimeTicks(int modeIndex) {
		switch (modeIndex) {
			case 1: return 6000L;
			case 2: return 12500L;
			case 3: return 15000L;
			case 4: return 18000L;
			default: return -1L;
		}
	}

	private void compactNearbyDamageStands(Minecraft mc) {
		List<Entity> list = mc.theWorld.loadedEntityList;
		if (list == null) return;
		if (formattedDamageEntities.size() > 500) {
			formattedDamageEntities.clear();
		}
		for (int i = 0; i < list.size(); i++) {
			Entity e = list.get(i);
			if (!(e instanceof EntityArmorStand)) continue;
			if (!e.hasCustomName()) continue;
			int id = e.getEntityId();
			if (formattedDamageEntities.contains(id)) continue;

			String raw = e.getCustomNameTag();
			if (raw == null || raw.isEmpty()) continue;
			if (raw.contains("/") || raw.contains("❤") || raw.contains("Lv")) continue;

			String clean = raw.replaceAll("(?i)§.", "").trim();
			Matcher m = DAMAGE_PATTERN.matcher(clean);
			if (!m.matches()) continue;

			try {
				long dmg = Long.parseLong(m.group(2).replace(",", ""));
				if (dmg < 1000L) continue;
				String compact = formatCompactDamage(dmg);
				boolean crit = clean.contains("✧") || clean.contains("✯") || raw.contains("§e") || raw.contains("§6");
				String formatted = crit
					? (EnumChatFormatting.WHITE + "✧" + EnumChatFormatting.GOLD + compact + EnumChatFormatting.WHITE + "✧")
					: (EnumChatFormatting.GRAY + compact);
				e.setCustomNameTag(formatted);
				formattedDamageEntities.add(id);
			} catch (NumberFormatException ignored) {
			}
		}
	}

	private static String formatCompactDamage(long n) {
		if (n >= 1_000_000_000L) return String.format(Locale.US, "%.2fB", n / 1_000_000_000.0);
		if (n >= 1_000_000L) return String.format(Locale.US, "%.2fM", n / 1_000_000.0);
		if (n >= 1_000L) return String.format(Locale.US, "%.1fk", n / 1_000.0);
		return String.valueOf(n);
	}

	private void scanOpenForgeMenu(Minecraft mc) {
		if (!(mc.currentScreen instanceof GuiChest)) return;
		try {
			ContainerChest cc = (ContainerChest) ((GuiChest) mc.currentScreen).inventorySlots;
			IInventory inv = cc.getLowerChestInventory();
			if (inv == null) return;
			String title = McQueenCrystalTracker.stripClean(inv.getDisplayName().getUnformattedText());
			if (!title.contains("the forge")) return;

			boolean changed = false;
			long now = System.currentTimeMillis();
			int slotIdx = 0;
			for (int i = 9; i < Math.min(27, inv.getSizeInventory()); i++) {
				ItemStack st = inv.getStackInSlot(i);
				if (st == null || !st.hasTagCompound()) continue;
				String nameClean = McQueenCrystalTracker.stripClean(st.getDisplayName());
				if (nameClean.isEmpty() || nameClean.contains("locked") || nameClean.contains("empty")) continue;

				NBTTagCompound tag = st.getTagCompound();
				if (!tag.hasKey("display", 10)) continue;
				NBTTagCompound disp = tag.getCompoundTag("display");
				if (!disp.hasKey("Lore", 9)) continue;

				NBTTagList lore = disp.getTagList("Lore", 8);
				for (int l = 0; l < lore.tagCount(); l++) {
					String lineClean = McQueenCrystalTracker.stripClean(lore.getStringTagAt(l));
					if (lineClean.contains("ready!") || lineClean.contains("click to claim")) {
						slotIdx++;
						ForgeSlot existing = forgeSlots.get(slotIdx);
						String prettyName = st.getDisplayName().replaceAll("(?i)§.", "").trim();
						if (existing == null || !existing.itemName.equals(prettyName) || existing.finishTimeMs > now) {
							forgeSlots.put(slotIdx, new ForgeSlot(slotIdx, prettyName, now, true));
							changed = true;
						}
						break;
					}
					Matcher tm = TIME_LEFT_PATTERN.matcher(lineClean);
					if (tm.find()) {
						long durMs = parseDurationMs(tm.group(1));
						if (durMs > 0L) {
							slotIdx++;
							String prettyName = st.getDisplayName().replaceAll("(?i)§.", "").trim();
							long finishAt = now + durMs;
							ForgeSlot existing = forgeSlots.get(slotIdx);
							if (existing == null || !existing.itemName.equals(prettyName) || Math.abs(existing.finishTimeMs - finishAt) > 15000L) {
								forgeSlots.put(slotIdx, new ForgeSlot(slotIdx, prettyName, finishAt, false));
								changed = true;
							}
						}
						break;
					}
				}
			}
			if (changed) saveForgeSlots();
		} catch (Exception ignored) {
		}
	}

	private static long parseDurationMs(String text) {
		if (text == null) return 0L;
		long ms = 0L;
		Matcher m = TIME_PART_PATTERN.matcher(text);
		while (m.find()) {
			try {
				long v = Long.parseLong(m.group(1));
				char unit = Character.toLowerCase(m.group(2).charAt(0));
				if (unit == 'd') ms += v * 86400_000L;
				else if (unit == 'h') ms += v * 3600_000L;
				else if (unit == 'm') ms += v * 60_000L;
				else if (unit == 's') ms += v * 1000L;
			} catch (NumberFormatException ignored) {}
		}
		return ms;
	}

	private void checkForgeReadyAlerts(Minecraft mc) {
		long now = System.currentTimeMillis();
		boolean dirty = false;
		for (ForgeSlot fs : forgeSlots.values()) {
			if (!fs.readyAlerted && now >= fs.finishTimeMs) {
				fs.readyAlerted = true;
				dirty = true;
				mc.thePlayer.playSound("random.levelup", 0.85F, 1.35F);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "Forge Ready! "
					+ EnumChatFormatting.GREEN + fs.itemName + EnumChatFormatting.GRAY + " (Slot #" + fs.slotNumber + ")");
			}
		}
		if (dirty) saveForgeSlots();
	}

	private void scanInventoryPickups(Minecraft mc) {
		if (mc.currentScreen != null) {
			snapshotInventory(mc);
			return;
		}
		Map<String, Integer> cur = new HashMap<String, Integer>();
		Map<String, String> prettyNames = new HashMap<String, String>();
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null || st.stackSize <= 0) continue;
			String clean = McQueenCrystalTracker.stripClean(st.getDisplayName());
			if (clean.isEmpty() || clean.contains("skyblock menu")) continue;
			cur.put(clean, cur.getOrDefault(clean, 0) + st.stackSize);
			if (!prettyNames.containsKey(clean)) {
				prettyNames.put(clean, st.getDisplayName());
			}
		}

		if (!invBaselineReady) {
			prevInvCounts.clear();
			prevInvCounts.putAll(cur);
			invBaselineReady = true;
			return;
		}

		for (Map.Entry<String, Integer> e : cur.entrySet()) {
			int prev = prevInvCounts.getOrDefault(e.getKey(), 0);
			int diff = e.getValue() - prev;
			if (diff > 0) {
				pushPickupEntry(EnumChatFormatting.GREEN + "+" + diff + " " + prettyNames.get(e.getKey()));
			}
		}
		prevInvCounts.clear();
		prevInvCounts.putAll(cur);
	}

	private void snapshotInventory(Minecraft mc) {
		prevInvCounts.clear();
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		for (int i = 0; i < inv.length; i++) {
			ItemStack st = inv[i];
			if (st == null || st.stackSize <= 0) continue;
			String clean = McQueenCrystalTracker.stripClean(st.getDisplayName());
			if (clean.isEmpty()) continue;
			prevInvCounts.put(clean, prevInvCounts.getOrDefault(clean, 0) + st.stackSize);
		}
		invBaselineReady = true;
	}

	private void saveForgeSlots() {
		if (forgeFile == null) return;
		BufferedWriter bw = null;
		try {
			JsonArray arr = new JsonArray();
			for (ForgeSlot fs : forgeSlots.values()) {
				JsonObject o = new JsonObject();
				o.addProperty("slot", fs.slotNumber);
				o.addProperty("name", fs.itemName);
				o.addProperty("finishMs", fs.finishTimeMs);
				o.addProperty("alerted", fs.readyAlerted);
				arr.add(o);
			}
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(forgeFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(arr));
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void loadForgeSlots() {
		forgeSlots.clear();
		if (forgeFile == null || !forgeFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(forgeFile), StandardCharsets.UTF_8));
			JsonArray arr = GSON.fromJson(br, JsonArray.class);
			if (arr == null) return;
			for (JsonElement el : arr) {
				if (el == null || !el.isJsonObject()) continue;
				JsonObject o = el.getAsJsonObject();
				int slot = o.has("slot") ? o.get("slot").getAsInt() : 1;
				String name = o.has("name") ? o.get("name").getAsString() : "Forge Item";
				long finish = o.has("finishMs") ? o.get("finishMs").getAsLong() : 0L;
				boolean alerted = o.has("alerted") && o.get("alerted").getAsBoolean();
				forgeSlots.put(slot, new ForgeSlot(slot, name, finish, alerted));
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onChatCompact(ClientChatReceivedEvent event) {
		if (event.isCanceled() || event.type == 2 || event.message == null) return;
		McQueenQolConfig c = cfg();
		if (c == null || !c.chatCompactorEnabled) return;

		String raw = event.message.getUnformattedText();
		if (raw == null) return;
		String clean = raw.replaceAll("(?i)§.", "").trim();
		if (clean.isEmpty() || clean.startsWith("[McQueen]")) return;

		long now = System.currentTimeMillis();
		if (clean.equals(lastCompactClean) && (now - lastCompactMs) <= 20000L) {
			lastCompactCount++;
			lastCompactMs = now;
			Minecraft mc = Minecraft.getMinecraft();
			if (mc != null && mc.ingameGUI != null && mc.ingameGUI.getChatGUI() != null) {
				GuiNewChat chat = mc.ingameGUI.getChatGUI();
				chat.deleteChatLine(COMPACT_CHAT_LINE_ID);
				IChatComponent copy = event.message.createCopy();
				copy.appendSibling(new ChatComponentText(EnumChatFormatting.GRAY + " (x" + lastCompactCount + ")"));
				chat.printChatMessageWithOptionalDeletion(copy, COMPACT_CHAT_LINE_ID);
				event.setCanceled(true);
			}
		} else {
			lastCompactClean = clean;
			lastCompactCount = 1;
			lastCompactMs = now;
		}
	}

	@SubscribeEvent
	public void onRenderBlockOverlay(RenderBlockOverlayEvent event) {
		if (event.overlayType != RenderBlockOverlayEvent.OverlayType.FIRE) return;
		McQueenQolConfig c = cfg();
		if (c == null || c.lowFireHeightPercent >= 100) return;

		event.setCanceled(true);
		if (c.lowFireHeightPercent <= 0) return;

		float factor = Math.min(1.0F, Math.max(0.0F, c.lowFireHeightPercent / 100.0F));
		float yShift = -0.3F - (1.0F - factor) * 0.45F;

		Minecraft mc = Minecraft.getMinecraft();
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 0.9F);
		GlStateManager.depthFunc(519);
		GlStateManager.depthMask(false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

		for (int i = 0; i < 2; ++i) {
			GlStateManager.pushMatrix();
			TextureAtlasSprite sprite = mc.getTextureMapBlocks().getAtlasSprite("minecraft:blocks/fire_layer_1");
			mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
			float u1 = sprite.getMinU();
			float u2 = sprite.getMaxU();
			float v1 = sprite.getMinV();
			float v2 = sprite.getMaxV();
			GlStateManager.translate((float) (-(i * 2 - 1)) * 0.24F, yShift, 0.0F);
			GlStateManager.rotate((float) (i * 2 - 1) * 10.0F, 0.0F, 1.0F, 0.0F);
			wr.begin(7, DefaultVertexFormats.POSITION_TEX);
			wr.pos(-0.5D, -0.5D, -0.5D).tex(u2, v2).endVertex();
			wr.pos(0.5D, -0.5D, -0.5D).tex(u1, v2).endVertex();
			wr.pos(0.5D, 0.5D, -0.5D).tex(u1, v1).endVertex();
			wr.pos(-0.5D, 0.5D, -0.5D).tex(u2, v1).endVertex();
			tess.draw();
			GlStateManager.popMatrix();
		}

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
		GlStateManager.depthMask(true);
		GlStateManager.depthFunc(515);
	}

	@SubscribeEvent
	public void onPlaySound(PlaySoundEvent event) {
		McQueenQolConfig c = cfg();
		if (c == null || event.name == null) return;
		String n = event.name.toLowerCase(Locale.US);

		if (c.muteEndermanSounds && (n.contains("endermen.portal") || n.contains("endermen.scream")
			|| n.contains("endermen.stare") || n.contains("endermen.hit") || n.contains("endermen.idle"))) {
			event.result = null;
			return;
		}
		if (c.muteExplosionSounds && (n.contains("random.explode") || n.contains("mob.zombie.remedy") || n.contains("mob.wither.spawn"))) {
			event.result = null;
			return;
		}
		if (c.muteAbilitySpamSounds && (n.contains("mob.ghast.scream") || n.contains("mob.ghast.moan")
			|| n.contains("mob.wither.shoot") || n.contains("mob.villager.haggle") || n.contains("mob.villager.yes"))) {
			event.result = null;
		}
	}

	public static void drawAndroidScaledTooltip(
		List<String> textLines,
		int mouseX,
		int mouseY,
		int screenWidth,
		int screenHeight,
		int maxTextWidth,
		FontRenderer font,
		float scale,
		boolean startAtTop
	) {
		if (textLines == null || textLines.isEmpty() || font == null) return;
		float s = Math.max(0.50F, Math.min(1.00F, scale));

		int scaledW = (int) Math.floor(screenWidth / s);
		int scaledH = (int) Math.floor(screenHeight / s);
		int scaledMX = (int) Math.floor(mouseX / s);
		int scaledMY = (int) Math.floor(mouseY / s);

		GlStateManager.pushMatrix();
		GlStateManager.scale(s, s, 1.0F);
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();

		int tooltipTextWidth = 0;
		for (String line : textLines) {
			int w = font.getStringWidth(line);
			if (w > tooltipTextWidth) tooltipTextWidth = w;
		}

		boolean needsWrap = false;
		int titleLinesCount = 1;
		int tooltipX = scaledMX + 12;
		if (tooltipX + tooltipTextWidth + 4 > scaledW) {
			tooltipX = scaledMX - 16 - tooltipTextWidth;
			if (tooltipX < 4) {
				if (scaledMX > scaledW / 2) {
					tooltipTextWidth = Math.max(40, scaledMX - 20);
				} else {
					tooltipTextWidth = Math.max(40, scaledW - 16 - scaledMX);
				}
				needsWrap = true;
			}
		}

		int effectiveMaxW = (maxTextWidth > 0) ? (int) (maxTextWidth / s) : -1;
		if (effectiveMaxW > 0 && tooltipTextWidth > effectiveMaxW) {
			tooltipTextWidth = effectiveMaxW;
			needsWrap = true;
		}

		List<String> renderLines = textLines;
		if (needsWrap) {
			int wrappedW = 0;
			List<String> wrapped = new ArrayList<String>();
			for (int i = 0; i < textLines.size(); i++) {
				List<String> split = font.listFormattedStringToWidth(textLines.get(i), tooltipTextWidth);
				if (i == 0) titleLinesCount = split.size();
				for (String wl : split) {
					int w = font.getStringWidth(wl);
					if (w > wrappedW) wrappedW = w;
					wrapped.add(wl);
				}
			}
			tooltipTextWidth = wrappedW;
			renderLines = wrapped;
			tooltipX = (scaledMX > scaledW / 2) ? (scaledMX - 16 - tooltipTextWidth) : (scaledMX + 12);
			if (tooltipX < 4) tooltipX = 4;
		}

		int tooltipHeight = 8;
		if (renderLines.size() > 1) {
			tooltipHeight += (renderLines.size() - 1) * 10;
			if (renderLines.size() > titleLinesCount) tooltipHeight += 2;
		}

		int tooltipY = scaledMY - 12;
		if (tooltipY + tooltipHeight + 6 > scaledH) {
			tooltipY = scaledH - tooltipHeight - 6;
		}
		if (startAtTop && tooltipY < 6) {
			tooltipY = 6;
		}

		final int zLevel = 300;
		final int bg = 0xF0100010;
		final int borderStart = 0x505000FF;
		final int borderEnd = (borderStart & 0xFEFEFE) >> 1 | (borderStart & 0xFF000000);

		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY - 4, tooltipX + tooltipTextWidth + 3, tooltipY - 3, bg, bg);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY + tooltipHeight + 3, tooltipX + tooltipTextWidth + 3, tooltipY + tooltipHeight + 4, bg, bg);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY - 3, tooltipX + tooltipTextWidth + 3, tooltipY + tooltipHeight + 3, bg, bg);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 4, tooltipY - 3, tooltipX - 3, tooltipY + tooltipHeight + 3, bg, bg);
		GuiUtils.drawGradientRect(zLevel, tooltipX + tooltipTextWidth + 3, tooltipY - 3, tooltipX + tooltipTextWidth + 4, tooltipY + tooltipHeight + 3, bg, bg);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY - 3 + 1, tooltipX - 3 + 1, tooltipY + tooltipHeight + 3 - 1, borderStart, borderEnd);
		GuiUtils.drawGradientRect(zLevel, tooltipX + tooltipTextWidth + 2, tooltipY - 3 + 1, tooltipX + tooltipTextWidth + 3, tooltipY + tooltipHeight + 3 - 1, borderStart, borderEnd);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY - 3, tooltipX + tooltipTextWidth + 3, tooltipY - 3 + 1, borderStart, borderStart);
		GuiUtils.drawGradientRect(zLevel, tooltipX - 3, tooltipY + tooltipHeight + 2, tooltipX + tooltipTextWidth + 3, tooltipY + tooltipHeight + 3, borderEnd, borderEnd);

		int yCur = tooltipY;
		for (int i = 0; i < renderLines.size(); i++) {
			font.drawStringWithShadow(renderLines.get(i), tooltipX, yCur, -1);
			if (i + 1 == titleLinesCount) {
				yCur += 2;
			}
			yCur += 10;
		}

		GlStateManager.enableLighting();
		GlStateManager.enableDepth();
		RenderHelper.enableStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.popMatrix();
	}
}
