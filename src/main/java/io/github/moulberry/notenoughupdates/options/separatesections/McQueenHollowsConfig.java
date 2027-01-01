package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.Category;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenHollowsConfig {

	// --- Nested Sidebar Sub-Categories Under Mining (NEF Style) ---

	@Expose
	@Category(
		name = "Waypoints & 3D Pathfinder",
		desc = "Manual Waypoints, Floating Labels, Target Tracer Line & Open-Cave 3D Visual Pathfinder"
	)
	public McQueenNavigationConfig navigation = new McQueenNavigationConfig();

	@Expose
	@Category(
		name = "Gemstone Mining Routes",
		desc = "Permanent Clipboard-Imported Gemstone Mining Routes (/mq gr & /gr)"
	)
	public McQueenGemstoneRoutesConfig gemstoneRoutes = new McQueenGemstoneRoutesConfig();

	@Expose
	@Category(
		name = "Manual Path Recorder",
		desc = "Walk-Recorded Custom Paths for Crystal Hollows, SkyBlock & The Garden (/mq r)"
	)
	public McQueenRoutesConfig manualRoutes = new McQueenRoutesConfig();

	// --- Subsection 1: Crystal Hollows Beacons & Beams ---

	@ConfigOption(name = "Crystal Hollows Beacons & Beams", desc = "Structure beacon beams, Crystal Nucleus marker, auto-coloring, and lobby beacon controls")
	@ConfigEditorAccordion(id = 1)
	public boolean beaconsAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Crystal Hollows Beacons", desc = "Independent master switch for Crystal Hollows structure beacons and beams (does not hide Heads-Up Displays)")
	@ConfigEditorBoolean
	public boolean beaconsEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Crystal Nucleus Beacon", desc = "Always display a beacon beam at the center of the Crystal Nucleus (513, 106, 513)")
	@ConfigEditorBoolean
	public boolean nucleusEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Automatic Color by Structure", desc = "Color each beacon automatically by structure type (Divan Gold, Bal Red, Grotto Pink, Jungle Green)")
	@ConfigEditorBoolean
	public boolean autoColorByStructure = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Manual Beam Color", desc = "Fallback beacon color used when Automatic Color by Structure is turned OFF")
	@ConfigEditorDropdown(values = {"Cyan", "Green", "Gold", "Red", "Purple", "Pink", "White", "Rainbow"})
	public int beamColorIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Beacon Inner Core Density (%)", desc = "Opacity/density of the rotating inner core on EVERY beacon (Structures, Waypoints, Metal Detector & Routes)")
	@ConfigEditorSlider(minValue = 20, maxValue = 100, minStep = 5)
	public int beaconCoreDensity = 90;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Beacon Outer Glow Density (%)", desc = "Transparency/density of the outer glow sleeve on EVERY beacon (0% hides outer sleeve for a razor-thin core)")
	@ConfigEditorSlider(minValue = 0, maxValue = 80, minStep = 5)
	public int beaconOuterDensity = 28;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Slim Beacon Beam", desc = "Use a thinner, less obstructive vertical beacon beam for mobile screens")
	@ConfigEditorBoolean
	public boolean slimBeam = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Hide Beam When Near", desc = "Automatically fade out beacon beams when you walk within 8 blocks of the target")
	@ConfigEditorBoolean
	public boolean hideNearEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Hide Finished Crystals (/mq autohide)", desc = "Hide structure beacons for crystals you have already collected in the current lobby")
	@ConfigEditorBoolean
	public boolean autoHideFinished = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Chat Coordinates Beacons", desc = "Automatically turn shared X Y Z coordinates from chat into temporary lobby beacons")
	@ConfigEditorBoolean
	public boolean chatCoordsEnabled = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Spawn Test Beacon", desc = "Create a temporary test beacon 12 blocks in front of you to preview beam style")
	@ConfigEditorButton(buttonText = "Spawn Test")
	public Runnable testBeaconBtn = () -> McQueenManager.getInstance().getTracker().spawnTestBeacon();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reset Current Lobby Beacons", desc = "Clear all discovered structure beacons for this lobby")
	@ConfigEditorButton(buttonText = "Reset Lobby")
	public Runnable clearBeaconsBtn = () -> McQueenManager.getInstance().getTracker().resetCurrentLobby(true);

	// --- Subsection 2: Wishing Compass & Metal Detector ---

	@ConfigOption(name = "Wishing Compass & Metal Detector", desc = "Wishing Compass triangulation solver, Mines of Divan Metal Detector solver, and packet logs")
	@ConfigEditorAccordion(id = 2)
	public boolean solversAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Two-Click Compass Triangulation", desc = "Use two Wishing Compass readings from different spots to triangulate exact structure coordinates")
	@ConfigEditorBoolean
	public boolean twoClickMode = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Metal Detector Solver", desc = "Solve Mines of Divan treasure chest locations with NEU-style Guess A/B, Treasure?, and Treasure! ESP beacons")
	@ConfigEditorBoolean
	public boolean metalDetectorEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Metal Detector Beacon Color", desc = "Color for Metal Detector Treasure & Guess beacons (Neon Green stands out clearly over Mines of Divan gold floors)")
	@ConfigEditorDropdown(values = {"Neon Green", "Cyan", "Magenta", "Gold", "Red", "White"})
	public int metalDetectorColorIndex = 0;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Debug Packet & Clock Logs", desc = "Print Wishing Compass packet and lobby clock diagnostic messages in chat")
	@ConfigEditorBoolean
	public boolean debugMode = false;

	// --- Subsection 3: Crystal Hollows Scanners & Alarms ---

	@ConfigOption(name = "Crystal Hollows Scanners & Alarms", desc = "Fairy Grotto scanner, Full-Block Gemstone Panes, Heat Alarm, Rare Mob Radar, and Powder Chests")
	@ConfigEditorAccordion(id = 3)
	public boolean scannersAccordion = false;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Fairy Grotto & Structure Scanner", desc = "Passively detect Fairy Grottos and major Crystal Hollows structures as you explore")
	@ConfigEditorBoolean
	public boolean blockScanEnabled = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Full-Block Gemstone Panes", desc = "Highlight stained glass gemstone panes with a full-block outline for easier aiming")
	@ConfigEditorBoolean
	public boolean fullBlockGemstonePanes = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Magma Fields Heat Alarm (Heat 85+)", desc = "Play an urgent warning banner and sound when your Magma Fields Heat reaches 85 or higher")
	@ConfigEditorBoolean
	public boolean heatAlarmEnabled = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Rare Mob Radar", desc = "Alert and mark nearby rare Crystal Hollows mobs such as Corleone, Golden Goblin, and Scatha")
	@ConfigEditorBoolean
	public boolean rareMobRadarEnabled = true;

	@Expose
	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "Spawned Powder Chest Highlighter", desc = "Draw a crisp gold outline around spawned Treasure Chests during powder grinding")
	@ConfigEditorBoolean
	public boolean chestEspEnabled = true;

	// --- Subsection 4: Mining Displays & Trackers ---

	@ConfigOption(name = "Mining Displays & Trackers", desc = "4-Quadrant Crystal Hollows Map, Compass Timer, Crystal Checklist, Lobby Day, Mining Speed, and Powder Trackers")
	@ConfigEditorAccordion(id = 4)
	public boolean miningDisplaysAccordion = false;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Crystal Hollows 4-Quadrant Map", desc = "Show the live 4-Quadrant Crystal Hollows minimap with your player arrow and structure pins")
	@ConfigEditorBoolean
	public boolean chMapEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Hide 4-Quadrant Map Outside Crystal Hollows", desc = "Automatically hide the 4-Quadrant Map whenever you leave Crystal Hollows")
	@ConfigEditorBoolean
	public boolean chMapHideOutsideCh = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "4-Quadrant Map Size (%)", desc = "Resize the Crystal Hollows 4-Quadrant Map on screen (50% to 200%)")
	@ConfigEditorSlider(minValue = 50, maxValue = 200, minStep = 5)
	public int chMapScale = 85;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Compass Cooldown Timer Display", desc = "Display the live 20-second Wishing Compass cooldown countdown")
	@ConfigEditorBoolean
	public boolean timerHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Crystal & Parts Checklist Display", desc = "Show collected Crystal Hollows crystals, missing Automaton Parts, and Jungle Keys")
	@ConfigEditorBoolean
	public boolean checklistHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Lobby Day & Reset Warning Line", desc = "Show the current Crystal Hollows lobby day and warn before lobby closing")
	@ConfigEditorBoolean
	public boolean lobbyDayEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Nucleus Run Counter & Average Timer", desc = "Track completed Crystal Nucleus runs and your average run time")
	@ConfigEditorBoolean
	public boolean nucleusRunHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mining Speed, Ability & Powder Display", desc = "Show the combined Mining Speed breakpoint, Pickaxe Ability, Drill Fuel, and Powder display")
	@ConfigEditorBoolean
	public boolean miningHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mining Speed Tick Breakpoint Line", desc = "Show your current Gemstone mining tick breakpoint and speed needed for the next tick")
	@ConfigEditorBoolean
	public boolean miningTicksHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Mining Ability & Drill Fuel Line", desc = "Show Pickaxe Ability cooldown status and live Drill Fuel remaining")
	@ConfigEditorBoolean
	public boolean miningAbilityHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Powder Grinding Session Line", desc = "Show Treasure Chests opened, Mithril Powder per hour, and Gemstone Powder per hour")
	@ConfigEditorBoolean
	public boolean powderHudEnabled = true;

	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Reset Powder Grinding Session (/mq powder reset)", desc = "Clear the current powder grinding rate and chest counters")
	@ConfigEditorButton(buttonText = "Reset Powder")
	public Runnable resetPowderBtn = () -> McQueenManager.getInstance().getGarden().resetPowderSession();

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Auto-Hide Duplicate NotEnoughUpdates Overlay", desc = "Automatically disable NotEnoughUpdates built-in Crystal Hollows overlay when McQueen Checklist is ON")
	@ConfigEditorBoolean
	public boolean hideNeuDuplicateChOverlay = true;

	@Expose
	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "Auto-Push Mining Display Below Checklist", desc = "Automatically shift the Mining Display downward so it never overlaps the Crystal Checklist")
	@ConfigEditorBoolean
	public boolean autoPushMiningBelowChecklist = true;
}
