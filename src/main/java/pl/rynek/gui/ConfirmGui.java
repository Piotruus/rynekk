package pl.rynek.gui;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Listing;
import pl.rynek.market.Session;
import pl.rynek.util.ItemUtil;

import java.util.List;

/** Potwierdzenie zakupu: Potwierdź (zielone, sloty 10-12) lub Anuluj (czerwone, sloty 14-16). */
public final class ConfirmGui {
    public static final int[] CONFIRM_SLOTS = {10, 11, 12};
    public static final int[] CANCEL_SLOTS = {14, 15, 16};

    private final RynekPlugin plugin;

    public ConfirmGui(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p, Session s, Listing l) {
        MarketHolder h = new MarketHolder(MarketHolder.Type.CONFIRM, s);
        h.target = l.id;
        Inventory inv = Bukkit.createInventory(h, 27, "Potwierdzenie zakupu");
        h.setInventory(inv);

        ItemStack pane = ItemUtil.named(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 27; i++) inv.setItem(i, pane);

        inv.setItem(13, ItemUtil.withLore(l.item, List.of(
                "",
                "&8» &fCena: &a" + plugin.market().money(l.price),
                "&8» &fSprzedający: &e" + l.sellerName)));

        Economy eco = plugin.economy();
        String balance = eco == null ? "?" : plugin.market().money(eco.getBalance(p));
        ItemStack yes = ItemUtil.named(Material.LIME_STAINED_GLASS_PANE, "&a&lPOTWIERDŹ", List.of(
                "&8» &fKliknij, aby kupić za &a" + plugin.market().money(l.price),
                "&8» &fTwoje saldo: &e" + balance));
        ItemStack no = ItemUtil.named(Material.RED_STAINED_GLASS_PANE, "&c&lANULUJ", List.of(
                "&8» &fKliknij, aby wrócić do rynku."));
        for (int slot : CONFIRM_SLOTS) inv.setItem(slot, yes);
        for (int slot : CANCEL_SLOTS) inv.setItem(slot, no);
        p.openInventory(inv);
    }
}
