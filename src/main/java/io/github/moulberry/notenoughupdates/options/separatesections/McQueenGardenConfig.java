package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenRoutes;

public class McQueenGardenConfig {

	// --- Subsection 1: Garden Displays & Profit ---

	@ConfigOption(name = "Garden Displays & Profit", desc = "Farming angle display, crop rate tracker, and estimated Non-Player Character coin profit")
	@ConfigEditorAccordion(id = 1)
	public boolean gardenDisplayAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Read-Only Yaw & Pitch Display", desc = "Show your live viewing Yaw and Pitch angles while inside The Garden")
	@ConfigEditorBoolean
	public boolean angleHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "All-Crop Farming Rate & Profit Display", desc = "Show live blocks per second, crops per hour, and estimated coins per hour while farming")
	@ConfigEditorBoolean
	public boolean farmingHudEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Estimated Non-Player Character Coins per Crop Block", desc = "Adjust estimated coin value per broken crop block for your Farming Fortune setup")
	@ConfigEditorSlider(minValue = 20, maxValue = 1500, minStep = 10)
	public int cropNpcCoinsPerBlock = 150;

	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Reset Farming Session (/mq farm reset)", desc = "Clear the current farming speed and coin profit session counters")
	@ConfigEditorButton(buttonText = "Reset Session")
	public Runnable resetFarmBtn = () -> McQueenManager.getInstance().getGarden().resetFarmingSession();

	// --- Subsection 2: Garden Alarms & Visual Path ---

	@ConfigOption(name = "Garden Alarms & Visual Path", desc = "Pest spawn alerts, visitor alerts, limbo warnings, and Garden visual path recording")
	@ConfigEditorAccordion(id = 2)
	public boolean gardenAlarmsAccordion = false;

	@Expose
	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Pest, Visitor & Limbo Alarms", desc = "Show loud visual and audio alerts for Garden Pests, Visitors, and Limbo warps")
	@ConfigEditorBoolean
	public boolean gardenAlertsEnabled = true;

	@ConfigAccordionId(id = 2)
	@ConfigOption(name = "Record Garden Visual Path", desc = "Start recording a permanent visual farming path for your Garden plots")
	@ConfigEditorButton(buttonText = "Start Recording")
	public Runnable recordGardenPathBtn = () -> McQueenManager.getInstance().getRoutes().startRecording("", McQueenRoutes.RouteScope.GARDEN);
}
