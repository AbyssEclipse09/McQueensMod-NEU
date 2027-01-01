package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.commands.help.SettingsCommand;
import io.github.moulberry.notenoughupdates.core.config.KeybindHelper;
import io.github.moulberry.notenoughupdates.miscfeatures.SlotLocking;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import io.github.moulberry.notenoughupdates.util.NotificationHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S03PacketTimeUpdate;
import net.minecraft.network.play.server.S05PacketSpawnPosition;
import net.minecraft.network.play.server.S22PacketMultiBlockChange;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class McQueenManager {

	private static final McQueenManager INSTANCE = new McQueenManager();
	private static final String PIPELINE_HANDLER_NAME = "mcqueen_neu_packet_handler";

	private NotEnoughUpdates neu;
	private McQueenCrystalTracker tracker;
	private McQueenPathfinder pathfinder;
	private McQueenRoutes routes;
	private McQueenGardenUtil garden;
	private McQueenQolUtil qol;
	private McQueenExtrasUtil extras;
	private McQueenAssistant assistant;
	private McQueenRenderer renderer;
	private boolean initialized = false;
	private KeyBinding keyWaypointWheel;

	public static McQueenManager getInstance() { return INSTANCE; }
	public McQueenCrystalTracker getTracker() { return tracker; }
	public McQueenPathfinder getPathfinder() { return pathfinder; }
	public McQueenRoutes getRoutes() { return routes; }
	public McQueenGardenUtil getGarden() { return garden; }
	public McQueenQolUtil getQol() { return qol; }
	public McQueenExtrasUtil getExtras() { return extras; }
	public McQueenAssistant getAssistant() { return assistant; }

	public void printHelpToChat() {
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "=== McQueen's mod [Fakepixel] v1.2.3 Commands ===");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "[AI Companion] " + EnumChatFormatting.WHITE
			+ "/c <msg>, @" + (assistant != null ? assistant.getAiName() : "Aria") + " <msg>, /mq ai [name|suggest|reset], /mq ask <q|hotm|minions|dupes|find|price>, /mq chat [on|off], /mq quiet [mins|off], /mq bugdump");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "[Mining & Waypoints] " + EnumChatFormatting.WHITE
			+ "/wp [l|list|cn|pause|stop|reset] (or /mq wp, V key), /mq path [cn|other|next|<name>|off], /mq a <name>, /mq s [label], /mq c (reset lobby), /mq b (beacons), /mq n, /mq coords, /mq autohide, /mq t, /mq d");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "[Gemstone & Manual Paths] " + EnumChatFormatting.WHITE
			+ "/mq gr [paste <name>|load <name>|add|undo|next|prev|nearest|list|export|hud|off] (or /gr), /mq r [gui|start|stop|mark|load|export|import|list]");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "[Displays, Presets & Garden] " + EnumChatFormatting.WHITE
			+ "/mq hud (move & resize all displays), /mq preset [mining|garden|minimal], /mq ticks, /mq goal [preset|set|clear], /mq rng [clear], /mq farm [reset], /mq powder [reset], /mq fps");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "[Visuals, Slot Lock & Warps] " + EnumChatFormatting.WHITE
			+ "/mq (Settings), /sl [1-9|list|clear|on|off|key] (or /mq slotlock), /mq ping [add|del], /mq glint, /mq inv, /mq cust, /mq ench, /mq sync, /mq g|ch|hub|is|bz|ah|ec");
	}

	public void init(NotEnoughUpdates neu) {
		if (initialized) return;
		this.initialized = true;
		this.neu = neu;

		this.tracker = new McQueenCrystalTracker(neu.getNeuDir());
		this.pathfinder = new McQueenPathfinder(tracker);
		this.routes = new McQueenRoutes(tracker, neu.getNeuDir());
		this.garden = new McQueenGardenUtil();
		this.qol = new McQueenQolUtil();
		this.extras = new McQueenExtrasUtil(neu.getNeuDir());
		this.assistant = new McQueenAssistant(neu.getNeuDir());
		this.renderer = new McQueenRenderer(tracker, pathfinder, routes, garden, qol, extras);

		MinecraftForge.EVENT_BUS.register(this);
		MinecraftForge.EVENT_BUS.register(tracker);
		MinecraftForge.EVENT_BUS.register(garden);
		MinecraftForge.EVENT_BUS.register(qol);
		MinecraftForge.EVENT_BUS.register(extras);
		MinecraftForge.EVENT_BUS.register(assistant);
		MinecraftForge.EVENT_BUS.register(renderer);

		ClientCommandHandler.instance.registerCommand(new MqNeuCommand());
		ClientCommandHandler.instance.registerCommand(new McQueenChatCommand());
		ClientCommandHandler.instance.registerCommand(new McQueenWpCommand());
		ClientCommandHandler.instance.registerCommand(new McQueenSlotLockCommand());
		try {
			this.keyWaypointWheel = new KeyBinding("Waypoint Quick-Nav Wheel", Keyboard.KEY_V, "McQueen's Mod v1.2.3");
			ClientRegistry.registerKeyBinding(this.keyWaypointWheel);
		} catch (Throwable ignored) {}
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;

		ensurePacketHandler(mc);
		tracker.onClientTick(mc);
		pathfinder.onClientTick(mc);
		routes.onClientTick(mc);
		garden.onClientTick(mc);
		qol.onClientTick(mc);
		extras.onClientTick(mc);
		assistant.onClientTick(mc);
		if (keyWaypointWheel != null && mc.currentScreen == null && keyWaypointWheel.isPressed()) {
			mc.displayGuiScreen(new McQueenWaypointWheelGui());
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event) {
		if (event.world != null && event.world.isRemote) {
			routes.saveActiveRecordingBeforeUnload();
			tracker.onWorldUnload();
			pathfinder.onWorldUnload();
			routes.onWorldUnload();
			garden.onWorldUnload();
			qol.onWorldUnload();
			extras.onWorldUnload();
			assistant.onWorldUnload();
		}
	}

	@SubscribeEvent
	public void onConnected(FMLNetworkEvent.ClientConnectedToServerEvent event) {
		if (event.manager != null) {
			injectPipeline(event.manager);
		}
	}

	private void ensurePacketHandler(Minecraft mc) {
		if (mc.getNetHandler() == null) return;
		NetworkManager nm = mc.getNetHandler().getNetworkManager();
		if (nm != null) injectPipeline(nm);
	}

	private void injectPipeline(NetworkManager manager) {
		try {
			if (manager.channel() == null) return;
			ChannelPipeline pipeline = manager.channel().pipeline();
			if (pipeline == null || pipeline.get(PIPELINE_HANDLER_NAME) != null) return;
			if (pipeline.get("packet_handler") != null) {
				pipeline.addBefore("packet_handler", PIPELINE_HANDLER_NAME, new McQueenPacketHandler(tracker));
			}
		} catch (Throwable ignored) {}
	}

	private static class McQueenPacketHandler extends ChannelInboundHandlerAdapter {
		private final McQueenCrystalTracker tracker;

		McQueenPacketHandler(McQueenCrystalTracker tracker) {
			this.tracker = tracker;
		}

		@Override
		public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
			if (msg instanceof S05PacketSpawnPosition) {
				final BlockPos pos = ((S05PacketSpawnPosition) msg).getSpawnPos();
				if (pos != null) {
					Minecraft.getMinecraft().addScheduledTask(new Runnable() {
						@Override
						public void run() {
							tracker.onSpawnPacket(pos.getX(), pos.getY(), pos.getZ(), "S05");
						}
					});
				}
			} else if (msg instanceof S03PacketTimeUpdate) {
				S03PacketTimeUpdate tp = (S03PacketTimeUpdate) msg;
				final long totalTime = tp.getTotalWorldTime();
				final long worldTime = tp.getWorldTime();
				Minecraft.getMinecraft().addScheduledTask(new Runnable() {
					@Override
					public void run() {
						tracker.onTimeUpdatePacket(totalTime, worldTime);
					}
				});
				McQueenQolConfig q = (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
					? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
				if (q != null && q.clientTimeModeIndex > 0) {
					return;
				}
			} else if (msg instanceof S2BPacketChangeGameState) {
				S2BPacketChangeGameState gs = (S2BPacketChangeGameState) msg;
				int state = gs.getGameState();
				McQueenQolConfig q = (NotEnoughUpdates.INSTANCE != null && NotEnoughUpdates.INSTANCE.config != null)
					? NotEnoughUpdates.INSTANCE.config.mcqueenQol : null;
				if (q != null && q.disableWeather && (state == 1 || state == 2 || state == 7 || state == 8)) {
					return;
				}
			} else if (msg instanceof S23PacketBlockChange) {
				S23PacketBlockChange bc = (S23PacketBlockChange) msg;
				final BlockPos pos = bc.getBlockPosition();
				final IBlockState st = bc.getBlockState();
				if (pos != null && st != null) {
					Minecraft.getMinecraft().addScheduledTask(new Runnable() {
						@Override
						public void run() {
							tracker.onBlockChangePacket(pos, st);
						}
					});
				}
			} else if (msg instanceof S22PacketMultiBlockChange) {
				S22PacketMultiBlockChange mbc = (S22PacketMultiBlockChange) msg;
				final S22PacketMultiBlockChange.BlockUpdateData[] data = mbc.getChangedBlocks();
				if (data != null && data.length > 0) {
					Minecraft.getMinecraft().addScheduledTask(new Runnable() {
						@Override
						public void run() {
							for (int i = 0; i < data.length; i++) {
								if (data[i] != null) {
									tracker.onBlockChangePacket(data[i].getPos(), data[i].getBlockState());
								}
							}
						}
					});
				}
			}
			super.channelRead(ctx, msg);
		}
	}

	// --- Unified Clean v1.0 /mq, /mcqueen & /c Command Suite ---

	private class MqNeuCommand extends CommandBase {

		@Override
		public String getCommandName() { return "mq"; }

		@Override
		public List<String> getCommandAliases() { return Arrays.asList("mcqueen"); }

		@Override
		public String getCommandUsage(ICommandSender sender) {
			return "/mq [wp|nav|gr|hud|ai|ask|chat|quiet|path|r|ticks|goal|rng|ping|glint|autohide|fps|farm|powder|inv|cust|ench|slotlock|sync|help]";
		}

		@Override
		public int getRequiredPermissionLevel() { return 0; }

		@Override
		public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			if (args.length == 0) {
				neu.openGui = SettingsCommand.INSTANCE.createConfigScreen("");
				return;
			}

			String sub = args[0].toLowerCase(Locale.US);
			McQueenHollowsConfig hc = neu.config.mcqueenHollows;
			McQueenNavigationConfig nav = (hc != null) ? hc.navigation : null;
			McQueenHudConfig hud = neu.config.mcqueenHud;
			McQueenQolConfig qc = neu.config.mcqueenQol;

			if (sub.equals("ai") || sub.equals("todo") || sub.equals("companion")) {
				if (args.length >= 2 && (args[1].equalsIgnoreCase("name") || args[1].equalsIgnoreCase("rename"))) {
					assistant.setAiName(joinArgs(args, 2));
				} else if (args.length >= 2 && args[1].equalsIgnoreCase("suggest")) {
					assistant.sendSuggestionToChat(true);
				} else if (args.length >= 2 && args[1].equalsIgnoreCase("reset")) {
					assistant.resetCurrentProfileSnapshot();
				} else {
					neu.openGui = new McQueenAssistantGui();
				}
			} else if (sub.equals("name") || sub.equals("rename")) {
				assistant.setAiName(joinArgs(args, 1));
			} else if (sub.equals("ask") || sub.equals("talk")) {
				String q = joinArgs(args, 1);
				assistant.askQuestion(q, false);
			} else if (sub.equals("chat")) {
				if (args.length >= 2) {
					String mode = args[1].toLowerCase(Locale.US);
					if (mode.equals("on") || mode.equals("true")) assistant.setDirectChatMode(true);
					else if (mode.equals("off") || mode.equals("false")) assistant.setDirectChatMode(false);
					else assistant.toggleDirectChatMode();
				} else {
					assistant.toggleDirectChatMode();
				}
			} else if (sub.equals("quiet") || sub.equals("focus") || sub.equals("mute")) {
				if (args.length >= 2 && (args[1].equalsIgnoreCase("off") || args[1].equals("0"))) {
					assistant.setQuietMinutes(0);
				} else if (args.length >= 2) {
					int mins = 30;
					try { mins = Integer.parseInt(args[1].replaceAll("[^0-9]", "")); } catch (NumberFormatException ignored) {}
					assistant.setQuietMinutes(mins > 0 ? mins : 30);
				} else {
					assistant.toggleQuietMode();
				}
			} else if (sub.equals("bugdump") || sub.equals("bug")) {
				assistant.dumpBugReport(joinArgs(args, 1), true);
			} else if (sub.equals("ticks") || sub.equals("ms") || sub.equals("speed")) {
				extras.printMiningTickTableToChat();
			} else if (sub.equals("rng") || sub.equals("drops")) {
				if (args.length >= 2 && args[1].equalsIgnoreCase("clear")) {
					extras.clearRngJournal();
				} else {
					neu.openGui = new McQueenRngGui();
				}
			} else if (sub.equals("goal") || sub.equals("craft")) {
				handleGoalCmd(args);
			} else if (sub.equals("ping") || sub.equals("pings") || sub.equals("keyword")) {
				handlePingCmd(args);
			} else if (sub.equals("gr") || sub.equals("gemstoneroute") || sub.equals("groute")) {
				String[] subArgs = (args.length > 1) ? Arrays.copyOfRange(args, 1, args.length) : new String[0];
				McQueenGemstoneRoute.getInstance().handleCommandArgs(subArgs);
			} else if (sub.equals("wp") || sub.equals("nav") || sub.equals("waypoint") || sub.equals("waypoints")) {
				handleWaypointSubArgs(args.length > 1 ? Arrays.copyOfRange(args, 1, args.length) : new String[0]);
			} else if (sub.equals("hud") || sub.equals("huds") || sub.equals("move")) {
				neu.openGui = new McQueenHudEditorGui();
			} else if (sub.equals("preset") || sub.equals("presets")) {
				if (hud != null) {
					String p = (args.length >= 2) ? args[1].toLowerCase(Locale.US) : "";
					if (p.equals("mining") || p.equals("ch") || p.equals("hollows")) hud.applyMiningPreset(true);
					else if (p.equals("garden") || p.equals("farm") || p.equals("farming")) hud.applyGardenPreset(true);
					else if (p.equals("minimal") || p.equals("clean") || p.equals("min")) hud.applyMinimalPreset(true);
					else McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Usage: /mq preset [mining | garden | minimal]");
				}
			} else if (sub.equals("path") || sub.equals("pf") || sub.equals("pathfinder")) {
				handlePathCmd(args);
			} else if (sub.equals("glint")) {
				if (qc != null) {
					qc.globalGlintEnabled = !qc.globalGlintEnabled;
					neu.saveConfig();
					McQueenCrystalTracker.sendChat("Global Enchantment Glint: "
						+ (qc.globalGlintEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				}
			} else if (sub.equals("autohide") || sub.equals("hide")) {
				hc.autoHideFinished = !hc.autoHideFinished;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Auto-Hide Finished Crystal Beacons: "
					+ (hc.autoHideFinished ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("inv") || sub.equals("buttons") || sub.equals("edit")) {
				neu.openGui = new GuiInvButtonEditor();
			} else if (sub.equals("cust") || sub.equals("customize")) {
				Minecraft mc = Minecraft.getMinecraft();
				ItemStack held = (mc.thePlayer != null) ? mc.thePlayer.getHeldItem() : null;
				if (held == null) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Hold any item first to customize it.");
					return;
				}
				String key = ItemCustomizeManager.getCustomizeKeyForItem(held);
				if (key == null) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "Cannot customize this item.");
					return;
				}
				neu.openGui = new GuiItemCustomize(held, key);
			} else if (sub.equals("enchants") || sub.equals("ench")) {
				neu.openGui = new GuiEnchantColour();
			} else if (sub.equals("slotlock") || sub.equals("slock") || sub.equals("sl")) {
				handleSlotLockArgs(args.length > 1 ? Arrays.copyOfRange(args, 1, args.length) : new String[0]);
			} else if (sub.equals("fps") || sub.equals("saver")) {
				garden.toggleBatterySaver();
			} else if (sub.equals("farm")) {
				if (args.length >= 2 && args[1].equalsIgnoreCase("reset")) {
					garden.resetFarmingSession();
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "Farming Session: "
						+ EnumChatFormatting.WHITE + garden.getCropsBroken() + " blocks"
						+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.YELLOW + String.format(Locale.US, "%.1f blk/s", garden.getCropsPerSecond()));
				}
			} else if (sub.equals("powder")) {
				if (args.length >= 2 && args[1].equalsIgnoreCase("reset")) {
					garden.resetPowderSession();
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Powder Session: "
						+ EnumChatFormatting.GOLD + garden.getPowderChestsOpened() + " chests"
						+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.DARK_GREEN + garden.getTotalMithrilPowder() + " Mithril"
						+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.LIGHT_PURPLE + garden.getTotalGemstonePowder() + " Gemstone");
				}
			} else if (sub.equals("g")) {
				sendWarp("/warp garden");
			} else if (sub.equals("ch")) {
				sendWarp("/warp hollows");
			} else if (sub.equals("hub")) {
				sendWarp("/warp hub");
			} else if (sub.equals("is") || sub.equals("home")) {
				sendWarp("/warp home");
			} else if (sub.equals("bz")) {
				sendWarp("/bz");
			} else if (sub.equals("ah")) {
				sendWarp("/ah");
			} else if (sub.equals("ec")) {
				sendWarp("/ec");
			} else if (sub.equals("sync")) {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Syncing classic 1.8.9 (pre-paper) NotEnoughUpdates-REPO...");
				neu.manager.userFacingRepositoryReload().thenAccept(strings ->
					NotificationHandler.displayNotification(strings, true, true));
			} else if (sub.equals("b") || sub.equals("toggle") || sub.equals("beacons")) {
				hc.beaconsEnabled = !hc.beaconsEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Crystal Hollows Beacons: " + (hc.beaconsEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("c") || sub.equals("clear")) {
				tracker.resetCurrentLobby(true);
				pathfinder.stopPath(false);
			} else if (sub.equals("n") || sub.equals("nucleus")) {
				hc.nucleusEnabled = !hc.nucleusEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Nucleus Beacon: " + (hc.nucleusEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("coords") || sub.equals("xyz")) {
				if (nav != null) {
					nav.showCoords = !nav.showCoords;
					neu.saveConfig();
					McQueenCrystalTracker.sendChat("Show Waypoint Coordinates: " + (nav.showCoords ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				}
			} else if (sub.equals("a") || sub.equals("add")) {
				String name = joinArgs(args, 1);
				tracker.addManualWaypoint(name.isEmpty() ? "Saved Spot" : name);
			} else if (sub.equals("s") || sub.equals("share")) {
				tracker.shareToChat(joinArgs(args, 1));
			} else if (sub.equals("t") || sub.equals("test")) {
				tracker.spawnTestBeacon();
			} else if (sub.equals("d") || sub.equals("debug")) {
				hc.debugMode = !hc.debugMode;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Debug Mode: " + (hc.debugMode ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF")
					+ EnumChatFormatting.GRAY + " (Day=" + tracker.getLobbyDay()
					+ " TPS=" + String.format(Locale.US, "%.1f", tracker.getEstimatedTps())
					+ " totalTicks=" + tracker.getRawServerTotalTime() + ")");
			} else if (sub.equals("r") || sub.equals("route") || sub.equals("routes")) {
				handleRouteCmd(args);
			} else {
				showHelp();
			}
		}

		private void handlePathCmd(String[] args) {
			if (args.length < 2) {
				pathfinder.toggleMain();
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("off") || act.equals("clear") || act.equals("stop")) {
				pathfinder.stopPath(true);
			} else if (act.equals("cn") || act.equals("nucleus") || act.equals("gate")) {
				pathfinder.startNucleusPath(true);
			} else if (act.equals("recalc")) {
				pathfinder.forceRecalculate();
				McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Recalculating open-cave path...");
			} else if (act.equals("other") || act.equals("others") || act.equals("all")) {
				pathfinder.toggleAllowOtherTargets();
			} else if (act.equals("next")) {
				pathfinder.cycleTarget();
			} else {
				pathfinder.targetBeaconByName(joinArgs(args, 1));
			}
		}

		private void handleGoalCmd(String[] args) {
			if (args.length < 2) {
				McQueenExtrasUtil.CraftGoal g = extras.getActiveGoal();
				if (g == null) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No active goal. Presets: /mq goal preset <divan|x655|gauntlet|juju|term> | Custom: /mq goal set <Name> | <Item>:<Qty>");
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "Active Goal: " + EnumChatFormatting.AQUA + g.title + EnumChatFormatting.GRAY + " (/mq goal clear to remove)");
				}
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("clear") || act.equals("off")) {
				extras.clearGoal();
			} else if (act.equals("preset") && args.length >= 3) {
				extras.setGoalPreset(args[2]);
			} else if (act.equals("set")) {
				extras.setCustomGoal(joinArgs(args, 2));
			} else {
				extras.setGoalPreset(act);
			}
		}

		private void handlePingCmd(String[] args) {
			if (args.length < 2) {
				extras.listPingKeywords();
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("add") && args.length >= 3) {
				extras.addPingKeyword(joinArgs(args, 2));
			} else if ((act.equals("del") || act.equals("remove")) && args.length >= 3) {
				extras.removePingKeyword(joinArgs(args, 2));
			} else {
				extras.listPingKeywords();
			}
		}

		private void sendWarp(String cmd) {
			Minecraft mc = Minecraft.getMinecraft();
			if (mc.thePlayer != null) {
				mc.thePlayer.sendChatMessage(cmd);
			}
		}

		private void handleRouteCmd(String[] args) {
			McQueenRoutesConfig rc = (neu.config.mcqueenHollows != null) ? neu.config.mcqueenHollows.manualRoutes : null;
			if (args.length < 2) {
				neu.openGui = new McQueenRouteBrowserGui();
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("gui") || act.equals("menu") || act.equals("ui")) {
				neu.openGui = new McQueenRouteBrowserGui();
			} else if (act.equals("toggle")) {
				rc.routesRenderEnabled = !rc.routesRenderEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Route Display: " + (rc.routesRenderEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (act.equals("start") || act.equals("rec")) {
				McQueenRoutes.RouteScope forced = null;
				int nameStart = 2;
				if (args.length >= 3) {
					String maybe = args[2].toLowerCase(Locale.US);
					if (maybe.equals("ch") || maybe.equals("hollows")) { forced = McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS; nameStart = 3; }
					else if (maybe.equals("sb") || maybe.equals("skyblock")) { forced = McQueenRoutes.RouteScope.SKYBLOCK; nameStart = 3; }
					else if (maybe.equals("g") || maybe.equals("garden") || maybe.equals("gdn")) { forced = McQueenRoutes.RouteScope.GARDEN; nameStart = 3; }
				}
				routes.startRecording(joinArgs(args, nameStart), forced);
			} else if (act.equals("stop") || act.equals("save")) routes.stopRecording(true);
			else if (act.equals("cancel") || act.equals("discard")) routes.stopRecording(false);
			else if (act.equals("pause") || act.equals("resume")) routes.togglePauseRecording();
			else if (act.equals("mark") || act.equals("add")) routes.markStopPoint();
			else if (act.equals("export") || act.equals("share")) routes.exportActiveRouteToClipboard();
			else if (act.equals("import")) {
				String pasted = joinArgs(args, 2);
				if (pasted.isEmpty()) routes.importRouteFromClipboard();
				else routes.importRouteFromString(pasted);
			} else if (act.equals("cycle")) routes.cycleSavedRoute();
			else if (act.equals("load")) {
				String q = joinArgs(args, 2);
				if (!routes.loadRouteByName(q)) McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No route matched '" + q + "'. Use /mq r gui");
			} else if (act.equals("del") || act.equals("delete")) {
				String q = joinArgs(args, 2);
				if (!routes.deleteRouteByName(q)) McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No route matched '" + q + "'.");
			} else if (act.equals("unload") || act.equals("off")) routes.unloadRoute();
			else if (act.equals("next") || act.equals("n")) routes.advanceActiveNode();
			else if (act.equals("rev") || act.equals("reverse")) routes.toggleActiveReversed();
			else if (act.equals("list")) routes.printRouteListToChat();
			else {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Usage: /mq r [gui | start [ch|sb|garden] <name> | stop | cancel | pause | mark | export | import | load <name> | cycle | del <name> | unload | rev | list]");
			}
		}

		private void showHelp() {
			printHelpToChat();
		}

		private String joinArgs(String[] args, int start) {
			if (args.length <= start) return "";
			StringBuilder sb = new StringBuilder();
			for (int i = start; i < args.length; i++) {
				if (i > start) sb.append(" ");
				sb.append(args[i]);
			}
			return sb.toString().trim();
		}
	}

	private class McQueenChatCommand extends CommandBase {
		@Override
		public String getCommandName() { return "c"; }

		@Override
		public List<String> getCommandAliases() { return Arrays.asList("talk"); }

		@Override
		public String getCommandUsage(ICommandSender sender) { return "/c <message>"; }

		@Override
		public int getRequiredPermissionLevel() { return 0; }

		@Override
		public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			if (args.length == 0) {
				assistant.toggleDirectChatMode();
				return;
			}
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < args.length; i++) {
				if (i > 0) sb.append(" ");
				sb.append(args[i]);
			}
			String msg = sb.toString().trim();
			if (!msg.isEmpty()) {
				assistant.echoPlayerChat(msg);
				assistant.askQuestion(msg, false);
			}
		}
	}

	private void handleWaypointSubArgs(String[] args) {
		if (args != null && args.length >= 1) {
			String act = args[0].toLowerCase(Locale.US);
			if (act.equals("l") || act.equals("list") || act.equals("gui") || act.equals("settings")) {
				neu.openGui = new McQueenWaypointListGui();
			} else if (act.equals("reset") || act.equals("clear")) {
				tracker.resetCurrentLobby(true);
			} else if (act.equals("pause")) {
				tracker.toggleNavigationPaused();
			} else if (act.equals("stop") || act.equals("off")) {
				tracker.stopNavigation(true);
			} else if (act.equals("nucleus") || act.equals("cn")) {
				tracker.setManualTargetWaypoint(new McQueenCrystalTracker.Waypoint("Crystal Nucleus", 513.0, 106.0, 513.0, false), true);
			} else {
				neu.openGui = new McQueenWaypointWheelGui();
			}
		} else {
			neu.openGui = new McQueenWaypointWheelGui();
		}
	}

	private void handleSlotLockArgs(String[] args) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		if (args != null && args.length >= 1) {
			String act = args[0].toLowerCase(Locale.US);
			if (act.equals("on") || act.equals("enable")) {
				neu.config.slotLocking.enableSlotLocking = true;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Slot Locking: " + EnumChatFormatting.GREEN + "ON");
				return;
			} else if (act.equals("off") || act.equals("disable")) {
				neu.config.slotLocking.enableSlotLocking = false;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Slot Locking: " + EnumChatFormatting.RED + "OFF");
				return;
			} else if (act.equals("list") || act.equals("l")) {
				List<Integer> locked = SlotLocking.getInstance().getLockedSlotIndices();
				if (locked.isEmpty()) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "No locked slots on this profile. Use /sl (held slot) or /sl <1-9>.");
				} else {
					StringBuilder sb = new StringBuilder();
					for (int i = 0; i < locked.size(); i++) {
						if (i > 0) sb.append(", ");
						int idx = locked.get(i);
						if (idx < 9) sb.append("Hotbar #").append(idx + 1);
						else if (idx < 36) sb.append("Inv #").append(idx + 1);
						else if (idx == 39) sb.append("Helmet");
						else if (idx == 38) sb.append("Chestplate");
						else if (idx == 37) sb.append("Leggings");
						else sb.append("Boots");
					}
					McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Locked Slots (" + locked.size() + "): " + EnumChatFormatting.WHITE + sb.toString());
				}
				return;
			} else if (act.equals("clear") || act.equals("reset")) {
				SlotLocking.getInstance().resetSlotLocking();
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Cleared all locked slots on this profile.");
				return;
			} else if (act.equals("key") || act.equals("keybind")) {
				String kName = KeybindHelper.getKeyName(neu.config.slotLocking.slotLockKey);
				McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Slot Lock Key: " + EnumChatFormatting.WHITE + kName
					+ EnumChatFormatting.GRAY + " (Change in /mq -> Slot Locking, or use /sl <1-9>)");
				return;
			} else {
				int targetIdx = -1;
				if (act.equals("helmet") || act.equals("helm")) targetIdx = 39;
				else if (act.equals("chestplate") || act.equals("chest")) targetIdx = 38;
				else if (act.equals("leggings") || act.equals("legs")) targetIdx = 37;
				else if (act.equals("boots") || act.equals("boot")) targetIdx = 36;
				else {
					try {
						int parsed = Integer.parseInt(act);
						if (parsed >= 1 && parsed <= 36) targetIdx = parsed - 1;
					} catch (NumberFormatException ignored) {}
				}
				if (targetIdx == 8) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Slot #9 (SkyBlock Menu) cannot be locked.");
					return;
				}
				if (targetIdx >= 0 && targetIdx <= 39) {
					boolean nowLocked = SlotLocking.getInstance().toggleLockAndGetState(targetIdx);
					neu.saveConfig();
					String label = (targetIdx < 9) ? ("Hotbar #" + (targetIdx + 1))
						: ((targetIdx < 36) ? ("Inventory #" + (targetIdx + 1)) : ("Armor (" + act + ")"));
					McQueenCrystalTracker.sendChat((nowLocked ? EnumChatFormatting.GREEN + "Locked " : EnumChatFormatting.YELLOW + "Unlocked ")
						+ EnumChatFormatting.WHITE + label);
					return;
				}
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Usage: /sl [1-9 | 1-36 | helmet | chest | legs | boots | list | clear | on | off | key]");
				return;
			}
		}
		int heldSlot = mc.thePlayer.inventory.currentItem;
		if (heldSlot == 8) {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Slot #9 (SkyBlock Menu) cannot be locked.");
			return;
		}
		boolean nowLocked = SlotLocking.getInstance().toggleLockAndGetState(heldSlot);
		neu.saveConfig();
		McQueenCrystalTracker.sendChat((nowLocked ? EnumChatFormatting.GREEN + "Locked " : EnumChatFormatting.YELLOW + "Unlocked ")
			+ EnumChatFormatting.WHITE + "Hotbar Slot #" + (heldSlot + 1));
	}

	private class McQueenWpCommand extends CommandBase {
		@Override
		public String getCommandName() { return "wp"; }

		@Override
		public List<String> getCommandAliases() { return Arrays.asList("wps"); }

		@Override
		public String getCommandUsage(ICommandSender sender) { return "/wp [l|list|cn|pause|stop|reset]"; }

		@Override
		public int getRequiredPermissionLevel() { return 0; }

		@Override
		public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			handleWaypointSubArgs(args);
		}
	}

	private class McQueenSlotLockCommand extends CommandBase {
		@Override
		public String getCommandName() { return "sl"; }

		@Override
		public List<String> getCommandAliases() { return Arrays.asList("slock"); }

		@Override
		public String getCommandUsage(ICommandSender sender) { return "/sl [1-9|1-36|helmet|chest|legs|boots|list|clear|on|off|key]"; }

		@Override
		public int getRequiredPermissionLevel() { return 0; }

		@Override
		public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }

		@Override
		public void processCommand(ICommandSender sender, String[] args) {
			handleSlotLockArgs(args);
		}
	}
}
