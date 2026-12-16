package pl.rynek.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import pl.rynek.market.Session;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MarketHolder implements InventoryHolder {
    public enum Type { MARKET, OFFERS, CONFIRM }

    public final Type type;
    public final Session session;
    /** slot -> id oferty */
    public final Map<Integer, UUID> slots = new HashMap<>();
    public UUID target;
    /** true = układ z paczką zasobów */
    public boolean rp;
    private Inventory inventory;

    public MarketHolder(Type type, Session session) {
        this.type = type;
        this.session = session;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
