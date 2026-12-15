package pl.rynek.market;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class Listing {
    public enum State { ACTIVE, EXPIRED }

    public final UUID id;
    public final UUID seller;
    public final String sellerName;
    public final ItemStack item;
    public final double price;
    public final long createdAt;
    public final long visibleAt;
    public long expiresAt;
    public State state = State.ACTIVE;

    public Listing(UUID id, UUID seller, String sellerName, ItemStack item, double price,
                   long createdAt, long visibleAt, long expiresAt) {
        this.id = id;
        this.seller = seller;
        this.sellerName = sellerName;
        this.item = item;
        this.price = price;
        this.createdAt = createdAt;
        this.visibleAt = visibleAt;
        this.expiresAt = expiresAt;
    }

    /** Widoczna na rynku (po opóźnieniu, przed wygaśnięciem). */
    public boolean isVisible(long now) {
        return state == State.ACTIVE && now >= visibleAt && now < expiresAt;
    }
}
