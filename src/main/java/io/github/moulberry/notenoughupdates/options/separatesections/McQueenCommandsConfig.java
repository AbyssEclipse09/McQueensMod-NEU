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
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.ClientCommandHandler;

public class McQueenCommandsConfig {

	@ConfigOption(
		name = "Print Full Command List in Chat (/mq help)",
		desc = "Sends the compact command cheat-sheet into your Minecraft chat. Every command below also has a 1-tap Copy or Run button!"
	)
	@ConfigEditorButton(buttonText = "Print All")
	public Runnable printHelpBtn = () -> runClientCmd("/mq help");

	// --- Accordion 1: AI Companion & Direct Chat ---

	@ConfigOption(
		name = "1. AI Companion & Direct Chat",
		desc = "Private chat, @mention, instant offline scanners, Focus/Quiet mode, Romantic check-ins & bugdump"
	)
	@ConfigEditorAccordion(id = 1)
	public boolean aiAccordion = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/c <message>  (alias: /talk)",
		desc = "Chat privately with your AI companion (server never sees it). Run /c alone with no message to toggle Direct Chat Mode."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdChatShort = () -> copyCmd("/c ");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "@<Name> <message>",
		desc = "Type @YourCompanionName in normal chat (e.g. @Aria check my HotM) to talk privately without sending to server chat."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdMention = () -> {
		String n = (McQueenManager.getInstance().getAssistant() != null)
			? McQueenManager.getInstance().getAssistant().getAiName() : "Aria";
		copyCmd("@" + n + " ");
	};

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq ai [name <Name> | suggest | reset]",
		desc = "Open the AI Companion GUI. Subcommands: 'name <Name>' renames her, 'suggest' gives next priority, 'reset' clears saved profile snapshot."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdAiGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenAssistantGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq ask <question | local tool>",
		desc = "Ask anything or run zero-API tools: hotm, minions, dupes, find <item>, price <item>, compare, status, notes, remember <note>, undo."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdAsk = () -> copyCmd("/mq ask ");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq chat [on | off]",
		desc = "Toggle Direct Chat Mode (all normal chat messages go privately to your companion; slash commands still work normally)."
	)
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable cmdDirectChat = () -> runClientCmd("/mq chat");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq quiet [minutes | off]",
		desc = "Toggle Focus/Quiet Mode (default 30m, e.g. /mq quiet 60). Mutes banter while keeping Mega RNG, Powder Ghast & low God Pot alerts."
	)
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable cmdQuiet = () -> runClientCmd("/mq quiet");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq romantic [test | mode]",
		desc = "Toggle 2-5 min waifu check-ins ON/OFF, run 'test' to preview one line now, or run 'mode' to switch Offline Pool <-> Live AI."
	)
	@ConfigEditorButton(buttonText = "Test")
	public Runnable cmdRomanticTest = () -> runClientCmd("/mq romantic test");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq romantic mode",
		desc = "1-tap switch for romantic check-in source between Offline Pool (0 API quota) and Live AI (Gemini)."
	)
	@ConfigEditorButton(buttonText = "Switch")
	public Runnable cmdRomanticMode = () -> runClientCmd("/mq romantic mode");

	@ConfigAccordionId(id = 1)
	@ConfigOption(
		name = "/mq bugdump [reason]",
		desc = "Saves open menu NBT, live rules, and recent server chat into mcqueen_bug_report.txt inside your NEU config folder."
	)
	@ConfigEditorButton(buttonText = "Run")
	public Runnable cmdBugdump = () -> runClientCmd("/mq bugdump");

	// --- Accordion 2: Crystal Hollows, Waypoints & 3D Pathfinder ---

	@ConfigOption(
		name = "2. Crystal Hollows, Waypoints & 3D Path",
		desc = "Radial wheel, Waypoint list (Nav/Off, Safe Share, Hide/Show, Del), 3D cave pathfinder & beacons"
	)
	@ConfigEditorAccordion(id = 2)
	public boolean chAccordion = true;

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq wp [list | cn | pause | stop | reset]  (or V key)",
		desc = "Open Radial Waypoint Wheel. Subcommands: 'list' (panel), 'cn' (Nucleus), 'pause', 'stop' (disable nav), 'reset' (current lobby)."
	)
	@ConfigEditorButton(buttonText = "Wheel")
	public Runnable cmdWpWheel = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointWheelGui();

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq wp list  (alias: /mq nav list)",
		desc = "Open Waypoints & Settings GUI: toggle Nav On/Off, Safe Copy/Chat coords, Hide/Show, Del, Through-Walls Line, Path Color & Size."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdWpList = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenWaypointListGui();

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq path [cn | other | next | <name> | recalc | off]",
		desc = "Control the smooth 3D cave pathfinder: 'cn' paths to nearest Nucleus gate, 'other' unlocks custom targets, 'off' clears the line."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdPath = () -> copyCmd("/mq path ");

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq a <name>  (alias: /mq add)",
		desc = "Add a custom waypoint beacon at your current position (saved per CH lobby)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdAddWp = () -> copyCmd("/mq a ");

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq s [label]  (alias: /mq share)",
		desc = "Send your current standing X, Y, Z coordinates to chat with an optional label."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdSharePos = () -> copyCmd("/mq s ");

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq c  (alias: /mq clear)",
		desc = "Reset all beacons and CH routes for ONLY the current lobby without touching other saved lobbies."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdClearLobby = () -> copyCmd("/mq c");

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq n  |  /mq coords  |  /mq autohide",
		desc = "Quick toggles: '/mq n' = Nucleus beacon, '/mq coords' = XYZ inside labels, '/mq autohide' = hide finished crystal beacons."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdChToggles = () -> copyCmd("/mq autohide");

	@ConfigAccordionId(id = 2)
	@ConfigOption(
		name = "/mq t  |  /mq d",
		desc = "'/mq t' spawns a 15m test beacon to preview style/size; '/mq d' toggles Wishing Compass packet & lobby clock debug logs."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdTestDebug = () -> copyCmd("/mq t");

	// --- Accordion 3: Permanent Gemstone Routes (/mq gr & /gr) ---

	@ConfigOption(
		name = "3. Permanent Gemstone Routes (/mq gr & /gr)",
		desc = "Permanent Ruby/Gemstone Etherwarp loops saved across all lobbies with Skytils/Coleweight/Soopy import"
	)
	@ConfigEditorAccordion(id = 3)
	public boolean grAccordion = false;

	@ConfigAccordionId(id = 3)
	@ConfigOption(
		name = "/mq gr  (alias: /gr, /gemstoneroute)",
		desc = "Open the Permanent Gemstone Route GUI to paste, load, add pads, export, or toggle your saved mining loops."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdGrGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();

	@ConfigAccordionId(id = 3)
	@ConfigOption(
		name = "/mq gr paste <name>",
		desc = "Import & permanently save a route from clipboard (supports Skytils V1, Coleweight/Soopy JSON, Base64, and plain XYZ coords)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdGrPaste = () -> copyCmd("/mq gr paste ");

	@ConfigAccordionId(id = 3)
	@ConfigOption(
		name = "/mq gr load <name>  |  list  |  off",
		desc = "Load a saved Gemstone Route ('load <name>'), list all saved routes ('list'), or hide the active route ('off')."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdGrLoad = () -> copyCmd("/mq gr load ");

	@ConfigAccordionId(id = 3)
	@ConfigOption(
		name = "/mq gr add  |  undo  |  next  |  prev  |  nearest",
		desc = "Build & navigate loops live: 'add' saves the block you stand on as next pad, 'undo' removes last pad, 'nearest' jumps to closest pad."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdGrAdd = () -> copyCmd("/mq gr add");

	@ConfigAccordionId(id = 3)
	@ConfigOption(
		name = "/mq gr export  |  hud",
		desc = "'export' copies your active route JSON to clipboard for backup/sharing; 'hud' toggles the Gemstone Route HUD."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdGrExport = () -> copyCmd("/mq gr export");

	// --- Accordion 4: Manual Path Recorder (/mq r) ---

	@ConfigOption(
		name = "4. Manual Path Recorder (/mq r)",
		desc = "Record, load, reverse, and share custom walking paths for Crystal Hollows, SkyBlock, and Garden"
	)
	@ConfigEditorAccordion(id = 4)
	public boolean routesAccordion = false;

	@ConfigAccordionId(id = 4)
	@ConfigOption(
		name = "/mq r  (alias: /mq r gui)",
		desc = "Open the Manual Route Browser GUI to manage recorded CH, SkyBlock, and Garden routes."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdRouteGui = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRouteBrowserGui();

	@ConfigAccordionId(id = 4)
	@ConfigOption(
		name = "/mq r start [ch|sb|garden] <name>",
		desc = "Start recording a route. Controls while recording: '/mq r mark' (stop point), 'pause', 'stop' (save), or 'cancel' (discard)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdRouteStart = () -> copyCmd("/mq r start ");

	@ConfigAccordionId(id = 4)
	@ConfigOption(
		name = "/mq r load <name> | cycle | rev | unload | export | import",
		desc = "Load, cycle, reverse, hide, or share recorded routes via clipboard ('/mq r list' prints all saved routes)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdRouteLoad = () -> copyCmd("/mq r load ");

	// --- Accordion 5: HUDs, Mining, Goals & Garden ---

	@ConfigOption(
		name = "5. HUDs, Mining, Goals & Garden",
		desc = "Touch HUD Editor, Mining Speed tick table, Craft Goals, RNG Journal, Farming/Powder counters & Battery Saver"
	)
	@ConfigEditorAccordion(id = 5)
	public boolean hudAccordion = false;

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq hud  (alias: /mq move)",
		desc = "Open the Touch HUD Editor to drag, resize (50-200%), 2px-nudge, toggle, or reset all 11 HUDs and the 4-Quadrant CH Map."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdHud = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq ticks  (alias: /mq ms)",
		desc = "Prints your live Mining Speed tick breakpoints for Gemstones and Mithril directly in chat."
	)
	@ConfigEditorButton(buttonText = "Run")
	public Runnable cmdTicks = () -> runClientCmd("/mq ticks");

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq goal [preset <id> | set <Name> | <Item>:<Qty> | clear]",
		desc = "Pin a craft material tracker HUD. Presets: divan, x655, gauntlet, juju, term. Example: '/mq goal preset gauntlet'."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdGoal = () -> copyCmd("/mq goal preset ");

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq rng [clear]",
		desc = "Open the RNG Drop Journal GUI to view logged rare drops, or run '/mq rng clear' to wipe the log."
	)
	@ConfigEditorButton(buttonText = "Open")
	public Runnable cmdRng = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRngGui();

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq farm [reset]  |  /mq powder [reset]",
		desc = "View or reset your live Garden crop rate (blk/s & coins/hr) or Crystal Hollows powder chest session stats."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdFarmPowder = () -> copyCmd("/mq powder");

	@ConfigAccordionId(id = 5)
	@ConfigOption(
		name = "/mq fps  (alias: /mq saver)",
		desc = "Toggle 20 FPS Battery Saver mode to reduce phone heat and battery drain during long grinds."
	)
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable cmdFps = () -> runClientCmd("/mq fps");

	// --- Accordion 6: QoL, NEU Tools & Quick Warps ---

	@ConfigOption(
		name = "6. QoL, NEU Tools & Quick Warps",
		desc = "Chat keyword pings, Glint toggle, NEU Customizer/Enchants/Buttons/SlotLock, Repo Sync & 1-word warps"
	)
	@ConfigEditorAccordion(id = 6)
	public boolean qolAccordion = false;

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq  (alias: /mcqueen)",
		desc = "Open this McQueen's Mod v1.2.0 Settings GUI. Run '/mq b' to master-toggle McQueen Utilities ON/OFF."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdMainGui = () -> copyCmd("/mq");

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq ping [add <word> | del <word>]",
		desc = "Add, remove, or list custom chat keyword ping alerts (plays a sound & banner when matched)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdPing = () -> copyCmd("/mq ping add ");

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq glint",
		desc = "Toggle Global Enchantment Glint ON/OFF (reduces GPU lag on mobile)."
	)
	@ConfigEditorButton(buttonText = "Toggle")
	public Runnable cmdGlint = () -> runClientCmd("/mq glint");

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq inv  |  /mq cust  |  /mq ench  |  /mq slotlock",
		desc = "NEU tools: 'inv' = Inventory Buttons, 'cust' = Customize held item, 'ench' = Enchant Colors, 'slotlock' = Lock current hotbar slot."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdNeuTools = () -> copyCmd("/mq slotlock");

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq sync",
		desc = "Reloads the classic 1.8.9 NotEnoughUpdates-REPO item database."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdSync = () -> copyCmd("/mq sync");

	@ConfigAccordionId(id = 6)
	@ConfigOption(
		name = "/mq g | ch | hub | is | bz | ah | ec",
		desc = "1-word shortcuts: g (Garden), ch (Crystal Hollows), hub (Hub), is (Island), bz (Bazaar), ah (Auction House), ec (Ender Chest)."
	)
	@ConfigEditorButton(buttonText = "Copy")
	public Runnable cmdWarps = () -> copyCmd("/mq ch");

	private static void copyCmd(String cmd) {
		try {
			GuiScreen.setClipboardString(cmd);
		} catch (Throwable ignored) {}
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Copied command: " + EnumChatFormatting.AQUA + cmd);
	}

	private static void runClientCmd(String cmd) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.displayGuiScreen(null);
		ClientCommandHandler.instance.executeCommand(mc.thePlayer, cmd);
	}
}
