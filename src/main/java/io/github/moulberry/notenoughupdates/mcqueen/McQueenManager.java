package io.github.moulberry.notenoughupdates.mcqueen;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.commands.help.SettingsCommand;
import io.github.moulberry.notenoughupdates.miscfeatures.SlotLocking;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import io.github.moulberry.notenoughupdates.util.NotificationHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S05PacketSpawnPosition;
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
	private static final String PIPELINE_HANDLER_NAME = "mcqueen_neu_spawn_handler";

	private NotEnoughUpdates neu;
	private McQueenCrystalTracker tracker;
	private McQueenRoutes routes;
	private McQueenRenderer renderer;
	private boolean initialized = false;

	public static McQueenManager getInstance() {
		return INSTANCE;
	}

	public McQueenCrystalTracker getTracker() {
		return tracker;
	}

	public McQueenRoutes getRoutes() {
		return routes;
	}

	public void init(NotEnoughUpdates neu) {
		if (initialized) return;
		this.initialized = true;
		this.neu = neu;

		this.tracker = new McQueenCrystalTracker();
		this.routes = new McQueenRoutes(tracker, neu.getNeuDir());
		this.renderer = new McQueenRenderer(tracker, routes);

		MinecraftForge.EVENT_BUS.register(this);
		MinecraftForge.EVENT_BUS.register(tracker);
		MinecraftForge.EVENT_BUS.register(renderer);

		ClientCommandHandler.instance.registerCommand(new MqNeuCommand());
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.theWorld == null || mc.thePlayer == null) return;

		ensurePacketHandler(mc);
		tracker.onClientTick(mc);
		routes.onClientTick(mc);
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event) {
		if (event.world != null && event.world.isRemote) {
			tracker.onWorldUnload();
			routes.onWorldUnload();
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
				pipeline.addBefore("packet_handler", PIPELINE_HANDLER_NAME, new SpawnPacketHandler(tracker));
			}
		} catch (Throwable ignored) {}
	}

	private static class SpawnPacketHandler extends ChannelInboundHandlerAdapter {
		private final McQueenCrystalTracker tracker;

		SpawnPacketHandler(McQueenCrystalTracker tracker) {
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
			}
			super.channelRead(ctx, msg);
		}
	}

	// --- Unified /mq & /mcqueen Command Suite ---

	private class MqNeuCommand extends CommandBase {

		@Override
		public String getCommandName() { return "mq"; }

		@Override
		public List<String> getCommandAliases() { return Arrays.asList("mcqueen"); }

		@Override
		public String getCommandUsage(ICommandSender sender) {
			return "/mq [inv|cust|ec|lock|sync|b|c|n|coords|a|s|r|t|d|help]";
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

			if (sub.equals("inv") || sub.equals("buttons") || sub.equals("edit")) {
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
			} else if (sub.equals("ec") || sub.equals("enchants")) {
				neu.openGui = new GuiEnchantColour();
			} else if (sub.equals("lock")) {
				Minecraft mc = Minecraft.getMinecraft();
				if (mc.thePlayer != null) {
					int slot = mc.thePlayer.inventory.currentItem;
					if (slot == 8) {
						McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Slot #9 (SkyBlock Menu) cannot be locked.");
					} else {
						neu.config.slotLocking.enableSlotLocking = true;
						SlotLocking.getInstance().toggleLock(slot);
						McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Toggled NEU Slot Lock on hotbar slot #" + (slot + 1));
					}
				}
			} else if (sub.equals("sync")) {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "Refreshing NotEnoughUpdates-REPO item & recipe database...");
				neu.manager.userFacingRepositoryReload().thenAccept(strings ->
					NotificationHandler.displayNotification(strings, true, true));
			} else if (sub.equals("b") || sub.equals("toggle")) {
				hc.enabled = !hc.enabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("McQueen Utilities: " + (hc.enabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("c") || sub.equals("clear")) {
				tracker.clearAll(true);
			} else if (sub.equals("n") || sub.equals("nucleus")) {
				hc.nucleusEnabled = !hc.nucleusEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Nucleus Beacon: " + (hc.nucleusEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("coords") || sub.equals("xyz")) {
				hc.showCoords = !hc.showCoords;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Show Coords: " + (hc.showCoords ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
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
				McQueenCrystalTracker.sendChat("Debug Mode: " + (hc.debugMode ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
			} else if (sub.equals("r") || sub.equals("route")) {
				handleRouteCmd(args);
			} else {
				showHelp();
			}
		}

		private void handleRouteCmd(String[] args) {
			McQueenRoutesConfig rc = neu.config.mcqueenRoutes;
			if (args.length < 2) {
				rc.routesRenderEnabled = !rc.routesRenderEnabled;
				neu.saveConfig();
				McQueenCrystalTracker.sendChat("Route Display: " + (rc.routesRenderEnabled ? EnumChatFormatting.GREEN + "ON" : EnumChatFormatting.RED + "OFF"));
				return;
			}
			String act = args[1].toLowerCase(Locale.US);
			if (act.equals("start") || act.equals("rec")) {
				McQueenRoutes.RouteScope forced = null;
				int nameStart = 2;
				if (args.length >= 3) {
					String maybe = args[2].toLowerCase(Locale.US);
					if (maybe.equals("ch") || maybe.equals("hollows")) { forced = McQueenRoutes.RouteScope.CRYSTAL_HOLLOWS; nameStart = 3; }
					else if (maybe.equals("sb") || maybe.equals("skyblock")) { forced = McQueenRoutes.RouteScope.SKYBLOCK; nameStart = 3; }
				}
				routes.startRecording(joinArgs(args, nameStart), forced);
			} else if (act.equals("stop") || act.equals("save")) routes.stopRecording(true);
			else if (act.equals("cancel") || act.equals("discard")) routes.stopRecording(false);
			else if (act.equals("pause") || act.equals("resume")) routes.togglePauseRecording();
			else if (act.equals("mark") || act.equals("add")) routes.markStopPoint();
			else if (act.equals("cycle")) routes.cycleSavedRoute();
			else if (act.equals("load")) {
				String q = joinArgs(args, 2);
				if (!routes.loadRouteByName(q)) McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No route matched '" + q + "'. Use /mq r list");
			} else if (act.equals("del") || act.equals("delete")) {
				String q = joinArgs(args, 2);
				if (!routes.deleteRouteByName(q)) McQueenCrystalTracker.sendChat(EnumChatFormatting.RED + "No route matched '" + q + "'.");
			} else if (act.equals("unload") || act.equals("off")) routes.unloadRoute();
			else if (act.equals("next") || act.equals("n")) routes.advanceActiveNode();
			else if (act.equals("rev") || act.equals("reverse")) routes.toggleActiveReversed();
			else if (act.equals("list")) routes.printRouteListToChat();
			else {
				McQueenCrystalTracker.sendChat(EnumChatFormatting.YELLOW + "Usage: /mq r [start [ch|sb] <name> | stop | cancel | pause | mark | load <name> | cycle | del <name> | unload | next | rev | list]");
			}
		}

		private void showHelp() {
			McQueenCrystalTracker.sendChat(EnumChatFormatting.GOLD + "--- McQueen's mod [Fakepixel] (NEU Lite) ---");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq" + EnumChatFormatting.GRAY + " - Open clean 9-tab MoulConfig panel");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq inv | /mq cust | /mq ec" + EnumChatFormatting.GRAY + " - NEU Buttons / Full Item Customizer / Enchant Colors");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq lock | /mq sync" + EnumChatFormatting.GRAY + " - Lock held slot / Sync NEU Recipe Repo");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq r start [ch|sb] <name>" + EnumChatFormatting.GRAY + " - Auto-record CH Lobby or SkyBlock Permanent route");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq r stop / mark / load <name> / list" + EnumChatFormatting.GRAY + " - Manage routes");
			McQueenCrystalTracker.sendChat(EnumChatFormatting.AQUA + "/mq b | c | n | coords | a <name> | s" + EnumChatFormatting.GRAY + " - Beacons & Share Coords");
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
}
