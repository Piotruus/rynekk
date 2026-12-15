package pl.rynek.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Listing;
import pl.rynek.util.ItemUtil;
import pl.rynek.util.TimeUtil;

import java.util.ArrayList;
import java.util.List;

/** "Rynek – twoje oferty": własne oferty (aktywne, oczekujące i wygasłe). Powrót w slocie 49. */
public final class OffersGui {
    private final RynekPlugin plugin;

    public OffersGui(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player p) {
        MarketHolder h = new MarketHolder(MarketHolder.Type.OFFERS, plugin.session(p));
        Inventory inv = Bukkit.createInventory(h, 54, "Rynek – twoje oferty");
        h.setInventory(inv);

        List<Listing> mine = plugin.market().own(p.getUniqueId());
        long now = System.currentTimeMillis();
        for (int i = 0; i < Math.min(45, mine.size()); i++) {
            Listing l = mine.get(i);
            List<String> extra = new ArrayList<>();
            extra.add("");
            extra.add("&8» &fCena: &a" + plugin.market().money(l.price));
            if (l.state == Listing.State.EXPIRED) {
                extra.add("&8» &fStatus: &cWygasła");
                extra.add("");
                extra.add("&8» &aKliknij, aby odebrać przedmiot!");
            } else {
                if (now < l.visibleAt) extra.add("&8» &fStatus: &eOczekuje (" + TimeUtil.format(l.visibleAt - now) + ")");
                else extra.add("&8» &fStatus: &aNa rynku");
                extra.add("&8» &fWygasa za: &e" + TimeUtil.format(l.expiresAt - now));
                extra.add("");
                extra.add("&8» &cKliknij, aby wycofać ofertę!");
            }
            inv.setItem(i, ItemUtil.withLore(l.item, extra));
            h.slots.put(i, l.id);
        }
        inv.setItem(49, ItemUtil.named(Material.BARRIER, "&cPowrót",
                List.of("&8» &fKliknij, aby wrócić do rynku.")));
        p.openInventory(inv);
    }
}
