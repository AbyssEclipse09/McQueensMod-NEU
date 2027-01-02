package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenCrystalTracker;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenHudEditorGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import net.minecraft.util.EnumChatFormatting;

public class McQueenHudConfig {

	@Expose
	@ConfigOption(name = "Enable Overlays", desc = "Master switch for all McQueen on-screen HUDs")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigOption(name = "Layout Editor (/mq hud)", desc = "Drag, resize (50%-200%) and toggle every HUD box")
	@ConfigEditorButton(buttonText = "Open Editor")
	public Runnable openHudEditor = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	@ConfigOption(name = "Mining Preset", desc = "Turn ON all Crystal Hollows & Mining overlays")
	@ConfigEditorButton(buttonText = "Mining")
	public Runnable presetMiningBtn = () -> applyMiningPreset(true);

	@ConfigOption(name = "Minimal Preset", desc = "Keep only Slim Top Bar & Pet Badge visible")
	@ConfigEditorButton(buttonText = "Minimal")
	public Runnable presetMinimalBtn = () -> applyMinimalPreset(true);

	@ConfigOption(name = "Reset Positions", desc = "Restore default positions and scales for all HUDs")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetPositionsBtn = () -> resetDefaultPositions(true);

	@Expose
	@ConfigOption(name = "Top Status Bar", desc = "Purse, Bits, Zone, FPS, Ping & CH Day bar")
	@ConfigEditorBoolean
	public boolean topBarEnabled = true;

	@Expose
	@ConfigOption(name = "Active Pet Badge", desc = "Compact badge showing your summoned pet")
	@ConfigEditorBoolean
	public boolean petBadgeEnabled = true;

	@Expose
	@ConfigOption(name = "Target Distance Bar", desc = "Name and distance to active Waypoint or Route pad")
	@ConfigEditorBoolean
	public boolean targetDistEnabled = true;

	@Expose
	@ConfigOption(name = "Server TPS", desc = "Display live server ticks-per-second")
	@ConfigEditorBoolean
	public boolean showServerTps = true;

	@Expose
	@ConfigOption(name = "Craft Goal HUD", desc = "Pinned recipe goal with live Inventory, Sack & E-Chest counts")
	@ConfigEditorBoolean
	public boolean goalHudEnabled = true;

	@ConfigOption(name = "Next Pinned Goal", desc = "Cycle between up to 3 pinned recipe goals (/mq goal next)")
	@ConfigEditorButton(buttonText = "Next Goal")
	public Runnable nextGoalBtn = () -> McQueenManager.getInstance().getExtras().cycleNextGoal();

	@ConfigOption(name = "Clear Active Goal", desc = "Remove the currently active pinned goal")
	@ConfigEditorButton(buttonText = "Clear")
	public Runnable clearGoalBtn = () -> McQueenManager.getInstance().getExtras().clearGoal();

	@Expose
	@ConfigOption(name = "Pickup Log", desc = "Compact floating feed of collected items and powder")
	@ConfigEditorBoolean
	public boolean pickupLogEnabled = true;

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

	@Expose public int grHudX = 160;
	@Expose public int grHudY = 17;
	@Expose public int grHudScale = 90;

	@Expose public int goalHudX = 6;
	@Expose public int goalHudY = 136;
	@Expose public int goalHudScale = 85;

	@Expose public int pickupHudX = 300;
	@Expose public int pickupHudY = 118;
	@Expose public int pickupHudScale = 85;

	@Expose public int gemProfitHudX = 300;
	@Expose public int gemProfitHudY = 92;
	@Expose public int gemProfitHudScale = 85;

	@Expose public int nucSplitsHudX = 6;
	@Expose public int nucSplitsHudY = 112;
	@Expose public int nucSplitsHudScale = 85;

	@Expose public int forgeHudX = 300;
	@Expose public int forgeHudY = 148;
	@Expose public int forgeHudScale = 85;

	@Expose public int skyMallHudX = 300;
	@Expose public int skyMallHudY = 162;
	@Expose public int skyMallHudScale = 85;

	public void applyMiningPreset(boolean notify) {
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.config == null) return;
		McQueenHollowsConfig hc = NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
		McQueenMiningHudConfig mh = (hc != null ? hc.miningHud : null);
		McQueenGemstoneRoutesConfig gr = (hc != null ? hc.gemstoneRoutes : null);

		enabled = true;
		topBarEnabled = true;
		petBadgeEnabled = true;
		targetDistEnabled = true;
		showServerTps = true;
		goalHudEnabled = true;
		pickupLogEnabled = true;
		if (mh != null) {
			mh.chMapEnabled = true;
			mh.timerHudEnabled = true;
			mh.checklistHudEnabled = true;
			mh.lobbyDayEnabled = true;
			mh.nucleusRunHudEnabled = true;
			mh.nucleusSplitsHudEnabled = true;
			mh.miningHudEnabled = true;
			mh.miningTicksHudEnabled = true;
			mh.miningAbilityHudEnabled = true;
			mh.powderHudEnabled = true;
			mh.gemstoneProfitHudEnabled = true;
			mh.forgeCountdownHudEnabled = true;
			mh.skyMallHudEnabled = true;
		}
		if (gr != null) gr.grHudEnabled = true;
		NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Applied Preset: " + EnumChatFormatting.GREEN + "Crystal Hollows Mining");
	}

	public void applyMinimalPreset(boolean notify) {
		if (NotEnoughUpdates.INSTANCE == null || NotEnoughUpdates.INSTANCE.config == null) return;
		McQueenHollowsConfig hc = NotEnoughUpdates.INSTANCE.config.mcqueenHollows;
		McQueenMiningHudConfig mh = (hc != null ? hc.miningHud : null);
		McQueenGemstoneRoutesConfig gr = (hc != null ? hc.gemstoneRoutes : null);

		enabled = true;
		topBarEnabled = true;
		petBadgeEnabled = true;
		targetDistEnabled = false;
		showServerTps = false;
		goalHudEnabled = false;
		pickupLogEnabled = false;
		if (mh != null) {
			mh.chMapEnabled = false;
			mh.timerHudEnabled = false;
			mh.checklistHudEnabled = false;
			mh.lobbyDayEnabled = false;
			mh.nucleusRunHudEnabled = false;
			mh.nucleusSplitsHudEnabled = false;
			mh.miningHudEnabled = false;
			mh.gemstoneProfitHudEnabled = false;
			mh.forgeCountdownHudEnabled = false;
			mh.skyMallHudEnabled = false;
		}
		if (gr != null) gr.grHudEnabled = false;
		NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Applied Preset: " + EnumChatFormatting.YELLOW + "Clean Minimal");
	}

	public void resetDefaultPositions(boolean notify) {
		topBarX = 6; topBarY = 3; topBarScale = 85;
		chMapX = 340; chMapY = 6;
		if (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null
			&& NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null
			&& NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud != null) {
			NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud.chMapScale = 85;
		}
		petBadgeX = 320; petBadgeY = 74; petBadgeScale = 85;
		targetDistX = 160; targetDistY = 180; targetDistScale = 95;
		hudX = 6; hudY = 18; timerScale = 90;
		checklistX = 6; checklistY = 30; checklistScale = 90;
		miningHudX = 6; miningHudY = 82; miningHudScale = 90;
		grHudX = 160; grHudY = 17; grHudScale = 90;
		goalHudX = 6; goalHudY = 136; goalHudScale = 85;
		pickupHudX = 300; pickupHudY = 118; pickupHudScale = 85;
		gemProfitHudX = 300; gemProfitHudY = 92; gemProfitHudScale = 85;
		nucSplitsHudX = 6; nucSplitsHudY = 112; nucSplitsHudScale = 85;
		forgeHudX = 300; forgeHudY = 148; forgeHudScale = 85;
		skyMallHudX = 300; skyMallHudY = 162; skyMallHudScale = 85;
		if (NotEnoughUpdates.INSTANCE != null) NotEnoughUpdates.INSTANCE.saveConfig();
		if (notify) McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Reset all HUD positions & scales.");
	}

	public void applyPhoneSafeLayout(int screenW, int screenH) {
		int sw = Math.max(320, screenW);
		int sh = Math.max(180, screenH);
		topBarX = 6; topBarY = 3; topBarScale = 85;
		chMapX = Math.max(10, sw - 70); chMapY = 6;
		if (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null
			&& NotEnoughUpdates.INSTANCE.config.mcqueenHollows != null
			&& NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud != null) {
			NotEnoughUpdates.INSTANCE.config.mcqueenHollows.miningHud.chMapScale = 85;
		}
		petBadgeX = Math.max(10, sw - 94); petBadgeY = 74; petBadgeScale = 85;
		targetDistX = Math.max(10, (sw - 120) / 2); targetDistY = Math.max(20, sh - 54); targetDistScale = 95;
		hudX = 6; hudY = 18; timerScale = 90;
		checklistX = 6; checklistY = 30; checklistScale = 90;
		miningHudX = 6; miningHudY = 82; miningHudScale = 90;
		grHudX = Math.max(10, (sw - 130) / 2); grHudY = 17; grHudScale = 90;
		nucSplitsHudX = 6; nucSplitsHudY = 112; nucSplitsHudScale = 85;
		goalHudX = 6; goalHudY = 136; goalHudScale = 85;
		gemProfitHudX = Math.max(10, sw - 128); gemProfitHudY = 92; gemProfitHudScale = 85;
		pickupHudX = Math.max(10, sw - 128); pickupHudY = 118; pickupHudScale = 85;
		forgeHudX = Math.max(10, sw - 128); forgeHudY = 148; forgeHudScale = 85;
		skyMallHudX = Math.max(10, sw - 128); skyMallHudY = 162; skyMallHudScale = 85;
	}
}
