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
	@ConfigOption(name = "Checklist HUD X", desc = "Horizontal position of Crystal Checklist & Route HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 500, minStep = 2)
	public int checklistX = 10;

	@Expose
	@ConfigOption(name = "Checklist HUD Y", desc = "Vertical position of Crystal Checklist & Route HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 300, minStep = 2)
	public int checklistY = 24;
}
