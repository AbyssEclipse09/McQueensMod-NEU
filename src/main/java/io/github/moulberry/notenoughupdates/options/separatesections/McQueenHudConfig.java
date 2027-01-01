package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenCrystalTracker;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenHudEditorGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import net.minecraft.util.EnumChatFormatting;

public class McQueenHudConfig {

	// --- Subsection 1: Layout Editor & 1-Tap Activity Presets ---

	@ConfigOption(name = "Layout Editor & Activity Presets (/mq hud)", desc = "Master switch for all Heads-Up Displays, touchscreen layout editor, and 1-tap activity presets")
	@ConfigEditorAccordion(id = 1)
	public boolean layoutPresetsAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Heads-Up Displays", desc = "Independent master switch for all on-screen McQueen displays (does not turn off beacons or waypoints)")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Open Touch Layout Editor (/mq hud)", desc = "Drag, resize (50%-200%), toggle, and fine-tune every display box directly on screen")
	@ConfigEditorButton(buttonText = "Open Editor")
	public Runnable openHudEditor = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Apply Crystal Hollows Mining Preset", desc = "1-tap preset: turns ON Map, Checklist, Compass Timer, Mining/Powder, Target Distance & Top Bar; hides Garden displays")
	@ConfigEditorButton(buttonText = "Mining Preset")
	public Runnable presetMiningBtn = () -> applyMiningPreset(true);

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Apply Garden Farming Preset", desc = "1-tap preset: turns ON Yaw & Pitch Angle, Farming Profit, Garden Alarms & Top Bar; hides Mining displays")
	@ConfigEditorButton(buttonText = "Garden Preset")
	public Runnable presetGardenBtn = () -> applyGardenPreset(true);

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Apply Clean Minimal Preset", desc = "1-tap preset: keeps only Slim Top Status Bar & Active Pet Badge visible for maximum screen space")
	@ConfigEditorButton(buttonText = "Minimal Preset")
	public Runnable presetMinimalBtn = () -> applyMinimalPreset(true);

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reset All Display Positions to Default", desc = "Restore every display box coordinate and scale back to clean default positions")
	@ConfigEditorButton(buttonText = "Reset Positions")
	public Runnable resetPositionsBtn = () -> resetDefaultPositions(true);

	// --- Subsection 2: General SkyBlock Displays ---

	@ConfigOption(name = "General SkyBlock Displays", desc = "Always-useful status bars, pet badge, target distance, server ticks-per-second, craft goals, and pickup log")
	@ConfigEditorAccordion(id = 2)
	public boolean generalDisplaysAccordion = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Slim Top Status Bar", desc = "Compact single-line status bar showing Purse, Bits, Zone, Frames Per Second, Ping, and Crystal Hollows Day")
	@ConfigEditorBoolean
	public boolean topBarEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Active Pet Badge", desc = "Compact badge displaying your currently summoned SkyBlock pet")
	@ConfigEditorBoolean
	public boolean petBadgeEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Target Distance Bar", desc = "Shows the name and live distance to your active Waypoint or Gemstone Route pad")
	@ConfigEditorBoolean
	public boolean targetDistEnabled = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Live Server Ticks-Per-Second Detector", desc = "Display live server Ticks Per Second to monitor lobby lag")
	@ConfigEditorBoolean
	public boolean showServerTps = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Craft & Upgrade Goal Tracker Display (/mq goal)", desc = "Show your pinned crafting goal and live item progress counts")
	@ConfigEditorBoolean
	public boolean goalHudEnabled = true;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Clear Active Craft Goal", desc = "Remove your currently pinned Craft & Upgrade Goal from the screen")
	@ConfigEditorButton(buttonText = "Clear Goal")
	public Runnable clearGoalBtn = () -> McQueenManager.getInstance().getExtras().clearGoal();

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Item & Powder Pickup Log Display", desc = "Show a compact floating feed of recently collected items and mining powder")
	@ConfigEditorBoolean
	public boolean pickupLogEnabled = true;

	// --- Hidden Persisted Positions, Scales & Config Migration Schema ---

	@Expose public int configSchemaVersion = 0;

	@Expose public int topBarX = 6;
	@Expose public int topBarY = 3;
	@Expose public int topBarScale = 85;

	@Expose public int chMapX = 340;
	@Expose public int chMapY = 6;

	@Expose public int petBadgeX = 320;
	@Expose public int petBadgeY = 74;
	@Expose public int petBadgeScale = 85;

	@Expose public int targetDistX = 160;
	@Expose public int targetDistY = 180;
	@Expose public int targetDistScale = 95;

	@Expose public int hudX = 6;
	@Expose public int hudY = 18;
	@Expose public int timerScale = 90;

	@Expose public int checklistX = 6;
	@Expose public int checklistY = 30;
	@Expose public int checklistScale = 90;

	@Expose public int miningHudX = 6;
	@Expose public int miningHudY = 82;
	@Expose public int miningHudScale = 90;

	@Expose public int farmHudX = 6;
	@Expose public int farmHudY = 118;
	@Expose public int farmHudScale = 90;

	@Expose public int grHudX = 160;
	@Expose public int grHudY = 17;
	@Expose public int grHudScale = 90;

	@Expose public int goalHudX = 6;
	@Expose public int goalHudY = 144;
	@Expose public int goalHudScale = 85;

	@Expose public int pickupHudX = 300;
	@Expose public int pickupHudY = 118;
	@Expose public int pickupHudScale = 85;

	public void applyMiningPreset(boolean notify) {
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.config == null) return;
		McQueenHollowsConfig hc = NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
		McQueenGardenConfig gc = NotEnoughUpdates.INSTANCE.config.mcqueenGarden;
		McQueenGemstoneRoutesConfig gr = NotEnoughUpdates.INSTANCE.config.mcqueenGemstoneRoutes;

		enabled = true;
		topBarEnabled = true;
		petBadgeEnabled = true;
		targetDistEnabled = true;
		showServerTps = true;
		goalHudEnabled = true;
		pickupLogEnabled = true;
		if (hc != null) {
			hc.chMapEnabled = true;
			hc.timerHudEnabled = true;
			hc.checklistHudEnabled = true;
			hc.lobbyDayEnabled = true;
			hc.nucleusRunHudEnabled = true;
			hc.miningHudEnabled = true;
			hc.miningTicksHudEnabled = true;
			hc.miningAbilityHudEnabled = true;
			hc.powderHudEnabled = true;
		}
		if (gr != null) gr.grHudEnabled = true;
		if (gc != null) {
			gc.angleHudEnabled = false;
			gc.farmingHudEnabled = false;
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Applied Preset: " + EnumChatFormatting.GREEN + "Crystal Hollows Mining");
	}

	public void applyGardenPreset(boolean notify) {
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.config == null) return;
		McQueenHollowsConfig hc = NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
		McQueenGardenConfig gc = NotEnoughUpdates.INSTANCE.config.mcqueenGarden;
		McQueenGemstoneRoutesConfig gr = NotEnoughUpdates.INSTANCE.config.mcqueenGemstoneRoutes;

		enabled = true;
		topBarEnabled = true;
		petBadgeEnabled = true;
		targetDistEnabled = false;
		showServerTps = true;
		goalHudEnabled = true;
		pickupLogEnabled = true;
		if (hc != null) {
			hc.chMapEnabled = false;
			hc.timerHudEnabled = false;
			hc.checklistHudEnabled = false;
			hc.lobbyDayEnabled = false;
			hc.nucleusRunHudEnabled = false;
			hc.miningHudEnabled = false;
		}
		if (gr != null) gr.grHudEnabled = false;
		if (gc != null) {
			gc.angleHudEnabled = true;
			gc.farmingHudEnabled = true;
			gc.gardenAlertsEnabled = true;
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Applied Preset: " + EnumChatFormatting.GREEN + "Garden Farming");
	}

	public void applyMinimalPreset(boolean notify) {
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.config == null) return;
		McQueenHollowsConfig hc = NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
		McQueenGardenConfig gc = NotEnoughUpdates.INSTANCE.config.mcqueenGarden;
		McQueenGemstoneRoutesConfig gr = NotEnoughUpdates.INSTANCE.config.mcqueenGemstoneRoutes;

		enabled = true;
		topBarEnabled = true;
		petBadgeEnabled = true;
		targetDistEnabled = false;
		showServerTps = false;
		goalHudEnabled = false;
		pickupLogEnabled = false;
		if (hc != null) {
			hc.chMapEnabled = false;
			hc.timerHudEnabled = false;
			hc.checklistHudEnabled = false;
			hc.lobbyDayEnabled = false;
			hc.nucleusRunHudEnabled = false;
			hc.miningHudEnabled = false;
		}
		if (gr != null) gr.grHudEnabled = false;
		if (gc != null) {
			gc.angleHudEnabled = false;
			gc.farmingHudEnabled = false;
		}
		NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Applied Preset: " + EnumChatFormatting.YELLOW + "Clean Minimal");
	}

	public void resetDefaultPositions(boolean notify) {
		topBarX = 6; topBarY = 3; topBarScale = 85;
		chMapX = 340; chMapY = 6;
		if (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null) {
			NotEnoughUpdates.INSTANCE.config.mcqueenHollows.chMapScale = 85;
		}
		petBadgeX = 320; petBadgeY = 74; petBadgeScale = 85;
		targetDistX = 160; targetDistY = 180; targetDistScale = 95;
		hudX = 6; hudY = 18; timerScale = 90;
		checklistX = 6; checklistY = 30; checklistScale = 90;
		miningHudX = 6; miningHudY = 82; miningHudScale = 90;
		farmHudX = 6; farmHudY = 118; farmHudScale = 90;
		grHudX = 160; grHudY = 17; grHudScale = 90;
		goalHudX = 6; goalHudY = 144; goalHudScale = 85;
		pickupHudX = 300; pickupHudY = 118; pickupHudScale = 85;
		if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Reset all display positions & scales to defaults.");
	}

	/**
	 * Applies a clean, non-overlapping Phone Safe Layout that leaves bottom corners open for mobile touch controls.
	 */
	public void applyPhoneSafeLayout(int screenW, int screenH) {
		int sw = Math.max(320, screenW);
		int sh = Math.max(180, screenH);

		topBarX = 6;
		topBarY = 3;
		topBarScale = 85;

		chMapX = Math.max(10, sw - 70);
		chMapY = 6;
		if (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null && NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null) {
			NotEnoughUpdates.INSTANCE.config.mcqueenHollows.chMapScale = 85;
		}

		petBadgeX = Math.max(10, sw - 94);
		petBadgeY = 74;
		petBadgeScale = 85;

		targetDistX = Math.max(10, (sw - 120) / 2);
		targetDistY = Math.max(20, sh - 54);
		targetDistScale = 95;

		hudX = 6;
		hudY = 18;
		timerScale = 90;

		checklistX = 6;
		checklistY = 30;
		checklistScale = 90;

		miningHudX = 6;
		miningHudY = 82;
		miningHudScale = 90;

		farmHudX = 6;
		farmHudY = 118;
		farmHudScale = 90;

		grHudX = Math.max(10, (sw - 130) / 2);
		grHudY = 17;
		grHudScale = 90;

		goalHudX = 6;
		goalHudY = 144;
		goalHudScale = 85;

		pickupHudX = Math.max(10, sw - 128);
		pickupHudY = 118;
		pickupHudScale = 85;
	}
}
