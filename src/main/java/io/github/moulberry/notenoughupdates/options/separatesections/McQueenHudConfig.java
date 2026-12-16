package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenHudConfig {

	@Expose
	@ConfigOption(name = "Compass Cooldown HUD", desc = "Show the 20s Wishing Compass cooldown timer inside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean timerHudEnabled = true;

	@Expose
	@ConfigOption(name = "Timer HUD X", desc = "Horizontal position of Compass Cooldown HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 500, minStep = 2)
	public int hudX = 10;

	@Expose
	@ConfigOption(name = "Timer HUD Y", desc = "Vertical position of Compass Cooldown HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 300, minStep = 2)
	public int hudY = 10;

	@Expose
	@ConfigOption(name = "Crystal & Parts Checklist HUD", desc = "Show 5 Crystals status, Precursor Automaton parts & Jungle Keys in CH")
	@ConfigEditorBoolean
	public boolean checklistHudEnabled = true;

	@Expose
	@ConfigOption(name = "Lobby Day & ID HUD", desc = "Show current Crystal Hollows lobby day & server ID")
	@ConfigEditorBoolean
	public boolean lobbyDayEnabled = true;

	@Expose
	@ConfigOption(name = "Checklist HUD X", desc = "Horizontal position of Crystal Checklist, Farming & Route HUDs")
	@ConfigEditorSlider(minValue = 2, maxValue = 500, minStep = 2)
	public int checklistX = 10;

	@Expose
	@ConfigOption(name = "Checklist HUD Y", desc = "Vertical position of Crystal Checklist, Farming & Route HUDs")
	@ConfigEditorSlider(minValue = 2, maxValue = 300, minStep = 2)
	public int checklistY = 24;

	@Expose
	@ConfigOption(name = "Yaw & Pitch Angle HUD", desc = "Show live decimal Yaw / Pitch and Lock status in Garden or when Camera Lock is active")
	@ConfigEditorBoolean
	public boolean angleHudEnabled = true;

	@Expose
	@ConfigOption(name = "Farming Rate & Profit HUD", desc = "Show live Blocks/sec, Melons/hr, session timer & est. NPC coins/hr in Garden")
	@ConfigEditorBoolean
	public boolean farmingHudEnabled = true;

	@Expose
	@ConfigOption(name = "Pest, Visitor & Limbo Alarms", desc = "Play loud chimes and show screen banners for Pests, Visitors, and Kicks/Limbo")
	@ConfigEditorBoolean
	public boolean gardenAlertsEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Ability & Drill Fuel HUD", desc = "Show Mining Speed Boost / Pickobulus cooldown and held drill fuel percentage")
	@ConfigEditorBoolean
	public boolean miningAbilityHudEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Grinding Session HUD", desc = "Show Treasure Chests opened and Mithril/Gemstone powder per hour in CH")
	@ConfigEditorBoolean
	public boolean powderHudEnabled = true;
}
