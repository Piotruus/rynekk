package pl.rynek.gui;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Category;
import pl.rynek.market.Listing;
import pl.rynek.market.Session;

import java.util.UUID;

public final class GuiListener implements Listener {
    private final RynekPlugin plugin;

    public GuiListener(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    private void run(Runnable r) {
        Bukkit.getScheduler().runTask(plugin, r);
    }

    private void click(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getInventory();
        if (!(top.getHolder() instanceof MarketHolder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(top)) return;

        int slot = e.getSlot();
        ClickType ct = e.getClick();
        switch (h.type) {
            case MARKET -> market(p, h, slot, ct);
            case OFFERS -> offers(p, h, slot);
            case CONFIRM -> confirm(p, h, slot);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof MarketHolder) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) plugin.market().deliverPending(p);
        }, 40L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.removeSession(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ rynek

    private void market(Player p, MarketHolder h, int slot, ClickType ct) {
        Session s = h.session;
        switch (slot) {
            case 0 -> {
                s.category = plugin.categories().all();
                s.filter = 0;
                s.page = 1;
                click(p);
                run(() -> plugin.marketGui().open(p, s));
            }
            case 45 -> {
                click(p);
                run(() -> plugin.offersGui().open(p));
            }
            case 47 -> {
                click(p);
                if (ct.isRightClick() && s.search != null) {
                    s.search = null;
                    s.page = 1;
                    run(() -> plugin.marketGui().open(p, s));
                } else {
                    run(() -> plugin.searchListener().begin(p, s));
                }
            }
            case 48 -> {
                if (s.page > 1) {
                    s.page--;
                    click(p);
                    run(() -> plugin.marketGui().open(p, s));
                }
            }
            case 49 -> run(p::closeInventory);
            case 50 -> {
                s.page++;
                click(p);
                run(() -> plugin.marketGui().open(p, s));
            }
            case 52 -> {
                click(p);
                run(() -> plugin.marketGui().open(p, s));
            }
            case 53 -> {
                if (ct.isRightClick()) {
                    s.sort = s.sort.next();
                    s.page = 1;
                    click(p);
                    run(() -> plugin.marketGui().open(p, s));
                }
            }
            default -> {
                Category c = plugin.categories().bySlot(slot);
                if (c != null) {
                    if (s.category == c) {
                        int n = c.filters.size();
                        s.filter = (s.filter + (ct.isRightClick() ? -1 : 1) + n) % n;
                    } else {
                        s.category = c;
                        s.filter = 0;
                    }
                    s.page = 1;
                    click(p);
                    run(() -> plugin.marketGui().open(p, s));
                    return;
                }
                UUID id = h.slots.get(slot);
                if (id == null) return;
                Listing l = plugin.market().get(id);
                if (l == null || !l.isVisible(System.currentTimeMillis())) {
                    plugin.messages().title(p, "unavailable");
                    run(() -> plugin.marketGui().open(p, s));
                    return;
                }
                if (l.seller.equals(p.getUniqueId())) {
                    plugin.messages().title(p, "own-offer");
                    return;
                }
                click(p);
                run(() -> plugin.confirmGui().open(p, s, l));
            }
        }
    }

    // ------------------------------------------------------------------ twoje oferty

    private void offers(Player p, MarketHolder h, int slot) {
        if (slot == 49) {
            click(p);
            run(() -> plugin.marketGui().open(p, plugin.session(p)));
            return;
        }
        UUID id = h.slots.get(slot);
        if (id == null) return;
        run(() -> {
            plugin.market().returnToOwner(p, id);
            plugin.offersGui().open(p);
        });
    }

    // ------------------------------------------------------------------ potwierdzenie

    private void confirm(Player p, MarketHolder h, int slot) {
        for (int s : ConfirmGui.CONFIRM_SLOTS) {
            if (s == slot) {
                UUID id = h.target;
                run(() -> {
                    p.closeInventory();
                    plugin.market().buy(p, id);
                });
                return;
            }
        }
        for (int s : ConfirmGui.CANCEL_SLOTS) {
            if (s == slot) {
                click(p);
                run(() -> plugin.marketGui().open(p, h.session));
                return;
            }
        }
    }
}
