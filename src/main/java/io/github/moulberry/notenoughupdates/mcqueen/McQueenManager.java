package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.commands.help.SettingsCommand;
import io.github.moulberry.notenoughupdates.core.config.KeybindHelper;
import io.github.moulberry.notenoughupdates.miscfeatures.SlotLocking;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenBeaconStyleConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenTracerConfig;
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
	private McQueenGardenUtil garden;
	private McQueenQolUtil qol;
	private McQueenExtrasUtil extras;
	private McQueenAssistant assistant;
	private McQueenRenderer renderer;
	private boolean initialized = false;
	private KeyBinding keyWaypointWheel;

	public static McQueenManager getInstance() { return INSTANCE; }
	public McQueenCrystalTracker getTracker() { return tracker; }
	public McQueenGardenUtil getGarden() { return garden; }
	public McQueenQolUtil getQol() { return qol; }
	public McQueenExtrasUtil getExtras() { return extras; }
	public McQueenAssistant getAssistant() { return assistant; }

	public void printHelpToChat() {
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "=== McQueen's mod [Fakepixel] v1.2.5 Commands ===");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "[Waypoints & Tracer] " + EnumChatFormatting.WHITE
			+ "/wp [l|cn|pause|stop|reset|shareall [party]|tracer] (or V key), /mq a <name>, /mq s [label], /mq b (beacons), /mq autohide");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GREEN + "[Gemstone Routes] " + EnumChatFormatting.WHITE
			+ "/gr (Wheel), /gr l (List), /gr paste <name>, /gr load <name>, /gr setup|add|undo|next|prev|nearest|export|off");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "[Mining, Goals & HUD] " + EnumChatFormatting.WHITE
			+ "/mq hud, /mq preset [mining|minimal], /mq ticks, /mq goal [<item>|next|clear|clearall], /mq powder [reset], /mq profit [reset], /mq rng [clear]");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "[AI Companion] " + EnumChatFormatting.WHITE
			+ "/c <msg>, @" + (assistant != null ? assistant.getAiName() : "Aria") + " <msg>, /mq ai, /mq ask <q|hotm|minions|dupes|find|price>, /mq chat, /mq quiet");
		McQueenCrystalTracker.sendChat(EnumChatFormatting.GRAY + "[Slot Lock, Visuals & Warps] " + EnumChatFormatting.WHITE
			+ "/mq (Settings), /sl [1-36|list|clear|key], /mq ping, /mq glint, /mq fps, /mq cust, /mq ench, /mq inv, /mq ch|hub|is|bz|ah|ec");
	}

	public void init(NotEnoughUpdates neu) {
		if (initialized) return;
		this.initialized = true;
		this.neu = neu;

		this.tracker = new McQueenCrystalTracker(neu.getNeuDir());
		this.pathfinder = new McQueenPathfinder(tracker);
		this.garden = new McQueenGardenUtil();
		this.qol = new McQueenQolUtil();
		this.extras = new McQueenExtrasUtil(neu.getNeuDir());
		this.assistant = new McQueenAssistant(neu.getNeuDir());
		this.renderer = new McQueenRenderer(tracker, pathfinder, garden, qol, extras);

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
			this.keyWaypointWheel = new KeyBinding("Waypoint Quick-Nav Wheel", Keyboard.KEY_V, "McQueen's Mod v1.2.5");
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
			tracker.onWorldUnload();
			pathfinder.onWorldUnload();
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
			return "/mq [wp|gr|hud|ai|ask|chat|quiet|ticks|goal|rng|ping|glint|autohide|fps|powder|profit|inv|cust|ench|sl|sync|help]";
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
			McQueenNavigationConfig nav = neu.config.mcqueenWaypoints;
			McQueenBeaconStyleConfig bs = (nav != null) ? nav.beacons : null;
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
					else if (p.equals("minimal") || p.equals("clean") || p.equals("min")) hud.applyMinimalPreset(true);
					else McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Usage: /mq preset [mining | minimal]");
				}
			} else if (sub.equals("glint")) {
				if (qc != null) {
					qc.globalGlintEnabled = !qc.globalGlintEnabled;
					neu.saveConfig();
					McQueenCrystalTracker.sendChat("Global Enchantment Glint: "
						+ (qc.globalGlintEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				}
			} else if (sub.equals("autohide") || sub.equals("hide")) {
				if (bs != null) {
					bs.autoHideFinished = !bs.autoHideFinished;
					neu.saveConfig();
					McQueenCrystalTracker.sendChat("Hide Collected Crystal Beacons: "
						+ (bs.autoHideFinished ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				}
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
			} else if (sub.equals("profit") || sub.equals("gemprofit")) {
				if (args.length >= 2 && args[1].equalsIgnoreCase("reset")) {
					garden.resetGemstoneProfitSession();
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.LIGHT_PURPLE + "Gemstone Profit: "
						+ EnumChatFormatting.WHITE + garden.getPristineProcs() + " pristine"
						+ EnumChatFormatting.GRAY + " | " + EnumChatFormatting.GOLD + McQueenEconomyTracker.formatCoins(garden.getGemstoneCoinsPerHour()) + "/h");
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
				bs.beaconsEnabled = !bs.beaconsEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Crystal Hollows Beacons: " + (bs.beaconsEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("c") || sub.equals("clear")) {
				tracker.resetCurrentLobby(true);
			} else if (sub.equals("n") || sub.equals("nucleus")) {
				bs.nucleusEnabled = !bs.nucleusEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Nucleus Beacon: " + (bs.nucleusEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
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

			} else {
				showHelp();
			}
		}

		private void handleGoalCmd(String[] args) {
			if (args.length < 2) {
				McQueenExtrasUtil.CraftGoal g = extras.getActiveGoal();
				if (g == null) {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "No active goal. Tap [Pin Goal] in any Recipe, or run /mq goal <Item Name>!");
				} else {
					McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "Active Goal (" + (extras.getActiveGoalIndex() + 1) + "/" + extras.getGoalQueueSize() + "): "
						+ EnumChatFormatting.AQUA + g.title + EnumChatFormatting.GRAY + " (/mq goal next | clear | clearall)");
				}
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("clear") || act.equals("off")) {
				extras.clearGoal();
			} else if (act.equals("clearall") || act.equals("reset")) {
				extras.clearAllGoals();
			} else if (act.equals("next") || act.equals("cycle")) {
				extras.cycleNextGoal();
			} else if (act.equals("preset") && args.length >= 3) {
				extras.setGoalPreset(joinArgs(args, 2));
			} else if (act.equals("set")) {
				extras.setCustomGoal(joinArgs(args, 2));
			} else {
				extras.setGoalPreset(joinArgs(args, 1));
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
			} else if (act.equals("shareall") || act.equals("sa")) {
				boolean party = args.length >= 2 && (args[1].equalsIgnoreCase("party") || args[1].equalsIgnoreCase("p") || args[1].equalsIgnoreCase("pc"));
				tracker.shareAllWaypoints(party);
			} else if (act.equals("tracer") || act.equals("tracers")) {
				McQueenTracerConfig tr = (neu.config.mcqueenWaypoints != null) ? neu.config.mcqueenWaypoints.tracer : null;
				if (tr != null) {
					if (args.length >= 2 && (args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("true"))) tr.allTracersEnabled = true;
					else if (args.length >= 2 && (args[1].equalsIgnoreCase("off") || args[1].equalsIgnoreCase("false"))) tr.allTracersEnabled = false;
					else tr.allTracersEnabled = !tr.allTracersEnabled;
					neu.saveConfig();
					McQueenCrystalTracker.sendChat("All Tracers (Master): " + (tr.allTracersEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				}
			} else if (act.equals("navto") && args.length >= 5) {
				try {
					String lbl = args[1];
					double x = Double.parseDouble(args[2]);
					double y = Double.parseDouble(args[3]);
					double z = Double.parseDouble(args[4]);
					tracker.setCustomTargetWaypoint(lbl, x, y, z);
				} catch (NumberFormatException ignored) {}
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
