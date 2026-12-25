/*
 * Copyright (C) 2022-2024 NotEnoughUpdates contributors
 *
 * This file is part of NotEnoughUpdates.
 *
 * NotEnoughUpdates is free software: you can redistribute it
 * and/or modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * NotEnoughUpdates is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with NotEnoughUpdates. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.moulberry.notenoughupdates.miscgui.itemcustomization;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NEUManager;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.autosubscribe.NEUAutoSubscribe;
import io.github.moulberry.notenoughupdates.core.ChromaColour;
import io.github.moulberry.notenoughupdates.core.config.ConfigUtil;
import io.github.moulberry.notenoughupdates.events.RepositoryReloadEvent;
import io.github.moulberry.notenoughupdates.miscfeatures.dev.AnimatedSkullExporter;
import io.github.moulberry.notenoughupdates.util.Constants;
import io.github.moulberry.notenoughupdates.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;

@NEUAutoSubscribe
public class ItemCustomizeManager {
	public static class ReloadListener implements IResourceManagerReloadListener {
		@Override
		public void onResourceManagerReload(IResourceManager resourceManager) {
			ItemCustomizeManager.loadedCustomGlintTexture = false;
		}
	}

	public static boolean disableTextureBinding = false;

	private static ResourceLocation CUSTOM_GLINT_TEXTURE = new ResourceLocation(
		"notenoughupdates:dynamic/custom_glint_texture");
	private static boolean loadedCustomGlintTexture = false;

	public static final String DEFAULT_GLINT_COLOR = ChromaColour.special(0, 0xcc, 0x6419FF);
	//A050FF 0x8040cc 100,25,255 64,19

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ItemDataMap itemDataMap = new ItemDataMap();

	public static class ItemDataMap {
		public HashMap<String, ItemData> itemData = new HashMap<>();
	}

	public static class ItemData {
		public String customName = null;
		public String customNamePrefix = "";
		public boolean overrideEnchantGlint = false;
		public boolean enchantGlintValue;

		public String customGlintColour = DEFAULT_GLINT_COLOR;

		public String customLeatherColour = null;
		public String[] animatedLeatherColours = null;
		public int animatedDyeTicks = 2;
		public DyeMode dyeMode = DyeMode.CYCLING;

		public String defaultItem = null;
		public String customItem = null;
	}

	public static void putItemData(String uuid, ItemData data) {
		itemDataMap.itemData.put(uuid, data);
	}

	public static void setCustomBlendFunc(String colour) {

        /*int argb = ChromaColour.specialToChromaRGB(colour);
        float[] hsv = Color.RGBtoHSB((argb >> 16) & 0xff, (argb >> 8) & 0xff, argb & 0xff, null);
        GL14.glBlendColor(1, 1, 1, hsv[2]);*/

		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
		//GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE);
	}

	private static McQueenQolConfig getQolCfg() {
		return (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
			? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
	}

	public static boolean isGlobalGlintDisabled() {
		McQueenQolConfig q = getQolCfg();
		return q != null && (!q.globalGlintEnabled || q.globalGlintOpacity <= 0);
	}

	public static float getGlobalGlintOpacityFactor() {
		McQueenQolConfig q = getQolCfg();
		if (q == null) return 1.0F;
		if (!q.globalGlintEnabled || q.globalGlintOpacity <= 0) return 0.0F;
		return Math.min(1.0F, Math.max(0.0F, q.globalGlintOpacity / 100.0F));
	}

	public static boolean hasGlobalGlintModification() {
		McQueenQolConfig q = getQolCfg();
		if (q == null) return false;
		return !q.globalGlintEnabled || q.globalGlintOpacity < 100 || q.globalGlintColorIndex > 0;
	}

	private static int getGlobalGlintBaseRgb() {
		McQueenQolConfig q = getQolCfg();
		int idx = (q != null) ? q.globalGlintColorIndex : 0;
		switch (idx) {
			case 1: return 0xFF8040CC; // Purple
			case 2: return 0xFF20E0FF; // Cyan
			case 3: return 0xFFFFCC22; // Gold
			case 4: return 0xFFFF3838; // Red
			case 5: return 0xFF38EE66; // Green
			case 6: return 0xFFFF66CC; // Pink
			case 7: return 0xFFEFEFEF; // White
			case 8: return 0xFF000000 | (Color.HSBtoRGB((System.currentTimeMillis() % 3500L) / 3500.0F, 0.82F, 1.0F) & 0xFFFFFF); // Rainbow
			default: return 0xFF8040CC; // Vanilla Enchant Purple
		}
	}

	private static int scaleColorByOpacity(int argb, float factor) {
		int a = Math.min(255, Math.max(0, Math.round(((argb >> 24) & 0xFF) * factor)));
		int r = Math.min(255, Math.max(0, Math.round(((argb >> 16) & 0xFF) * factor)));
		int g = Math.min(255, Math.max(0, Math.round(((argb >> 8) & 0xFF) * factor)));
		int b = Math.min(255, Math.max(0, Math.round((argb & 0xFF) * factor)));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	// GL4ES-safe item glint renderer (zero GL14 or raw GL11 matrix calls)
	private static void renderEffect(Consumer<Integer> renderModelCallback, int color) {
		GlStateManager.pushMatrix();

		GlStateManager.depthMask(false);
		GlStateManager.depthFunc(GL11.GL_EQUAL);
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
		Minecraft.getMinecraft().getTextureManager().bindTexture(getCustomGlintTexture());

		GlStateManager.matrixMode(5890);
		GlStateManager.pushMatrix();
		GlStateManager.scale(8.0F, 8.0F, 8.0F);
		float f = (float) (Minecraft.getSystemTime() % 3000L) / 3000.0F / 8.0F;
		GlStateManager.translate(f, 0.0F, 0.0F);
		GlStateManager.rotate(-50.0F, 0.0F, 0.0F, 1.0F);
		renderModelCallback.accept(color);
		GlStateManager.popMatrix();

		GlStateManager.pushMatrix();
		GlStateManager.scale(8.0F, 8.0F, 8.0F);
		float f1 = (float) (Minecraft.getSystemTime() % 4873L) / 4873.0F / 8.0F;
		GlStateManager.translate(-f1, 0.0F, 0.0F);
		GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
		renderModelCallback.accept(color);
		GlStateManager.popMatrix();

		GlStateManager.matrixMode(5888);
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.enableLighting();
		GlStateManager.depthFunc(515);
		GlStateManager.depthMask(true);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);

		GlStateManager.popMatrix();
	}

	private static void renderArmorGlint(Runnable renderModelCallback, float existed, int color) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(getCustomGlintTexture());
		GlStateManager.enableBlend();
		GlStateManager.depthFunc(514);
		GlStateManager.depthMask(false);
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);

		float red = ((color >> 16) & 0xFF) / 255.0F;
		float green = ((color >> 8) & 0xFF) / 255.0F;
		float blue = (color & 0xFF) / 255.0F;
		float alpha = ((color >> 24) & 0xFF) / 255.0F;

		for (int i = 0; i < 2; ++i) {
			GlStateManager.disableLighting();
			GlStateManager.color(red, green, blue, alpha);
			GlStateManager.matrixMode(5890);
			GlStateManager.loadIdentity();
			float f3 = 0.33333334F;
			GlStateManager.scale(f3, f3, f3);
			GlStateManager.rotate(30.0F - (float) i * 60.0F, 0.0F, 0.0F, 1.0F);
			GlStateManager.translate(0.0F, existed * (0.001F + (float) i * 0.003F) * 20.0F, 0.0F);
			GlStateManager.matrixMode(5888);
			renderModelCallback.run();
		}

		GlStateManager.matrixMode(5890);
		GlStateManager.loadIdentity();
		GlStateManager.matrixMode(5888);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableLighting();
		GlStateManager.depthMask(true);
		GlStateManager.depthFunc(515);
		GlStateManager.disableBlend();
	}

	public static void pre() {
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
	}

	public static boolean render3DGlint(String customEnchantGlint, float existed, Runnable renderModelCallback) {
		if (isGlobalGlintDisabled()) {
			return true;
		}
		float opacity = getGlobalGlintOpacityFactor();
		if (customEnchantGlint != null) {
			int colour = ChromaColour.specialToChromaRGB(customEnchantGlint);
			renderArmorGlint(renderModelCallback, existed, scaleColorByOpacity(colour, opacity));
			return true;
		}
		if (hasGlobalGlintModification()) {
			int colour = scaleColorByOpacity(getGlobalGlintBaseRgb(), opacity);
			renderArmorGlint(renderModelCallback, existed, colour);
			return true;
		}
		return false;
	}

	public static boolean renderEffectHook(String customEnchantGlint, Consumer<Integer> renderModelCallback) {
		if (isGlobalGlintDisabled()) {
			return true;
		}
		float opacity = getGlobalGlintOpacityFactor();
		if (customEnchantGlint != null) {
			int colour = ChromaColour.specialToChromaRGB(customEnchantGlint);
			renderEffect(renderModelCallback, scaleColorByOpacity(colour, opacity));
			return true;
		}
		if (hasGlobalGlintModification()) {
			int colour = scaleColorByOpacity(getGlobalGlintBaseRgb(), opacity);
			renderEffect(renderModelCallback, colour);
			return true;
		}
		return false;
	}

	public static ResourceLocation getCustomGlintTexture() {
		if (!loadedCustomGlintTexture) {
			loadedCustomGlintTexture = true;

			final ResourceLocation RES_ITEM_GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");

			try {
				BufferedImage originalGlint = ImageIO.read(Minecraft
					.getMinecraft()
					.getResourceManager()
					.getResource(RES_ITEM_GLINT)
					.getInputStream());
				BufferedImage newGlint = new BufferedImage(
					originalGlint.getWidth(),
					originalGlint.getHeight(),
					BufferedImage.TYPE_INT_ARGB
				);

				for (int x = 0; x < originalGlint.getWidth(); x++) {
					for (int y = 0; y < originalGlint.getHeight(); y++) {
						int argb = originalGlint.getRGB(x, y);

						int avgRGB = ((((argb >> 16) & 0xff) + ((argb >> 8) & 0xff) + (argb & 0xff)) / 3) & 0xff;

						int newArgb = (avgRGB << 24) | (avgRGB << 16) | (avgRGB << 8) | avgRGB;

						newGlint.setRGB(x, y, newArgb);
					}
				}

				Minecraft.getMinecraft().getTextureManager().loadTexture(CUSTOM_GLINT_TEXTURE, new DynamicTexture(newGlint));
			} catch (Exception e) {
				e.printStackTrace();
				CUSTOM_GLINT_TEXTURE = RES_ITEM_GLINT;
			}
		}
		return CUSTOM_GLINT_TEXTURE;
	}

	public static boolean isCustomizationMapEmpty() {
		return itemDataMap == null || itemDataMap.itemData == null || itemDataMap.itemData.isEmpty();
	}

	/**
	 * Fakepixel-safe customization key:
	 * 1) ExtraAttributes.uuid (standard NEU behavior)
	 * 2) ExtraAttributes.id (for Fakepixel SkyBlock items without a unique UUID)
	 * 3) Raw NBT display.Name (read directly from NBT so MixinItemStack.getDisplayName never recurses!)
	 * 4) Registry item name + damage metadata
	 */
	public static String getCustomizeKeyForItem(ItemStack stack) {
		if (stack == null) return null;
		String uuid = NEUManager.getUUIDForItem(stack);
		if (uuid != null && !uuid.isEmpty()) {
			return uuid;
		}
		NBTTagCompound tag = stack.getTagCompound();
		if (tag != null) {
			if (tag.hasKey("ExtraAttributes", 10)) {
				NBTTagCompound ea = tag.getCompoundTag("ExtraAttributes");
				if (ea.hasKey("id", 8)) {
					String sbId = ea.getString("id");
					if (sbId != null && !sbId.isEmpty()) {
						return "FP_ID:" + sbId;
					}
				}
			}
			if (tag.hasKey("display", 10)) {
				NBTTagCompound disp = tag.getCompoundTag("display");
				if (disp.hasKey("Name", 8)) {
					String rawName = disp.getString("Name");
					if (rawName != null && !rawName.isEmpty()) {
						String clean = Utils.cleanColour(rawName).trim();
						if (!clean.isEmpty()) {
							return "FP_NAME:" + clean;
						}
					}
				}
			}
		}
		Item item = stack.getItem();
		if (item != null && Item.itemRegistry.getNameForObject(item) != null) {
			return "FP_ITEM:" + Item.itemRegistry.getNameForObject(item).toString() + ":" + stack.getMetadata();
		}
		return null;
	}

	public static ItemData getDataForItem(ItemStack stack) {
		if (stack == null || isCustomizationMapEmpty()) return null;

		String uuid = getCustomizeKeyForItem(stack);

		if (uuid == null) {
			return null;
		} else {
			return itemDataMap.itemData.get(uuid);
		}
	}

	public static void tick() {
		disableTextureBinding = false;
	}

	public static void loadCustomization(File file) {
		itemDataMap = ConfigUtil.loadConfig(ItemDataMap.class, file, GSON);
		if (itemDataMap == null) {
			itemDataMap = new ItemDataMap();
		}
	}

	public static void saveCustomization(File file) {
		ConfigUtil.saveConfig(itemDataMap, file, GSON);
	}

	public static Item getCustomItem(ItemStack stack) {
		ItemData data = getDataForItem(stack);
		if (data == null || data.customItem == null || data.customItem.length() == 0 ||
			data.customItem.split(":").length == 0) return stack.getItem();
		Item newItem = Item.getByNameOrId(data.customItem.split(":")[0]);
		if (newItem == null) return stack.getItem();
		return newItem;
	}

	public static Item getCustomItem(ItemStack stack, String newItemString) {
		if (newItemString.split(":").length == 0) return stack.getItem();
		Item newItem = Item.getByNameOrId(newItemString.split(":")[0]);
		if (newItem == null) return stack.getItem();
		return newItem;
	}

	static Random random = new Random();
	static HashMap<Integer, Long> lastUpdate = new HashMap<>();
	static HashMap<Integer, Integer> damageMap = new HashMap<>();

	public static int getCustomItemDamage(ItemStack stack) {
		ItemData data = getDataForItem(stack);
		if (data == null || data.customItem == null || data.customItem.length() == 0) return stack.getMetadata();
		try {
			String damageString = data.customItem.split(":")[1];
			if (damageString.equals("?")) {
				ArrayList<ItemStack> list = new ArrayList<>();
				getCustomItem(stack).getSubItems(getCustomItem(stack), null, list);
				if (damageMap.get(stack.getTagCompound().hashCode()) == null || System.currentTimeMillis() - lastUpdate.get(
					stack.getTagCompound().hashCode()) > 250) {
					damageMap.put(stack.getTagCompound().hashCode(), random.nextInt(list.size()));

					lastUpdate.put(stack.getTagCompound().hashCode(), System.currentTimeMillis());
				}
				return damageMap.get(stack.getTagCompound().hashCode());
			} else if (getCustomItem(stack) == Items.skull) {
				String itemID = damageString.toUpperCase(Locale.ROOT).replace(" ", "_");
				ItemStack itemStack = NotEnoughUpdates.INSTANCE.manager.createItem(itemID);
				if (itemStack != null && itemStack.getItem() == Items.skull) {
					return 3;
				} else {
					NBTTagCompound animatedCustomSkull = getAnimatedCustomSkull(itemID, "");
					if (animatedCustomSkull != null) return 3;
				}
			}
			return Integer.parseInt(data.customItem.split(":")[1]);
		} catch (Exception e) {
			if (Item.getByNameOrId(data.defaultItem) == Items.skull && getCustomItem(stack) != Items.skull) return 0;
			return stack.getMetadata();
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event) {
		damageMap.clear();
		lastUpdate.clear();
	}

	public static boolean shouldRenderLeatherColour(ItemStack stack) {
		ItemData data = getDataForItem(stack);
		if (data == null || data.customItem == null || data.customItem.length() == 0)
			return stack.getItem() instanceof ItemArmor &&
				((ItemArmor) stack.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER;
		Item item = Item.getByNameOrId(data.customItem);
		if (item == null) return stack.getItem() instanceof ItemArmor &&
			((ItemArmor) stack.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER;
		return item instanceof ItemArmor &&
			((ItemArmor) item).getArmorMaterial() == ItemArmor.ArmorMaterial.LEATHER;
	}

	public static boolean hasCustomItem(ItemStack stack) {
		ItemData data = getDataForItem(stack);
		if (data == null || data.customItem == null || data.customItem.length() == 0 || data.defaultItem == null ||
			data.customItem.equals(data.defaultItem) || data.customItem.split(":").length == 0) return false;
		Item item = Item.getByNameOrId(data.customItem.split(":")[0]);
		Item defaultItem = Item.getByNameOrId(data.defaultItem);
		if (item == null) {
			data.customItem = null;
			return false;
		}
		if (item == defaultItem) {
			if (ItemCustomizeManager.getCustomSkull(stack) != null) {
				return true;
			}
		}
		return defaultItem != item;
	}

	public static ItemStack useCustomArmour(
		LayerArmorBase<?> instance,
		EntityLivingBase entitylivingbaseIn,
		int armorSlot
	) {
		ItemStack stack = instance.getCurrentArmor(entitylivingbaseIn, armorSlot);
		if (stack == null || getDataForItem(stack) == null) return stack;
		ItemStack newStack = stack.copy();
		newStack.setItem(ItemCustomizeManager.getCustomItem(newStack));
		newStack.setItemDamage(ItemCustomizeManager.getCustomItemDamage(newStack));
		if (newStack.hasTagCompound()) {
			NBTTagCompound customSkull = ItemCustomizeManager.getCustomSkull(newStack);
			if (customSkull != null) {
				newStack.getTagCompound().removeTag("SkullOwner");
				newStack.getTagCompound().setTag("SkullOwner", customSkull);
			}
		}
		if (armorSlot != 4 && !(newStack.getItem() instanceof ItemArmor))
			// Remove non armor from any slot except heads
			newStack = stack;

		if (newStack.getItem() == stack.getItem()
			&& newStack.getItemDamage() == stack.getItemDamage())
			return stack;
		return newStack;
	}

	public static ItemStack useCustomItem(ItemStack stack) {
		if (stack == null) return stack;
		if (!ItemCustomizeManager.hasCustomItem(stack)) return stack;
		ItemStack newStack = stack.copy();
		newStack.setItem(ItemCustomizeManager.getCustomItem(newStack));
		newStack.setItemDamage(ItemCustomizeManager.getCustomItemDamage(newStack));
		NBTTagCompound tagCompound = newStack.getTagCompound();
		if (tagCompound != null) {
			NBTTagCompound customSkull = ItemCustomizeManager.getCustomSkull(newStack);
			if (customSkull != null) {
				tagCompound.removeTag("SkullOwner");
				tagCompound.setTag("SkullOwner", customSkull);
			}
		}
		return newStack;
	}

	public static ItemStack setHeadArmour(EntityLivingBase instance, int i) {
		if (instance.getCurrentArmor(3) == null) return null;
		ItemStack stack = instance.getCurrentArmor(3).copy();
		stack.setItem(ItemCustomizeManager.getCustomItem(stack));
		stack.setItemDamage(ItemCustomizeManager.getCustomItemDamage(stack));
		NBTTagCompound tagCompound = stack.getTagCompound();
		if (tagCompound != null) {
			NBTTagCompound customSkull = ItemCustomizeManager.getCustomSkull(stack);
			if (customSkull != null) {
				tagCompound.removeTag("SkullOwner");
				tagCompound.setTag("SkullOwner", customSkull);
			}
		}
		return stack;
	}

	public static NBTTagCompound getCustomSkull(ItemStack stack) {
		ItemData data = getDataForItem(stack);

		if (data == null || data.customItem == null || data.customItem.isEmpty()) return null;
		try {
			String[] customItemSegments = data.customItem.split(":");
			String damageString = customItemSegments[1];
			String index = "";
			if (customItemSegments.length > 2) {
				index = customItemSegments[2];
			}
			if (getCustomItem(stack) == Items.skull) {
				String itemID = damageString.toUpperCase(Locale.ROOT).replace(" ", "_");
				NBTTagCompound animatedCustomSkull = getAnimatedCustomSkull(itemID, index);
				if (animatedCustomSkull != null) return animatedCustomSkull;
				ItemStack itemStack = NotEnoughUpdates.INSTANCE.manager.createItem(itemID);
				if (itemStack != null && itemStack.getItem() == Items.skull) {
					return itemStack.getTagCompound().getCompoundTag("SkullOwner");
				}
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	public static HashMap<String, AnimatedSkull> customSkulls = new HashMap<>();

	@SubscribeEvent
	public void onRepoReload(RepositoryReloadEvent event) {
		customSkulls.clear();
	}

	public static NBTTagCompound getAnimatedCustomSkull(String itemID, String textureIndex) {
		int presetIndex = -1;
		if (!textureIndex.isEmpty()) {
			try {
				presetIndex = Integer.parseInt(textureIndex);
			} catch (NumberFormatException e) {
			}
		}

		ArrayList<String> testSkulls = AnimatedSkullExporter.lastSkullsList;
		if ("TEST".equals(itemID) && !testSkulls.isEmpty()) {
			int animatedIndex = ItemCustomizationUtils.getTicksForList(2, testSkulls.size(), presetIndex);
			String skullTexture = testSkulls.get(animatedIndex);
			ItemStack skull = Utils.createSkull("test", skullTexture.split(":")[0], skullTexture.split(":")[1]);
			return skull.getTagCompound().getCompoundTag("SkullOwner");
		}

		if (customSkulls.containsKey(itemID)) {
			AnimatedSkull animatedSkull = customSkulls.get(itemID);
			if (animatedSkull == null) return null;
			int ticks = animatedSkull.ticks;
			int animatedIndex = ItemCustomizationUtils.getTicksForList(ticks, animatedSkull.skullOwners.size(), presetIndex);
			return animatedSkull.skullOwners.get(animatedIndex);
		}

		JsonObject animatedSkulls = Constants.ANIMATEDSKULLS;
		if (animatedSkulls == null) {
			customSkulls.put(itemID, null);
			return null;
		}
		if (!animatedSkulls.has("skins")) {
			customSkulls.put(itemID, null);
			return null;
		}
		if (!animatedSkulls.get("skins").getAsJsonObject().has(itemID)) {
			customSkulls.put(itemID, null);
			return null;
		}
		JsonObject skin = animatedSkulls.get("skins").getAsJsonObject().get(itemID).getAsJsonObject();
		if (!skin.has("textures")) {
			customSkulls.put(itemID, null);
			return null;
		}
		JsonArray skullTextures = skin.get("textures").getAsJsonArray();

		int ticks = skin.get("ticks").getAsInt();
		int animatedIndex = ItemCustomizationUtils.getTicksForList(ticks, skullTextures.size(), presetIndex);
		AnimatedSkull animatedSkull = new AnimatedSkull();
		animatedSkull.ticks = ticks;
		animatedSkull.skullOwners = new ArrayList<>();
		for (JsonElement skullTexture : skullTextures) {
			String texture = skullTexture.getAsString();
			//dont think the display name is important
			ItemStack skull = Utils.createSkull("test", texture.split(":")[0], texture.split(":")[1]);
			animatedSkull.skullOwners.add(skull.getTagCompound().getCompoundTag("SkullOwner"));
		}
		customSkulls.put(itemID, animatedSkull);
		return animatedSkull.skullOwners.get(animatedIndex);
	}

	public static List<String> getAnimatedSkullHelp(String damageString) {
		if (damageString.replace(":", "").equals("skull")) {
			return ItemCustomizationUtils.skullGuide;
		}
		JsonObject animatedSkulls = Constants.ANIMATEDSKULLS;
		if (animatedSkulls == null) return null;
		if (!animatedSkulls.has("help")) return null;

		String[] split = damageString.split(":");
		if (split.length < 2) return null;
		String itemID = split[1].toUpperCase(Locale.ROOT).replace(" ", "_");

		if (!animatedSkulls.get("help").getAsJsonObject().has(itemID)) return null;
		JsonArray helpLines = animatedSkulls.get("help").getAsJsonObject().get(itemID).getAsJsonArray();
		ArrayList<String> helpLinesStrings = new ArrayList<>();
		for (int i = 0; i < helpLines.size(); i++) {
			helpLinesStrings.add(helpLines.get(i).getAsString());
		}
		return helpLinesStrings;
	}

	static class AnimatedSkull {
		ArrayList<NBTTagCompound> skullOwners;
		int ticks;
	}

}
