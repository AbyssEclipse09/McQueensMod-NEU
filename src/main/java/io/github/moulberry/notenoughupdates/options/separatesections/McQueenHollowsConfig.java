package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenHollowsConfig {

	@Expose
	@ConfigOption(name = "Enable McQueen Utilities", desc = "Master toggle for all McQueen Crystal Hollows, Beacons, Pathfinder, Routes & HUDs")
	@ConfigEditorBoolean
	public boolean enabled = true;

	// --- Accordion 1: Visual 3D Pathfinder (0%-Risk Client Guide Line) ---

	@ConfigOption(name = "Crystal Hollows 3D Visual Pathfinder (/mq path)", desc = "100% visual-only async 3D A* guide line (Cyan = open caves, Orange = short Hard Stone cut). Never moves or mines.")
	@ConfigEditorAccordion(id = 1)
	public boolean pathfinderAccordion = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable CH 3D Pathfinder", desc = "Draws a live 3D visual guide line from your feet toward your active Wishing Compass / selected beacon")
	@ConfigEditorBoolean
	public boolean pathfinderEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Allow Short Hard Stone Shortcuts", desc = "Prefers open caves (Cyan); shows short dig-through cuts in Orange when no open tunnel connects")
	@ConfigEditorBoolean
	public boolean pathfinderAllowDig = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Target Active Compass Beacon", desc = "Automatically paths to your latest Wishing Compass beacon (or nearest unfinished structure)")
	@ConfigEditorBoolean
	public boolean pathfinderAutoTarget = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Recalculate Path Now", desc = "Immediately recompute the 3D visual path in the background")
	@ConfigEditorButton(buttonText = "Recalc")
	public Runnable recalcPathBtn = () -> McQueenManager.getInstance().getPathfinder().forceRecalculate();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Clear Visual Path", desc = "Clear the current 3D pathfinder line")
	@ConfigEditorButton(buttonText = "Clear")
	public Runnable clearPathBtn = () -> McQueenManager.getInstance().getPathfinder().clearPath();

	// --- Wishing Compass & Beacons ---

	@Expose
	@ConfigOption(name = "2-Click Compass Triangulation", desc = "OFF = 1-Click instant S05 packet beacon; ON = 2-Click needle triangulation")
	@ConfigEditorBoolean
	public boolean twoClickMode = false;

	@Expose
	@ConfigOption(name = "Crystal Nucleus Beacon", desc = "Show a Crystal Nucleus beacon (513, 106, 513) inside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean nucleusEnabled = true;

	@Expose
	@ConfigOption(name = "Show Waypoint Coordinates", desc = "Display X, Y, Z coordinates below each beacon label")
	@ConfigEditorBoolean
	public boolean showCoords = false;

	@Expose
	@ConfigOption(name = "Auto-Color by Structure", desc = "Color each Crystal Hollows structure beam automatically by biome")
	@ConfigEditorBoolean
	public boolean autoColorByStructure = true;

	@Expose
	@ConfigOption(name = "Manual Beam Color", desc = "Beam color used when Auto-Color is OFF or on custom waypoints")
	@ConfigEditorDropdown(values = {"Cyan", "Green", "Gold", "Red", "Purple", "Pink", "White", "Rainbow"})
	public int beamColorIndex = 0;

	@Expose
	@ConfigOption(name = "Slim Beacon Beam", desc = "Use a clean slim beam instead of a thick wide beam")
	@ConfigEditorBoolean
	public boolean slimBeam = true;

	@Expose
	@ConfigOption(name = "Target Tracer Line", desc = "Draw a thin tracer line to the nearest active waypoint")
	@ConfigEditorBoolean
	public boolean tracerEnabled = false;

	@Expose
	@ConfigOption(name = "Hide Beam When Near", desc = "Automatically hide beams within 8 blocks so your view stays clear")
	@ConfigEditorBoolean
	public boolean hideNearEnabled = true;

	@Expose
	@ConfigOption(name = "Auto-Hide Finished Crystals (/mq autohide)", desc = "Hide structure beacons once their crystal is collected/placed; auto-reappears all beacons after Nucleus reward!")
	@ConfigEditorBoolean
	public boolean autoHideFinished = true;

	@Expose
	@ConfigOption(name = "Full-Block Gemstone Panes", desc = "Render crisp 1x1x1 visual outline around thin stained glass panes in CH (visual only)")
	@ConfigEditorBoolean
	public boolean fullBlockGemstonePanes = true;

	@Expose
	@ConfigOption(name = "Fairy Grotto & Structure Scan", desc = "Auto-detect multiple Fairy Grottos and confirm Mines of Divan / Khazad-dum on visit")
	@ConfigEditorBoolean
	public boolean blockScanEnabled = true;

	@Expose
	@ConfigOption(name = "Metal Detector Solver", desc = "Pin buried Mines of Divan treasure after 3 distance readings (auto-clears when leaving Divan)")
	@ConfigEditorBoolean
	public boolean metalDetectorEnabled = true;

	@Expose
	@ConfigOption(name = "Rare Mob Radar", desc = "Alert & mark Boss Corleone, Key Guardian, and Worm/Scatha spawns")
	@ConfigEditorBoolean
	public boolean rareMobRadarEnabled = true;

	@Expose
	@ConfigOption(name = "Safe Spawned Powder Chest Highlight", desc = "Depth-tested highlight + chime ONLY for chests newly spawned within 10 blocks (no wall X-ray, no fake chests)")
	@ConfigEditorBoolean
	public boolean chestEspEnabled = true;

	@Expose
	@ConfigOption(name = "Chat Coords Beacons", desc = "Auto-create waypoints from coordinates shared in chat")
	@ConfigEditorBoolean
	public boolean chatCoordsEnabled = true;

	@Expose
	@ConfigOption(name = "Debug Packet & Clock Logs", desc = "Print S05 compass packets and raw lobby world-time ticks in chat")
	@ConfigEditorBoolean
	public boolean debugMode = false;

	@ConfigOption(name = "Add Waypoint Here", desc = "Create a custom beacon at your current position (never hidden by Auto-Hide)")
	@ConfigEditorButton(buttonText = "+ Add")
	public Runnable addHereBtn = () -> McQueenManager.getInstance().getTracker().addManualWaypoint("Saved Spot");

	@ConfigOption(name = "Spawn Test Beacon", desc = "Spawn a test waypoint 15 blocks ahead to preview colors")
	@ConfigEditorButton(buttonText = "Test")
	public Runnable testBeaconBtn = () -> McQueenManager.getInstance().getTracker().spawnTestBeacon();

	@ConfigOption(name = "Clear All Beacons", desc = "Remove all current lobby waypoints and clear cache for this lobby")
	@ConfigEditorButton(buttonText = "Clear")
	public Runnable clearBeaconsBtn = () -> McQueenManager.getInstance().getTracker().clearAll(true);
}
