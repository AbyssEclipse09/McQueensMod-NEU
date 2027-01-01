package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigEditorText;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRouteBrowserGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRoutes;

public class McQueenRoutesConfig {

	// --- Subsection 1: Manual Path Display & Playback ---

	@ConfigOption(name = "Manual Path Display & Playback (/mq r)", desc = "Render walk-recorded custom paths, browse saved paths, reverse direction, or cycle paths")
	@ConfigEditorAccordion(id = 1)
	public boolean playbackAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Enable Manual Path Rendering", desc = "Independent master switch for showing 3D guide lines and next-node markers of your loaded manual path")
	@ConfigEditorBoolean
	public boolean routesRenderEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Show Connecting Path Lines", desc = "Draw smooth 3D connecting lines between recorded manual path nodes")
	@ConfigEditorBoolean
	public boolean routeShowLines = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Loop Recorded Paths by Default", desc = "Connect the final recorded node back to Node #1 for endless loop farming or mining")
	@ConfigEditorBoolean
	public boolean routeLoopDefault = true;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Open Saved Paths Manager (/mq r gui)", desc = "View all saved Crystal Hollows, SkyBlock, and Garden manual paths with Load, Export, Import, and Delete")
	@ConfigEditorButton(buttonText = "Open Manager")
	public Runnable openRouteBrowser = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRouteBrowserGui();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Cycle / Load Next Saved Path", desc = "Switch to the next saved manual path in your list")
	@ConfigEditorButton(buttonText = "Next Path")
	public Runnable cycleRouteBtn = () -> McQueenManager.getInstance().getRoutes().cycleSavedRoute();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reverse Active Path Direction", desc = "Follow the currently loaded manual path backwards from end to start")
	@ConfigEditorButton(buttonText = "Reverse")
	public Runnable reverseRouteBtn = () -> McQueenManager.getInstance().getRoutes().toggleActiveReversed();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Unload Active Path", desc = "Stop rendering the currently loaded manual path without deleting it")
	@ConfigEditorButton(buttonText = "Unload")
	public Runnable unloadRouteBtn = () -> McQueenManager.getInstance().getRoutes().unloadRoute();

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "List All Saved Paths in Chat", desc = "Print all saved manual path names and node counts into chat")
	@ConfigEditorButton(buttonText = "List Paths")
	public Runnable listRoutesBtn = () -> McQueenManager.getInstance().getRoutes().printRouteListToChat();

	// --- Subsection 2: Manual Path Recording & Sharing ---

	@ConfigOption(name = "Manual Path Recording & Sharing", desc = "Walk-record new custom paths, drop stop points, and share paths via clipboard")
	@ConfigEditorAccordion(id = 2)
	public boolean recordingAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "New Path Name", desc = "Optional custom name used when starting a new manual path recording")
	@ConfigEditorText
	public String nextRouteName = "";

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Auto-Record Node Spacing (Blocks)", desc = "Distance in blocks you must walk before recording the next path node automatically")
	@ConfigEditorSlider(minValue = 1.0f, maxValue = 10.0f, minStep = 0.5f)
	public float routeRecordSpacing = 3.0f;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Record Crystal Hollows Lobby Path", desc = "Start recording a manual path tied to the current Crystal Hollows lobby")
	@ConfigEditorButton(buttonText = "Record Hollows")
	public Runnable startChRec = () -> {
		String name = nextRouteName != null ? nextRouteName.trim() : "";
		nextRouteName = "";
		McQueenManager.getInstance().getRoutes().startRecording(name, McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS);
	};

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Record SkyBlock Permanent Path", desc = "Start recording a permanent manual path usable across any SkyBlock island")
	@ConfigEditorButton(buttonText = "Record SkyBlock")
	public Runnable startSbRec = () -> {
		String name = nextRouteName != null ? nextRouteName.trim() : "";
		nextRouteName = "";
		McQueenManager.getInstance().getRoutes().startRecording(name, McQueenRoutes.RouteScope.SKYBLOCK);
	};

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Record Garden Visual Path", desc = "Start recording a permanent visual path saved for The Garden")
	@ConfigEditorButton(buttonText = "Record Garden")
	public Runnable startGardenRec = () -> {
		String name = nextRouteName != null ? nextRouteName.trim() : "";
		nextRouteName = "";
		McQueenManager.getInstance().getRoutes().startRecording(name, McQueenRoutes.RouteScope.GARDEN);
	};

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Mark Vein / Stop Point", desc = "Pin your exact standing spot as a highlighted stop point while recording")
	@ConfigEditorButton(buttonText = "Mark Stop")
	public Runnable markStopBtn = () -> McQueenManager.getInstance().getRoutes().markStopPoint();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Pause / Resume Recording", desc = "Temporarily pause or resume adding nodes to your active recording")
	@ConfigEditorButton(buttonText = "Pause / Resume")
	public Runnable pauseRecBtn = () -> McQueenManager.getInstance().getRoutes().togglePauseRecording();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Stop & Save Path", desc = "Finish the active manual path recording and save it")
	@ConfigEditorButton(buttonText = "Stop & Save")
	public Runnable stopSaveBtn = () -> McQueenManager.getInstance().getRoutes().stopRecording(true);

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Cancel Active Recording", desc = "Discard the current unsaved recording immediately")
	@ConfigEditorButton(buttonText = "Cancel")
	public Runnable cancelRecBtn = () -> McQueenManager.getInstance().getRoutes().stopRecording(false);

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Export Active Path to Clipboard", desc = "Copy your active manual path as a shareable text code")
	@ConfigEditorButton(buttonText = "Export")
	public Runnable exportRouteBtn = () -> McQueenManager.getInstance().getRoutes().exportActiveRouteToClipboard();

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Import Path From Clipboard", desc = "Load and save a shared manual path copied to your clipboard")
	@ConfigEditorButton(buttonText = "Import")
	public Runnable importRouteBtn = () -> McQueenManager.getInstance().getRoutes().importRouteFromClipboard();
}
