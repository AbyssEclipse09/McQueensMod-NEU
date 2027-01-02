/*
 * Copyright (C) 2024 NotEnoughUpdates contributors
 *
 * This file is part of NotEnoughUpdates.
 *
 * NotEnoughUpdates is free software: you can redistribute it
 * and/or modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * NotEnoughUpdates is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with NotEnoughUpdates. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.Accordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.moulconfig.observer.Property;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.options.customtypes.ConfigVersionDisplay;
import io.github.moulberry.notenoughupdates.util.Utils;

public class About {
	@ConfigOption(name = "McQueen's mod [Fakepixel]", desc = "v1.2.4 — Lightweight Mining & SkyBlock Edition by LightningMcQueen & AbyssEclipse (LGPL-3.0)")
	@ConfigVersionDisplay
	public transient Void currentVersion = null;

	@ConfigOption(name = "Commands (/mq help)", desc = "Print all mod commands in chat")
	@ConfigEditorButton(buttonText = "Print Help")
	public Runnable printHelpBtn = () -> McQueenManager.getInstance().printHelpToChat();

	@Expose
	public boolean autoUpdates = false;

	@Expose
	public Property<UpdateStream> updateStream = Property.of(UpdateStream.NONE);

	@ConfigOption(name = "Used Software", desc = "Open-source libraries and licenses")
	@Accordion
	@Expose
	public Licenses licenses = new Licenses();

	public enum UpdateStream {
		PRE("Full Releases and Beta", "pre"), FULL("Full Releases", "full"), NONE("None", "none");
		public final String stream;
		public final String label;

		UpdateStream(String name, String stream) {
			this.label = name;
			this.stream = stream;
		}

		@Override
		public String toString() {
			return label;
		}
	}

	public static class Licenses {
		@ConfigOption(name = "NotEnoughUpdates (Base)", desc = "NotEnoughUpdates by Moulberry & contributors (LGPL-3.0)")
		@ConfigEditorButton(buttonText = "Source")
		public Runnable neuBase = () -> Utils.openUrl("https://github.com/NotEnoughUpdates/NotEnoughUpdates");

		@ConfigOption(name = "Forge", desc = "MinecraftForge (LGPL-3.0)")
		@ConfigEditorButton(buttonText = "Source")
		public Runnable forge = () -> Utils.openUrl("https://github.com/MinecraftForge/MinecraftForge");

		@ConfigOption(name = "Mixin", desc = "SpongePowered Mixin (MIT)")
		@ConfigEditorButton(buttonText = "Source")
		public Runnable mixin = () -> Utils.openUrl("https://github.com/SpongePowered/Mixin/");

		@ConfigOption(name = "MoulConfig", desc = "MoulConfig GUI framework (LGPL-3.0)")
		@ConfigEditorButton(buttonText = "Source")
		public Runnable moulConfig = () -> Utils.openUrl("https://github.com/NotEnoughUpdates/MoulConfig");
	}
}
