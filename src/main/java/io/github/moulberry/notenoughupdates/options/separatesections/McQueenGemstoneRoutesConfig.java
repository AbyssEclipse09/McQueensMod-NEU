package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRoute;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRouteGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneWheelGui;

public class McQueenGemstoneRoutesConfig {

	@Expose
	@ConfigOption(name = "Enable Route Overlay", desc = "Show active Gemstone Route pads and lines in world")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@Expose
	@ConfigOption(name = "Route HUD", desc = "Show active route name, pad number, and distance")
	@ConfigEditorBoolean
	public boolean grHudEnabled = true;

	@Expose
	@ConfigOption(name = "Through-Walls Lines", desc = "OFF = Lines stop behind walls; ON = Draw through blocks")
	@ConfigEditorBoolean
	public boolean routeThroughWalls = false;

	@Expose
	@ConfigOption(name = "Setup Mode (LOS Helper)", desc = "Highlight solid blocks blocking straight warp paths between consecutive pads")
	@ConfigEditorBoolean
	public boolean setupMode = false;

	@ConfigOption(name = "Route Wheel (/gr)", desc = "Open touch radial panel for Gemstone Routes")
	@ConfigEditorButton(buttonText = "Open Wheel")
	public Runnable openWheelBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneWheelGui();

	@ConfigOption(name = "Route List (/gr l)", desc = "Open full Route List with Paste, Copy & Quick Settings")
	@ConfigEditorButton(buttonText = "Open List")
	public Runnable openGemstoneRouteBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();

	@ConfigOption(name = "Paste From Clipboard", desc = "Import Skytils, Coleweight, Soopy, or XYZ route")
	@ConfigEditorButton(buttonText = "Paste")
	public Runnable pasteGemstoneRouteBtn = () -> McQueenGemstoneRoute.getInstance().importFromClipboard("", true);
}
