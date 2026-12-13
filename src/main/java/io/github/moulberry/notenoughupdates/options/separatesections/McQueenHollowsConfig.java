package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenHollowsConfig {

	@Expose
	@ConfigOption(name = "Enable McQueen Utilities", desc = "Master toggle for all McQueen Crystal Hollows, Beacons, Routes & HUDs")
	@ConfigEditorBoolean
	public boolean enabled = true;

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
	@ConfigOption(name = "Auto-Hide Finished Crystals", desc = "Hide structure beacons once their crystal is marked collected in Tab")
	@ConfigEditorBoolean
	public boolean autoHideFinished = true;

	@Expose
	@ConfigOption(name = "Full-Block Gemstone Panes", desc = "Render crisp 1x1x1 full-block highlight around thin stained glass panes in CH")
	@ConfigEditorBoolean
	public boolean fullBlockGemstonePanes = true;

	@Expose
	@ConfigOption(name = "Fairy Grotto & Structure Scan", desc = "Auto-detect Fairy Grottos and confirm Mines of Divan / Khazad-dum")
	@ConfigEditorBoolean
	public boolean blockScanEnabled = true;

	@Expose
	@ConfigOption(name = "Metal Detector Solver", desc = "Pin buried Mines of Divan treasure after 3 distance readings")
	@ConfigEditorBoolean
	public boolean metalDetectorEnabled = true;

	@Expose
	@ConfigOption(name = "Rare Mob Radar", desc = "Alert & mark Boss Corleone, Key Guardian, and Worm/Scatha")
	@ConfigEditorBoolean
	public boolean rareMobRadarEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Chest ESP", desc = "Highlight nearby Crystal Hollows treasure chests and play a chime")
	@ConfigEditorBoolean
	public boolean chestEspEnabled = true;

	@Expose
	@ConfigOption(name = "Chat Coords Beacons", desc = "Auto-create temporary waypoints from coordinates shared in chat")
	@ConfigEditorBoolean
	public boolean chatCoordsEnabled = true;

	@Expose
	@ConfigOption(name = "Debug Packet Logs", desc = "Print S05 compass packet coordinates in chat")
	@ConfigEditorBoolean
	public boolean debugMode = false;

	@ConfigOption(name = "Add Waypoint Here", desc = "Create a custom beacon at your current position")
	@ConfigEditorButton(buttonText = "+ Add")
	public Runnable addHereBtn = () -> McQueenManager.getInstance().getTracker().addManualWaypoint("Saved Spot");

	@ConfigOption(name = "Spawn Test Beacon", desc = "Spawn a test waypoint 15 blocks ahead to preview colors")
	@ConfigEditorButton(buttonText = "Test")
	public Runnable testBeaconBtn = () -> McQueenManager.getInstance().getTracker().spawnTestBeacon();

	@ConfigOption(name = "Clear All Beacons", desc = "Remove all current lobby waypoints")
	@ConfigEditorButton(buttonText = "Clear")
	public Runnable clearBeaconsBtn = () -> McQueenManager.getInstance().getTracker().clearAll(true);
}
