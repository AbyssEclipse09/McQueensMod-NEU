package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.Category;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenQolConfig {

	@Expose
	@Category(name = "Alerts & Chat", desc = "Keyword pings, chat spam compactor, damage & drop journal")
	public McQueenAlertsConfig alerts = new McQueenAlertsConfig();

	@Expose
	@Category(name = "Customizer", desc = "Item customizer, enchant colors, potions & recipe repo sync")
	public McQueenCustomizerConfig customizer = new McQueenCustomizerConfig();

	@ConfigOption(name = "Enchantment Glint", desc = "Global glint toggle, opacity, and tint")
	@ConfigEditorAccordion(id = 1)
	public boolean glintAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Glint", desc = "Turn OFF to remove glint globally for higher FPS")
	@ConfigEditorBoolean
	public boolean globalGlintEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Glint Opacity (%)", desc = "Adjust glint brightness (0% - 100%)")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int globalGlintOpacity = 100;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Glint Color", desc = "Custom global tint for enchanted items")
	@ConfigEditorDropdown(values = {"Default Purple", "Aqua Cyan", "Gold", "Emerald Green", "Crimson Red", "Pure White", "Rainbow"})
	public int globalGlintColorIndex = 0;

	@ConfigOption(name = "Tooltips & World", desc = "Mobile tooltips, low fire, block outline, time & weather")
	@ConfigEditorAccordion(id = 2)
	public boolean visualsAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Tooltip Scale", desc = "Scale down tall SkyBlock tooltips on mobile (0.50 - 1.00)")
	@ConfigEditorSlider(minValue = 0.50f, maxValue = 1.00f, minStep = 0.05f)
	public float androidTooltipScale = 0.80f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Tooltip Start-at-Top", desc = "Clamp tall tooltips so the item title stays visible")
	@ConfigEditorBoolean
	public boolean tooltipStartAtTop = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Low Fire (%)", desc = "Lower burning fire overlay (0% hides fire; 35% low-fire)")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int lowFireHeightPercent = 35;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Block Outline", desc = "Bold colored block selection outline")
	@ConfigEditorBoolean
	public boolean customBlockOutlineEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Outline Color", desc = "Color for block selection outline")
	@ConfigEditorDropdown(values = {"Cyan", "White", "Gold", "Green", "Red", "Purple", "Rainbow"})
	public int blockOutlineColorIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Outline Thickness", desc = "Line thickness for block outline")
	@ConfigEditorSlider(minValue = 1.0f, maxValue = 5.0f, minStep = 0.5f)
	public float blockOutlineThickness = 2.0f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Client Time", desc = "Lock local sky time without affecting server")
	@ConfigEditorDropdown(values = {"Server Default", "Day (Noon)", "Sunset", "Night", "Midnight"})
	public int clientTimeModeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "No Weather", desc = "Hide rain and snow for clearer vision and FPS")
	@ConfigEditorBoolean
	public boolean disableWeather = true;

	@ConfigOption(name = "Sound & Battery", desc = "Mute spam sounds and 20 FPS battery saver")
	@ConfigEditorAccordion(id = 3)
	public boolean audioBatteryAccordion = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Enderman TP", desc = "Silence Enderman & AOTV teleport spam")
	@ConfigEditorBoolean
	public boolean muteEndermanSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Explosions", desc = "Silence Wither Impact, Hyperion & TNT spam")
	@ConfigEditorBoolean
	public boolean muteExplosionSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Ability Spam", desc = "Silence repetitive ability & Jerry-Chine sounds")
	@ConfigEditorBoolean
	public boolean muteAbilitySpamSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Battery Saver (20 FPS)", desc = "Cap frame rate to 20 FPS to save battery & reduce heat")
	@ConfigEditorBoolean
	public boolean batterySaverEnabled = false;

	@Expose
	public int savedOriginalFpsCap = 120;
}
