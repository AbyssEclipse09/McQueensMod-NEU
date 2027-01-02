package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenMiningHudConfig {

	@Expose
	@ConfigOption(name = "4-Quadrant CH Map", desc = "Show Crystal Hollows minimap with structure pins")
	@ConfigEditorBoolean
	public boolean chMapEnabled = true;

	@Expose
	@ConfigOption(name = "Hide Map Outside CH", desc = "Auto-hide 4-Quadrant Map outside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean chMapHideOutsideCh = true;

	@Expose
	@ConfigOption(name = "Map Size (%)", desc = "Resize the 4-Quadrant Map (50% - 200%)")
	@ConfigEditorSlider(minValue = 50, maxValue = 200, minStep = 5)
	public int chMapScale = 85;

	@Expose
	@ConfigOption(name = "Compass Cooldown", desc = "Show 20s Wishing Compass cooldown timer")
	@ConfigEditorBoolean
	public boolean timerHudEnabled = true;

	@Expose
	@ConfigOption(name = "Crystal Checklist", desc = "Show crystals, missing Automaton parts & Jungle Keys")
	@ConfigEditorBoolean
	public boolean checklistHudEnabled = true;

	@Expose
	@ConfigOption(name = "Lobby Day & Warning", desc = "Show Crystal Hollows day and lobby age")
	@ConfigEditorBoolean
	public boolean lobbyDayEnabled = true;

	@Expose
	@ConfigOption(name = "Nucleus Run Counter", desc = "Track completed Nucleus runs and average time")
	@ConfigEditorBoolean
	public boolean nucleusRunHudEnabled = true;

	@Expose
	@ConfigOption(name = "Nucleus Splits & PB", desc = "Movable HUD showing crystal splits and fastest run PB")
	@ConfigEditorBoolean
	public boolean nucleusSplitsHudEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Speed HUD", desc = "Show tick breakpoints, pickaxe ability, fuel & powder")
	@ConfigEditorBoolean
	public boolean miningHudEnabled = true;

	@Expose
	@ConfigOption(name = "Tick Breakpoint Line", desc = "Show current gemstone tick breakpoint and next speed")
	@ConfigEditorBoolean
	public boolean miningTicksHudEnabled = true;

	@Expose
	@ConfigOption(name = "Ability & Drill Fuel", desc = "Show pickaxe ability cooldown and live drill fuel")
	@ConfigEditorBoolean
	public boolean miningAbilityHudEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Grinding Line", desc = "Show chests opened and Mithril/Gemstone powder/hr")
	@ConfigEditorBoolean
	public boolean powderHudEnabled = true;

	@ConfigOption(name = "Reset Powder Session", desc = "Clear powder/hr and chest session counters")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetPowderBtn = () -> McQueenManager.getInstance().getGarden().resetPowderSession();

	@Expose
	@ConfigOption(name = "Gemstone Profit HUD", desc = "Movable HUD showing pristine procs and gemstone coins/hr")
	@ConfigEditorBoolean
	public boolean gemstoneProfitHudEnabled = true;

	@ConfigOption(name = "Reset Gemstone Profit", desc = "Clear gemstone profit and pristine counters")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetProfitBtn = () -> McQueenManager.getInstance().getGarden().resetGemstoneProfitSession();

	@Expose
	@ConfigOption(name = "Forge Countdown Line", desc = "Movable 1-line HUD showing soonest Forge finish time")
	@ConfigEditorBoolean
	public boolean forgeCountdownHudEnabled = true;

	@Expose
	@ConfigOption(name = "Sky Mall Buff HUD", desc = "Movable 1-line HUD showing active 20m Sky Mall perk & timer")
	@ConfigEditorBoolean
	public boolean skyMallHudEnabled = true;

	@Expose
	@ConfigOption(name = "Sky Mall Roll Alert", desc = "Chime and highlight in chat whenever your Sky Mall buff rolls")
	@ConfigEditorBoolean
	public boolean skyMallRollAlert = true;

	@Expose
	@ConfigOption(name = "Hide Duplicate NEU HUD", desc = "Auto-disable built-in NEU Crystal Hollows overlay")
	@ConfigEditorBoolean
	public boolean hideNeuDuplicateChOverlay = true;

	@Expose
	@ConfigOption(name = "Push Mining Below List", desc = "Auto-shift Mining HUD below Checklist to avoid overlap")
	@ConfigEditorBoolean
	public boolean autoPushMiningBelowChecklist = true;
}
