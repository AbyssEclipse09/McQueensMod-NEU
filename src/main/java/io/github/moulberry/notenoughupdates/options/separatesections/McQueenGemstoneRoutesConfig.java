package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRoute;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRouteGui;

public class McQueenGemstoneRoutesConfig {

	@ConfigOption(name = "Permanent Gemstone Mining Routes (/mq gr)", desc = "Clipboard-imported Ruby, Sapphire, Topaz & Jasper routes saved permanently across all lobbies")
	@ConfigEditorAccordion(id = 1)
	public boolean gemstoneRoutesAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Gemstone Mining Route Overlay", desc = "Independent master switch to show or hide active Gemstone Route pads and lines in 3D world")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Show Gemstone Route Display", desc = "Display the active Gemstone Route name, current pad number, and distance on screen")
	@ConfigEditorBoolean
	public boolean grHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Through-Walls Route Lines", desc = "OFF (Recommended) = Route lines stop behind solid cave walls; ON = Draw route lines straight through walls")
	@ConfigEditorBoolean
	public boolean routeThroughWalls = false;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Open Gemstone Route Manager (/mq gr)", desc = "Manage saved routes, paste from clipboard, edit pads, and toggle lookahead visuals")
	@ConfigEditorButton(buttonText = "Open Manager")
	public Runnable openGemstoneRouteBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Paste Gemstone Route From Clipboard", desc = "Instantly import a Skytils, Coleweight, Soopy, or coordinate route from your clipboard and save it permanently")
	@ConfigEditorButton(buttonText = "Paste Route")
	public Runnable pasteGemstoneRouteBtn = () -> McQueenGemstoneRoute.getInstance().importFromClipboard("", true);
}
