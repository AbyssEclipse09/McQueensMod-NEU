package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.Category;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenHollowsConfig {

	@Expose
	@Category(name = "Scanners", desc = "Grotto scanner, gemstone panes, heat & dying-lobby alerts")
	public McQueenScannersConfig scanners = new McQueenScannersConfig();

	@Expose
	@Category(name = "Gemstone Routes", desc = "Permanent clipboard gemstone routes (/gr & /gr l)")
	public McQueenGemstoneRoutesConfig gemstoneRoutes = new McQueenGemstoneRoutesConfig();

	@Expose
	@Category(name = "Mining HUD", desc = "CH map, compass timer, checklist, speed, profit & forge HUDs")
	public McQueenMiningHudConfig miningHud = new McQueenMiningHudConfig();

	@Expose
	@ConfigOption(name = "2-Click Compass Solver", desc = "Triangulate exact structure coords using 2 Wishing Compass clicks")
	@ConfigEditorBoolean
	public boolean twoClickMode = true;

	@Expose
	@ConfigOption(name = "Debug Packet Logs", desc = "Print Wishing Compass packet and lobby clock diagnostics")
	@ConfigEditorBoolean
	public boolean debugMode = false;
}
