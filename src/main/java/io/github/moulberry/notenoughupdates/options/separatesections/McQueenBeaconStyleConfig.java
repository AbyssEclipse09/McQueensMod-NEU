package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenBeaconStyleConfig {

	@Expose
	@ConfigOption(name = "Enable Beacons", desc = "Show animated through-wall ESP beacon beams")
	@ConfigEditorBoolean
	public boolean beaconsEnabled = true;

	@Expose
	@ConfigOption(name = "Beacon Style", desc = "Choose volumetric beam & cinematic ring style (zero FPS hit)")
	@ConfigEditorDropdown(values = {"Radiant Pillar", "Orbital Pulse", "Vanilla Clean", "Laser Core"})
	public int beaconStyleIndex = 0;

	@Expose
	@ConfigOption(name = "White-Hot Core", desc = "Bright neon white-hot inner filament surrounded by colored aura")
	@ConfigEditorBoolean
	public boolean whiteHotCore = true;

	@Expose
	@ConfigOption(name = "Beam Width", desc = "Adjust overall beam thickness (Slim / Normal / Bold / Mega)")
	@ConfigEditorDropdown(values = {"Slim", "Normal", "Bold", "Mega"})
	public int beamWidthIndex = 1;

	@Expose
	@ConfigOption(name = "Nucleus Beacon", desc = "Show beacon at Crystal Nucleus (513, 106, 513)")
	@ConfigEditorBoolean
	public boolean nucleusEnabled = true;

	@Expose
	@ConfigOption(name = "Hide Collected Beacons", desc = "Hide structure beacons after collecting their crystal (kept in /wp l)")
	@ConfigEditorBoolean
	public boolean autoHideFinished = true;

	@Expose
	@ConfigOption(name = "Auto Color by Structure", desc = "Color beacons by structure (Divan Gold, Bal Red, Grotto Pink)")
	@ConfigEditorBoolean
	public boolean autoColorByStructure = true;

	@Expose
	@ConfigOption(name = "Manual Color", desc = "Fallback color when Auto Color is OFF")
	@ConfigEditorDropdown(values = {"Cyan", "Green", "Gold", "Red", "Purple", "Pink", "White", "Rainbow"})
	public int beamColorIndex = 0;

	@Expose
	@ConfigOption(name = "Core Density (%)", desc = "Opacity of the rotating inner beam core (20% - 100%)")
	@ConfigEditorSlider(minValue = 20, maxValue = 100, minStep = 5)
	public int beaconCoreDensity = 90;

	@Expose
	@ConfigOption(name = "Outer Glow (%)", desc = "Opacity of the outer glow sleeve (0% hides outer aura)")
	@ConfigEditorSlider(minValue = 0, maxValue = 80, minStep = 5)
	public int beaconOuterDensity = 35;

	@Expose
	@ConfigOption(name = "Overall Opacity (%)", desc = "Master transparency multiplier for all beacons (20% - 100%)")
	@ConfigEditorSlider(minValue = 20, maxValue = 100, minStep = 5)
	public int beaconOpacity = 100;

	@Expose
	@ConfigOption(name = "Animation Speed (%)", desc = "Speed of beam scroll, halo pulse & rising rings (0% - 200%)")
	@ConfigEditorSlider(minValue = 0, maxValue = 200, minStep = 10)
	public int animationSpeed = 100;

	@Expose
	@ConfigOption(name = "Ground Halo Ring", desc = "Draw smooth translucent pulsing glow ring around beacon base")
	@ConfigEditorBoolean
	public boolean groundHaloRing = true;

	@Expose
	@ConfigOption(name = "Rising Energy Rings", desc = "Smooth glowing translucent bands floating upward along the beam")
	@ConfigEditorBoolean
	public boolean risingEnergyRings = true;

	@Expose
	@ConfigOption(name = "Hide Beam When Near", desc = "Fade beacon beam when within 8 blocks of target")
	@ConfigEditorBoolean
	public boolean hideNearEnabled = true;

	@ConfigOption(name = "Test Beacon", desc = "Spawn a temporary beacon 12 blocks ahead to preview style")
	@ConfigEditorButton(buttonText = "Spawn Test")
	public Runnable testBeaconBtn = () -> McQueenManager.getInstance().getTracker().spawnTestBeacon();

	@Expose public boolean slimBeam = true;
	@Expose public boolean cinematicBeacon = true;
}
