package pl.rynek;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import pl.rynek.command.AhCommand;
import pl.rynek.gui.ConfirmGui;
import pl.rynek.gui.GuiListener;
import pl.rynek.gui.MarketGui;
import pl.rynek.gui.OffersGui;
import pl.rynek.gui.SearchListener;
import pl.rynek.market.Categories;
import pl.rynek.market.MarketManager;
import pl.rynek.market.Session;
import pl.rynek.util.Messages;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RynekPlugin extends JavaPlugin {
    private Economy economy;
    private Messages messages;
    private Categories categories;
    private MarketManager market;
    private MarketGui marketGui;
    private OffersGui offersGui;
    private ConfirmGui confirmGui;
    private SearchListener searchListener;
    private final Map<UUID, Session> sessions = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        messages = new Messages(this);
        categories = new Categories(this);
        market = new MarketManager(this);
        market.load();

        marketGui = new MarketGui(this);
        offersGui = new OffersGui(this);
        confirmGui = new ConfirmGui(this);
        searchListener = new SearchListener(this);

        AhCommand cmd = new AhCommand(this);
        getCommand("ah").setExecutor(cmd);
        getCommand("ah").setTabCompleter(cmd);

        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);
        Bukkit.getPluginManager().registerEvents(searchListener, this);

        market.startTasks();

        // Dostawca ekonomii może się zarejestrować dopiero po załadowaniu wszystkich pluginów
        Bukkit.getScheduler().runTask(this, () -> {
            if (economy() == null) getLogger().severe("Nie znaleziono ekonomii Vault! Zakup/sprzedaż nie będą działać.");
        });
    }

    @Override
    public void onDisable() {
        if (market != null) market.shutdown();
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        categories = new Categories(this);
    }

    public boolean rpMode() {
        return getConfig().getString("gui.style", "classic").equalsIgnoreCase("resourcepack");
    }

    public Economy economy() {
        if (economy == null) {
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) economy = rsp.getProvider();
        }
        return economy;
    }

    /** Nowa sesja przeglądania (zachowuje wybrane sortowanie). */
    public Session newSession(Player p) {
        Session old = sessions.get(p.getUniqueId());
        Session s = new Session(categories.all());
        if (old != null) s.sort = old.sort;
        sessions.put(p.getUniqueId(), s);
        return s;
    }

    public Session session(Player p) {
        return sessions.computeIfAbsent(p.getUniqueId(), k -> new Session(categories.all()));
    }

    public void removeSession(UUID id) {
        sessions.remove(id);
    }

    public Messages messages() { return messages; }
    public Categories categories() { return categories; }
    public MarketManager market() { return market; }
    public MarketGui marketGui() { return marketGui; }
    public OffersGui offersGui() { return offersGui; }
    public ConfirmGui confirmGui() { return confirmGui; }
    public SearchListener searchListener() { return searchListener; }
}
