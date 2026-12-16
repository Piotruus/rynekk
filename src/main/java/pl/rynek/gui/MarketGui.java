package pl.rynek.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Categories;
import pl.rynek.market.Category;
import pl.rynek.market.Listing;
import pl.rynek.market.Session;
import pl.rynek.market.Sort;
import pl.rynek.util.ItemUtil;
import pl.rynek.util.TimeUtil;
import pl.rynek.util.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Główne GUI (54 sloty).
 * Kolumna 0: kategorie (0, 9, 18, 27) + Twoje oferty (45). Kolumna 1: szyba.
 * Sloty 2-8 w rzędach 0-3: oferty (28 na stronę).
 * Dolny rząd: 47 szukaj, 48 poprzednia, 49 wyjście, 50 następna, 52 odśwież, 53 sortowanie.
 */
public final class MarketGui {
    public static final int[] ITEM_SLOTS = new int[28];
    private static final int PER_PAGE = 28;

    static {
        int i = 0;
        for (int r = 0; r < 4; r++) for (int c = 2; c < 9; c++) ITEM_SLOTS[i++] = r * 9 + c;
    }

    private final RynekPlugin plugin;

    public MarketGui(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, Session s) {
        if (plugin.rpMode()) {
            openRp(p, s);
            return;
        }
        List<Listing> visible = plugin.market().visible();
        List<Listing> list = plugin.market().filter(visible, s);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        s.page = Math.max(1, Math.min(s.page, pages));

        MarketHolder h = new MarketHolder(MarketHolder.Type.MARKET, s);
        Inventory inv = Bukkit.createInventory(h, 54, "Rynek (" + s.page + "/" + pages + ")");
        h.setInventory(inv);

        Categories cats = plugin.categories();
        inv.setItem(0, allItem(visible.size()));
        for (Category c : cats.others()) {
            long count = visible.stream().filter(l -> c.filters.get(0).test().test(l.item)).count();
            inv.setItem(c.slot, catItem(c, count, s));
        }

        ItemStack pane = ItemUtil.named(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int slot : new int[]{1, 10, 19, 28, 36, 37, 46, 51}) inv.setItem(slot, pane);

        inv.setItem(45, ItemUtil.named(Material.CHEST, "<g:#ff3b3b:#ff6a6a:b>TWOJE OFERTY</g>",
                List.of("&8» &aKliknij, aby przejść!")));
        inv.setItem(47, searchItem(s));
        inv.setItem(48, pageItem(true, s.page, pages));
        inv.setItem(49, ItemUtil.named(Material.BARRIER, "&cWyjście",
                List.of("&8» &fKliknij, aby zamknąć rynek.")));
        inv.setItem(50, pageItem(false, s.page, pages));
        inv.setItem(52, ItemUtil.named(Material.SUNFLOWER, "<g:#37e8d0:#1fb5a3:b>ODŚWIEŻ</g>",
                List.of("&8» &fKliknij, aby odświeżyć oferty", "&8» &fz aktualnie ustawionym filtrem.")));
        inv.setItem(53, sortItem(s));

        int from = (s.page - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = from + i;
            if (idx >= list.size()) break;
            Listing l = list.get(idx);
            inv.setItem(ITEM_SLOTS[i], listingItem(l, p));
            h.slots.put(ITEM_SLOTS[i], l.id);
        }
        p.openInventory(inv);
    }

    // ================================================================ układ z paczką zasobów

    /** Znaki z paczki: E000 tło, E001 banner, E010-E019 cyfry, E01A ukośnik, F001-F003 przesunięcia. */
    private String rpTitle(int page, int pages) {
        StringBuilder sb = new StringBuilder("\u00A7f\uF001\uE000\uF002\uE001\uF003");
        for (char ch : (page + "/" + pages).toCharArray()) {
            sb.append(ch == '/' ? '\uE01A' : (char) ('\uE010' + (ch - '0')));
        }
        return sb.toString();
    }

    private void openRp(Player p, Session s) {
        List<Listing> visible = plugin.market().visible();
        List<Listing> list = plugin.market().filter(visible, s);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        s.page = Math.max(1, Math.min(s.page, pages));

        MarketHolder h = new MarketHolder(MarketHolder.Type.MARKET, s);
        h.rp = true;
        Inventory inv = Bukkit.createInventory(h, 54, rpTitle(s.page, pages));
        h.setInventory(inv);

        // oferty: kolumny 0-6, rzędy 0-3 (sloty 0-6, 9-15, 18-24, 27-33)
        int from = (s.page - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = from + i;
            if (idx >= list.size()) break;
            Listing l = list.get(idx);
            int slot = (i / 7) * 9 + (i % 7);
            inv.setItem(slot, listingItem(l, p));
            h.slots.put(slot, l.id);
        }

        // przyciski po prawej (ikona w kolumnie 7, etykieta w teksturze, klik działa też w kolumnie 8)
        String saldo = plugin.economy() == null ? "?" : plugin.market().money(plugin.economy().getBalance(p));
        inv.setItem(7, ItemUtil.named(Material.CHEST, "<g:#ff3b3b:#ff6a6a:b>TWOJE OFERTY</g>", List.of(
                "&8» &fSaldo: &a" + saldo,
                "&8» &aKliknij, aby przejść!")));
        inv.setItem(16, sortItem(s, Material.COMPARATOR));
        inv.setItem(25, filterItem(s));
        inv.setItem(34, searchItem(s));

        // kategorie: 45 wszystko, 46-48 pozostałe
        inv.setItem(45, rpCat(plugin.categories().all(), plugin.categories().all().title, Material.NETHER_STAR,
                visible.size(), s.category.all, List.of()));
        List<Category> others = plugin.categories().others();
        for (int i = 0; i < others.size(); i++) {
            Category c = others.get(i);
            long count = visible.stream().filter(l -> c.filters.get(0).test().test(l.item)).count();
            inv.setItem(46 + i, rpCat(c, c.title, c.icon, count, s.category == c, c.filters.stream().map(f -> f.name()).toList()));
        }

        inv.setItem(49, ItemUtil.named(Material.SUNFLOWER, "<g:#37e8d0:#1fb5a3:b>ODŚWIEŻ</g>",
                List.of("&8» &fKliknij, aby odświeżyć oferty", "&8» &fz aktualnie ustawionym filtrem.")));
        inv.setItem(50, ItemUtil.named(Material.BARRIER, "&cWyjście", List.of("&8» &fKliknij, aby zamknąć rynek.")));
        inv.setItem(52, rpArrow(true, s.page, pages));
        inv.setItem(53, rpArrow(false, s.page, pages));
        p.openInventory(inv);
    }

    private ItemStack rpCat(Category c, String title, Material icon, long count, boolean active, List<String> filters) {
        List<String> lore = new ArrayList<>();
        lore.add("&8» &fProduktów w tej kategorii: &f" + count);
        if (!filters.isEmpty()) {
            lore.add("");
            lore.add("&8» " + c.accent + "Filtry (przycisk Filtrowanie):");
            for (String f : filters) lore.add("&8» &f" + f);
        }
        lore.add("");
        lore.add(active ? "&8» &eAktualnie wybrana" : "&8» &aKliknij, aby wybrać kategorię!");
        return ItemUtil.named(icon, title, lore);
    }

    private ItemStack filterItem(Session s) {
        List<String> lore = new ArrayList<>();
        if (s.category.all) {
            lore.add("&8» &fWybierz kategorię na dole,");
            lore.add("&8» &faby móc filtrować przedmioty.");
        } else {
            lore.add("&8» &fKategoria: &e" + Text.strip(Text.color(s.category.title)));
            lore.add("");
            for (int i = 0; i < s.category.filters.size(); i++)
                lore.add("&8» " + (i == s.filter ? "&e" : "&f") + s.category.filters.get(i).name());
            lore.add("");
            lore.add("&8» &aLEWY &7- następny filtr");
            lore.add("&8» &aPRAWY &7- poprzedni filtr");
        }
        return ItemUtil.named(Material.HOPPER, "<g:#ffffff:#b8c0c8:b>FILTROWANIE</g>", lore);
    }

    private ItemStack rpArrow(boolean prev, int page, int pages) {
        boolean can = prev ? page > 1 : page < pages;
        List<String> lore = new ArrayList<>();
        lore.add("&8» &fAktualna strona: &f" + page + "/" + pages);
        if (can) lore.add("&8» &aKliknij, aby przejść w " + (prev ? "lewo" : "prawo") + "!");
        else lore.add("&8» &cTo jest " + (prev ? "pierwsza" : "ostatnia") + " strona.");
        return ItemUtil.named(Material.ARROW, (can ? "&a" : "&c") + (prev ? "« Poprzednia strona" : "Następna strona »"), lore);
    }

    private ItemStack allItem(int count) {
        return ItemUtil.named(Material.NETHER_STAR, plugin.categories().all().title, List.of(
                "&8» &fWszystkie wystawione przedmioty",
                "&8» &fbez podziału na kategorie.",
                "",
                "&8» &fOfert: &f" + count,
                "",
                "&8» &aKliknij, aby otworzyć cały rynek!"));
    }

    private ItemStack catItem(Category c, long count, Session s) {
        List<String> lore = new ArrayList<>();
        lore.add("&8» &fProduktów w tej kategorii: &f" + count);
        lore.add("");
        lore.add("&8» " + c.accent + "Dostępne filtry:");
        boolean active = s.category == c;
        for (int i = 0; i < c.filters.size(); i++) {
            lore.add("&8» " + (active && i == s.filter ? "&e" : "&f") + c.filters.get(i).name());
        }
        lore.add("");
        lore.add("&8» &aKliknij, aby wybrać ten filtr!");
        return ItemUtil.named(c.icon, c.title, lore);
    }

    private ItemStack searchItem(Session s) {
        List<String> lore = new ArrayList<>(List.of(
                "&8» &fWyszukaj przedmioty według",
                "&8» &fdostępnego systemu wyszukiwania!",
                "",
                "&8» &fLimit wyszukanych produktów wynosi: &f"
                        + plugin.getConfig().getInt("settings.search-limit", 300),
                "&8» &aKliknij, aby wyszukać!"));
        if (s.search != null && !s.search.isBlank()) {
            lore.add("");
            lore.add("&8» &fAktualne wyszukiwanie: &e" + s.search);
            lore.add("&8» &cKliknij PRAWYM, aby wyczyścić!");
        }
        return ItemUtil.named(Material.COMPASS, "<g:#3a7bd5:#00d2ff:b>WYSZUKAJ</g>", lore);
    }

    private ItemStack pageItem(boolean prev, int page, int pages) {
        boolean can = prev ? page > 1 : page < pages;
        List<String> lore = new ArrayList<>();
        lore.add("&8» &fAktualna strona: &f" + page + "/" + pages);
        if (can) lore.add("&8» &aKliknij, aby przejść w " + (prev ? "lewo" : "prawo") + "!");
        else lore.add("&8» &cTo jest " + (prev ? "pierwsza" : "ostatnia") + " strona.");
        String name = (can ? "&a" : "&c") + (prev ? "« Poprzednia strona" : "Następna strona »");
        return ItemUtil.named(prev ? Material.RED_DYE : Material.LIME_DYE, name, lore);
    }

    private ItemStack sortItem(Session s) {
        return sortItem(s, Material.HOPPER);
    }

    private ItemStack sortItem(Session s, Material icon) {
        List<String> lore = new ArrayList<>();
        lore.add("&8» &fWyświetlaj według:");
        for (Sort so : Sort.values()) lore.add("&8» " + (so == s.sort ? "&e" : "&f") + so.label);
        lore.add("");
        lore.add("&8» &aKliknij PRAWYM, aby przełączyć!");
        return ItemUtil.named(icon, "<g:#ffffff:#b8c0c8:b>SORTOWANIE</g>", lore);
    }

    private ItemStack listingItem(Listing l, Player viewer) {
        long left = l.expiresAt - System.currentTimeMillis();
        List<String> extra = new ArrayList<>();
        extra.add("");
        extra.add("&8» &fCena: &a" + plugin.market().money(l.price));
        extra.add("&8» &fSprzedający: &e" + l.sellerName);
        extra.add("&8» &fWygasa za: &e" + TimeUtil.format(left));
        extra.add("");
        extra.add(l.seller.equals(viewer.getUniqueId()) ? "&8» &7To jest twoja oferta." : "&8» &aKliknij, aby kupić!");
        return ItemUtil.withLore(l.item, extra);
    }
}
