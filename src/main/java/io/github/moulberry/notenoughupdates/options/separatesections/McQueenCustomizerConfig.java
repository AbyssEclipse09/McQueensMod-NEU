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

	@ConfigOption(name = "Customize Held Item (/mq cust)", desc = "Open NotEnoughUpdates Item Customizer (Glint, Chroma, Animated Dye, Custom Icon & Name) for any held Fakepixel item")
	@ConfigEditorButton(buttonText = "Open")
	public Runnable openCustomizer = () -> {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.thePlayer == null || mc.thePlayer.getHeldItem() == null) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Hold any item in your hand first!");
			return;
		}
		ItemStack held = mc.thePlayer.getHeldItem();
		String key = ItemCustomizeManager.getCustomizeKeyForItem(held);
		if (key != null) {
			NotEnoughUpdates.INSTANCE.openGui = new GuiItemCustomize(held, key);
		}
	};

	@ConfigOption(name = "Custom Enchantment Colors (/neuec)", desc = "Open the Custom Enchantment Color editor for item tooltips")
	@ConfigEditorButton(buttonText = "Edit")
	public Runnable openEnchantColors = () -> NotEnoughUpdates.INSTANCE.openGui = new GuiEnchantColour();

	@ConfigOption(name = "Hide Left Inventory Potion Effect Boxes", desc = "Toggle hiding vanilla Night Vision and Speed boxes so they never overlap left-side inventory buttons")
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable togglePotionHide = () -> {
		NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect = !NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect;
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Hide Inventory Potion Effects: "
			+ (NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	};

	@ConfigOption(name = "Sync SkyBlock Recipe Repository", desc = "Download or refresh the offline NotEnoughUpdates item and recipe database")
	@ConfigEditorButton(runnableId = 22, buttonText = "Sync")
	public int syncRepoBtn = 0;
}
