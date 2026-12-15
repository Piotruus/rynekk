package pl.rynek.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class PriceUtil {
    private PriceUtil() {}

    /** Parsuje: 250000, 48k, 1.2m, 1,5mld, 2b */
    public static double parse(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT).replace(",", ".").replace("$", "").replace("_", "");
        double mult = 1;
        if (s.endsWith("mld")) { mult = 1e9; s = s.substring(0, s.length() - 3); }
        else if (s.endsWith("k")) { mult = 1e3; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("m")) { mult = 1e6; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("b")) { mult = 1e9; s = s.substring(0, s.length() - 1); }
        if (!s.matches("\\d+(\\.\\d+)?")) throw new NumberFormatException(raw);
        return Math.round(Double.parseDouble(s) * mult * 100.0) / 100.0;
    }

    /** 48000 -> 48k, 1200000 -> 1.2m */
    public static String format(double v) {
        String suffix = "";
        double x = v;
        if (v >= 1e9) { x = v / 1e9; suffix = "b"; }
        else if (v >= 1e6) { x = v / 1e6; suffix = "m"; }
        else if (v >= 1e3) { x = v / 1e3; suffix = "k"; }
        String num = BigDecimal.valueOf(x).setScale(2, RoundingMode.DOWN).stripTrailingZeros().toPlainString();
        return num + suffix;
    }

    /** 48k -> 𝟦𝟪ᴋ */
    public static String small(double v) {
        return Text.small(format(v));
    }
}
