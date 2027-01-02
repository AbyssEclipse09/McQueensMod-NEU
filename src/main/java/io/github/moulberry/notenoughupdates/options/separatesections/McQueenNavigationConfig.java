package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.Category;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointListGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointWheelGui;

public class McQueenNavigationConfig {

	@Expose
	@Category(name = "Beacon Style", desc = "Beacon color, core density, outer glow, transparency & cinematic ring")
	public McQueenBeaconStyleConfig beacons = new McQueenBeaconStyleConfig();

	@Expose
	@Category(name = "Auto Tracer", desc = "Universal tracer switch, instant biome auto-tracer & Heat 90+ rescue")
	public McQueenTracerConfig tracer = new McQueenTracerConfig();

	@Expose
	@ConfigOption(name = "Enable Waypoints", desc = "Show 3D waypoint labels and structure pins")
	@ConfigEditorBoolean
	public boolean waypointsEnabled = true;

	@ConfigOption(name = "Waypoint Wheel (/wp)", desc = "Open touch circular waypoint selector (or V key)")
	@ConfigEditorButton(buttonText = "Open Wheel")
	public Runnable openWaypointWheelBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointWheelGui();

	@ConfigOption(name = "Waypoint List (/wp l)", desc = "Open full Waypoint List, Share All & Quick Settings")
	@ConfigEditorButton(buttonText = "Open List")
	public Runnable openWaypointListBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointListGui();

	@Expose
	@ConfigOption(name = "Outlined Pill Labels", desc = "Draw crisp dark translucent pills behind 3D labels")
	@ConfigEditorBoolean
	public boolean cleanPillWaypoints = true;

	@Expose
	@ConfigOption(name = "Label Size (%)", desc = "Resize 3D waypoint and route labels (60% compact)")
	@ConfigEditorSlider(minValue = 50, maxValue = 250, minStep = 10)
	public int waypointSizePercent = 60;

	@Expose
	@ConfigOption(name = "Show Coordinates", desc = "Display X, Y, Z below waypoint names")
	@ConfigEditorBoolean
	public boolean showCoords = true;

	@Expose
	@ConfigOption(name = "Chat Coords Beacons", desc = "Auto-add shared chat coordinates as clickable lobby waypoints")
	@ConfigEditorBoolean
	public boolean chatCoordsEnabled = true;

	@ConfigOption(name = "Add Waypoint Here", desc = "Save a personal waypoint at your current position")
	@ConfigEditorButton(buttonText = "Add Here")
	public Runnable addHereBtn = () -> McQueenManager.getInstance().getTracker().addManualWaypoint("Custom");

	@ConfigOption(name = "Reset Lobby Waypoints", desc = "Clear all discovered waypoints for this lobby")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable clearWaypointsBtn = () -> McQueenManager.getInstance().getTracker().resetCurrentLobby(true);
}
