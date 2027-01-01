package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointListGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointWheelGui;

public class McQueenNavigationConfig {

	// --- Subsection 1: Waypoints & Target Tracer ---

	@ConfigOption(name = "Waypoints & Target Tracer", desc = "Manual waypoints, waypoint labels, radial quick-selector, and target tracer line")
	@ConfigEditorAccordion(id = 1)
	public boolean waypointsAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Waypoints", desc = "Independent master switch for rendering waypoints and floating labels (does not hide Heads-Up Displays)")
	@ConfigEditorBoolean
	public boolean waypointsEnabled = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Open Radial Waypoint Selector (/mq wp)", desc = "Open the touch-friendly circular waypoint navigation wheel (or press the V key)")
	@ConfigEditorButton(buttonText = "Open Wheel")
	public Runnable openWaypointWheelBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointWheelGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Open Waypoint List & Quick Settings (/mq wp list)", desc = "View all active waypoints, pick targets, and adjust waypoint styling in one screen")
	@ConfigEditorButton(buttonText = "Open List")
	public Runnable openWaypointListBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointListGui();

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Clean Outlined Waypoint Pills", desc = "Draw crisp dark translucent pills with colored borders behind 3D waypoint labels")
	@ConfigEditorBoolean
	public boolean cleanPillWaypoints = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Waypoint Label Size (%)", desc = "Adjust 3D waypoint and Gemstone Route label size (60% is compact for mobile screens)")
	@ConfigEditorSlider(minValue = 50, maxValue = 250, minStep = 10)
	public int waypointSizePercent = 60;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Show Waypoint Coordinates", desc = "Display X, Y, Z block coordinates underneath waypoint names")
	@ConfigEditorBoolean
	public boolean showCoords = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Target Tracer Line", desc = "Draw a guiding line toward your active navigation target")
	@ConfigEditorBoolean
	public boolean tracerEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Through-Walls Shortcut Line", desc = "OFF = Lines respect solid cave walls; ON = Draw lines straight through blocks")
	@ConfigEditorBoolean
	public boolean tracerThroughWalls = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Target Tracer Line Color", desc = "Color used for the target tracer shortcut line")
	@ConfigEditorDropdown(values = {"Clean White", "Sky Cyan", "Bright Gold", "Mint Green", "Soft Pink"})
	public int tracerColorIndex = 0;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Add Manual Waypoint Here", desc = "Save a personal waypoint at your exact current coordinates")
	@ConfigEditorButton(buttonText = "Add Here")
	public Runnable addHereBtn = () -> McQueenManager.getInstance().getTracker().addManualWaypoint("Custom");

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reset Current Lobby Waypoints", desc = "Clear all lobby waypoints and restart tracking fresh for this server")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable clearWaypointsBtn = () -> McQueenManager.getInstance().getTracker().resetCurrentLobby(true);

	// --- Subsection 2: 3D Visual Pathfinder ---

	@ConfigOption(name = "3D Visual Pathfinder (/mq path)", desc = "Open-cave 3D breadcrumb pathfinding through Crystal Hollows tunnels")
	@ConfigEditorAccordion(id = 2)
	public boolean pathfinderAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Enable 3D Visual Pathfinder", desc = "Independent master switch for open-cave 3D path calculation and rendering")
	@ConfigEditorBoolean
	public boolean pathfinderEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Auto-Path to Crystal Nucleus Gate", desc = "Automatically calculate an open-cave path to the nearest Crystal Nucleus gate inside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean pathfinderAutoNucleus = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Allow Non-Nucleus Targets (/mq path other)", desc = "Allow pathfinding to structures, custom waypoints, or the next gemstone vein")
	@ConfigEditorBoolean
	public boolean pathfinderAllowOtherTargets = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "3D Path Line Color", desc = "Color used for the smooth 3D cave path line")
	@ConfigEditorDropdown(values = {"Clean White", "Sky Cyan", "Bright Gold", "Mint Green", "Soft Pink"})
	public int pathfinderColorIndex = 0;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Path to Crystal Nucleus Gate", desc = "Start calculating a live path to the nearest Crystal Nucleus entrance now")
	@ConfigEditorButton(buttonText = "Path Nucleus")
	public Runnable pathNucleusBtn = () -> McQueenManager.getInstance().getPathfinder().startNucleusPath(true);

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Stop & Clear Visual Path", desc = "Turn off and clear the active 3D visual path")
	@ConfigEditorButton(buttonText = "Clear Path")
	public Runnable clearPathBtn = () -> McQueenManager.getInstance().getPathfinder().stopPath(true);
}
