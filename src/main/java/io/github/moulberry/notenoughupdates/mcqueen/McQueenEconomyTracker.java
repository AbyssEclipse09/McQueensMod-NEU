package io.github.moulberry.notenoughupdates.mcqueen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dedicated Fakepixel Live Economy, NBT Gear Inspector & AH Buy-vs-Craft Engine (v1.0).
 * - 100% passive, zero extra packets, ~0 FPS overhead.
 * - Learns & auto-updates Fakepixel NPC, Bazaar (BZ), and Auction House (AH) prices with timestamps.
 * - Reads raw server NBT (completely ignores Item Customizer renames) + 1.8.9 glass pane detection.
 * - Evaluates inspected AH listings: Base/Craft vs Clean LBIN + Recomb + HPB/FPB + Art of War +
 *   Dungeon/Master Stars + Essence Stars + Wither Scrolls + Ultimate/T6-T7 Enchants + Applied Gemstones +
 *   Reforge Stones + Pet AH Listings (level, rarity, candy, held pet item).
 */
public class McQueenEconomyTracker {

	public static class PriceEntry {
		public String id = "";
		public String name = "";
		public double npcBuy = 0.0;
		public long npcBuyTimeMs = 0L;
		public double npcSell = 0.0;
		public long npcSellTimeMs = 0L;
		public double bzBuy = 0.0;
		public double bzSell = 0.0;
		public long bzTimeMs = 0L;
		public double ahLbin = 0.0;
		public double ahLastSale = 0.0;
		public long ahTimeMs = 0L;
	}

	public static class InspectedAuction {
		public String signature = "";
		public String itemId = "";
		public String itemName = "";
		public double listedPrice = 0.0;
		public boolean isBin = true;
		public int recombCount = 0;
		public int hpbCount = 0;
		public int fpbCount = 0;
		public int stars = 0;
		public int masterStars = 0;
		public int artOfWar = 0;
		public int petLevel = 0;
		public int petCandy = 0;
		public String petHeldItem = "";
		public String reforge = "";
		public final List<String> scrolls = new ArrayList<String>();
		public final List<String> gemstones = new ArrayList<String>();
		public final Map<String, Integer> enchants = new LinkedHashMap<String, Integer>();

		public double baseCost = 0.0;
		public String baseSource = "Unknown";
		public double craftCost = 0.0;
		public double upgradeCost = 0.0;
		public double estimatedValue = 0.0;
		public double deltaCoins = 0.0;
		public String verdict = "Needs Prices";
		public final List<String> upgradeBreakdown = new ArrayList<String>();
		public final List<String> missingPrices = new ArrayList<String>();
		public final List<String> staleWarnings = new ArrayList<String>();
		public long inspectedAtMs = 0L;
	}

	private static class StoredEconomyData {
		Map<String, PriceEntry> prices = new LinkedHashMap<String, PriceEntry>();
		Map<String, Map<String, Integer>> recipes = new LinkedHashMap<String, Map<String, Integer>>();
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final long STALE_MS = 48L * 60L * 60L * 1000L;
	private static final long AH_LBIN_EXPIRE_MS = 2L * 60L * 60L * 1000L;

	private static final Pattern BZ_BUY_PATTERN = Pattern.compile("(?:buy\\s+price|insta[- ]?buy|buy\\s+instantly)[:\\s]+([0-9.,]+[kmb]?)\\s*coins?", Pattern.CASE_INSENSITIVE);
	private static final Pattern BZ_SELL_PATTERN = Pattern.compile("(?:sell\\s+price|insta[- ]?sell|sell\\s+instantly)[:\\s]+([0-9.,]+[kmb]?)\\s*coins?", Pattern.CASE_INSENSITIVE);
	private static final Pattern AH_BIN_PATTERN = Pattern.compile("(?:buy\\s+it\\s+now|bin\\s+price)[:\\s]+([0-9.,]+[kmb]?)\\s*coins?", Pattern.CASE_INSENSITIVE);
	private static final Pattern AH_BID_PATTERN = Pattern.compile("(?:top\\s+bid|starting\\s+bid|current\\s+bid)[:\\s]+([0-9.,]+[kmb]?)\\s*coins?", Pattern.CASE_INSENSITIVE);
	private static final Pattern NPC_COST_COIN_PATTERN = Pattern.compile("^([0-9.,]+[kmb]?)\\s*coins?$", Pattern.CASE_INSENSITIVE);
	private static final Pattern NPC_SELL_LORE_PATTERN = Pattern.compile("(?:sells?\\s+for|npc\\s+sell|sell\\s+value)[:\\s]+([0-9.,]+[kmb]?)\\s*coins?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_BOUGHT_PATTERN = Pattern.compile("^(?:you\\s+)?bought\\s+(?:([0-9,]+)x\\s+)?(.+?)(?:\\s+x([0-9,]+))?\\s+for\\s+([0-9.,]+[kmb]?)\\s*coins?!?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_SOLD_PATTERN = Pattern.compile("^(?:you\\s+)?sold\\s+(?:([0-9,]+)x\\s+)?(.+?)(?:\\s+x([0-9,]+))?\\s+for\\s+([0-9.,]+[kmb]?)\\s*coins?!?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_AH_PURCHASE_PATTERN = Pattern.compile("^you\\s+purchased\\s+(.+?)\\s+for\\s+([0-9.,]+[kmb]?)\\s*coins?!?", Pattern.CASE_INSENSITIVE);
	private static final Pattern CHAT_AH_COLLECT_PATTERN = Pattern.compile("^you\\s+collected\\s+([0-9.,]+[kmb]?)\\s*coins?\\s+from\\s+selling\\s+(.+?)\\s+to\\s+", Pattern.CASE_INSENSITIVE);
	private static final Pattern RECIPE_QTY_PATTERN = Pattern.compile("^(.+?)\\s*x(\\d+)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern PET_LVL_EXTRACT = Pattern.compile("\\[lvl\\s*(\\d+)\\]", Pattern.CASE_INSENSITIVE);

	private static final Set<String> TRACKED_HIGH_ENCHANTS = new HashSet<String>();
	private static final Map<String, String> REFORGE_STONES = new HashMap<String, String>();
	static {
		String[] hi = new String[]{
			"sharpness:6", "sharpness:7", "smite:6", "smite:7", "bane_of_arthropods:6", "bane_of_arthropods:7",
			"critical:6", "critical:7", "ender_slayer:6", "ender_slayer:7", "execute:6", "first_strike:5",
			"giant_killer:6", "giant_killer:7", "lethality:6", "looting:4", "looting:5", "luck:6", "luck:7",
			"prosecute:6", "scavenger:5", "syphon:4", "syphon:5", "life_steal:4", "life_steal:5",
			"thunderlord:6", "thunderlord:7", "titan_killer:6", "titan_killer:7", "triple_strike:5",
			"vampirism:6", "venomous:6", "vicious:5", "cubism:6", "dragon_hunter:5", "overload:5",
			"power:6", "power:7", "snipe:4", "chance:4", "chance:5", "growth:6", "growth:7",
			"protection:6", "protection:7", "rejuvenate:5", "big_brain:5", "counter_strike:5",
			"smarty_pants:5", "sugar_rush:3", "true_protection:1", "ferocious_mana:10", "strong_mana:10",
			"pristine:5", "fortune:4", "efficiency:10", "compact:10", "cultivating:10", "expertise:10",
			"hecatomb:10", "champion:10", "divine_gift:3", "tabasco:3", "dedication:4", "sunder:5"
		};
		for (String s : hi) TRACKED_HIGH_ENCHANTS.add(s);

		REFORGE_STONES.put("withered", "WITHER_BLOOD");
		REFORGE_STONES.put("fabled", "DRAGON_CLAW");
		REFORGE_STONES.put("ancient", "PRECURSOR_GEAR");
		REFORGE_STONES.put("jaded", "JADERALD");
		REFORGE_STONES.put("auspicious", "ROCK_GEMSTONE");
		REFORGE_STONES.put("heated", "HOT_STUFF");
		REFORGE_STONES.put("loving", "RED_SCARF");
		REFORGE_STONES.put("necrotic", "NECROMANCER_BROOCH");
		REFORGE_STONES.put("giant", "GIANT_TOOTH");
		REFORGE_STONES.put("spiritual", "SPIRIT_DECOY");
		REFORGE_STONES.put("precise", "OPTICAL_LENS");
		REFORGE_STONES.put("bountiful", "GOLDEN_BALL");
		REFORGE_STONES.put("blessed", "BLESSED_FRUIT");
		REFORGE_STONES.put("mossy", "OVERGROWN_GRASS");
		REFORGE_STONES.put("strengthened", "SEARING_STONE");
		REFORGE_STONES.put("waxed", "BLAZE_WAX");
		REFORGE_STONES.put("submerged", "DEEP_SEA_ORB");
		REFORGE_STONES.put("festive", "FROZEN_BAUBLE");
		REFORGE_STONES.put("renowned", "DRAGON_HORN");
		REFORGE_STONES.put("dirty", "DIRT_BOTTLE");
		REFORGE_STONES.put("suspicious", "SUSPICIOUS_VIAL");
	}

	private final File dataFile;
	private final Map<String, PriceEntry> prices = new LinkedHashMap<String, PriceEntry>();
	private final Map<String, Map<String, Integer>> builtinRecipes = new LinkedHashMap<String, Map<String, Integer>>();
	private final Map<String, Map<String, Integer>> learnedRecipes = new LinkedHashMap<String, Map<String, Integer>>();

	private volatile InspectedAuction lastInspectedAuction = null;
	private String lastAnnouncedAuctionSig = "";
	private boolean dirty = false;
	private boolean ahToastSuppressed = false;

	public McQueenEconomyTracker(File neuDir) {
		this.dataFile = (neuDir != null) ? new File(neuDir, "mcqueen_fakepixel_prices.json") : null;
		initBuiltinRecipes();
		load();
	}

	private void initBuiltinRecipes() {
		addBuiltin("BOUQUET_OF_LIES", "FLOWER_OF_TRUTH", 1, "FEL_ROSE", 96);
		addBuiltin("NECRON_BLADE", "NECRON_HANDLE", 1, "WITHER_CATALYST", 24);
		addBuiltin("HYPERION", "NECRON_BLADE", 1, "LASR_EYE", 8);
		addBuiltin("VALKYRIE", "NECRON_BLADE", 1, "DIAMANTE_HANDLE", 8);
		addBuiltin("SCYLLA", "NECRON_BLADE", 1, "BIGFOOT_LASSO", 8);
		addBuiltin("ASTRAEA", "NECRON_BLADE", 1, "JOLLY_PINK_ROCK", 8);
		addBuiltin("JUJU_SHORTBOW", "ENCHANTED_STRING", 192, "ENCHANTED_QUARTZ_BLOCK", 32, "NULL_OVOID", 32);
		addBuiltin("TERMINATOR", "JUDGEMENT_CORE", 1, "TESSELLATED_ENDER_PEARL", 8, "TARANTULA_SILK", 128, "BRAIDED_GRIFFIN_FEATHER", 4, "NULL_BLADE", 3);
		addBuiltin("DIVAN_HELMET", "DIVAN_FRAGMENT", 5, "FLAWLESS_RUBY_GEM", 1, "GEMSTONE_MIXTURE", 10);
		addBuiltin("DIVAN_CHESTPLATE", "DIVAN_FRAGMENT", 8, "FLAWLESS_RUBY_GEM", 1, "GEMSTONE_MIXTURE", 10);
		addBuiltin("DIVAN_LEGGINGS", "DIVAN_FRAGMENT", 7, "FLAWLESS_RUBY_GEM", 1, "GEMSTONE_MIXTURE", 10);
		addBuiltin("DIVAN_BOOTS", "DIVAN_FRAGMENT", 4, "FLAWLESS_RUBY_GEM", 1, "GEMSTONE_MIXTURE", 10);
		addBuiltin("GEMSTONE_GAUNTLET", "FLAWLESS_RUBY_GEM", 8);
		addBuiltin("ATOMSPLIT_KATANA", "VORPAL_KATANA", 1, "NULL_BLADE", 2, "ENCHANTED_STRING", 64);
		addBuiltin("WARDEN_HELMET", "WARDEN_HEART", 1, "REVIVED_HEART", 1, "ENCHANTED_IRON_BLOCK", 2);
	}

	private void addBuiltin(String resultId, Object... pairs) {
		Map<String, Integer> map = new LinkedHashMap<String, Integer>();
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			map.put(String.valueOf(pairs[i]), ((Number) pairs[i + 1]).intValue());
		}
		builtinRecipes.put(resultId, map);
	}

	public int getCachedPriceCount() { return prices.size(); }
	public int getSavedRecipeCount() { return builtinRecipes.size() + learnedRecipes.size(); }
	public InspectedAuction getLastInspectedAuction() { return lastInspectedAuction; }
	public boolean isDirty() { return dirty; }

	// --- Shared Raw Server NBT Helpers (Bypasses Item Customizer + Full Gear Upgrade Reader!) ---

	public static String getRealDisplayName(ItemStack st) {
		if (st == null) return "";
		String raw = "";
		if (st.hasTagCompound()) {
			NBTTagCompound tag = st.getTagCompound();
			if (tag.hasKey("display", 10)) {
				NBTTagCompound disp = tag.getCompoundTag("display");
				if (disp.hasKey("Name", 8)) raw = disp.getString("Name");
			}
			if (raw == null || raw.trim().isEmpty()) {
				String sbId = getSkyblockId(st);
				if (!sbId.isEmpty()) return prettifyId(sbId);
			}
		}
		if (raw == null || raw.trim().isEmpty()) raw = st.getDisplayName();
		return stripVisualJunk(raw);
	}

	public static String getSkyblockId(ItemStack st) {
		if (st == null || !st.hasTagCompound()) return "";
		NBTTagCompound tag = st.getTagCompound();
		if (!tag.hasKey("ExtraAttributes", 10)) return "";
		NBTTagCompound ea = tag.getCompoundTag("ExtraAttributes");
		String id = ea.hasKey("id", 8) ? ea.getString("id").trim().toUpperCase(Locale.US) : "";
		if (id.isEmpty()) return "";

		if ("ENCHANTED_BOOK".equals(id) && ea.hasKey("enchantments", 10)) {
			NBTTagCompound ench = ea.getCompoundTag("enchantments");
			Set<String> keys = ench.getKeySet();
			if (keys != null && keys.size() == 1) {
				String ek = keys.iterator().next();
				return "ENCHANTED_BOOK:" + ek.toUpperCase(Locale.US) + ":" + ench.getInteger(ek);
			}
		}
		if ("PET".equals(id) && ea.hasKey("petInfo", 8)) {
			try {
				JsonObject pi = GSON.fromJson(ea.getString("petInfo"), JsonObject.class);
				if (pi != null && pi.has("type")) {
					String type = pi.get("type").getAsString().toUpperCase(Locale.US);
					String tier = pi.has("tier") ? pi.get("tier").getAsString().toUpperCase(Locale.US) : "";
					return tier.isEmpty() ? ("PET:" + type) : ("PET:" + type + ":" + tier);
				}
			} catch (Exception ignored) {}
		}
		return id;
	}

	/** Compact deep NBT upgrade summary for equipped armor, weapons, drills, tools & pets. */
	public static String describeItemUpgrades(ItemStack st) {
		if (st == null) return "";
		String name = getRealDisplayName(st);
		if (name.isEmpty() || !st.hasTagCompound() || !st.getTagCompound().hasKey("ExtraAttributes", 10)) {
			return name;
		}
		NBTTagCompound ea = st.getTagCompound().getCompoundTag("ExtraAttributes");
		List<String> tags = new ArrayList<String>();

		String mod = ea.hasKey("modifier", 8) ? ea.getString("modifier").trim() : "";
		if (!mod.isEmpty() && !name.toLowerCase(Locale.US).startsWith(mod.toLowerCase(Locale.US))) {
			tags.add(prettifyId(mod));
		}
		int upg = Math.max(ea.getInteger("upgrade_level"), ea.getInteger("dungeon_item_level"));
		if (upg > 0) tags.add(upg <= 5 ? (upg + "*") : ("5*+" + (upg - 5) + "M"));
		if (ea.getInteger("rarity_upgrades") > 0) tags.add("Recomb");
		int hpb = ea.getInteger("hot_potato_count");
		if (hpb > 10) tags.add("10HPB+" + (hpb - 10) + "FPB");
		else if (hpb > 0) tags.add(hpb + "HPB");
		if (ea.getInteger("art_of_war_count") > 0) tags.add("AoW");

		int emanKills = ea.getInteger("eman_kills");
		int kills = ea.getInteger("kills");
		if (emanKills > 0) tags.add(formatCompactNum(emanKills) + " Eman kills");
		else if (kills > 0) tags.add(formatCompactNum(kills) + " kills");

		if (ea.hasKey("ability_scroll", 9)) {
			int sc = ea.getTagList("ability_scroll", 8).tagCount();
			if (sc > 0) tags.add(sc + " scrolls");
		}
		if (ea.hasKey("enchantments", 10)) {
			NBTTagCompound ench = ea.getCompoundTag("enchantments");
			List<String> notable = new ArrayList<String>();
			for (String ek : ench.getKeySet()) {
				int lvl = ench.getInteger(ek);
				String low = ek.toLowerCase(Locale.US);
				if (low.startsWith("ultimate_") || TRACKED_HIGH_ENCHANTS.contains(low + ":" + lvl)) {
					notable.add(prettifyId(low.replace("ultimate_", "")) + " " + lvl);
					if (notable.size() >= 4) break;
				}
			}
			if (!notable.isEmpty()) tags.add(joinList(notable, "/"));
		}
		List<String> gems = extractAppliedGemKeys(ea);
		if (!gems.isEmpty()) {
			List<String> shortGems = new ArrayList<String>();
			for (int i = 0; i < Math.min(3, gems.size()); i++) shortGems.add(prettifyId(gems.get(i).replace("_GEM", "")));
			tags.add("Gems:" + joinList(shortGems, "/"));
		}
		if (ea.hasKey("petInfo", 8)) {
			try {
				JsonObject pi = GSON.fromJson(ea.getString("petInfo"), JsonObject.class);
				if (pi != null) {
					if (pi.has("heldItem") && !pi.get("heldItem").isJsonNull()) {
						tags.add("Item:" + prettifyId(pi.get("heldItem").getAsString()));
					}
					if (pi.has("candyUsed") && pi.get("candyUsed").getAsInt() > 0) {
						tags.add(pi.get("candyUsed").getAsInt() + " candy");
					}
				}
			} catch (Exception ignored) {}
		}

		if (tags.isEmpty()) return name;
		return name + " [" + joinList(tags, ", ") + "]";
	}

	private static List<String> extractAppliedGemKeys(NBTTagCompound ea) {
		List<String> out = new ArrayList<String>();
		if (ea == null || !ea.hasKey("gems", 10)) return out;
		NBTTagCompound gm = ea.getCompoundTag("gems");
		for (String gk : gm.getKeySet()) {
			if (gk.endsWith("_gem") || gk.equals("unlocked_slots")) continue;
			String quality = "";
			if (gm.hasKey(gk, 8)) {
				quality = gm.getString(gk);
			} else if (gm.hasKey(gk, 10)) {
				NBTTagCompound sub = gm.getCompoundTag(gk);
				if (sub.hasKey("quality", 8)) quality = sub.getString("quality");
			}
			if (quality == null || quality.isEmpty()) continue;
			String gemType = gm.hasKey(gk + "_gem", 8) ? gm.getString(gk + "_gem") : gk.replaceAll("_\\d+$", "");
			String qUp = quality.toUpperCase(Locale.US);
			String tUp = gemType.toUpperCase(Locale.US);
			if (qUp.equals("FINE") || qUp.equals("FLAWLESS") || qUp.equals("PERFECT")) {
				if (!tUp.equals("COMBAT") && !tUp.equals("OFFENSIVE") && !tUp.equals("DEFENSIVE")
					&& !tUp.equals("MINING") && !tUp.equals("UNIVERSAL") && !tUp.equals("CHISEL")) {
					out.add(qUp + "_" + tUp + "_GEM");
				}
			}
		}
		return out;
	}

	public static List<String> readRawLoreClean(ItemStack st) {
		List<String> out = new ArrayList<String>();
		if (st == null || !st.hasTagCompound()) return out;
		NBTTagCompound tag = st.getTagCompound();
		if (!tag.hasKey("display", 10)) return out;
		NBTTagCompound disp = tag.getCompoundTag("display");
		if (!disp.hasKey("Lore", 9)) return out;
		NBTTagList lore = disp.getTagList("Lore", 8);
		for (int i = 0; i < lore.tagCount(); i++) out.add(McQueenCrystalTracker.stripClean(lore.getStringTagAt(i)));
		return out;
	}

	public static List<String> readRawLoreStripped(ItemStack st) {
		List<String> out = new ArrayList<String>();
		if (st == null || !st.hasTagCompound()) return out;
		NBTTagCompound tag = st.getTagCompound();
		if (!tag.hasKey("display", 10)) return out;
		NBTTagCompound disp = tag.getCompoundTag("display");
		if (!disp.hasKey("Lore", 9)) return out;
		NBTTagList lore = disp.getTagList("Lore", 8);
		for (int i = 0; i < lore.tagCount(); i++) out.add(stripVisualJunk(lore.getStringTagAt(i)));
		return out;
	}

	public static String stripVisualJunk(String s) {
		if (s == null) return "";
		String noColor = s.replaceAll("(?i)\u00a7.", "");
		return noColor.replaceAll("[^\\x20-\\x7E]", " ").replaceAll("\\s+", " ").trim();
	}

	public static boolean isStainedGlassItem(ItemStack st) {
		if (st == null || st.getItem() == null) return false;
		String u = st.getUnlocalizedName().toLowerCase(Locale.US);
		return u.contains("thinstainedglass") || u.contains("stainedglass")
			|| u.contains("stained_glass") || u.contains("thinglass") || u.contains("thin_glass");
	}

	public static boolean isMenuFiller(ItemStack st, String realName) {
		if (st == null) return true;
		String unloc = (st.getItem() != null) ? st.getUnlocalizedName().toLowerCase(Locale.US) : "";
		if (isStainedGlassItem(st) || unloc.contains("barrier")) return true;
		String low = (realName == null) ? "" : realName.toLowerCase(Locale.US).trim();
		if (low.isEmpty()) return true;
		return low.equals("close") || low.equals("go back") || low.equals("next page")
			|| low.equals("previous page") || low.equals("search") || low.equals("sort")
			|| low.equals("empty") || low.equals("locked") || low.equals("???")
			|| low.startsWith("locked ") || low.startsWith("click to ") || low.equals("skyblock menu")
			|| low.equals("back") || low.equals("page");
	}

	public static String normalizeKey(String raw) {
		if (raw == null) return "";
		String s = stripVisualJunk(raw).toUpperCase(Locale.US);
		s = s.replaceAll("^\\[LVL\\s*\\d+\\]\\s*", "");
		s = s.replaceAll("\\s+X\\d+$", "");
		return s.replaceAll("[^A-Z0-9:_ ]", "").trim().replaceAll("\\s+", "_");
	}

	public static String prettifyId(String id) {
		if (id == null || id.isEmpty()) return "";
		String[] parts = id.replace(":", " ").split("_");
		StringBuilder sb = new StringBuilder();
		for (String p : parts) {
			if (p.isEmpty()) continue;
			if (sb.length() > 0) sb.append(" ");
			sb.append(Character.toUpperCase(p.charAt(0)));
			if (p.length() > 1) sb.append(p.substring(1).toLowerCase(Locale.US));
		}
		return sb.toString();
	}

	private static String formatCompactNum(int n) {
		if (n >= 1000000) return String.format(Locale.US, "%.1fm", n / 1000000.0);
		if (n >= 1000) return String.format(Locale.US, "%.1fk", n / 1000.0);
		return String.valueOf(n);
	}

	private static String joinList(List<String> list, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append(sep); sb.append(list.get(i)); }
		return sb.toString();
	}

	public static double parseCoins(String raw) {
		if (raw == null) return 0.0;
		String s = raw.trim().toLowerCase(Locale.US).replace(",", "").replace("coins", "").replace("coin", "").trim();
		if (s.isEmpty()) return 0.0;
		double mult = 1.0;
		if (s.endsWith("b")) { mult = 1_000_000_000.0; s = s.substring(0, s.length() - 1); }
		else if (s.endsWith("m")) { mult = 1_000_000.0; s = s.substring(0, s.length() - 1); }
		else if (s.endsWith("k")) { mult = 1_000.0; s = s.substring(0, s.length() - 1); }
		try {
			double v = Double.parseDouble(s.trim());
			return (v > 0 && !Double.isNaN(v) && !Double.isInfinite(v)) ? (v * mult) : 0.0;
		} catch (NumberFormatException ignored) { return 0.0; }
	}

	public static String formatCoins(double coins) {
		double abs = Math.abs(coins);
		String sign = coins < 0 ? "-" : "";
		if (abs >= 1_000_000_000.0) return String.format(Locale.US, "%s%.2fb", sign, abs / 1_000_000_000.0);
		if (abs >= 1_000_000.0) return String.format(Locale.US, "%s%.2fm", sign, abs / 1_000_000.0);
		if (abs >= 1_000.0) return String.format(Locale.US, "%s%.1fk", sign, abs / 1_000.0);
		return String.format(Locale.US, "%s%.0f", sign, abs);
	}

	public static String formatAge(long tsMs) {
		if (tsMs <= 0L) return "never";
		long mins = Math.max(0L, System.currentTimeMillis() - tsMs) / 60000L;
		if (mins < 2) return "just now";
		if (mins < 60) return mins + "m ago";
		long hrs = mins / 60L;
		if (hrs < 48) return hrs + "h ago";
		return (hrs / 24L) + "d ago (stale)";
	}

	// --- Passive Menu Scanner ---

	public boolean isEconomyGuiTitle(String titleClean) {
		if (titleClean == null) return false;
		return titleClean.contains("bazaar") || titleClean.contains("buy instantly") || titleClean.contains("sell instantly")
			|| titleClean.contains("auction") || titleClean.equals("manage bids") || titleClean.contains("bids");
	}

	public void scanContainer(String titleClean, IInventory inv, McQueenAssistant owner) {
		if (titleClean == null || inv == null) return;
		if (titleClean.contains("bazaar") || titleClean.contains("buy instantly") || titleClean.contains("sell instantly")) {
			scanBazaarGui(inv);
			return;
		}
		if (titleClean.contains("bin auction view") || titleClean.contains("auction view")) {
			scanAuctionViewGui(titleClean, inv, owner);
			return;
		}
		if (titleClean.contains("auctions browser") || titleClean.contains("auctions:") || titleClean.equals("auction house")) {
			scanAuctionBrowserGui(inv);
			return;
		}
		if (titleClean.contains("recipe") && !titleClean.contains("recipe book")) {
			scanRecipeGui(inv);
			return;
		}
		scanNpcShopGui(inv);
	}

	private void scanBazaarGui(IInventory inv) {
		long now = System.currentTimeMillis();
		int sz = inv.getSizeInventory();
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String name = getRealDisplayName(st);
			if (isMenuFiller(st, name)) continue;
			double buy = 0.0, sell = 0.0;
			for (String line : readRawLoreClean(st)) {
				Matcher mb = BZ_BUY_PATTERN.matcher(line);
				if (mb.find() && buy <= 0) buy = parseCoins(mb.group(1));
				Matcher ms = BZ_SELL_PATTERN.matcher(line);
				if (ms.find() && sell <= 0) sell = parseCoins(ms.group(1));
			}
			if (buy > 0 || sell > 0) {
				String key = resolveItemKey(st, name);
				if (!key.isEmpty()) {
					PriceEntry pe = getOrCreatePrice(key, name);
					if (buy > 0) pe.bzBuy = buy;
					if (sell > 0) pe.bzSell = sell;
					pe.bzTimeMs = now;
					dirty = true;
				}
			}
		}
	}

	private void scanAuctionBrowserGui(IInventory inv) {
		long now = System.currentTimeMillis();
		int sz = inv.getSizeInventory();
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String name = getRealDisplayName(st);
			if (isMenuFiller(st, name)) continue;
			double bin = 0.0;
			for (String line : readRawLoreClean(st)) {
				Matcher m = AH_BIN_PATTERN.matcher(line);
				if (m.find()) { bin = parseCoins(m.group(1)); break; }
			}
			if (bin <= 0) continue;
			String key = resolveItemKey(st, name);
			if (key.isEmpty()) continue;

			boolean heavilyUpgraded = isHeavilyUpgraded(st);
			PriceEntry pe = getOrCreatePrice(key, name);
			if (!heavilyUpgraded) {
				if (pe.ahLbin <= 0 || bin < pe.ahLbin || (now - pe.ahTimeMs) > AH_LBIN_EXPIRE_MS) {
					pe.ahLbin = bin;
					pe.ahTimeMs = now;
					dirty = true;
				}
			} else if (pe.ahLbin <= 0) {
				pe.ahLbin = bin;
				pe.ahTimeMs = now;
				dirty = true;
			}
		}
	}

	private void scanAuctionViewGui(String titleClean, IInventory inv, McQueenAssistant owner) {
		int sz = inv.getSizeInventory();
		ItemStack target = (sz > 13) ? inv.getStackInSlot(13) : null;
		if (target == null || isMenuFiller(target, getRealDisplayName(target))) {
			target = null;
			for (int i = 9; i < Math.min(27, sz); i++) {
				ItemStack cand = inv.getStackInSlot(i);
				if (cand != null && !isMenuFiller(cand, getRealDisplayName(cand))) { target = cand; break; }
			}
		}
		if (target == null) return;

		String realName = getRealDisplayName(target);
		String itemId = resolveItemKey(target, realName);
		double listedPrice = 0.0;
		boolean isBin = titleClean.contains("bin");

		for (String line : readRawLoreClean(target)) {
			Matcher mb = AH_BIN_PATTERN.matcher(line);
			if (mb.find()) { listedPrice = parseCoins(mb.group(1)); isBin = true; break; }
			Matcher mbid = AH_BID_PATTERN.matcher(line);
			if (mbid.find() && listedPrice <= 0) listedPrice = parseCoins(mbid.group(1));
		}
		if (listedPrice <= 0) {
			for (int i = 27; i < sz; i++) {
				ItemStack btn = inv.getStackInSlot(i);
				if (btn == null) continue;
				for (String line : readRawLoreClean(btn)) {
					Matcher mb = AH_BIN_PATTERN.matcher(line);
					if (mb.find()) { listedPrice = parseCoins(mb.group(1)); isBin = true; break; }
					if (line.startsWith("price:")) {
						double p = parseCoins(line.replace("price:", ""));
						if (p > 0) listedPrice = p;
					}
				}
				if (listedPrice > 0) break;
			}
		}
		if (listedPrice <= 0) return;

		if (isBin && !isHeavilyUpgraded(target) && !itemId.isEmpty()) {
			PriceEntry pe = getOrCreatePrice(itemId, realName);
			long now = System.currentTimeMillis();
			if (pe.ahLbin <= 0 || listedPrice < pe.ahLbin || (now - pe.ahTimeMs) > AH_LBIN_EXPIRE_MS) {
				pe.ahLbin = listedPrice;
				pe.ahTimeMs = now;
				dirty = true;
			}
		}

		InspectedAuction eval = evaluateAuctionItem(target, itemId, realName, listedPrice, isBin);
		lastInspectedAuction = eval;

		if (owner != null && !ahToastSuppressed && !eval.signature.equals(lastAnnouncedAuctionSig)) {
			lastAnnouncedAuctionSig = eval.signature;
			McQueenAssistant.ProfileSnapshot snap = owner.getCurrentSnapshot();
			if (snap != null && !snap.ironman) {
				String line = buildCompactDealToast(eval, owner.isHinglish());
				if (!line.isEmpty()) owner.sendAiChat(line);
			}
		}
	}

	private void scanNpcShopGui(IInventory inv) {
		long now = System.currentTimeMillis();
		int sz = inv.getSizeInventory();
		boolean looksLikeShop = false;
		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String n = getRealDisplayName(st).toLowerCase(Locale.US);
			if (n.contains("sell item") || n.contains("buyback")) { looksLikeShop = true; break; }
			for (String l : readRawLoreClean(st)) {
				if (l.equals("cost") || l.contains("click to trade!")) { looksLikeShop = true; break; }
			}
			if (looksLikeShop) break;
		}
		if (!looksLikeShop) return;

		for (int i = 0; i < sz; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String name = getRealDisplayName(st);
			if (isMenuFiller(st, name)) continue;
			String lowName = name.toLowerCase(Locale.US);
			if (lowName.contains("sell item") || lowName.contains("buyback")) continue;

			double npcBuy = 0.0, npcSell = 0.0;
			boolean expectCostLine = false;
			for (String line : readRawLoreClean(st)) {
				if (line.equals("cost") || line.equals("cost:")) { expectCostLine = true; continue; }
				if (expectCostLine) {
					Matcher mc = NPC_COST_COIN_PATTERN.matcher(line);
					if (mc.find()) npcBuy = parseCoins(mc.group(1));
					expectCostLine = false;
				}
				if (line.startsWith("cost:") && npcBuy <= 0) npcBuy = parseCoins(line.replace("cost:", ""));
				Matcher ms = NPC_SELL_LORE_PATTERN.matcher(line);
				if (ms.find()) npcSell = parseCoins(ms.group(1));
			}
			if (npcBuy > 0 || npcSell > 0) {
				int qty = Math.max(1, st.stackSize);
				String key = resolveItemKey(st, name);
				if (!key.isEmpty()) {
					PriceEntry pe = getOrCreatePrice(key, name);
					if (npcBuy > 0) { pe.npcBuy = npcBuy / qty; pe.npcBuyTimeMs = now; }
					if (npcSell > 0) { pe.npcSell = npcSell / qty; pe.npcSellTimeMs = now; }
					dirty = true;
				}
			}
		}
	}

	private void scanRecipeGui(IInventory inv) {
		int sz = inv.getSizeInventory();
		if (sz < 36) return;
		ItemStack result = inv.getStackInSlot(23);
		if (result == null || isMenuFiller(result, getRealDisplayName(result))) result = inv.getStackInSlot(25);
		if (result == null) return;
		String resName = getRealDisplayName(result);
		if (isMenuFiller(result, resName)) return;
		String resKey = resolveItemKey(result, resName);
		if (resKey.isEmpty()) return;

		int[] gridSlots = new int[]{10, 11, 12, 19, 20, 21, 28, 29, 30};
		Map<String, Integer> ingredients = new LinkedHashMap<String, Integer>();
		for (int slot : gridSlots) {
			if (slot >= sz) continue;
			ItemStack ing = inv.getStackInSlot(slot);
			if (ing == null) continue;
			String ingName = getRealDisplayName(ing);
			if (isMenuFiller(ing, ingName)) continue;
			int qty = Math.max(1, ing.stackSize);
			Matcher qm = RECIPE_QTY_PATTERN.matcher(ingName);
			if (qm.matches()) {
				ingName = qm.group(1).trim();
				try { int parsed = Integer.parseInt(qm.group(2)); if (parsed > qty) qty = parsed; } catch (NumberFormatException ignored) {}
			}
			String ingKey = resolveItemKey(ing, ingName);
			if (ingKey.isEmpty()) continue;
			Integer prev = ingredients.get(ingKey);
			ingredients.put(ingKey, (prev == null ? 0 : prev) + qty);
		}
		if (!ingredients.isEmpty()) {
			learnedRecipes.put(resKey, ingredients);
			dirty = true;
		}
	}

	// --- Passive Chat Transaction Scanner (Server Messages Only) ---

	public void onChatClean(String clean) {
		if (clean == null || clean.isEmpty()) return;
		long now = System.currentTimeMillis();

		Matcher ahBuy = CHAT_AH_PURCHASE_PATTERN.matcher(clean);
		if (ahBuy.find()) {
			String item = ahBuy.group(1).trim();
			double coins = parseCoins(ahBuy.group(2));
			if (coins > 0 && !item.isEmpty()) {
				PriceEntry pe = getOrCreatePrice(normalizeKey(item), item);
				pe.ahLastSale = coins;
				pe.ahTimeMs = now;
				dirty = true;
			}
			return;
		}
		Matcher ahSell = CHAT_AH_COLLECT_PATTERN.matcher(clean);
		if (ahSell.find()) {
			double coins = parseCoins(ahSell.group(1));
			String item = ahSell.group(2).trim();
			if (coins > 0 && !item.isEmpty()) {
				PriceEntry pe = getOrCreatePrice(normalizeKey(item), item);
				pe.ahLastSale = coins;
				pe.ahTimeMs = now;
				dirty = true;
			}
			return;
		}

		boolean isBzLine = clean.startsWith("[bazaar]") || clean.startsWith("bazaar!");
		String body = clean.replaceFirst("^\\[bazaar\\]\\s*", "").replaceFirst("^bazaar!\\s*", "").trim();

		Matcher bought = CHAT_BOUGHT_PATTERN.matcher(body);
		if (bought.find()) {
			int qty = parseQty(bought.group(1), bought.group(3));
			String item = bought.group(2).trim();
			double coins = parseCoins(bought.group(4));
			if (coins > 0 && !item.isEmpty()) {
				double unit = coins / Math.max(1, qty);
				PriceEntry pe = getOrCreatePrice(normalizeKey(item), item);
				if (isBzLine) { pe.bzBuy = unit; pe.bzTimeMs = now; }
				else { pe.npcBuy = unit; pe.npcBuyTimeMs = now; }
				dirty = true;
			}
			return;
		}
		Matcher sold = CHAT_SOLD_PATTERN.matcher(body);
		if (sold.find()) {
			int qty = parseQty(sold.group(1), sold.group(3));
			String item = sold.group(2).trim();
			double coins = parseCoins(sold.group(4));
			if (coins > 0 && !item.isEmpty()) {
				double unit = coins / Math.max(1, qty);
				PriceEntry pe = getOrCreatePrice(normalizeKey(item), item);
				if (isBzLine) { pe.bzSell = unit; pe.bzTimeMs = now; }
				else { pe.npcSell = unit; pe.npcSellTimeMs = now; }
				dirty = true;
			}
		}
	}

	private static int parseQty(String g1, String g2) {
		String s = (g1 != null && !g1.isEmpty()) ? g1 : g2;
		if (s == null || s.isEmpty()) return 1;
		try { return Math.max(1, Integer.parseInt(s.replace(",", "").trim())); } catch (NumberFormatException ignored) { return 1; }
	}

	// --- Full AH Buy-vs-Craft Evaluator (Includes Gemstones, Reforge Stones, Essence Stars & Pet Items!) ---

	private boolean isHeavilyUpgraded(ItemStack st) {
		if (st == null || !st.hasTagCompound()) return false;
		NBTTagCompound tag = st.getTagCompound();
		if (!tag.hasKey("ExtraAttributes", 10)) return false;
		NBTTagCompound ea = tag.getCompoundTag("ExtraAttributes");
		if (ea.getInteger("rarity_upgrades") > 0) return true;
		if (ea.getInteger("hot_potato_count") > 10) return true;
		if (ea.getInteger("upgrade_level") >= 6 || ea.getInteger("dungeon_item_level") >= 6) return true;
		if (ea.hasKey("ability_scroll", 9) && ea.getTagList("ability_scroll", 8).tagCount() > 0) return true;
		if (!extractAppliedGemKeys(ea).isEmpty()) return true;
		if (ea.hasKey("enchantments", 10)) {
			NBTTagCompound ench = ea.getCompoundTag("enchantments");
			for (String k : ench.getKeySet()) {
				if (k.startsWith("ultimate_") || TRACKED_HIGH_ENCHANTS.contains(k.toLowerCase(Locale.US) + ":" + ench.getInteger(k))) return true;
			}
		}
		return false;
	}

	private InspectedAuction evaluateAuctionItem(ItemStack st, String itemId, String realName, double listedPrice, boolean isBin) {
		InspectedAuction a = new InspectedAuction();
		a.itemId = itemId;
		a.itemName = realName;
		a.listedPrice = listedPrice;
		a.isBin = isBin;
		a.inspectedAtMs = System.currentTimeMillis();

		Matcher plm = PET_LVL_EXTRACT.matcher(realName);
		if (plm.find()) {
			try { a.petLevel = Integer.parseInt(plm.group(1)); } catch (NumberFormatException ignored) {}
		}

		if (st.hasTagCompound() && st.getTagCompound().hasKey("ExtraAttributes", 10)) {
			NBTTagCompound ea = st.getTagCompound().getCompoundTag("ExtraAttributes");
			a.recombCount = ea.getInteger("rarity_upgrades");
			int totalHpb = ea.getInteger("hot_potato_count");
			a.hpbCount = Math.min(10, Math.max(0, totalHpb));
			a.fpbCount = Math.max(0, totalHpb - 10);
			int upg = Math.max(ea.getInteger("upgrade_level"), ea.getInteger("dungeon_item_level"));
			a.stars = Math.min(5, Math.max(0, upg));
			a.masterStars = Math.max(0, upg - 5);
			a.artOfWar = ea.getInteger("art_of_war_count");
			a.reforge = ea.hasKey("modifier", 8) ? ea.getString("modifier").trim().toLowerCase(Locale.US) : "";

			if (ea.hasKey("ability_scroll", 9)) {
				NBTTagList sc = ea.getTagList("ability_scroll", 8);
				for (int i = 0; i < sc.tagCount(); i++) {
					String s = sc.getStringTagAt(i);
					if (s != null && !s.isEmpty()) a.scrolls.add(s.toUpperCase(Locale.US));
				}
			}
			a.gemstones.addAll(extractAppliedGemKeys(ea));
			if (ea.hasKey("enchantments", 10)) {
				NBTTagCompound ench = ea.getCompoundTag("enchantments");
				for (String ek : ench.getKeySet()) a.enchants.put(ek.toLowerCase(Locale.US), ench.getInteger(ek));
			}
			if (ea.hasKey("petInfo", 8)) {
				try {
					JsonObject pi = GSON.fromJson(ea.getString("petInfo"), JsonObject.class);
					if (pi != null) {
						if (pi.has("candyUsed")) a.petCandy = pi.get("candyUsed").getAsInt();
						if (pi.has("heldItem") && !pi.get("heldItem").isJsonNull()) {
							a.petHeldItem = pi.get("heldItem").getAsString().toUpperCase(Locale.US);
						}
					}
				} catch (Exception ignored) {}
			}
		}

		a.signature = itemId + "|" + Math.round(listedPrice) + "|" + a.recombCount + "|" + a.hpbCount + "|" + a.fpbCount
			+ "|" + a.stars + "|" + a.masterStars + "|" + a.scrolls.size() + "|" + a.gemstones.size()
			+ "|" + a.enchants.size() + "|" + a.petHeldItem;

		// 1. Base Cost: Craft Cost vs Clean LBIN
		double craft = computeCraftCost(itemId, a.missingPrices, a.staleWarnings);
		a.craftCost = craft;
		PriceEntry basePe = findPrice(itemId, realName);
		double cleanLbin = (basePe != null) ? bestMarketBuy(basePe) : 0.0;
		if (basePe != null && isStale(bestMarketTime(basePe))) {
			addUnique(a.staleWarnings, realName + " (" + formatAge(bestMarketTime(basePe)) + ")");
		}

		if (craft > 0 && cleanLbin > 0) {
			if (craft < cleanLbin) {
				a.baseCost = craft;
				a.baseSource = "Craft (" + formatCoins(craft) + ", LBIN " + formatCoins(cleanLbin) + ")";
			} else {
				a.baseCost = cleanLbin;
				a.baseSource = "Clean LBIN (" + formatCoins(cleanLbin) + ", Craft " + formatCoins(craft) + ")";
			}
		} else if (craft > 0) { a.baseCost = craft; a.baseSource = "Craft"; }
		else if (cleanLbin > 0) { a.baseCost = cleanLbin; a.baseSource = "Clean LBIN"; }
		else { a.baseCost = 0.0; a.baseSource = "Missing"; addUnique(a.missingPrices, realName + " (Clean LBIN/Recipe)"); }

		// 2. Upgrades: Recomb, HPB/FPB, Art of War, Scrolls, Reforge Stone, Gemstones, Master Stars, Essence Stars, Pet Item, Enchants
		if (a.recombCount > 0) addUpgradeCost(a, "RECOMBOBULATOR_3000", "Recombobulator 3000", a.recombCount);
		if (a.hpbCount > 0) addUpgradeCost(a, "HOT_POTATO_BOOK", "Hot Potato Book", a.hpbCount);
		if (a.fpbCount > 0) addUpgradeCost(a, "FUMING_POTATO_BOOK", "Fuming Potato Book", a.fpbCount);
		if (a.artOfWar > 0) addUpgradeCost(a, "THE_ART_OF_WAR", "The Art of War", a.artOfWar);
		for (String scrollId : a.scrolls) addUpgradeCost(a, scrollId, prettifyId(scrollId), 1);

		if (!a.reforge.isEmpty() && REFORGE_STONES.containsKey(a.reforge)) {
			String stoneId = REFORGE_STONES.get(a.reforge);
			addUpgradeCost(a, stoneId, prettifyId(stoneId) + " (" + prettifyId(a.reforge) + ")", 1);
		}
		for (String gemKey : a.gemstones) {
			addUpgradeCost(a, gemKey, prettifyId(gemKey), 1);
		}
		if (!a.petHeldItem.isEmpty()) {
			addUpgradeCost(a, a.petHeldItem, "Pet Item: " + prettifyId(a.petHeldItem), 1);
		}
		if (a.stars > 0) {
			// Estimate Wither/Undead Essence cost if cached on Fakepixel BZ (approx. cumulative 5-star essence ~1500 for mid/late gear)
			String essKey = (itemId.contains("NECRON") || itemId.contains("STORM") || itemId.contains("GOLDOR")
				|| itemId.contains("MAXOR") || itemId.contains("HYPERION") || itemId.contains("SHADOW") || itemId.contains("WITHER"))
				? "ESSENCE_WITHER" : "ESSENCE_UNDEAD";
			PriceEntry essPe = findPrice(essKey, prettifyId(essKey));
			if (essPe != null && bestMarketBuy(essPe) > 0) {
				int approxEss = a.stars * a.stars * 60; // rough 1-5* curve (60..1500)
				addUpgradeCost(a, essKey, a.stars + "* Essence (~" + approxEss + ")", approxEss);
			}
		}
		if (a.masterStars > 0) {
			String[] msIds = new String[]{"FIRST_MASTER_STAR", "SECOND_MASTER_STAR", "THIRD_MASTER_STAR", "FOURTH_MASTER_STAR", "FIFTH_MASTER_STAR"};
			for (int i = 0; i < Math.min(a.masterStars, msIds.length); i++) addUpgradeCost(a, msIds[i], prettifyId(msIds[i]), 1);
		}
		for (Map.Entry<String, Integer> e : a.enchants.entrySet()) {
			String ek = e.getKey();
			int lvl = e.getValue();
			if (!ek.startsWith("ultimate_") && !TRACKED_HIGH_ENCHANTS.contains(ek + ":" + lvl)) continue;
			addUpgradeCost(a, "ENCHANTED_BOOK:" + ek.toUpperCase(Locale.US) + ":" + lvl, prettifyId(ek) + " " + lvl, 1);
		}

		if (a.baseCost > 0) {
			a.estimatedValue = a.baseCost + a.upgradeCost;
			a.deltaCoins = a.listedPrice - a.estimatedValue;
			double ratio = a.deltaCoins / Math.max(1.0, a.estimatedValue);
			if (ratio <= -0.05) a.verdict = "Good Deal";
			else if (ratio <= 0.08) a.verdict = "Fair Price";
			else a.verdict = "Overpriced";
		} else {
			a.estimatedValue = a.upgradeCost;
			a.deltaCoins = 0.0;
			a.verdict = "Needs Base Price";
		}
		return a;
	}

	private void addUpgradeCost(InspectedAuction a, String key, String label, int qty) {
		PriceEntry pe = findPrice(key, label);
		double unit = (pe != null) ? bestMarketBuy(pe) : 0.0;
		if (unit > 0) {
			double total = unit * qty;
			a.upgradeCost += total;
			a.upgradeBreakdown.add(label + (qty > 1 ? (" x" + qty) : "") + " = " + formatCoins(total));
			long ts = bestMarketTime(pe);
			if (isStale(ts)) addUnique(a.staleWarnings, label + " (" + formatAge(ts) + ")");
		} else {
			addUnique(a.missingPrices, label);
		}
	}

	public double computeCraftCost(String itemId, List<String> missingOut, List<String> staleOut) {
		if (itemId == null || itemId.isEmpty()) return 0.0;
		Map<String, Integer> recipe = learnedRecipes.get(itemId);
		if (recipe == null) recipe = builtinRecipes.get(itemId);
		if (recipe == null || recipe.isEmpty()) return 0.0;

		double total = 0.0;
		boolean allFound = true;
		for (Map.Entry<String, Integer> e : recipe.entrySet()) {
			PriceEntry pe = findPrice(e.getKey(), prettifyId(e.getKey()));
			double unit = (pe != null) ? bestMarketBuy(pe) : 0.0;
			if (unit <= 0) {
				allFound = false;
				if (missingOut != null) addUnique(missingOut, prettifyId(e.getKey()));
			} else {
				total += unit * e.getValue();
				long ts = bestMarketTime(pe);
				if (staleOut != null && isStale(ts)) addUnique(staleOut, prettifyId(e.getKey()) + " (" + formatAge(ts) + ")");
			}
		}
		return allFound ? total : 0.0;
	}

	private String buildCompactDealToast(InspectedAuction a, boolean hi) {
		if (a == null || a.listedPrice <= 0) return "";
		String candyNote = (a.petCandy > 0) ? (EnumChatFormatting.RED + " [" + a.petCandy + " Candy]") : "";
		if (a.baseCost <= 0) {
			return hi
				? ("AH Scan (" + a.itemName + " @ " + formatCoins(a.listedPrice) + ")" + candyNote + EnumChatFormatting.WHITE + ": Base price cache nahi hai — LBIN/BZ dekh ke /mq ask should I buy this? pucho!")
				: ("AH Scan (" + a.itemName + " @ " + formatCoins(a.listedPrice) + ")" + candyNote + EnumChatFormatting.WHITE + ": Base price not cached — browse LBIN/BZ then /mq ask should I buy this?");
		}
		EnumChatFormatting col = "Good Deal".equals(a.verdict) ? EnumChatFormatting.GREEN
			: ("Fair Price".equals(a.verdict) ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED);
		String deltaStr = (a.deltaCoins <= 0 ? "-" : "+") + formatCoins(Math.abs(a.deltaCoins));
		String missingNote = a.missingPrices.isEmpty() ? "" : (EnumChatFormatting.GRAY + " (+" + a.missingPrices.size() + " uncached)");
		return EnumChatFormatting.AQUA + a.itemName + candyNote + EnumChatFormatting.WHITE
			+ " | Est: " + EnumChatFormatting.GOLD + formatCoins(a.estimatedValue)
			+ EnumChatFormatting.WHITE + " vs " + EnumChatFormatting.GOLD + formatCoins(a.listedPrice)
			+ EnumChatFormatting.WHITE + " -> " + col + a.verdict + " (" + deltaStr + ")" + missingNote;
	}

	// --- Offline Lookups & Gemini Prompt Context ---

	public String formatLastAuctionSummary(boolean hi, boolean ironman) {
		InspectedAuction a = lastInspectedAuction;
		if (a == null) {
			return hi
				? "Abhi koi AH item inspect nahi kiya hai! Fakepixel AH pe koi BIN listing open karo, phir /mq ask compare ya /mq ask should I buy this? run karo~"
				: "No AH item inspected yet! Open any BIN listing on Fakepixel AH first, then run /mq ask compare or /mq ask should I buy this?~";
		}
		StringBuilder sb = new StringBuilder();
		sb.append(a.itemName).append(" | Listed: ").append(formatCoins(a.listedPrice));
		if (a.baseCost > 0) {
			sb.append(" | Est Value: ").append(formatCoins(a.estimatedValue))
				.append(" (").append(a.verdict).append(", ")
				.append(a.deltaCoins <= 0 ? "saves " : "over by ")
				.append(formatCoins(Math.abs(a.deltaCoins))).append(")");
		} else sb.append(" | Est: Needs base price");
		sb.append("\n- Base: ").append(a.baseSource);
		if (a.upgradeCost > 0) sb.append(" | Upgrades: ").append(formatCoins(a.upgradeCost));
		if (a.petLevel > 0) sb.append(" | Pet Lvl: ").append(a.petLevel).append(a.petCandy > 0 ? (" (" + a.petCandy + " candy)") : " (0 candy)");
		if (!a.upgradeBreakdown.isEmpty()) {
			sb.append("\n- Counted: ");
			for (int i = 0; i < Math.min(6, a.upgradeBreakdown.size()); i++) {
				if (i > 0) sb.append(", ");
				sb.append(a.upgradeBreakdown.get(i));
			}
		}
		if (!a.missingPrices.isEmpty()) {
			sb.append("\n- Missing BZ/AH prices: ");
			for (int i = 0; i < Math.min(5, a.missingPrices.size()); i++) {
				if (i > 0) sb.append(", ");
				sb.append(a.missingPrices.get(i));
			}
		}
		if (!a.staleWarnings.isEmpty()) sb.append("\n- Stale: ").append(a.staleWarnings.get(0));
		if (ironman) sb.append("\n- Note: Ironman profile (cannot buy on AH/BZ).");
		return sb.toString();
	}

	public String lookupItemSummary(String query, boolean hi) {
		if (query == null || query.trim().isEmpty()) {
			return hi
				? ("Fakepixel Economy Cache: " + prices.size() + " items aur " + getSavedRecipeCount() + " recipes saved hain! Check: /mq ask price <item>")
				: ("Fakepixel Economy Cache: " + prices.size() + " item prices & " + getSavedRecipeCount() + " recipes cached! Check: /mq ask price <item>");
		}
		String qNorm = normalizeKey(query);
		String qLow = query.trim().toLowerCase(Locale.US);
		List<PriceEntry> matches = new ArrayList<PriceEntry>();
		for (PriceEntry pe : prices.values()) {
			if (pe == null) continue;
			if (pe.id.equalsIgnoreCase(qNorm) || pe.id.contains(qNorm) || pe.name.toLowerCase(Locale.US).contains(qLow)) {
				matches.add(pe);
				if (matches.size() >= 5) break;
			}
		}
		if (matches.isEmpty()) {
			return hi
				? ("'" + query + "' ka Fakepixel price cache mein nahi hai. BZ, AH, ya NPC shop mein ek baar open kar lo — turant save ho jayega!")
				: ("No cached Fakepixel price for '" + query + "' yet. View it once in Bazaar, AH, or an NPC shop and I'll learn it!");
		}
		StringBuilder sb = new StringBuilder();
		sb.append("Fakepixel Cached Prices (").append(matches.size()).append("):");
		for (PriceEntry pe : matches) {
			sb.append("\n- ").append(pe.name.isEmpty() ? prettifyId(pe.id) : pe.name).append(": ");
			List<String> parts = new ArrayList<String>();
			if (pe.bzBuy > 0 || pe.bzSell > 0) parts.add("BZ Buy " + formatCoins(pe.bzBuy) + "/Sell " + formatCoins(pe.bzSell) + " (" + formatAge(pe.bzTimeMs) + ")");
			if (pe.ahLbin > 0) parts.add("AH LBIN " + formatCoins(pe.ahLbin) + " (" + formatAge(pe.ahTimeMs) + ")");
			else if (pe.ahLastSale > 0) parts.add("AH Sale " + formatCoins(pe.ahLastSale) + " (" + formatAge(pe.ahTimeMs) + ")");
			if (pe.npcBuy > 0) parts.add("NPC Buy " + formatCoins(pe.npcBuy));
			if (pe.npcSell > 0) parts.add("NPC Sell " + formatCoins(pe.npcSell));
			sb.append(joinList(parts, " | "));
		}
		return sb.toString();
	}

	public boolean isEconomyQuestion(String qLower) {
		if (qLower == null) return false;
		String[] kws = new String[]{
			"price", "cost", "worth", "buy", "sell", "craft", "compare", "deal", "ah", "auction",
			"bz", "bazaar", "npc", "coin", "money", "flip", "profit", "recomb", "enchant", "scroll",
			"bol", "bouquet", "hyperion", "hype", "juju", "term", "terminator", "divan", "gauntlet",
			"shadow fury", "giant", "overpriced", "cheap", "scam", "value", "lbin", "upgrade", "gemstone", "reforge"
		};
		for (String k : kws) { if (qLower.contains(k)) return true; }
		return false;
	}

	public String buildEconomyPromptContext(String question, boolean ironman) {
		if (question == null) return "";
		String qLow = question.toLowerCase(Locale.US);
		if (!isEconomyQuestion(qLow)) return "";

		StringBuilder sb = new StringBuilder();
		sb.append("FAKEPIXEL ECONOMY CACHE (").append(prices.size()).append(" items cached; NEVER invent Hypixel prices if missing):\n");

		if (lastInspectedAuction != null && (System.currentTimeMillis() - lastInspectedAuction.inspectedAtMs) < 30L * 60L * 1000L) {
			InspectedAuction a = lastInspectedAuction;
			sb.append("- Last Inspected AH: ").append(a.itemName).append(" | Listed ").append(formatCoins(a.listedPrice))
				.append(" | Base: ").append(a.baseSource).append(" | Upgrades: ").append(formatCoins(a.upgradeCost))
				.append(" | Est: ").append(formatCoins(a.estimatedValue)).append(" | Verdict: ").append(a.verdict);
			if (a.recombCount > 0) sb.append(" | Recomb");
			if (a.hpbCount > 0 || a.fpbCount > 0) sb.append(" | HPB:").append(a.hpbCount).append(" FPB:").append(a.fpbCount);
			if (a.stars > 0 || a.masterStars > 0) sb.append(" | Stars:").append(a.stars).append("+").append(a.masterStars).append("M");
			if (!a.reforge.isEmpty()) sb.append(" | Reforge:").append(a.reforge);
			if (a.petLevel > 0) sb.append(" | PetLvl:").append(a.petLevel).append(" Candy:").append(a.petCandy);
			if (!a.petHeldItem.isEmpty()) sb.append(" | HeldItem:").append(prettifyId(a.petHeldItem));
			if (!a.scrolls.isEmpty()) sb.append(" | Scrolls:").append(a.scrolls.toString());
			if (!a.gemstones.isEmpty()) sb.append(" | Gems:").append(a.gemstones.toString());
			if (!a.upgradeBreakdown.isEmpty()) sb.append(" | Counted:").append(a.upgradeBreakdown.toString());
			if (!a.missingPrices.isEmpty()) sb.append(" | Uncached:").append(a.missingPrices.toString());
			if (!a.staleWarnings.isEmpty()) sb.append(" | Stale:").append(a.staleWarnings.toString());
			sb.append("\n");
		}

		String expanded = qLow.replace("bol", "bouquet of lies").replace("hype", "hyperion")
			.replace("sf", "shadow fury").replace("gs", "giant sword").replace("recomb", "recombobulator");
		int added = 0;
		for (PriceEntry pe : prices.values()) {
			if (pe == null || pe.name == null || pe.name.length() < 3) continue;
			String nLow = pe.name.toLowerCase(Locale.US);
			if (expanded.contains(nLow) || expanded.contains(pe.id.toLowerCase(Locale.US).replace("_", " "))) {
				sb.append("- Price [").append(pe.name).append("]: ");
				if (pe.bzBuy > 0) sb.append("BZ ").append(formatCoins(pe.bzBuy)).append("/").append(formatCoins(pe.bzSell)).append(" (").append(formatAge(pe.bzTimeMs)).append(") ");
				if (pe.ahLbin > 0) sb.append("LBIN ").append(formatCoins(pe.ahLbin)).append(" (").append(formatAge(pe.ahTimeMs)).append(") ");
				if (pe.npcBuy > 0) sb.append("NPC Buy ").append(formatCoins(pe.npcBuy)).append(" ");
				if (pe.npcSell > 0) sb.append("NPC Sell ").append(formatCoins(pe.npcSell)).append(" ");
				double cc = computeCraftCost(pe.id, null, null);
				if (cc > 0) sb.append("Craft ").append(formatCoins(cc));
				sb.append("\n");
				if (++added >= 8) break;
			}
		}

		Set<String> allRecipes = new HashSet<String>(builtinRecipes.keySet());
		allRecipes.addAll(learnedRecipes.keySet());
		for (String rId : allRecipes) {
			if (expanded.contains(prettifyId(rId).toLowerCase(Locale.US))) {
				List<String> miss = new ArrayList<String>();
				List<String> stale = new ArrayList<String>();
				double cc = computeCraftCost(rId, miss, stale);
				sb.append("- Recipe [").append(prettifyId(rId)).append("]: ");
				if (cc > 0) sb.append("Craft ").append(formatCoins(cc));
				else sb.append("Missing mats: ").append(miss.toString());
				if (!stale.isEmpty()) sb.append(" | Stale: ").append(stale.toString());
				sb.append("\n");
			}
		}
		if (ironman) sb.append("- Player is IRONMAN (NPC prices & self-crafting only; no AH/BZ buying).\n");
		return sb.toString();
	}

	// --- Live Self-Repair Hooks (Called by Companion In-Game!) ---

	public void setAhToastSuppressed(boolean suppressed) { this.ahToastSuppressed = suppressed; }
	public boolean isAhToastSuppressed() { return ahToastSuppressed; }

	public int resetPriceByQuery(String query) {
		if (query == null || query.trim().isEmpty()) return 0;
		String qNorm = normalizeKey(query);
		String qLow = query.trim().toLowerCase(Locale.US);
		List<String> toRemove = new ArrayList<String>();
		for (Map.Entry<String, PriceEntry> e : prices.entrySet()) {
			PriceEntry pe = e.getValue();
			if (pe == null) continue;
			if (e.getKey().equalsIgnoreCase(qNorm) || e.getKey().contains(qNorm)
				|| (pe.name != null && pe.name.toLowerCase(Locale.US).contains(qLow))) {
				toRemove.add(e.getKey());
			}
		}
		for (String k : toRemove) prices.remove(k);
		if (!toRemove.isEmpty()) {
			dirty = true;
			save();
		}
		return toRemove.size();
	}

	public boolean addCustomRecipe(String resultName, String ingredientsSpec) {
		if (resultName == null || resultName.trim().isEmpty() || ingredientsSpec == null || ingredientsSpec.trim().isEmpty()) return false;
		String resKey = normalizeKey(resultName);
		if (resKey.isEmpty()) return false;
		Map<String, Integer> mats = new LinkedHashMap<String, Integer>();
		for (String part : ingredientsSpec.split(",")) {
			String p = part.trim();
			if (p.isEmpty()) continue;
			String[] kv = p.split(":");
			String mKey = normalizeKey(kv[0]);
			int qty = 1;
			if (kv.length >= 2) {
				try { qty = Math.max(1, Integer.parseInt(kv[1].trim())); } catch (NumberFormatException ignored) {}
			}
			if (!mKey.isEmpty()) mats.put(mKey, qty);
		}
		if (mats.isEmpty()) return false;
		learnedRecipes.put(resKey, mats);
		dirty = true;
		save();
		return true;
	}

	// --- Lookup & Persistence ---

	private String resolveItemKey(ItemStack st, String realName) {
		String id = getSkyblockId(st);
		return !id.isEmpty() ? id : normalizeKey(realName);
	}

	private PriceEntry getOrCreatePrice(String key, String displayName) {
		PriceEntry pe = prices.get(key);
		if (pe == null) {
			pe = new PriceEntry();
			pe.id = key;
			pe.name = (displayName != null && !displayName.isEmpty()) ? displayName : prettifyId(key);
			prices.put(key, pe);
		} else if ((pe.name == null || pe.name.isEmpty()) && displayName != null && !displayName.isEmpty()) {
			pe.name = displayName;
		}
		return pe;
	}

	private PriceEntry findPrice(String key, String label) {
		if (key != null && !key.isEmpty()) {
			PriceEntry direct = prices.get(key);
			if (direct != null) return direct;
		}
		String norm = normalizeKey(label);
		if (!norm.isEmpty()) {
			PriceEntry byNorm = prices.get(norm);
			if (byNorm != null) return byNorm;
		}
		if (label != null && label.length() >= 3) {
			for (PriceEntry pe : prices.values()) {
				if (pe != null && pe.name != null && pe.name.equalsIgnoreCase(label)) return pe;
			}
		}
		return null;
	}

	private static double bestMarketBuy(PriceEntry pe) {
		if (pe == null) return 0.0;
		if (pe.bzBuy > 0) return pe.bzBuy;
		if (pe.ahLbin > 0) return pe.ahLbin;
		if (pe.ahLastSale > 0) return pe.ahLastSale;
		if (pe.npcBuy > 0) return pe.npcBuy;
		return 0.0;
	}

	private static long bestMarketTime(PriceEntry pe) {
		if (pe == null) return 0L;
		if (pe.bzBuy > 0) return pe.bzTimeMs;
		if (pe.ahLbin > 0 || pe.ahLastSale > 0) return pe.ahTimeMs;
		if (pe.npcBuy > 0) return pe.npcBuyTimeMs;
		return 0L;
	}

	private static boolean isStale(long tsMs) { return tsMs > 0L && (System.currentTimeMillis() - tsMs) > STALE_MS; }

	private static void addUnique(List<String> list, String val) {
		if (val != null && !val.isEmpty() && !list.contains(val)) list.add(val);
	}

	public void save() {
		if (dataFile == null) return;
		StoredEconomyData data = new StoredEconomyData();
		data.prices.putAll(prices);
		data.recipes.putAll(learnedRecipes);
		BufferedWriter bw = null;
		try {
			bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(dataFile), StandardCharsets.UTF_8));
			bw.write(GSON.toJson(data));
			dirty = false;
		} catch (Exception ignored) {
		} finally {
			if (bw != null) try { bw.close(); } catch (IOException ignored) {}
		}
	}

	private void load() {
		prices.clear();
		learnedRecipes.clear();
		if (dataFile == null || !dataFile.exists()) return;
		BufferedReader br = null;
		try {
			br = new BufferedReader(new InputStreamReader(new FileInputStream(dataFile), StandardCharsets.UTF_8));
			JsonObject root = GSON.fromJson(br, JsonObject.class);
			if (root == null) return;
			if (root.has("prices") && root.get("prices").isJsonObject()) {
				for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("prices").entrySet()) {
					if (e.getValue() == null || !e.getValue().isJsonObject()) continue;
					PriceEntry pe = GSON.fromJson(e.getValue(), PriceEntry.class);
					if (pe != null) { pe.id = e.getKey(); prices.put(e.getKey(), pe); }
				}
			}
			if (root.has("recipes") && root.get("recipes").isJsonObject()) {
				for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("recipes").entrySet()) {
					if (e.getValue() == null || !e.getValue().isJsonObject()) continue;
					Map<String, Integer> mats = new LinkedHashMap<String, Integer>();
					for (Map.Entry<String, JsonElement> me : e.getValue().getAsJsonObject().entrySet()) {
						try { mats.put(me.getKey(), me.getValue().getAsInt()); } catch (Exception ignored) {}
					}
					if (!mats.isEmpty()) learnedRecipes.put(e.getKey(), mats);
				}
			}
		} catch (Exception ignored) {
		} finally {
			if (br != null) try { br.close(); } catch (IOException ignored) {}
		}
	}
}
