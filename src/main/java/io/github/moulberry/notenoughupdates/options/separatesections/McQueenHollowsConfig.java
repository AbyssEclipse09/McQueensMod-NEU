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

	// --- Accordion 1: Visual 3D Pathfinder (Full User Control, Nucleus Gate Default, Zero Wall-Piercing) ---

	@ConfigOption(name = "CH 3D Visual Pathfinder (/mq path)", desc = "Strictly open-cave visual guide line to Crystal Nucleus Gates (~Y=120). Zero walls, full user control.")
	@ConfigEditorAccordion(id = 1)
	public boolean pathfinderAccordion = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable CH 3D Pathfinder", desc = "Master toggle for the visual 3D cave pathfinder (use /mq path cn to start, /mq path off to stop)")
	@ConfigEditorBoolean
	public boolean pathfinderEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Path to Nucleus Gate in CH", desc = "OFF = 100% manual control (/mq path cn to start); ON = auto-shows Nucleus gate path when in CH")
	@ConfigEditorBoolean
	public boolean pathfinderAutoNucleus = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Allow Non-Nucleus Targets (/mq path other)", desc = "OFF = Nucleus Gate ONLY (never paths to Jungle/Mithril/Grotto); ON = unlocks /mq path <name>")
	@ConfigEditorBoolean
	public boolean pathfinderAllowOtherTargets = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Depth-Tested Cave Line (Hide Behind Walls)", desc = "ON = path stays visually inside open caves and never bleeds through rock walls")
	@ConfigEditorBoolean
	public boolean pathfinderDepthTest = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Path to Crystal Nucleus Gate", desc = "Immediately routes through open caves to the nearest Nucleus entrance gate (~Y=120)")
	@ConfigEditorButton(buttonText = "Nucleus")
	public Runnable pathNucleusBtn = () -> McQueenManager.getInstance().getPathfinder().startNucleusPath(true);

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Stop / Clear Visual Path", desc = "Clear the active 3D pathfinder line")
	@ConfigEditorButton(buttonText = "Stop")
	public Runnable clearPathBtn = () -> McQueenManager.getInstance().getPathfinder().stopPath(true);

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
	@ConfigOption(name = "Safe Spawned Powder Chest Highlight", desc = "Depth-tested highlight + chime ONLY for chests newly spawned within 10 blocks (no wall X-ray)")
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
