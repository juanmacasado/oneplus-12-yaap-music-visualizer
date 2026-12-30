// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static java.util.Map.entry;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A phone and ROM the module may run on, recognized without depending on OTA dates or incremental
 * build IDs. Only phones with the fingerprint sensor under the screen are listed, because the
 * overlay needs its position. To support another one, add it to {@link #PHONES}.
 *
 * @param rom the name of the ROM, or empty when it is LineageOS or one of the ROMs based on it that
 *     build under its name, such as crDroid
 */
public record Target(String codename, Family family, String rom) {

    /** The systems the ROMs are based on. */
    public enum Family {
        YAAP,
        /** LineageOS and the ROMs based on it. */
        LINEAGE
    }

    private static final int MIN_SDK = 35;
    private static final String INFINITY = "Infinity-X";

    static final Map<String, String> PHONES =
            Map.ofEntries(
                    entry("fajita", "OnePlus 6T"),
                    entry("guacamoleb", "OnePlus 7"),
                    entry("guacamole", "OnePlus 7 Pro"),
                    entry("guacamoleg", "OnePlus 7 Pro 5G"),
                    entry("guacamoles", "OnePlus 7 Pro 5G"),
                    entry("hotdogb", "OnePlus 7T"),
                    entry("hotdog", "OnePlus 7T Pro"),
                    entry("instantnoodle", "OnePlus 8"),
                    entry("instantnoodlep", "OnePlus 8 Pro"),
                    entry("kebab", "OnePlus 8T"),
                    entry("lemonade", "OnePlus 9"),
                    entry("lemonadep", "OnePlus 9 Pro"),
                    entry("lemonades", "OnePlus 9R"),
                    entry("martini", "OnePlus 9RT"),
                    entry("salami", "OnePlus 11"),
                    entry("waffle", "OnePlus 12"),
                    entry("aston", "OnePlus 12R"),
                    entry("dodge", "OnePlus 13"),
                    entry("giulia", "OnePlus 13R"),
                    entry("paganic", "OnePlus 13T"),
                    entry("infiniti", "OnePlus 15"),
                    entry("fairlady", "OnePlus 15T"),
                    entry("avicii", "OnePlus Nord"),
                    entry("ebba", "OnePlus Nord CE 5G"),
                    entry("gunnar", "OnePlus Nord N20"),
                    entry("benz", "OnePlus Nord CE4"),
                    entry("avalon", "OnePlus Nord 4"),
                    entry("lexus", "OnePlus Nord 5"),
                    entry("volkswagen", "OnePlus Nord 6"),
                    entry("astonc", "OnePlus Ace 3"),
                    entry("audi", "OnePlus Ace 3V"),
                    entry("corvette", "OnePlus Ace 3 Pro"),
                    entry("giuliac", "OnePlus Ace 5"),
                    entry("hummer", "OnePlus Ace 5 Pro"),
                    entry("ktm", "OnePlus Ace 6"));

    private static final Pattern FLAVOR =
            Pattern.compile("([a-z0-9]+)_([a-z0-9]+)-(?:user|userdebug|eng)");

    /**
     * The flavor names the phone, since most of these ROMs report the fingerprint of the stock
     * system. YAAP has its own fingerprint, which also covers its variants.
     *
     * @param fingerprint {@code Build.FINGERPRINT}
     * @param flavor {@link RomInfo#flavor()}
     * @param lineage {@link RomInfo#isLineageBased()}
     * @return null when the phone or the ROM is not supported
     */
    public static Target find(int sdk, String fingerprint, String flavor, boolean lineage) {
        if (sdk < MIN_SDK) return null;
        Target target = fromFlavor(flavor, lineage);
        if (target == null) target = fromYaapFingerprint(fingerprint);
        return target != null && PHONES.containsKey(target.codename) ? target : null;
    }

    private static Target fromFlavor(String flavor, boolean lineage) {
        if (flavor == null) return null;
        Matcher match = FLAVOR.matcher(flavor);
        if (!match.matches()) return null;
        String product = match.group(1), codename = match.group(2);
        if (product.equals("yaap")) return yaap(codename);
        if (!lineage && !product.equals("lineage")) return null;
        String rom =
                switch (product) {
                    case "lineage" -> "";
                    case "infinity" -> INFINITY;
                    default -> product;
                };
        return new Target(codename, Family.LINEAGE, rom);
    }

    /** Such as {@code OnePlus/yaap_waffle_gapps/waffle:17/...}. */
    private static Target fromYaapFingerprint(String fingerprint) {
        if (fingerprint == null) return null;
        int colon = fingerprint.indexOf(':');
        if (colon < 0) return null;
        String[] parts = fingerprint.substring(0, colon).toLowerCase(Locale.ROOT).split("/", -1);
        if (parts.length != 3 || !parts[0].equals("oneplus")) return null;
        String product = "yaap_" + parts[2];
        return parts[1].equals(product) || parts[1].startsWith(product + "_")
                ? yaap(parts[2])
                : null;
    }

    private static Target yaap(String codename) {
        return new Target(codename, Family.YAAP, "YAAP");
    }

    /** The name the phone is sold under. */
    public String phone() {
        return PHONES.get(codename);
    }

    /**
     * Whether somebody has checked the module on this phone with this very ROM. Another ROM of the
     * same family does not count, because each one changes SystemUI.
     */
    public boolean tested() {
        return family == Family.YAAP && codename.equals("waffle")
                || rom.equals(INFINITY) && codename.equals("guacamoleb");
    }
}
