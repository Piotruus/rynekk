package pl.rynek.util;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class ItemUtil {
    private ItemUtil() {}

    private static final Map<String, String> ALIASES = new LinkedHashMap<>();
    static {
        String[][] a = {
                {"diament", "diamond"}, {"netherit", "netherite"}, {"złot", "gold"}, {"zlot", "gold"},
                {"żelaz", "iron"}, {"zelaz", "iron"}, {"skór", "leather"}, {"skor", "leather"},
                {"kolcz", "chainmail"}, {"drewnian", "wooden"}, {"kamien", "stone"}, {"kamień", "stone"},
                {"miecz", "sword"}, {"hełm", "helmet"}, {"helm", "helmet"}, {"napier", "chestplate"},
                {"spodni", "leggings"}, {"buty", "boots"}, {"elytr", "elytra"}, {"siekier", " axe"},
                {"kilof", "pickaxe"}, {"łopat", "shovel"}, {"lopat", "shovel"}, {"łuk", "bow"},
                {"kusz", "crossbow"}, {"jabł", "apple"}, {"jabl", "apple"}, {"tarcz", "shield"},
                {"gwiazd", "star"}, {"kryszta", "crystal"}, {"kowad", "anvil"}
        };
        for (String[] p : a) ALIASES.put(p[0], p[1]);
    }

    public static String name(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) return meta.getDisplayName();
        return Text.small(item.getType().name().toLowerCase(Locale.ROOT).replace('_', ' '));
    }

    /** Tekst do wyszukiwania i dopasowywania kategorii (małe litery, bez kolorów). */
    public static String searchText(ItemStack item) {
        StringBuilder sb = new StringBuilder();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName()) sb.append(Text.strip(meta.getDisplayName())).append(' ');
            if (meta.hasLore() && meta.getLore() != null)
                for (String l : meta.getLore()) sb.append(Text.strip(l)).append(' ');
        }
        sb.append(item.getType().name().replace('_', ' '));
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    public static boolean matches(ItemStack item, String query) {
        String text = searchText(item);
        for (String token : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
            if (token.isEmpty()) continue;
            boolean ok = text.contains(token);
            if (!ok) {
                for (Map.Entry<String, String> e : ALIASES.entrySet()) {
                    if (token.startsWith(e.getKey()) && text.contains(e.getValue())) { ok = true; break; }
                }
            }
            if (!ok) return false;
        }
        return true;
    }

    public static boolean hasSpace(Player p, ItemStack item) {
        Inventory tmp = Bukkit.createInventory(null, 36);
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && i < 36; i++)
            tmp.setItem(i, contents[i] == null ? null : contents[i].clone());
        return tmp.addItem(item.clone()).isEmpty();
    }

    public static void give(Player p, ItemStack item) {
        Map<Integer, ItemStack> left = p.getInventory().addItem(item);
        for (ItemStack rest : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    public static ItemStack named(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        m.setDisplayName(Text.color("&r" + name));
        if (lore != null) {
            List<String> l = new ArrayList<>();
            for (String s : lore) l.add(Text.color("&r" + s));
            m.setLore(l);
        }
        it.setItemMeta(m);
        return it;
    }

    public static ItemStack withLore(ItemStack base, List<String> extra) {
        ItemStack it = base.clone();
        ItemMeta m = it.getItemMeta();
        if (m == null) return it;
        List<String> lore = (m.hasLore() && m.getLore() != null) ? new ArrayList<>(m.getLore()) : new ArrayList<>();
        for (String s : extra) lore.add(Text.color("&r" + s));
        m.setLore(lore);
        it.setItemMeta(m);
        return it;
    }
}
