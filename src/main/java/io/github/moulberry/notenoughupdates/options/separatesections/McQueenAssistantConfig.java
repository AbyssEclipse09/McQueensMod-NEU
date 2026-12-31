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
	@ConfigOption(name = "Enable Personal Assistant", desc = "Tracks your per-profile progress (Main & Ironman separately) and chats with you live")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigOption(name = "Open Assistant & To-Do GUI (/mq ai)", desc = "Open your companion panel to view profile stats, ranked tasks, and 1-tap quick questions")
	@ConfigEditorButton(buttonText = "Open GUI")
	public Runnable openGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigOption(name = "Get Join Advice Now", desc = "Ask your assistant right now what you should do next on this profile")
	@ConfigEditorButton(buttonText = "Suggest")
	public Runnable suggestNowBtn = () -> McQueenManager.getInstance().getAssistant().sendSuggestionToChat(true);

	// --- Accordion 1: Persona & Chat Experience ---

	@ConfigOption(name = "Companion Persona, Name & Chat Mode", desc = "Customize your companion's name (/mq ai name), vibe, Direct Chat (/mq chat), and banter")
	@ConfigEditorAccordion(id = 1)
	public boolean personaAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Assistant Name (/mq ai name <name>)", desc = "Full control! Type any name you want for your companion (e.g. Aria, Luna, Miko, Zara)")
	@ConfigEditorText
	public String assistantName = "Aria";

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Companion Vibe / Personality", desc = "Choose how she talks to you in chat, reactions, and /c replies")
	@ConfigEditorDropdown(values = {"Sweet & Supportive", "Playful & Teasing", "Calm & Focused"})
	public int vibeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reply Language", desc = "Choose English or casual Hinglish replies")
	@ConfigEditorDropdown(values = {"English", "Hinglish (Casual)"})
	public int languageIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "True Direct Chat Mode (/mq chat)", desc = "When ON, normal chat messages go privately to your companion instead of server chat (commands starting with / still work normally). You can also use @Name anytime!")
	@ConfigEditorBoolean
	public boolean directChatMode = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Ambient Co-op Banter & Reactions", desc = "Reacts naturally to deaths, Slayer fails, S+ clears, big AH sales, and long grind streaks (0 FPS, 0 API calls)")
	@ConfigEditorBoolean
	public boolean ambientBanterEnabled = true;


	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Romantic Check-In Messages (2-5 min)", desc = "Sends sweet romantic messages in chat every 2-5 minutes using her custom name & language (auto-pauses in /mq quiet)")
	@ConfigEditorBoolean
	public boolean romanticMessagesEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Romantic Message Source", desc = "Offline Pool uses 48+ non-repeating English/Hinglish messages with ZERO Gemini API quota; Live AI calls Gemini")
	@ConfigEditorDropdown(values = {"Offline Pool (0 Quota)", "Live AI (Uses Quota)"})
	public int romanticMessageMode = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Suggest on Join / Profile Switch", desc = "Greets you with non-repeating personalized suggestions (45m cooldown saved across reconnects)")
	@ConfigEditorBoolean
	public boolean autoGreetOnJoin = true;

	// --- Accordion 2: Hybrid Live AI (Optional Free Gemini API Key) ---

	@ConfigOption(name = "Hybrid Live AI & Self-Repair Settings", desc = "Works offline by default! Paste a free Google AI Studio key for live conversation & in-game self-repair")
	@ConfigEditorAccordion(id = 2)
	public boolean apiAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini API Key (Optional)", desc = "Paste your free Google AI Studio API key (leave blank for Offline Smart Planner)")
	@ConfigEditorText
	public String geminiApiKey = "";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini Model ID", desc = "Exact model name to use (always tried first, e.g. gemini-3.8-flash, gemini-3.5-flash-lite, gemini-2.5-flash)")
	@ConfigEditorText
	public String geminiModel = "gemini-3.8-flash";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Auto Model Failover", desc = "OFF = strictly use ONLY the Model ID typed above; ON = temporarily switch to backup models if it limits/errors, and auto-return to your model once it works again")
	@ConfigEditorBoolean
	public boolean autoModelFailover = true;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Live Web Search (Google Grounding)", desc = "ON = lets Gemini search Google live for accurate drop rates, wikis & non-SkyBlock facts (auto-retries without search if a model doesn't support it)")
	@ConfigEditorBoolean
	public boolean webSearchEnabled = true;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Current Profile Snapshot", desc = "Clear cached Skills/Bank/Menus for this profile so she re-learns fresh")
	@ConfigEditorButton(buttonText = "Reset Profile")
	public Runnable resetProfileBtn = () -> McQueenManager.getInstance().getAssistant().resetCurrentProfileSnapshot();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Live Self-Repair Rules", desc = "Restore default drop filters, chat triggers, and live repair overrides")
	@ConfigEditorButton(buttonText = "Reset Rules")
	public Runnable resetRulesBtn = () -> McQueenManager.getInstance().getAssistant().resetLiveRules(true);
}
