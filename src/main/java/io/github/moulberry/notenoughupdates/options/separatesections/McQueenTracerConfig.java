package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenTracerConfig {

	@Expose
	@ConfigOption(name = "All Tracers (Master)", desc = "Universal switch — OFF disables every cave ribbon & route tracer")
	@ConfigEditorBoolean
	public boolean allTracersEnabled = true;

	@Expose
	@ConfigOption(name = "Biome Auto-Tracer", desc = "Instant Wishing-Compass biome targeting + Heat 90+ Nucleus rescue")
	@ConfigEditorBoolean
	public boolean autoBiomeTracer = true;

	@Expose
	@ConfigOption(name = "Through-Walls X-Ray", desc = "OFF (Video 1 Style) = Smooth cave ribbon hides behind solid walls; ON = Draw ribbon through walls")
	@ConfigEditorBoolean
	public boolean tracerThroughWalls = false;

	@Expose
	@ConfigOption(name = "Tracer Color", desc = "Color of the glowing Video 1 cave-curving ribbon")
	@ConfigEditorDropdown(values = {"White", "Cyan", "Gold", "Green", "Pink"})
	public int tracerColorIndex = 0;

	@Expose
	@ConfigOption(name = "Ribbon Thickness", desc = "Core thickness of the glowing cave ribbon (1.0 - 5.0)")
	@ConfigEditorSlider(minValue = 1.0f, maxValue = 5.0f, minStep = 0.5f)
	public float tracerThickness = 2.0f;

	@Expose
	@ConfigOption(name = "Ribbon Opacity (%)", desc = "Opacity of the glowing cave ribbon (20% - 100%)")
	@ConfigEditorSlider(minValue = 20, maxValue = 100, minStep = 5)
	public int tracerOpacity = 92;
}
