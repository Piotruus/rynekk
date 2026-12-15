package pl.rynek.market;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Category.Filter;
import pl.rynek.util.ItemUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Kategorie z lewej kolumny GUI: Rynek, Uzbrojenie, Klucze, Specjalne. */
public final class Categories {
    private final RynekPlugin plugin;
    private final Category all;
    private final List<Category> others = new ArrayList<>();

    public Categories(RynekPlugin plugin) {
        this.plugin = plugin;

        all = new Category("all", 0, Material.NETHER_STAR, "<g:#ff3b3b:#ff8a8a:b>RYNEK</g>", "&c", List.of(), true);

        List<Filter> armor = new ArrayList<>();
        armor.add(new Filter("Hełmy", i -> t(i).endsWith("_HELMET")));
        armor.add(new Filter("Napierśniki", i -> t(i).endsWith("_CHESTPLATE")));
        armor.add(new Filter("Spodnie", i -> t(i).endsWith("_LEGGINGS")));
        armor.add(new Filter("Buty", i -> t(i).endsWith("_BOOTS")));
        armor.add(new Filter("Elytry", i -> t(i).equals("ELYTRA")));
        armor.add(new Filter("Miecze", i -> t(i).endsWith("_SWORD")));
        armor.add(new Filter("Siekiery", i -> t(i).endsWith("_AXE")));
        armor.add(new Filter("Łopaty", i -> t(i).endsWith("_SHOVEL")));
        others.add(build("uzbrojenie", 9, Material.IRON_CHESTPLATE,
                "<g:#ffffff:#9aa5b1:b>UZBROJENIE</g>", "&f", armor));

        List<Filter> keys = new ArrayList<>();
        keys.add(new Filter("Klucze", kw("klucze")));
        keys.add(new Filter("Vouchery", kw("vouchery")));
        others.add(build("klucze", 18, Material.TRIPWIRE_HOOK,
                "<g:#f6d365:#e0a030:b>KLUCZE</g>", "&6", keys));

        List<Filter> special = new ArrayList<>();
        special.add(new Filter("Eventówki", kw("eventowki")));
        special.add(new Filter("Odłamki", kw("odlamki")));
        others.add(build("specjalne", 27, Material.GOLDEN_APPLE,
                "<g:#fff176:#ffd600:b>SPECJALNE</g>", "&e", special));
    }

    private Category build(String id, int slot, Material icon, String title, String accent, List<Filter> rest) {
        List<Filter> f = new ArrayList<>();
        f.add(new Filter("Wszystko", item -> rest.stream().anyMatch(x -> x.test().test(item))));
        f.addAll(rest);
        return new Category(id, slot, icon, title, accent, f, false);
    }

    private static String t(ItemStack i) {
        return i.getType().name();
    }

    private Predicate<ItemStack> kw(String key) {
        List<String> words = plugin.getConfig().getStringList("keywords." + key).stream()
                .map(s -> s.toLowerCase(Locale.ROOT)).toList();
        return i -> {
            String text = ItemUtil.searchText(i);
            for (String w : words) if (text.contains(w)) return true;
            return false;
        };
    }

    public Category all() { return all; }

    public List<Category> others() { return others; }

    public Category bySlot(int slot) {
        for (Category c : others) if (c.slot == slot) return c;
        return null;
    }
}
