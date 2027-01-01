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
	@ConfigOption(name = "Enable Personal Assistant", desc = "Tracks your per-profile progress (Main & Ironman separately) and chats with you privately")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigOption(name = "Open Assistant & To-Do Panel (/mq ai)", desc = "Open your companion panel to view profile stats, ranked tasks, and 1-tap quick questions")
	@ConfigEditorButton(buttonText = "Open Panel")
	public Runnable openGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigOption(name = "Get Join Advice Now", desc = "Ask your companion right now what you should do next on this profile")
	@ConfigEditorButton(buttonText = "Suggest")
	public Runnable suggestNowBtn = () -> McQueenManager.getInstance().getAssistant().sendSuggestionToChat(true);

	// --- Subsection 1: Companion Identity & Chat Mode ---

	@ConfigOption(name = "Companion Identity & Chat Mode", desc = "Customize your companion name (/mq ai name), personality, language, Direct Chat (/mq chat), and co-op banter")
	@ConfigEditorAccordion(id = 1)
	public boolean personaAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Companion Name (/mq ai name <name>)", desc = "Type any name you want for your companion (example: Aria, Luna, Miko, Zara)")
	@ConfigEditorText
	public String assistantName = "Aria";

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Companion Personality", desc = "Choose how she talks to you in private chat, reactions, and /c replies")
	@ConfigEditorDropdown(values = {"Cute & Teasing", "Helpful Co-op", "Calm Strategist"})
	public int vibeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reply Language", desc = "Choose English or casual Hinglish replies")
	@ConfigEditorDropdown(values = {"English", "Hinglish (Casual)"})
	public int languageIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "True Direct Chat Mode (/mq chat)", desc = "When ON, normal chat messages go privately to your companion instead of server chat (commands starting with / still work normally)")
	@ConfigEditorBoolean
	public boolean directChatMode = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Ambient Co-op Banter & Reactions", desc = "Reacts naturally to deaths, Slayer fails, S+ clears, big Auction House sales, and long grind streaks")
	@ConfigEditorBoolean
	public boolean ambientBanterEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Suggest on Join & Profile Switch", desc = "Greets you with non-repeating personalized suggestions (45-minute cooldown saved across reconnects)")
	@ConfigEditorBoolean
	public boolean autoGreetOnJoin = true;

	// --- Subsection 2: Live Gemini API & Self-Repair ---

	@ConfigOption(name = "Live Gemini API & Self-Repair Settings", desc = "Works offline by default. Paste a free Google AI Studio key for live conversation and in-game self-repair")
	@ConfigEditorAccordion(id = 2)
	public boolean apiAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini API Key (Optional)", desc = "Paste your free Google AI Studio API key (leave blank for Offline Smart Planner)")
	@ConfigEditorText
	public String geminiApiKey = "";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini Model Identifier", desc = "Exact model name tried first (free tier: gemini-helium, gemini-3.8-flash, gemini-3.5-flash-lite, gemini-3.1-flash-lite)")
	@ConfigEditorText
	public String geminiModel = "gemini-helium";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Automatic Model Failover", desc = "OFF = strictly use ONLY the Model Identifier above; ON = automatically fall back to backup Flash models if rate-limited or unavailable")
	@ConfigEditorBoolean
	public boolean autoModelFailover = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Live Web Search Grounding (Paid Tier Only)", desc = "OFF recommended for Free API Keys (Google Search grounding is paid-tier on Gemini 3+/Helium and can trigger quota/400 errors)")
	@ConfigEditorBoolean
	public boolean webSearchEnabled = false;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Current Profile Snapshot", desc = "Clear cached Skills, Bank, and Menus for this profile so she scans fresh")
	@ConfigEditorButton(buttonText = "Reset Profile")
	public Runnable resetProfileBtn = () -> McQueenManager.getInstance().getAssistant().resetCurrentProfileSnapshot();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Live Self-Repair Rules", desc = "Restore default drop filters, chat triggers, and live repair overrides")
	@ConfigEditorButton(buttonText = "Reset Rules")
	public Runnable resetRulesBtn = () -> McQueenManager.getInstance().getAssistant().resetLiveRules(true);
}
