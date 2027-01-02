package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenScannersConfig {

	@Expose
	@ConfigOption(name = "Grotto & Structure Scan", desc = "Passively detect Fairy Grottos and major structures")
	@ConfigEditorBoolean
	public boolean blockScanEnabled = true;

	@Expose
	@ConfigOption(name = "Full-Block Gem Panes", desc = "Draw full-block outlines on gemstone glass panes")
	@ConfigEditorBoolean
	public boolean fullBlockGemstonePanes = true;

	@Expose
	@ConfigOption(name = "Heat Alarm (85+)", desc = "Warn with banner and sound at 85+ Magma Fields Heat")
	@ConfigEditorBoolean
	public boolean heatAlarmEnabled = true;

	@Expose
	@ConfigOption(name = "Dying Lobby Alert (15+)", desc = "Flash banner and chime when lobby hits Day 15+")
	@ConfigEditorBoolean
	public boolean dyingLobbyAlertEnabled = true;

	@Expose
	@ConfigOption(name = "Rare Mob Radar", desc = "Alert nearby Corleone, Golden Goblin, and Scatha")
	@ConfigEditorBoolean
	public boolean rareMobRadarEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Chest ESP", desc = "Highlight spawned Treasure Chests in gold")
	@ConfigEditorBoolean
	public boolean chestEspEnabled = true;
}
