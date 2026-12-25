package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRngGui;

public class McQueenQolConfig {

	// --- Accordion 1: Global Enchantment Glint Controls ---

	@ConfigOption(name = "Global Enchantment Glint Controls", desc = "1-click ON/OFF, global Opacity slider & Color Tint for ALL items & armor (GL4ES-safe)")
	@ConfigEditorAccordion(id = 1)
	public boolean glintAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Enchantment Glint (All Items)", desc = "1-Click ON/OFF for enchantment glint across EVERY item and armor piece (/mq glint)")
	@ConfigEditorBoolean
	public boolean globalGlintEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Global Glint Opacity (%)", desc = "Adjust glint visibility for all enchanted items & armor at once (0% = invisible, 100% = full)")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int globalGlintOpacity = 100;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Global Glint Color Tint", desc = "Apply a single color tint to all enchanted items & armor (per-item /mq cust still overrides)")
	@ConfigEditorDropdown(values = {"Default", "Purple", "Cyan", "Gold", "Red", "Green", "Pink", "White", "Rainbow"})
	public int globalGlintColorIndex = 0;

	// --- Accordion 2: Android Tooltip Scale & Visuals ---

	@ConfigOption(name = "Android Tooltips, Low-Fire & Block Outline", desc = "Mobile-first Tooltip Scale, Low-Fire slider, Custom Block Outline & Time/Weather")
	@ConfigEditorAccordion(id = 2)
	public boolean visualsAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Android Tooltip Scale", desc = "Shrinks ONLY item hover tooltips (0.50x-1.00x) while keeping inventory slots full-sized")
	@ConfigEditorSlider(minValue = 0.50f, maxValue = 1.00f, minStep = 0.05f)
	public float androidTooltipScale = 0.85f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Tooltip Start-at-Top", desc = "Pins tall SkyBlock item tooltips to the top of the screen so item names never clip off-screen")
	@ConfigEditorBoolean
	public boolean tooltipStartAtTop = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Low-Fire Overlay Height (%)", desc = "Shrink or hide blocking first-person fire flames (0% = hidden, 40% = low, 100% = vanilla)")
	@ConfigEditorSlider(minValue = 0, maxValue = 100, minStep = 5)
	public int lowFireHeightPercent = 35;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Custom Block Outline", desc = "Replace vanilla thin black block selection outline with a crisp colored outline")
	@ConfigEditorBoolean
	public boolean customBlockOutlineEnabled = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Block Outline Color", desc = "Color of the custom targeted block outline")
	@ConfigEditorDropdown(values = {"Cyan", "White", "Gold", "Green", "Red", "Purple", "Rainbow"})
	public int blockOutlineColorIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Block Outline Thickness", desc = "Line thickness for the custom targeted block outline")
	@ConfigEditorSlider(minValue = 1.0f, maxValue = 5.0f, minStep = 0.5f)
	public float blockOutlineThickness = 2.5f;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Client-Side Time Changer", desc = "Visually lock sky time (does NOT affect CH Lobby Day or TPS!)")
	@ConfigEditorDropdown(values = {"Server Default", "Day (Noon)", "Sunset", "Night", "Midnight"})
	public int clientTimeModeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Disable Weather (Rain/Snow)", desc = "Visually hides rain and thunder for cleaner visuals & smoother mobile FPS")
	@ConfigEditorBoolean
	public boolean disableWeather = false;

	// --- Accordion 3: Chat Compactor, Keyword Pings, RNG Journal, Damage & Pickups ---

	@ConfigOption(name = "Chat Pings, RNG Journal, Damage & Pickups", desc = "Custom Chat Keyword Pings, Personal RNG Drop Journal, Chat Compactor & Compact Damage")
	@ConfigEditorAccordion(id = 3)
	public boolean utilityAccordion = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Custom Chat Keyword Pings (/mq ping)", desc = "Chime + banner alert whenever any of your custom keywords appear in chat")
	@ConfigEditorBoolean
	public boolean keywordPingsEnabled = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Ping Keywords (comma-separated)", desc = "Words that trigger a ping chime & banner (e.g. grotto,corleone,bal,scatha)")
	@ConfigEditorText
	public String pingKeywords = "grotto,corleone,bal,scatha";

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Personal RNG Drop Journal (/mq rng)", desc = "Auto-logs rare Nucleus, Slayer, Dungeon & Scatha drops per profile with date and count")
	@ConfigEditorBoolean
	public boolean rngJournalEnabled = true;

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Open RNG Drop Journal", desc = "View all rare drops logged on your profiles")
	@ConfigEditorButton(buttonText = "Open GUI")
	public Runnable openRngGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRngGui();

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Clear Active Craft Goal", desc = "Remove your currently pinned Craft & Upgrade Goal (/mq goal)")
	@ConfigEditorButton(buttonText = "Clear")
	public Runnable clearGoalBtn = () -> McQueenManager.getInstance().getExtras().clearGoal();

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Chat Spam Compactor", desc = "Merges repeated consecutive chat lines into one clean line like 'Cooldown! (x6)'")
	@ConfigEditorBoolean
	public boolean chatCompactorEnabled = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Compact Damage Numbers (k/M/B)", desc = "Shortens large floating SkyBlock damage tags into clean 450k / 1.2M numbers")
	@ConfigEditorBoolean
	public boolean compactDamageNumbers = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Item & Powder Pickup Log HUD", desc = "Fading side feed showing recent Gemstone, Powder, and inventory item gains")
	@ConfigEditorBoolean
	public boolean pickupLogEnabled = false;

	// --- Accordion 4: Annoying Sound Muter & Battery Saver ---

	@ConfigOption(name = "Annoying Sound Muter & Battery Saver", desc = "Mute Enderman teleports, Wither Impact explosions, ability spam & 20 FPS Battery Saver")
	@ConfigEditorAccordion(id = 4)
	public boolean soundAccordion = false;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mute Enderman Teleport Spam", desc = "Silences mob.endermen.portal / scream / hit spam (great for Voidgloom Slayer)")
	@ConfigEditorBoolean
	public boolean muteEndermanSounds = false;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mute Wither Impact / Explosions", desc = "Silences Hyperion / Wither Impact explosion spam in Dungeons & Hub")
	@ConfigEditorBoolean
	public boolean muteExplosionSounds = false;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mute Ability / Jerry-Chine Spam", desc = "Silences ghast scream, wither shoot, and villager/ability spam sounds")
	@ConfigEditorBoolean
	public boolean muteAbilitySpamSounds = false;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Battery Saver Mode (20 FPS Cap)", desc = "Caps FPS to 20 to keep phone cool when idle; safely restores your real FPS cap when OFF (/mq fps)")
	@ConfigEditorBoolean
	public boolean batterySaverEnabled = false;

	@Expose
	public int savedOriginalFpsCap = 120;
}
