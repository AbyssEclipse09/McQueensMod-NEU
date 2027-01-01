package io.github.moulberry.notenoughupdates.options.separatesections;

import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenAssistantGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenCrystalTracker;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRouteGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenHudEditorGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRngGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRouteBrowserGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointListGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenWaypointWheelGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.EnumChatFormatting;

public class McQueenCommandsConfig {

	private static void prefillChat(String text) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null) {
			mc.addScheduledTask(() -> mc.displayGuiScreen(new GuiChat(text)));
		}
	}

	private static void copyCommand(String text) {
		GuiScreen.setClipboardString(text);
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Copied command: " + EnumChatFormatting.AQUA + text);
	}

	@ConfigOption(
		name = "Print Full Command List in Chat (/mq help)",
		desc = "Prints the complete McQueen's mod [Fakepixel] v1.2.1 command reference directly into your chat"
	)
	@ConfigEditorButton(buttonText = "Print Help")
	public Runnable printHelpBtn = () -> McQueenManager.getInstance().printHelpToChat();

	// --- 1. AI Companion & Romantic Chat ---

	@ConfigOption(
		name = "1. AI Companion & 18+ Romantic Chat",
		desc = "Private companion chat, 18+ romantic check-ins, profile scanner, and live self-repair tools"
	)
	@ConfigEditorAccordion(id = 1)
	public boolean aiAccordion = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/c <message>  (alias: /talk)", desc = "Chat privately with your companion without ever sending to public server chat")
	@ConfigEditorButton(buttonText = "Type /c")
	public Runnable cmdChatShort = () -> prefillChat("/c ");

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "@<Name> <message>", desc = "Start any normal chat message with @YourCompanionName to talk privately with her")
	@ConfigEditorButton(buttonText = "Copy @Name")
	public Runnable cmdMention = () -> copyCommand("@" + McQueenManager.getInstance().getAssistant().getAiName() + " ");

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq ai [name <Name> | suggest | reset]", desc = "Open Assistant Panel, rename your companion, request advice, or reset the current profile snapshot")
	@ConfigEditorButton(buttonText = "Open Panel")
	public Runnable cmdAiGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq ask <question | local tool>", desc = "Ask any question or run instant offline tools: hotm, minions, dupes, find <item>, price <item>, compare")
	@ConfigEditorButton(buttonText = "Type /mq ask")
	public Runnable cmdAsk = () -> prefillChat("/mq ask ");

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq chat [on | off]", desc = "Toggle True Direct Chat Mode so normal messages route straight to your companion")
	@ConfigEditorButton(buttonText = "Toggle Mode")
	public Runnable cmdDirectChat = () -> McQueenManager.getInstance().getAssistant().toggleDirectChatMode();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq quiet [minutes | off]", desc = "Pause romantic check-ins and ambient banter while keeping Mega Rare Drop & critical alerts active")
	@ConfigEditorButton(buttonText = "Quiet 30m")
	public Runnable cmdQuiet = () -> McQueenManager.getInstance().getAssistant().toggleQuietMode();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq romantic [test | mode]", desc = "Toggle 18+ Romantic Check-Ins ON/OFF, send an immediate test message, or switch between Offline Deck and Live Gemini AI")
	@ConfigEditorButton(buttonText = "Test Now")
	public Runnable cmdRomanticTest = () -> McQueenManager.getInstance().getAssistant().sendRomanticCheckInNow();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "/mq bugdump [reason]", desc = "Export a clean diagnostic report to config/notenoughupdates/mcqueen_bug_report.txt")
	@ConfigEditorButton(buttonText = "Run Dump")
	public Runnable cmdBugdump = () -> McQueenManager.getInstance().getAssistant().dumpBugReport("Manual settings dump", true);

	// --- 2. Crystal Hollows, Waypoints & 3D Visual Pathfinder ---

	@ConfigOption(
		name = "2. Crystal Hollows, Waypoints & 3D Pathfinder",
		desc = "Radial waypoint selector, structure beacons, manual waypoints, and open-cave 3D pathfinding"
	)
	@ConfigEditorAccordion(id = 2)
	public boolean hollowsAccordion = false;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq wp [list | cn | pause | stop | reset]  (or V key)", desc = "Open Radial Waypoint Selector wheel, switch to Waypoint List, or target Crystal Nucleus")
	@ConfigEditorButton(buttonText = "Open Wheel")
	public Runnable cmdWpWheel = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointWheelGui();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq wp list  (alias: /mq nav list)", desc = "Open the full Waypoint List and quick visual toggles panel")
	@ConfigEditorButton(buttonText = "Open List")
	public Runnable cmdWpList = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointListGui();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq path [cn | other | next | <name> | recalc | off]", desc = "Control the 3D Visual Pathfinder to Crystal Nucleus Gate, structures, or waypoints")
	@ConfigEditorButton(buttonText = "Type /mq path")
	public Runnable cmdPath = () -> prefillChat("/mq path ");

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq a <name>  (alias: /mq add)", desc = "Save a personal manual waypoint at your current location")
	@ConfigEditorButton(buttonText = "Type /mq a")
	public Runnable cmdAddWp = () -> prefillChat("/mq a ");

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq s [label]  (alias: /mq share)", desc = "Share your current coordinates cleanly in chat")
	@ConfigEditorButton(buttonText = "Share Coords")
	public Runnable cmdSharePos = () -> McQueenManager.getInstance().getTracker().shareToChat("");

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq c  (alias: /mq clear)", desc = "Reset all lobby beacons and waypoints for the current server")
	@ConfigEditorButton(buttonText = "Reset Lobby")
	public Runnable cmdClearLobby = () -> McQueenManager.getInstance().getTracker().resetCurrentLobby(true);

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq n  |  /mq coords  |  /mq autohide", desc = "Quickly toggle Crystal Nucleus Beacon, Waypoint Coordinates, or Auto-Hide Finished Crystals")
	@ConfigEditorButton(buttonText = "Copy Commands")
	public Runnable cmdChToggles = () -> copyCommand("/mq autohide");

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "/mq t  |  /mq d", desc = "Spawn a Test Beacon 12 blocks ahead (/mq t) or toggle Debug Packet Logs (/mq d)")
	@ConfigEditorButton(buttonText = "Test Beacon")
	public Runnable cmdTestDebug = () -> McQueenManager.getInstance().getTracker().spawnTestBeacon();

	// --- 3. Permanent Gemstone Mining Routes ---

	@ConfigOption(
		name = "3. Permanent Gemstone Mining Routes (/mq gr & /gr)",
		desc = "Clipboard-imported Ruby, Sapphire, Topaz & Jasper routes saved permanently across all lobbies"
	)
	@ConfigEditorAccordion(id = 3)
	public boolean gemstoneRouteAccordion = false;

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "/mq gr  (aliases: /gr, /gemstoneroute)", desc = "Open the Permanent Gemstone Route Manager panel")
	@ConfigEditorButton(buttonText = "Open Manager")
	public Runnable cmdGrGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "/mq gr paste <name>", desc = "Import a route directly from your clipboard and save it permanently")
	@ConfigEditorButton(buttonText = "Type Paste")
	public Runnable cmdGrPaste = () -> prefillChat("/mq gr paste ");

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "/mq gr load <name>  |  list  |  off", desc = "Load a saved Gemstone Route, list all saved routes, or toggle the overlay OFF")
	@ConfigEditorButton(buttonText = "Type Load")
	public Runnable cmdGrLoad = () -> prefillChat("/mq gr load ");

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "/mq gr add  |  undo  |  next  |  prev  |  nearest", desc = "Add your standing pad, undo last pad, step forward or back, or snap to the nearest pad")
	@ConfigEditorButton(buttonText = "Copy Command")
	public Runnable cmdGrAdd = () -> copyCommand("/mq gr add");

	@ConfigAccordionId(id = 3)
	@ConfigOption(name = "/mq gr export  |  hud", desc = "Export the active Gemstone Route to clipboard or toggle the Gemstone Route Display")
	@ConfigEditorButton(buttonText = "Copy Export")
	public Runnable cmdGrExport = () -> copyCommand("/mq gr export");

	// --- 4. Manual Path Recorder ---

	@ConfigOption(
		name = "4. Manual Path Recorder (/mq r)",
		desc = "Walk-record custom paths for Crystal Hollows, SkyBlock, or The Garden"
	)
	@ConfigEditorAccordion(id = 4)
	public boolean manualRoutesAccordion = false;

	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "/mq r  (alias: /mq r gui)", desc = "Open the Saved Paths Manager for walk-recorded paths")
	@ConfigEditorButton(buttonText = "Open Manager")
	public Runnable cmdRouteGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRouteBrowserGui();

	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "/mq r start [ch | sb | garden] <name>", desc = "Start recording a new manual path (pair with /mq r mark, pause, stop, cancel)")
	@ConfigEditorButton(buttonText = "Type Start")
	public Runnable cmdRouteStart = () -> prefillChat("/mq r start ");

	@ConfigAccordionId(id = 4)
	@ConfigOption(name = "/mq r load <name> | cycle | rev | unload | export | import", desc = "Load, cycle, reverse, unload, export, or import walk-recorded paths")
	@ConfigEditorButton(buttonText = "Type Load")
	public Runnable cmdRouteLoad = () -> prefillChat("/mq r load ");

	// --- 5. Heads-Up Displays, Presets, Mining, Goals & Garden ---

	@ConfigOption(
		name = "5. Heads-Up Displays, Presets, Goals & Garden",
		desc = "Touch Layout Editor, 1-tap activity presets, mining ticks, craft goals, rare drop journal, and session resets"
	)
	@ConfigEditorAccordion(id = 5)
	public boolean hudExtrasAccordion = false;

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq hud  (alias: /mq move)", desc = "Open the Touch Layout Editor to drag, resize, toggle, or reset every display")
	@ConfigEditorButton(buttonText = "Open Editor")
	public Runnable cmdHud = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq preset [mining | garden | minimal]", desc = "Instantly apply a 1-tap display preset for Crystal Hollows Mining, Garden Farming, or Clean Minimal")
	@ConfigEditorButton(buttonText = "Type Preset")
	public Runnable cmdPreset = () -> prefillChat("/mq preset ");

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq ticks  (alias: /mq ms)", desc = "Show your exact Gemstone Mining Speed tick breakpoints in chat")
	@ConfigEditorButton(buttonText = "Check Ticks")
	public Runnable cmdTicks = () -> McQueenManager.getInstance().getExtras().printMiningTickTableToChat();

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq goal [preset <id> | set <Name> | <Item>:<Qty> | clear]", desc = "Pin a Craft & Upgrade Goal to your screen (presets: gauntlet, 655, divan, juju, gs)")
	@ConfigEditorButton(buttonText = "Type Goal")
	public Runnable cmdGoal = () -> prefillChat("/mq goal preset ");

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq rng [clear]", desc = "Open your Personal Rare Drop Journal or clear saved entries")
	@ConfigEditorButton(buttonText = "Open Journal")
	public Runnable cmdRng = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRngGui();

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq farm [reset]  |  /mq powder [reset]", desc = "Inspect or reset your active Garden Farming Profit or Powder Grinding session")
	@ConfigEditorButton(buttonText = "Copy Command")
	public Runnable cmdFarmPowder = () -> copyCommand("/mq powder reset");

	@ConfigAccordionId(id = 5)
	@ConfigOption(name = "/mq fps  (alias: /mq saver)", desc = "Toggle Battery Saver Mode (20 frames-per-second cap)")
	@ConfigEditorButton(buttonText = "Toggle Saver")
	public Runnable cmdFps = () -> McQueenManager.getInstance().getGarden().toggleBatterySaver();

	// --- 6. Visuals, Tools & Quick Warps ---

	@ConfigOption(
		name = "6. Visuals, Tools & Quick Warps",
		desc = "Main settings menu, chat pings, global glint, item tools, repository sync, and quick warps"
	)
	@ConfigEditorAccordion(id = 6)
	public boolean qolAccordion = false;

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq  (alias: /mcqueen)", desc = "Open this McQueen's mod [Fakepixel] settings menu")
	@ConfigEditorButton(buttonText = "Copy /mq")
	public Runnable cmdMainGui = () -> copyCommand("/mq");

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq ping [add <word> | del <word>]", desc = "Add, remove, or list custom chat keyword ping triggers")
	@ConfigEditorButton(buttonText = "Type Ping")
	public Runnable cmdPing = () -> prefillChat("/mq ping ");

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq glint", desc = "Quickly toggle Global Enchantment Glint ON or OFF")
	@ConfigEditorButton(buttonText = "Copy Command")
	public Runnable cmdGlint = () -> copyCommand("/mq glint");

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq inv  |  /mq cust  |  /mq ench  |  /mq slotlock", desc = "Open Inventory Button Editor, Item Customizer, Custom Enchant Colors, or Slot Locking")
	@ConfigEditorButton(buttonText = "Copy /mq cust")
	public Runnable cmdNeuTools = () -> copyCommand("/mq cust");

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq sync", desc = "Refresh the offline SkyBlock item and recipe repository")
	@ConfigEditorButton(buttonText = "Copy /mq sync")
	public Runnable cmdSync = () -> copyCommand("/mq sync");

	@ConfigAccordionId(id = 6)
	@ConfigOption(name = "/mq g | ch | hub | is | bz | ah | ec", desc = "1-word quick shortcuts for Garden, Crystal Hollows, Hub, Island, Bazaar, Auction House, and Ender Chest")
	@ConfigEditorButton(buttonText = "Copy /mq ch")
	public Runnable cmdWarps = () -> copyCommand("/mq ch");
}
