package pl.rynek.market;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.function.Predicate;

public final class Category {
    public record Filter(String name, Predicate<ItemStack> test) {}

    public final String id;
    public final int slot;
    public final Material icon;
    public final String title;
    public final String accent;
    public final List<Filter> filters;
    public final boolean all;

    public Category(String id, int slot, Material icon, String title, String accent, List<Filter> filters, boolean all) {
        this.id = id;
        this.slot = slot;
        this.icon = icon;
        this.title = title;
        this.accent = accent;
        this.filters = filters;
        this.all = all;
    }
}
