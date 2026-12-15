package pl.rynek.util;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import pl.rynek.RynekPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class Messages {
    private final RynekPlugin plugin;
    private YamlConfiguration cfg;

    public Messages(RynekPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File f = new File(plugin.getDataFolder(), "messages.yml");
        if (!f.exists()) plugin.saveResource("messages.yml", false);
        cfg = YamlConfiguration.loadConfiguration(f);
        InputStream in = plugin.getResource("messages.yml");
        if (in != null) cfg.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
    }

    /** kv = {"{klucz}", "wartość", ...} */
    public String get(String path, String... kv) {
        String s = cfg.getString(path);
        if (s == null) return "";
        for (int i = 0; i + 1 < kv.length; i += 2) s = s.replace(kv[i], kv[i + 1]);
        return Text.color(s);
    }

    public void send(CommandSender to, String path, String... kv) {
        String s = get(path, kv);
        if (!s.isEmpty()) to.sendMessage(s);
    }

    public void title(Player p, String key, String... kv) {
        String t = get("titles." + key + ".title", kv);
        String st = get("titles." + key + ".subtitle", kv);
        p.sendTitle(t, st, 5, 50, 10);
    }
}
