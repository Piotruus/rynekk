package pl.rynek.util;

import net.md_5.bungee.api.ChatColor;

import java.awt.Color;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Kolory (&, &#hex), gradienty i małe kapitaliki. */
public final class Text {
    private Text() {}

    private static final Pattern SC = Pattern.compile("<sc>(.*?)</sc>", Pattern.DOTALL);
    private static final Pattern GRAD = Pattern.compile("<g:(#[0-9a-fA-F]{6}):(#[0-9a-fA-F]{6})(:b)?>(.*?)</g>", Pattern.DOTALL);
    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");

    private static final String NORMAL = "abcdefghijklmnopqrstuvwxyz\u0142";
    private static final String SMALL =
            "\u1D00\u0299\u1D04\u1D05\u1D07\uA730\u0262\u029C\u026A\u1D0A\u1D0B\u029F\u1D0D\u0274\u1D0F\u1D18\u01EB\u0280\uA731\u1D1B\u1D1C\u1D20\u1D21x\u028F\u1D22\u1D0C";

    public static String color(String in) {
        if (in == null) return "";
        in = replace(SC, in, m -> small(m.group(1)));
        in = replace(GRAD, in, m -> gradient(m.group(4), m.group(1), m.group(2), m.group(3) != null));
        in = replace(HEX, in, m -> ChatColor.of("#" + m.group(1)).toString());
        return ChatColor.translateAlternateColorCodes('&', in);
    }

    public static String strip(String s) {
        return s == null ? "" : org.bukkit.ChatColor.stripColor(s);
    }

    public static String gradient(String text, String from, String to, boolean bold) {
        Color a = Color.decode(from), b = Color.decode(to);
        int[] cps = text.codePoints().toArray();
        int n = cps.length;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            float t = n <= 1 ? 0f : (float) i / (n - 1);
            int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * t);
            int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
            int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t);
            sb.append(ChatColor.of(new Color(r, g, bl)));
            if (bold) sb.append(ChatColor.BOLD);
            sb.appendCodePoint(cps[i]);
        }
        return sb.toString();
    }

    /** ᴍᴀłᴇ ᴋᴀᴘɪᴛᴀʟɪᴋɪ + cyfry 𝟣𝟤𝟥. Pomija kody kolorów i {placeholdery}. */
    public static String small(String in) {
        StringBuilder sb = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            if ((c == '&' || c == '\u00A7') && i + 1 < in.length()) {
                if (in.charAt(i + 1) == '#' && i + 8 <= in.length()) {
                    sb.append(in, i, i + 8);
                    i += 7;
                    continue;
                }
                sb.append(c).append(in.charAt(++i));
                continue;
            }
            if (c == '{') {
                int end = in.indexOf('}', i);
                if (end > 0) {
                    sb.append(in, i, end + 1);
                    i = end;
                    continue;
                }
            }
            if (c >= '0' && c <= '9') {
                sb.appendCodePoint(0x1D7E2 + (c - '0'));
                continue;
            }
            int idx = NORMAL.indexOf(Character.toLowerCase(c));
            sb.append(idx >= 0 ? SMALL.charAt(idx) : c);
        }
        return sb.toString();
    }

    private static String replace(Pattern p, String in, Function<Matcher, String> f) {
        Matcher m = p.matcher(in);
        StringBuffer sb = new StringBuffer();
        while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(f.apply(m)));
        m.appendTail(sb);
        return sb.toString();
    }
}
