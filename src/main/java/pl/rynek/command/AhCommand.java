package pl.rynek.command;

import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.rynek.RynekPlugin;
import pl.rynek.market.Listing;
import pl.rynek.util.PriceUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /ah, /rynek, /ah sell <cena>, /rynek sprzedaj <cena>, /ah open, /ah oferty, /ah reload */
public final class AhCommand implements CommandExecutor, TabCompleter {
    private final RynekPlugin plugin;

    public AhCommand(RynekPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("rynek.admin")) {
                plugin.messages().send(sender, "no-permission");
                return true;
            }
            plugin.reloadAll();
            plugin.messages().send(sender, "reloaded");
            return true;
        }
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "players-only");
            return true;
        }
        if (!p.hasPermission("rynek.use")) {
            plugin.messages().send(p, "no-permission");
            return true;
        }
        if (args.length == 0) {
            open(p);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "sell", "sprzedaj", "wystaw" -> sell(p, args);
            case "open", "otworz", "otwórz" -> open(p);
            case "oferty", "offers" -> plugin.offersGui().open(p);
            default -> plugin.messages().send(p, "usage");
        }
        return true;
    }

    private void open(Player p) {
        plugin.marketGui().open(p, plugin.newSession(p));
    }

    private void sell(Player p, String[] args) {
        if (args.length < 2) {
            plugin.messages().send(p, "usage-sell");
            return;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            plugin.messages().send(p, "no-item");
            return;
        }

        double price;
        try {
            price = PriceUtil.parse(args[1]);
        } catch (NumberFormatException ex) {
            plugin.messages().send(p, "invalid-price");
            return;
        }
        double min = plugin.getConfig().getDouble("settings.min-price", 1);
        double max = plugin.getConfig().getDouble("settings.max-price", 1_000_000_000_000.0);
        if (price < min || price > max) {
            plugin.messages().send(p, "price-range", "{min}", PriceUtil.format(min), "{max}", PriceUtil.format(max));
            return;
        }
        if (plugin.getConfig().getBoolean("settings.block-creative", true) && p.getGameMode() == GameMode.CREATIVE) {
            plugin.messages().send(p, "creative-blocked");
            return;
        }
        if (plugin.market().isBlacklisted(hand)) {
            plugin.messages().send(p, "blacklisted");
            return;
        }
        int limit = plugin.market().maxListings(p);
        if (plugin.market().activeCount(p.getUniqueId()) >= limit) {
            plugin.messages().send(p, "limit-reached", "{limit}", String.valueOf(limit));
            return;
        }

        ItemStack toSell = hand.clone();
        p.getInventory().setItemInMainHand(null);
        Listing l = plugin.market().create(p, toSell, price);

        plugin.messages().send(p, "listed", plugin.market().ph(l));
        long delay = plugin.getConfig().getLong("settings.listing-delay-seconds", 10);
        if (delay > 0) plugin.messages().send(p, "listed-delay", "{seconds}", String.valueOf(delay));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("sell", "sprzedaj", "open", "oferty"))
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
            if (sender.hasPermission("rynek.admin") && "reload".startsWith(args[0].toLowerCase(Locale.ROOT))) out.add("reload");
        } else if (args.length == 2 && List.of("sell", "sprzedaj", "wystaw").contains(args[0].toLowerCase(Locale.ROOT))) {
            out.addAll(List.of("1k", "10k", "100k", "1m"));
        }
        return out;
    }
}
