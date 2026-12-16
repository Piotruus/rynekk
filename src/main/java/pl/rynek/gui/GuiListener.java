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
            if (!p.isOnline()) return;
            plugin.market().deliverPending(p);
            String url = plugin.getConfig().getString("gui.resource-pack.url", "");
            if (plugin.getConfig().getBoolean("gui.resource-pack.send-on-join", false) && !url.isBlank()) {
                String sha = plugin.getConfig().getString("gui.resource-pack.sha1", "").trim();
                if (sha.length() == 40) {
                    byte[] hash = new byte[20];
                    for (int i = 0; i < 20; i++) hash[i] = (byte) Integer.parseInt(sha.substring(i * 2, i * 2 + 2), 16);
                    p.setResourcePack(url, hash);
                } else {
                    p.setResourcePack(url);
                }
            }
        }, 40L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.removeSession(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ rynek

    private void market(Player p, MarketHolder h, int slot, ClickType ct) {
        if (h.rp) {
            marketRp(p, h, slot, ct);
            return;
        }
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

    // ------------------------------------------------------------------ rynek (układ z paczką)

    private void marketRp(Player p, MarketHolder h, int slot, ClickType ct) {
        Session s = h.session;
        int row = slot / 9, col = slot % 9;

        if (row < 4 && col <= 6) {                       // oferty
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
            return;
        }
        if (row < 4) {                                    // przyciski po prawej (kolumny 7 i 8)
            click(p);
            switch (row) {
                case 0 -> run(() -> plugin.offersGui().open(p));
                case 1 -> {
                    s.sort = ct.isRightClick() ? s.sort.prev() : s.sort.next();
                    s.page = 1;
                    run(() -> plugin.marketGui().open(p, s));
                }
                case 2 -> {
                    if (!s.category.all) {
                        int n = s.category.filters.size();
                        s.filter = (s.filter + (ct.isRightClick() ? -1 : 1) + n) % n;
                        s.page = 1;
                        run(() -> plugin.marketGui().open(p, s));
                    }
                }
                default -> {
                    if (ct.isRightClick() && s.search != null) {
                        s.search = null;
                        s.page = 1;
                        run(() -> plugin.marketGui().open(p, s));
                    } else {
                        run(() -> plugin.searchListener().begin(p, s));
                    }
                }
            }
            return;
        }
        if (row == 5) {
            if (slot >= 45 && slot <= 48) {               // kategorie
                if (slot == 45) {
                    s.category = plugin.categories().all();
                } else {
                    int idx = slot - 46;
                    if (idx >= plugin.categories().others().size()) return;
                    s.category = plugin.categories().others().get(idx);
                }
                s.filter = 0;
                s.page = 1;
                click(p);
                run(() -> plugin.marketGui().open(p, s));
            } else if (slot == 49) {
                click(p);
                run(() -> plugin.marketGui().open(p, s));
            } else if (slot == 50) {
                run(p::closeInventory);
            } else if (slot == 52) {
                if (s.page > 1) {
                    s.page--;
                    click(p);
                    run(() -> plugin.marketGui().open(p, s));
                }
            } else if (slot == 53) {
                s.page++;
                click(p);
                run(() -> plugin.marketGui().open(p, s));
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
