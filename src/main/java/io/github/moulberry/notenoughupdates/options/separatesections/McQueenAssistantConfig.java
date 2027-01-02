package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenAssistantGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenAssistantConfig {

	@Expose
	@ConfigOption(name = "Enable AI Companion", desc = "Tracks profile progress and chats privately via /c")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigOption(name = "Assistant Panel (/mq ai)", desc = "Open profile stats, tasks & quick questions")
	@ConfigEditorButton(buttonText = "Open Panel")
	public Runnable openGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigOption(name = "Next Advice", desc = "Ask what to grind next on this profile")
	@ConfigEditorButton(buttonText = "Suggest")
	public Runnable suggestNowBtn = () -> McQueenManager.getInstance().getAssistant().sendSuggestionToChat(true);

	@ConfigOption(name = "Identity & Chat", desc = "Name, personality, language, Direct Chat & banter")
	@ConfigEditorAccordion(id = 1)
	public boolean personaAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Companion Name", desc = "Custom name (/mq ai name <name>)")
	@ConfigEditorText
	public String assistantName = "Aria";

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Personality", desc = "Tone used in /c chat and reactions")
	@ConfigEditorDropdown(values = {"Cute & Teasing", "Helpful Co-op", "Calm Strategist"})
	public int vibeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Language", desc = "English or casual Hinglish")
	@ConfigEditorDropdown(values = {"English", "Hinglish"})
	public int languageIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Direct Chat (/mq chat)", desc = "Route normal chat privately to companion (/ commands still work)")
	@ConfigEditorBoolean
	public boolean directChatMode = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Co-op Banter", desc = "React to deaths, S+ clears, big sales & streaks")
	@ConfigEditorBoolean
	public boolean ambientBanterEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Suggest on Join", desc = "Personalized greeting with 45m cooldown")
	@ConfigEditorBoolean
	public boolean autoGreetOnJoin = true;

	@ConfigOption(name = "Gemini API & Repair", desc = "Optional Google AI Studio key, model lock & live self-repair")
	@ConfigEditorAccordion(id = 2)
	public boolean apiAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini API Key", desc = "Paste free Google AI Studio key (blank = offline)")
	@ConfigEditorText
	public String geminiApiKey = "";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Model Identifier", desc = "Primary Gemini model (e.g. gemini-helium, gemini-3.8-flash)")
	@ConfigEditorText
	public String geminiModel = "gemini-helium";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Auto Model Failover", desc = "OFF = strict model lock; ON = backup Flash failover")
	@ConfigEditorBoolean
	public boolean autoModelFailover = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Web Search Grounding", desc = "Paid-tier Google Search grounding (OFF for free keys)")
	@ConfigEditorBoolean
	public boolean webSearchEnabled = false;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Profile Snapshot", desc = "Clear cached stats for this profile")
	@ConfigEditorButton(buttonText = "Reset Profile")
	public Runnable resetProfileBtn = () -> McQueenManager.getInstance().getAssistant().resetCurrentProfileSnapshot();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Self-Repair Rules", desc = "Restore default drop filters and chat triggers")
	@ConfigEditorButton(buttonText = "Reset Rules")
	public Runnable resetRulesBtn = () -> McQueenManager.getInstance().getAssistant().resetLiveRules(true);
}
