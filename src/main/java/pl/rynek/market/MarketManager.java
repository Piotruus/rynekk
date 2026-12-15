package pl.rynek.market;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachmentInfo;
import pl.rynek.RynekPlugin;
import pl.rynek.util.ItemUtil;
import pl.rynek.util.PriceUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Cała logika rynku. Wywoływać wyłącznie z głównego wątku. */
public final class MarketManager {
    private final RynekPlugin plugin;
    private final Map<UUID, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, List<String>> pending = new HashMap<>();
    private final File file;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> new Thread(r, "Rynek-IO"));

    public MarketManager(RynekPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "listings.yml");
    }

    // ------------------------------------------------------------------ zapis / odczyt

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection ls = y.getConfigurationSection("listings");
        if (ls != null) {
            for (String key : ls.getKeys(false)) {
                try {
                    ConfigurationSection c = ls.getConfigurationSection(key);
                    if (c == null) continue;
                    ItemStack item = c.getItemStack("item");
                    if (item == null) continue;
                    Listing l = new Listing(UUID.fromString(key), UUID.fromString(c.getString("seller", "")),
                            c.getString("sellerName", "?"), item, c.getDouble("price"),
                            c.getLong("created"), c.getLong("visibleAt"), c.getLong("expiresAt"));
                    if ("EXPIRED".equals(c.getString("state"))) l.state = Listing.State.EXPIRED;
                    listings.put(l.id, l);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Nie udało się wczytać oferty " + key + ": " + ex.getMessage());
                }
            }
        }
        ConfigurationSection ps = y.getConfigurationSection("pending");
        if (ps != null) {
            for (String key : ps.getKeys(false)) {
                try {
                    pending.put(UUID.fromString(key), new ArrayList<>(ps.getStringList(key)));
                } catch (IllegalArgumentException ignored) { }
            }
        }
        plugin.getLogger().info("Wczytano ofert: " + listings.size());
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Listing l : listings.values()) {
            String p = "listings." + l.id;
            y.set(p + ".seller", l.seller.toString());
            y.set(p + ".sellerName", l.sellerName);
            y.set(p + ".item", l.item);
            y.set(p + ".price", l.price);
            y.set(p + ".created", l.createdAt);
            y.set(p + ".visibleAt", l.visibleAt);
            y.set(p + ".expiresAt", l.expiresAt);
            y.set(p + ".state", l.state.name());
        }
        for (Map.Entry<UUID, List<String>> e : pending.entrySet()) {
            if (!e.getValue().isEmpty()) y.set("pending." + e.getKey(), e.getValue());
        }
        String data = y.saveToString();
        io.execute(() -> write(data));
    }

    private void write(String data) {
        try {
            file.getParentFile().mkdirs();
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            Files.writeString(tmp.toPath(), data, StandardCharsets.UTF_8);
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            plugin.getLogger().severe("Nie można zapisać listings.yml: " + ex.getMessage());
        }
    }

    public void shutdown() {
        save();
        io.shutdown();
        try {
            io.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    public void startTasks() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickExpiry, 200L, 200L);
    }

    // ------------------------------------------------------------------ zapytania

    public Listing get(UUID id) {
        return listings.get(id);
    }

    public List<Listing> visible() {
        long now = System.currentTimeMillis();
        return listings.values().stream().filter(l -> l.isVisible(now)).collect(Collectors.toList());
    }

    public List<Listing> own(UUID player) {
        return listings.values().stream()
                .filter(l -> l.seller.equals(player))
                .sorted(Comparator.comparingLong((Listing l) -> l.createdAt).reversed())
                .collect(Collectors.toList());
    }

    public int activeCount(UUID player) {
        return (int) listings.values().stream()
                .filter(l -> l.seller.equals(player) && l.state == Listing.State.ACTIVE).count();
    }

    public List<Listing> filter(List<Listing> visible, Session s) {
        Predicate<ItemStack> f;
        if (s.category.all || s.filter >= s.category.filters.size()) f = i -> true;
        else f = s.category.filters.get(s.filter).test();

        Stream<Listing> st = visible.stream().filter(l -> f.test(l.item));
        boolean searching = s.search != null && !s.search.isBlank();
        if (searching) st = st.filter(l -> ItemUtil.matches(l.item, s.search));
        List<Listing> out = st.sorted(s.sort.comparator()).collect(Collectors.toList());
        if (searching) {
            int lim = plugin.getConfig().getInt("settings.search-limit", 300);
            if (out.size() > lim) out = new ArrayList<>(out.subList(0, lim));
        }
        return out;
    }

    public int maxListings(Player p) {
        int max = plugin.getConfig().getInt("settings.default-max-listings", 10);
        for (PermissionAttachmentInfo pai : p.getEffectivePermissions()) {
            String perm = pai.getPermission();
            if (pai.getValue() && perm.startsWith("rynek.limit.")) {
                try {
                    max = Math.max(max, Integer.parseInt(perm.substring(12)));
                } catch (NumberFormatException ignored) { }
            }
        }
        return max;
    }

    public boolean isBlacklisted(ItemStack item) {
        for (String s : plugin.getConfig().getStringList("blacklist.materials")) {
            Material m = Material.matchMaterial(s);
            if (m != null && m == item.getType()) return true;
        }
        String text = ItemUtil.searchText(item);
        for (String k : plugin.getConfig().getStringList("blacklist.name-keywords")) {
            if (!k.isBlank() && text.contains(k.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    public String money(double v) {
        return PriceUtil.format(v) + plugin.getConfig().getString("settings.currency-symbol", "$");
    }

    public String[] ph(Listing l) {
        return new String[]{
                "{amount}", String.valueOf(l.item.getAmount()),
                "{name}", ItemUtil.name(l.item),
                "{price}", PriceUtil.small(l.price),
                "{price_raw}", money(l.price),
                "{seller}", l.sellerName
        };
    }

    // ------------------------------------------------------------------ operacje

    public Listing create(Player p, ItemStack item, double price) {
        long now = System.currentTimeMillis();
        long delay = plugin.getConfig().getLong("settings.listing-delay-seconds", 10) * 1000L;
        long dur = (long) (plugin.getConfig().getDouble("settings.listing-duration-hours", 24) * 3_600_000.0);
        Listing l = new Listing(UUID.randomUUID(), p.getUniqueId(), p.getName(), item, price, now, now + delay, now + delay + dur);
        listings.put(l.id, l);
        save();

        if (plugin.getConfig().getBoolean("settings.broadcast-listing", true)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Listing cur = listings.get(l.id);
                if (cur != null && cur.state == Listing.State.ACTIVE) {
                    String[] ph = ph(l);
                    String[] all = Arrays.copyOf(ph, ph.length + 2);
                    all[ph.length] = "{player}";
                    all[ph.length + 1] = l.sellerName;
                    String msg = plugin.messages().get("broadcast", all);
                    if (!msg.isEmpty()) Bukkit.broadcastMessage(msg);
                }
            }, delay / 50L);
        }
        return l;
    }

    public void buy(Player buyer, UUID id) {
        Listing l = listings.get(id);
        long now = System.currentTimeMillis();
        if (l == null || !l.isVisible(now)) {
            plugin.messages().title(buyer, "unavailable");
            buyer.playSound(buyer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return;
        }
        if (l.seller.equals(buyer.getUniqueId())) {
            plugin.messages().title(buyer, "own-offer");
            return;
        }
        Economy eco = plugin.economy();
        if (eco == null) {
            plugin.messages().send(buyer, "economy-missing");
            return;
        }
        if (!eco.has(buyer, l.price)) {
            plugin.messages().title(buyer, "no-money", ph(l));
            buyer.playSound(buyer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return;
        }
        if (!ItemUtil.hasSpace(buyer, l.item)) {
            plugin.messages().title(buyer, "full-inventory");
            buyer.playSound(buyer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return;
        }
        EconomyResponse r = eco.withdrawPlayer(buyer, l.price);
        if (!r.transactionSuccess()) {
            plugin.messages().title(buyer, "error");
            return;
        }

        listings.remove(id);
        ItemUtil.give(buyer, l.item.clone());

        double tax = plugin.getConfig().getDouble("settings.sale-tax-percent", 0);
        double payout = Math.round(l.price * (1.0 - tax / 100.0) * 100.0) / 100.0;
        OfflinePlayer seller = Bukkit.getOfflinePlayer(l.seller);
        EconomyResponse dr = eco.depositPlayer(seller, payout);
        if (!dr.transactionSuccess()) {
            plugin.getLogger().severe("Nie udało się wypłacić " + payout + " graczowi " + l.sellerName);
        }

        notifySeller(l.seller, "sold", ph(l));
        plugin.messages().title(buyer, "bought", ph(l));
        buyer.playSound(buyer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
        save();
        plugin.getLogger().info(buyer.getName() + " kupił " + l.item.getAmount() + "x " + l.item.getType()
                + " od " + l.sellerName + " za " + l.price);
    }

    /** Wycofanie aktywnej oferty albo odebranie wygasłej. */
    public boolean returnToOwner(Player p, UUID id) {
        Listing l = listings.get(id);
        if (l == null || !l.seller.equals(p.getUniqueId())) {
            plugin.messages().title(p, "unavailable");
            return false;
        }
        if (!ItemUtil.hasSpace(p, l.item)) {
            plugin.messages().title(p, "full-inventory");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return false;
        }
        boolean expired = l.state == Listing.State.EXPIRED;
        listings.remove(id);
        ItemUtil.give(p, l.item.clone());
        plugin.messages().title(p, expired ? "claimed" : "withdrawn", ph(l));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1f);
        save();
        return true;
    }

    public void tickExpiry() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Listing l : listings.values()) {
            if (l.state == Listing.State.ACTIVE && now >= l.expiresAt) {
                l.state = Listing.State.EXPIRED;
                changed = true;
                notifySeller(l.seller, "expired", ph(l));
            }
        }
        if (changed) save();
    }

    /** Wiadomość do sprzedającego - od razu albo po wejściu na serwer. */
    private void notifySeller(UUID seller, String key, String... kv) {
        String msg = plugin.messages().get(key, kv);
        if (msg.isEmpty()) return;
        Player online = Bukkit.getPlayer(seller);
        if (online != null) {
            online.sendMessage(msg);
            online.playSound(online.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        } else {
            pending.computeIfAbsent(seller, k -> new ArrayList<>()).add(msg);
        }
    }

    public void deliverPending(Player p) {
        List<String> msgs = pending.remove(p.getUniqueId());
        if (msgs != null && !msgs.isEmpty()) {
            for (String m : msgs) p.sendMessage(m);
            save();
            return;
        }
        long expired = listings.values().stream()
                .filter(l -> l.seller.equals(p.getUniqueId()) && l.state == Listing.State.EXPIRED).count();
        if (expired > 0) plugin.messages().send(p, "offers-waiting", "{count}", String.valueOf(expired));
    }
}
