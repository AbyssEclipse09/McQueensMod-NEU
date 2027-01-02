package io.github.moulberry.notenoughupdates.options.separatesections;

import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenCrystalTracker;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public class McQueenCustomizerConfig {

	@ConfigOption(name = "Customize Held Item", desc = "Glint, chroma, animated dye, custom icon & name (/mq cust)")
	@ConfigEditorButton(buttonText = "Customize")
	public Runnable openCustomizer = () -> {
		Minecraft mc = Minecraft.getMinecraft();
		ItemStack held = (mc != null && mc.thePlayer != null) ? mc.thePlayer.getHeldItem() : null;
		if (held == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Hold any item first to customize it.");
			return;
		}
		String key = ItemCustomizeManager.getCustomizeKeyForItem(held);
		if (key == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Cannot customize this item.");
			return;
		}
		NotEnoughUpdates.INSTANCE.openGui = new GuiItemCustomize(held, key);
	};

	@ConfigOption(name = "Enchant Colors (/neuec)", desc = "Customize enchantment colors in item tooltips")
	@ConfigEditorButton(buttonText = "Edit Colors")
	public Runnable openEnchantColors = () -> NotEnoughUpdates.INSTANCE.openGui = new GuiEnchantColour();

	@ConfigOption(name = "Hide Inv Potion Boxes", desc = "Hide vanilla potion boxes on the left of inventory")
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable togglePotionHide = () -> {
		NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect = !NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect;
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Hide Inventory Potion Boxes: "
			+ (NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	};

	@ConfigOption(name = "Sync Recipe Repo", desc = "Refresh offline SkyBlock items and recipes")
	@ConfigEditorButton(runnableId = 22, buttonText = "Sync Repo")
	public int syncRepoBtn = 0;
}
