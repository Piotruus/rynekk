package pl.rynek.market;

import java.util.Comparator;

public enum Sort {
    NONE("Brak motywu"),
    PRICE_DESC("Najwyższej ceny"),
    PRICE_ASC("Najniższej ceny"),
    NEWEST("Najnowsze"),
    OLDEST("Najstarsze");

    public final String label;

    Sort(String label) { this.label = label; }

    public Sort next() {
        Sort[] v = values();
        return v[(ordinal() + 1) % v.length];
    }

    public Sort prev() {
        Sort[] v = values();
        return v[(ordinal() + v.length - 1) % v.length];
    }

    public Comparator<Listing> comparator() {
        switch (this) {
            case PRICE_DESC: return Comparator.comparingDouble((Listing l) -> l.price).reversed();
            case PRICE_ASC: return Comparator.comparingDouble((Listing l) -> l.price);
            case NEWEST: return Comparator.comparingLong((Listing l) -> l.createdAt).reversed();
            case OLDEST: return Comparator.comparingLong((Listing l) -> l.createdAt);
            default:
                return Comparator.comparing((Listing l) -> l.item.getType().name())
                        .thenComparingDouble(l -> l.price);
        }
    }
}
