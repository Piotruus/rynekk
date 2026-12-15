package pl.rynek.market;

/** Stan przeglądania rynku przez gracza (kategoria, filtr, sortowanie, strona, wyszukiwanie). */
public final class Session {
    public Category category;
    public int filter = 0;
    public Sort sort = Sort.NONE;
    public int page = 1;
    public String search;

    public Session(Category category) {
        this.category = category;
    }
}
