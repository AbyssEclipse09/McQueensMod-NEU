package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorDropdown;
import io.github.moulberry.moulconfig.annotations.ConfigOption;

public class McQueenTracerConfig {

	@Expose
	@ConfigOption(name = "All Tracers (Master)", desc = "Universal switch — OFF disables every waypoint & route tracer line")
	@ConfigEditorBoolean
	public boolean allTracersEnabled = true;

	@Expose
	@ConfigOption(name = "Biome Auto-Tracer", desc = "Instant Wishing-Compass biome targeting + Heat 90+ Nucleus rescue")
	@ConfigEditorBoolean
	public boolean autoBiomeTracer = true;

	@Expose
	@ConfigOption(name = "Through-Walls Line", desc = "OFF = Lines stop behind solid walls; ON = Draw through blocks")
	@ConfigEditorBoolean
	public boolean tracerThroughWalls = false;

	@Expose
	@ConfigOption(name = "Tracer Color", desc = "Color of the active navigation tracer line")
	@ConfigEditorDropdown(values = {"White", "Cyan", "Gold", "Green", "Pink"})
	public int tracerColorIndex = 0;
}
