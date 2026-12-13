package io.github.moulberry.notenoughupdates.options.separatesections;

import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import io.github.moulberry.notenoughupdates.miscgui.NEUOverlayPlacements;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenCrystalTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public class McQueenCustomizerConfig {

	@ConfigOption(name = "Customize Held Item (/mq cust)", desc = "Open real NEU Item Customizer (Glint, Chroma, Animated Dye, Custom Icon & Name) for ANY Fakepixel item")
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

	@ConfigOption(name = "Custom Enchant Colors (/neuec)", desc = "Open real NEU Custom Enchantment Colour editor")
	@ConfigEditorButton(buttonText = "Edit")
	public Runnable openEnchantColors = () -> NotEnoughUpdates.INSTANCE.openGui = new GuiEnchantColour();

	@ConfigOption(name = "Inventory Button Editor (/mq inv)", desc = "Open real NEU Inventory Button editor (100+ items/skulls/icons & presets)")
	@ConfigEditorButton(buttonText = "Edit")
	public Runnable openInvButtons = () -> NotEnoughUpdates.INSTANCE.openGui = new GuiInvButtonEditor();

	@ConfigOption(name = "Toolbar & Overlay Positions", desc = "Adjust where the NEU bottom search bar & quick commands sit")
	@ConfigEditorButton(buttonText = "Move")
	public Runnable openOverlayPos = () -> NotEnoughUpdates.INSTANCE.openGui = new NEUOverlayPlacements();

	@ConfigOption(name = "Hide Left Potion Effect Boxes", desc = "Toggle hiding vanilla Night Vision / Speed boxes so they never overlap left buttons")
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable togglePotionHide = () -> {
		NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect = !NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect;
		NotEnoughUpdates.INSTANCE.saveConfig();
		McQueenCrystalTracker.sendChat("Hide Inventory Potion Effects: "
			+ (NotEnoughUpdates.INSTANCE.config.misc.hidePotionEffect ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
	};

	@ConfigOption(name = "Sync SkyBlock Recipe Repo", desc = "Download/refresh the offline NotEnoughUpdates-REPO item & recipe database")
	@ConfigEditorButton(runnableId = 22, buttonText = "Sync")
	public int syncRepoBtn = 0;
}
