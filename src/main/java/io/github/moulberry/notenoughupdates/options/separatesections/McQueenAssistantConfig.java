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
	@ConfigOption(name = "Enable Personal Assistant", desc = "Tracks your per-profile progress (Main & Ironman separately) and suggests what to do next")
	@ConfigEditorBoolean
	public boolean enabled = true;

	@ConfigOption(name = "Open Assistant & To-Do GUI (/mq ai)", desc = "Open your companion panel to view profile stats, ranked tasks, and 1-tap quick questions")
	@ConfigEditorButton(buttonText = "Open GUI")
	public Runnable openGuiBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigOption(name = "Get Join Advice Now", desc = "Ask your assistant right now what you should do next on this profile")
	@ConfigEditorButton(buttonText = "Suggest")
	public Runnable suggestNowBtn = () -> McQueenManager.getInstance().getAssistant().sendSuggestionToChat(true);

	// --- Accordion 1: Persona & Full Name Control ---

	@ConfigOption(name = "Companion Persona & Custom Name", desc = "Change your AI's name anytime here or with /mq ai name <NewName>!")
	@ConfigEditorAccordion(id = 1)
	public boolean personaAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Assistant Name (/mq ai name <name>)", desc = "Full control! Type any name you want for your companion (e.g. Aria, Luna, Miko, Zara)")
	@ConfigEditorText
	public String assistantName = "Aria";

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Companion Vibe / Personality", desc = "Choose how she talks to you in chat and in /mq ask replies")
	@ConfigEditorDropdown(values = {"Sweet & Supportive", "Playful & Teasing", "Calm & Focused"})
	public int vibeIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reply Language", desc = "Choose English or casual Hinglish replies")
	@ConfigEditorDropdown(values = {"English", "Hinglish (Casual)"})
	public int languageIndex = 0;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Suggest on Join / Profile Switch", desc = "Automatically greets you and suggests your best next move when joining Fakepixel or switching profiles")
	@ConfigEditorBoolean
	public boolean autoGreetOnJoin = true;

	// --- Accordion 2: Hybrid Live AI (Optional Free Gemini API Key) ---

	@ConfigOption(name = "Hybrid Live AI Settings (Optional Gemini API)", desc = "Works 100% offline by default! Paste a free Google AI Studio key for live AI replies in /mq ask")
	@ConfigEditorAccordion(id = 2)
	public boolean apiAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini API Key (Optional)", desc = "Paste your free Google AI Studio API key (leave blank to use the built-in Offline Smart Planner)")
	@ConfigEditorText
	public String geminiApiKey = "";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Gemini Model ID", desc = "Editable model name so it stays future-proof (default: gemini-2.5-flash)")
	@ConfigEditorText
	public String geminiModel = "gemini-2.5-flash";

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Reset Current Profile Snapshot", desc = "Clear cached Skills/Bank/Collections for this profile so she re-learns fresh from menus")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetProfileBtn = () -> McQueenManager.getInstance().getAssistant().resetCurrentProfileSnapshot();
}
