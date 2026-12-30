package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRoute;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenGemstoneRouteGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRouteBrowserGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRoutes;

public class McQueenRoutesConfig {

	@ConfigOption(name = "Gemstone Route Manager (/mq gr)", desc = "Open Permanent Gemstone Route GUI: 1-tap Clipboard Paste (Skytils/Coleweight/Soopy/Coords), 2-Pad Lookahead & Clean Pill Pads")
	@ConfigEditorButton(buttonText = "Gemstone Route")
	public Runnable openGemstoneRouteBtn = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenGemstoneRouteGui();

	@ConfigOption(name = "Toggle Gemstone Route Overlay", desc = "Quickly show or hide your active permanent Gemstone Route pads and lines")
	@ConfigEditorButton(buttonText = "ON / OFF")
	public Runnable toggleGemstoneRouteBtn = () -> {
		McQueenGemstoneRoute.getInstance().toggleEnabled();
	};

	@ConfigOption(name = "Paste Gemstone Route From Clipboard", desc = "Instantly import a route from your phone clipboard and save it permanently")
	@ConfigEditorButton(buttonText = "Paste Now")
	public Runnable pasteGemstoneRouteBtn = () -> {
		McQueenGemstoneRoute.getInstance().importFromClipboard("", true);
	};

	@ConfigOption(name = "Saved Routes Manager (/mq r gui)", desc = "View ALL saved CH, SkyBlock & Garden visual routes with 1-tap Load, Unload, Export, Import & Delete")
	@ConfigEditorButton(buttonText = "Open GUI")
	public Runnable openRouteBrowser = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRouteBrowserGui();

	@Expose
	@ConfigOption(name = "Render Loaded Route", desc = "Show 3D visual guide lines & next-point markers for your active route")
	@ConfigEditorBoolean
	public boolean routesRenderEnabled = true;

	@Expose
	@ConfigOption(name = "Show Connecting Lines", desc = "Draw smooth batched 3D lines connecting each node in the route")
	@ConfigEditorBoolean
	public boolean routeShowLines = true;

	@Expose
	@ConfigOption(name = "Loop Recorded Routes", desc = "Automatically connect the last point back to the first point")
	@ConfigEditorBoolean
	public boolean routeLoopDefault = true;

	@Expose
	@ConfigOption(name = "Auto-Record Node Spacing", desc = "Distance (blocks) between automatic path points while recording")
	@ConfigEditorSlider(minValue = 2.0f, maxValue = 8.0f, minStep = 1.0f)
	public float routeRecordSpacing = 3.0f;

	@Expose
	@ConfigOption(name = "New Route Name", desc = "Optional name for the next recorded route (leave blank for auto name)")
	@ConfigEditorText
	public String nextRouteName = "";

	@ConfigOption(name = "Record CH Lobby Route", desc = "Crystal Hollows route: survives net disconnects in the same lobby, auto-clears on new/reset lobby")
	@ConfigEditorButton(buttonText = "Start CH")
	public Runnable startChRec = () -> {
		McQueenManager.getInstance().getRoutes().startRecording(nextRouteName, McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS);
		nextRouteName = "";
	};

	@ConfigOption(name = "Record SkyBlock Permanent Route", desc = "Anywhere in SkyBlock: saved permanently across lobby hops")
	@ConfigEditorButton(buttonText = "Start SB")
	public Runnable startSbRec = () -> {
		McQueenManager.getInstance().getRoutes().startRecording(nextRouteName, McQueenRoutes.RouteScope.SKYBLOCK);
		nextRouteName = "";
	};

	@ConfigOption(name = "Record Garden Visual Route", desc = "Saves a visual-only Garden lane guide permanently in mcqueen_garden_routes.json")
	@ConfigEditorButton(buttonText = "Start GDN")
	public Runnable startGardenRec = () -> {
		McQueenManager.getInstance().getRoutes().startRecording(nextRouteName, McQueenRoutes.RouteScope.GARDEN);
		nextRouteName = "";
	};

	@ConfigOption(name = "Mark Vein / Stop Point", desc = "Mark your exact standing spot as a highlighted stop (/mq r mark)")
	@ConfigEditorButton(buttonText = "+ Mark")
	public Runnable markStopBtn = () -> McQueenManager.getInstance().getRoutes().markStopPoint();

	@ConfigOption(name = "Pause / Resume Recording", desc = "Temporarily pause auto path recording (/mq r pause)")
	@ConfigEditorButton(buttonText = "Pause")
	public Runnable pauseRecBtn = () -> McQueenManager.getInstance().getRoutes().togglePauseRecording();

	@ConfigOption(name = "Stop & Save Route", desc = "Finish recording, save path, and load it immediately (/mq r stop)")
	@ConfigEditorButton(buttonText = "Save")
	public Runnable stopSaveBtn = () -> McQueenManager.getInstance().getRoutes().stopRecording(true);

	@ConfigOption(name = "Cancel Recording", desc = "Discard current recording without saving (/mq r cancel)")
	@ConfigEditorButton(buttonText = "Cancel")
	public Runnable cancelRecBtn = () -> McQueenManager.getInstance().getRoutes().stopRecording(false);

	@ConfigOption(name = "Export Active Route (/mq r export)", desc = "Copy the currently loaded route to clipboard as a compact share/backup string")
	@ConfigEditorButton(buttonText = "Export")
	public Runnable exportRouteBtn = () -> McQueenManager.getInstance().getRoutes().exportActiveRouteToClipboard();

	@ConfigOption(name = "Import Route (/mq r import)", desc = "Import a route string (MQROUTE1:...) directly from your clipboard")
	@ConfigEditorButton(buttonText = "Import")
	public Runnable importRouteBtn = () -> McQueenManager.getInstance().getRoutes().importRouteFromClipboard();

	@ConfigOption(name = "Cycle / Load Next Route", desc = "Switch between your saved CH, SkyBlock & Garden routes (/mq r cycle)")
	@ConfigEditorButton(buttonText = "Cycle")
	public Runnable cycleRouteBtn = () -> McQueenManager.getInstance().getRoutes().cycleSavedRoute();

	@ConfigOption(name = "Reverse Active Route", desc = "Flip route direction forward / backward (/mq r rev)")
	@ConfigEditorButton(buttonText = "Reverse")
	public Runnable reverseRouteBtn = () -> McQueenManager.getInstance().getRoutes().toggleActiveReversed();

	@ConfigOption(name = "Unload Active Route", desc = "Hide the currently loaded route (/mq r unload)")
	@ConfigEditorButton(buttonText = "Unload")
	public Runnable unloadRouteBtn = () -> McQueenManager.getInstance().getRoutes().unloadRoute();

	@ConfigOption(name = "List All Saved Routes", desc = "Print CH Lobby, SkyBlock Permanent & Garden routes to chat (/mq r list)")
	@ConfigEditorButton(buttonText = "List")
	public Runnable listRoutesBtn = () -> McQueenManager.getInstance().getRoutes().printRouteListToChat();
}
