package pl.rynek.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Session;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Wyszukiwanie: gracz wpisuje frazę na czacie (wiadomość nie trafia do innych). */
public final class SearchListener implements Listener {
    private final RynekPlugin plugin;
    private final Map<UUID, Session> waiting = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> timeouts = new ConcurrentHashMap<>();

    public SearchListener(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    public void begin(Player p, Session s) {
        p.closeInventory();
        waiting.put(p.getUniqueId(), s);
        plugin.messages().send(p, "search-prompt");
        long ticks = plugin.getConfig().getLong("settings.search-timeout-seconds", 30) * 20L;
        BukkitTask old = timeouts.put(p.getUniqueId(), Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (waiting.remove(p.getUniqueId()) != null) {
                timeouts.remove(p.getUniqueId());
                plugin.messages().send(p, "search-timeout");
            }
        }, ticks));
        if (old != null) old.cancel();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        if (!waiting.containsKey(p.getUniqueId())) return;
        e.setCancelled(true);
        String msg = e.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> finish(p, msg));
    }

    private void finish(Player p, String msg) {
        Session s = waiting.remove(p.getUniqueId());
        BukkitTask t = timeouts.remove(p.getUniqueId());
        if (t != null) t.cancel();
        if (s == null || !p.isOnline()) return;

        if (msg.equalsIgnoreCase("anuluj") || msg.equalsIgnoreCase("cancel") || msg.isEmpty()) {
            plugin.messages().send(p, "search-cancelled");
        } else {
            s.search = msg.length() > 32 ? msg.substring(0, 32) : msg;
            s.page = 1;
        }
        plugin.marketGui().open(p, s);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        waiting.remove(id);
        BukkitTask t = timeouts.remove(id);
        if (t != null) t.cancel();
    }
}
