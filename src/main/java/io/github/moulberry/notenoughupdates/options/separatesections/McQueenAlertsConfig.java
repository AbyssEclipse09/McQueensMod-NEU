package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRngGui;

public class McQueenAlertsConfig {

	// --- Subsection 1: Chat Alerts & Cleanup ---

	@ConfigOption(name = "Chat Alerts & Cleanup", desc = "Custom keyword ping banners, chat spam compactor, and compact damage numbers")
	@ConfigEditorAccordion(id = 1)
	public boolean chatAlertsAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Custom Chat Keyword Pings (/mq ping)", desc = "Play an alert sound and flash a center-screen banner when any watched word appears in chat")
	@ConfigEditorBoolean
	public boolean keywordPingsEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Ping Keywords (Comma-Separated)", desc = "Words or phrases that trigger an instant alert banner (example: grotto, corleone, alloy, scatha)")
	@ConfigEditorText
	public String pingKeywords = "grotto,corleone,bal,divan,scatha,alloy,scroll,handle,warden";

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Chat Spam Compactor", desc = "Collapse consecutive duplicate server messages into one clean line with a repeat counter")
	@ConfigEditorBoolean
	public boolean chatCompactorEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Compact Damage Numbers (k / M / B)", desc = "Shorten large floating damage numbers like 1,450,000 into 1.45M for cleaner combat visibility")
	@ConfigEditorBoolean
	public boolean compactDamageNumbers = true;

	// --- Subsection 2: Personal Rare Drop Journal ---

	@ConfigOption(name = "Personal Rare Drop Journal (/mq rng)", desc = "Automatically logs your Crazy Rare, Very Rare, Insane, and Pet drops locally")
	@ConfigEditorAccordion(id = 2)
	public boolean rngJournalAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Enable Personal Rare Drop Journal", desc = "Save rare drop messages from chat into your personal drop history log")
	@ConfigEditorBoolean
	public boolean rngJournalEnabled = true;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Open Rare Drop Journal (/mq rng)", desc = "View all logged rare drops with dates and timestamps")
	@ConfigEditorButton(buttonText = "Open Journal")
	public Runnable openRngGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRngGui();
}
