package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRngGui;

public class McQueenAlertsConfig {

	@Expose
	@ConfigOption(name = "Keyword Pings (/mq ping)", desc = "Flash banner and sound when watched words hit chat")
	@ConfigEditorBoolean
	public boolean keywordPingsEnabled = true;

	@Expose
	@ConfigOption(name = "Ping Keywords", desc = "Comma-separated words (grotto, corleone, alloy, scatha)")
	@ConfigEditorText
	public String pingKeywords = "grotto,corleone,bal,divan,scatha,alloy,scroll,handle,warden";

	@Expose
	@ConfigOption(name = "Chat Spam Compactor", desc = "Collapse duplicate chat lines with a repeat counter")
	@ConfigEditorBoolean
	public boolean chatCompactorEnabled = true;

	@Expose
	@ConfigOption(name = "Compact Damage (k/M)", desc = "Shorten large damage numbers like 1,450,000 to 1.45M")
	@ConfigEditorBoolean
	public boolean compactDamageNumbers = true;

	@Expose
	@ConfigOption(name = "Rare Drop Journal", desc = "Log Crazy Rare, Very Rare, Insane & Pet drops")
	@ConfigEditorBoolean
	public boolean rngJournalEnabled = true;

	@ConfigOption(name = "Open Drop Journal (/mq rng)", desc = "View all logged rare drops with dates")
	@ConfigEditorButton(buttonText = "Open Journal")
	public Runnable openRngGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRngGui();
}
