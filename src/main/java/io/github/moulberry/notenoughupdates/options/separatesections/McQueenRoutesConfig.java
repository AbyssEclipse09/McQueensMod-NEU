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

	@ConfigOption(name = "Saved Routes Manager (/mq r gui)", desc = "View ALL saved Garden, CH & SkyBlock routes with 1-tap Load, Unload, Auto-Farm & Delete")
	@ConfigEditorButton(buttonText = "Open GUI")
	public Runnable openRouteBrowser = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenRouteBrowserGui();

	@ConfigOption(name = "Garden Route & Melon Auto-Farm", desc = "Permanent Garden paths, stem-safe Melon Auto-Farm, Yaw/Pitch lock & Split-Screen helpers")
	@ConfigEditorAccordion(id = 1)
	public boolean gardenSectionAccordion = false;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Record Garden Route (Permanent)", desc = "Saves path + Yaw/Pitch permanently in mcqueen_garden_routes.json until manually deleted")
	@ConfigEditorButton(buttonText = "Rec Garden")
	public Runnable startGardenRec = () -> {
	McQueenManager.getInstance().getRoutes().startRecording(this.nextRouteName, McQueenRoutes.RouteScope.GARDEN);
  this.nextRouteName = "";
	};

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Garden Path Auto-Follow", desc = "Automatically walk along your loaded Garden path using standard movement keys (/mq follow)")
	@ConfigEditorBoolean
	public boolean gardenAutoFollow = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Stem-Safe Melon Auto-Farm", desc = "Automatically breaks Melon Blocks only (never breaks stems, dirt, or slabs) (/mq melon)")
	@ConfigEditorBoolean
	public boolean gardenAutoMelon = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Auto-Set Node Yaw & Pitch", desc = "Smoothly adjust camera angle to each Garden node's saved Yaw/Pitch while following")
	@ConfigEditorBoolean
	public boolean gardenAutoAngle = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Loop via /warp garden at End", desc = "Automatically run /warp garden and restart from node #1 when reaching the end of a Garden route")
	@ConfigEditorBoolean
	public boolean gardenWarpLoop = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Camera Yaw & Pitch Lock", desc = "Lock camera rotation so stray phone touches in Split Screen never drift your angle (/mq lock)")
	@ConfigEditorBoolean
	public boolean cameraAngleLock = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Split-Screen Battery Saver (20 FPS)", desc = "Caps FPS to 20 and disables Pause on Lost Focus to keep phone cool while using another app (/mq fps)")
	@ConfigEditorBoolean
	public boolean splitScreenBatterySaver = false;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Emergency Safety Auto-Stop", desc = "Instantly stop movement/breaking + play loud alarm on teleport, forced rotation, lobby kick, or stall")
	@ConfigEditorBoolean
	public boolean gardenSafetyStop = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Est. NPC Coins per Melon Block", desc = "Used by Farming Profit HUD to estimate NPC coins/hr based on your Farming Fortune")
	@ConfigEditorSlider(minValue = 20, maxValue = 500, minStep = 10)
	public int melonNpcCoinsPerBlock = 150;

	@Expose
	@ConfigOption(name = "Render Loaded Route", desc = "Show 3D path lines & next-point markers for your active route")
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

	@ConfigOption(name = "Record CH Lobby Route", desc = "Section 1 (Crystal Hollows): Auto-clears when you change CH lobbies")
	@ConfigEditorButton(buttonText = "Start CH")
	public Runnable startChRec = () -> {
		McQueenManager.getInstance().getRoutes().startRecording(nextRouteName, McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS);
		nextRouteName = "";
	};

	@ConfigOption(name = "Record SkyBlock Permanent Route", desc = "Section 2 (Anywhere in SkyBlock): Saved permanently across lobby hops")
	@ConfigEditorButton(buttonText = "Start SB")
	public Runnable startSbRec = () -> {
		McQueenManager.getInstance().getRoutes().startRecording(nextRouteName, McQueenRoutes.RouteScope.SKYBLOCK);
		nextRouteName = "";
	};

	@ConfigOption(name = "Mark Vein / Stop Point", desc = "Mark your exact standing spot (+ angle in Garden) as a highlighted stop (/mq r mark)")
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

	@ConfigOption(name = "Cycle / Load Next Route", desc = "Switch between your saved Garden, CH & SkyBlock routes (or use /mq r load <name>)")
	@ConfigEditorButton(buttonText = "Cycle")
	public Runnable cycleRouteBtn = () -> McQueenManager.getInstance().getRoutes().cycleSavedRoute();

	@ConfigOption(name = "Reverse Active Route", desc = "Flip route direction forward / backward (/mq r rev)")
	@ConfigEditorButton(buttonText = "Reverse")
	public Runnable reverseRouteBtn = () -> McQueenManager.getInstance().getRoutes().toggleActiveReversed();

	@ConfigOption(name = "Unload Active Route", desc = "Hide the currently loaded route (/mq r unload)")
	@ConfigEditorButton(buttonText = "Unload")
	public Runnable unloadRouteBtn = () -> McQueenManager.getInstance().getRoutes().unloadRoute();

	@ConfigOption(name = "List All Saved Routes", desc = "Print Garden, CH Lobby & SkyBlock Permanent routes to chat (/mq r list)")
	@ConfigEditorButton(buttonText = "List")
	public Runnable listRoutesBtn = () -> McQueenManager.getInstance().getRoutes().printRouteListToChat();
}
