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

	// --- Nested Sidebar Sub-Categories Under Visuals & Alerts (NEF Style) ---

	@Expose
	@Category(
		name = "Alerts, Chat & Drop Journal",
		desc = "Custom Chat Keyword Pings, Chat Spam Compactor, Compact Damage Numbers & Personal Rare Drop Journal"
	)
	public McQueenAlertsConfig alerts = new McQueenAlertsConfig();

	@Expose
	@Category(
		name = "Item Customizer & Tools",
		desc = "Item Customizer (/mq cust), Custom Enchantment Colors (/neuec), Potion Effect Hider & Recipe Repository Sync"
	)
	public McQueenCustomizerConfig customizer = new McQueenCustomizerConfig();

	// --- Subsection 1: Global Enchantment Glint ---

	@ConfigOption(name = "Global Enchantment Glint Controls", desc = "Turn enchantment glint ON or OFF across all items and control opacity and color tint")
	@ConfigEditorAccordion(id = 1)
	public boolean glintAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Enchantment Glint (All Items)", desc = "Turn OFF to remove enchantment glint globally for higher mobile performance and cleaner textures")
	@ConfigEditorBoolean
	public boolean globalGlintEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Global Glint Opacity (%)", desc = "Reduce enchantment glint brightness from 100% down to subtle 25%-60%")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int globalGlintOpacity = 100;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Global Glint Color Tint", desc = "Apply a custom global color tint to all enchanted items")
	@ConfigEditorDropdown(values = {"Vanilla Purple", "Sky Cyan", "Bright Gold", "Crimson Red", "Mint Green", "Clean White", "Soft Pink", "Chroma Rainbow"})
	public int globalGlintColorIndex = 0;

	// --- Subsection 2: Android Tooltips, Fire & World Visuals ---

	@ConfigOption(name = "Android Tooltips, Fire & World Visuals", desc = "Mobile tooltip scaling, low fire height, custom block outlines, and client-side time and weather")
	@ConfigEditorAccordion(id = 2)
	public boolean visualsAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Android Tooltip Scale", desc = "Scale down tall SkyBlock item tooltips (0.50 to 1.00) so long descriptions fit cleanly on phone screens")
	@ConfigEditorSlider(minValue = 0.50f, maxValue = 1.00f, minStep = 0.05f)
	public float androidTooltipScale = 0.80f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Tooltip Start-at-Top", desc = "Clamp tall tooltips to the top of the screen so the item name is never cut off")
	@ConfigEditorBoolean
	public boolean tooltipStartAtTop = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Low-Fire Overlay Height (%)", desc = "Lower the first-person burning fire overlay (0% hides fire completely; 35% is clean low-fire)")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int lowFireHeightPercent = 35;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Custom Block Outline", desc = "Replace the thin black block selection outline with a bold colored outline")
	@ConfigEditorBoolean
	public boolean customBlockOutlineEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Block Outline Color", desc = "Color used for the custom block selection outline")
	@ConfigEditorDropdown(values = {"Sky Cyan", "Bright Gold", "Mint Green", "Soft Pink", "Crimson Red", "Clean White", "Chroma Rainbow"})
	public int blockOutlineColorIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Block Outline Thickness", desc = "Line thickness for the custom block outline")
	@ConfigEditorSlider(minValue = 1.0f, maxValue = 5.0f, minStep = 0.5f)
	public float blockOutlineThickness = 2.0f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Client-Side Time Changer", desc = "Lock your local sky time to Day, Sunset, Night, or Midnight without affecting the server")
	@ConfigEditorDropdown(values = {"Server Default", "Always Day (Noon)", "Always Sunset", "Always Night", "Always Midnight"})
	public int clientTimeModeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Disable Weather (Rain & Snow)", desc = "Hide client-side rain and snow particles for clearer vision and smoother frames per second")
	@ConfigEditorBoolean
	public boolean disableWeather = true;

	// --- Subsection 3: Sound Muter & Battery Saver ---

	@ConfigOption(name = "Sound Muter & Battery Saver", desc = "Mute repetitive ability spam sounds and cap frames per second to save phone battery")
	@ConfigEditorAccordion(id = 3)
	public boolean audioBatteryAccordion = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Enderman Teleport Spam", desc = "Silence repetitive Enderman and Aspect of the Void teleport sounds")
	@ConfigEditorBoolean
	public boolean muteEndermanSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Wither Impact & Explosions", desc = "Silence loud Wither Impact, Hyperion, and TNT explosion spam")
	@ConfigEditorBoolean
	public boolean muteExplosionSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Mute Ability & Jerry-Chine Spam", desc = "Silence repetitive ability activation and villager projectile spam sounds")
	@ConfigEditorBoolean
	public boolean muteAbilitySpamSounds = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Battery Saver Mode (20 Frames-Per-Second Cap)", desc = "Cap frame rate to 20 frames per second during long farming or powder grinding sessions to save battery and reduce heat")
	@ConfigEditorBoolean
	public boolean batterySaverEnabled = false;

	@Expose
	public int savedOriginalFpsCap = 120;
}
