// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static java.util.Map.entry;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A phone and ROM the module may run on, recognized without depending on OTA dates or incremental
 * build IDs. Only phones with the fingerprint sensor under the screen are listed, because the
 * overlay needs its position. To support another one, add it to {@link #PHONES} and to its ROMs.
 */
public record Target(String codename, Rom rom) {

    /** The ROMs, each with the first Android version supported and its phones. */
    public enum Rom {
        YAAP(
                "YAAP",
                35,
                Set.of("guacamole", "guacamoleb", "guacamoles", "hotdog", "hotdogb", "waffle")),
        LINEAGE(
                "LineageOS",
                35,
                Set.of(
                        "fajita",
                        "guacamole",
                        "guacamoleb",
                        "hotdog",
                        "hotdogb",
                        "instantnoodle",
                        "instantnoodlep",
                        "kebab",
                        "lemonade",
                        "lemonadep",
                        "lemonades",
                        "martini",
                        "salami",
                        "waffle",
                        "aston",
                        "dodge",
                        "giulia",
                        "infiniti",
                        "fairlady",
                        "avicii",
                        "ebba",
                        "gunnar",
                        "benz",
                        "avalon",
                        "lexus",
                        "astonc",
                        "audi",
                        "corvette",
                        "giuliac",
                        "hummer",
                        "ktm")),
        INFINITY(
                "Infinity-X",
                37,
                Set.of("avicii", "giulia", "giuliac", "guacamoleb", "lemonade", "lemonadep"));

        public final String label;
        final int minSdk;
        final Set<String> phones;

        Rom(String label, int minSdk, Set<String> phones) {
            this.label = label;
            this.minSdk = minSdk;
            this.phones = phones;
        }
    }

    static final Map<String, String> PHONES =
            Map.ofEntries(
                    entry("fajita", "OnePlus 6T"),
                    entry("guacamoleb", "OnePlus 7"),
                    entry("guacamole", "OnePlus 7 Pro"),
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
                    entry("infiniti", "OnePlus 15"),
                    entry("fairlady", "OnePlus 15T"),
                    entry("avicii", "OnePlus Nord"),
                    entry("ebba", "OnePlus Nord CE 5G"),
                    entry("gunnar", "OnePlus Nord N20"),
                    entry("benz", "OnePlus Nord CE4"),
                    entry("avalon", "OnePlus Nord 4"),
                    entry("lexus", "OnePlus Nord 5"),
                    entry("astonc", "OnePlus Ace 3"),
                    entry("audi", "OnePlus Ace 3V"),
                    entry("corvette", "OnePlus Ace 3 Pro"),
                    entry("giuliac", "OnePlus Ace 5"),
                    entry("hummer", "OnePlus Ace 5 Pro"),
                    entry("ktm", "OnePlus Ace 6"));

    private static final Pattern FLAVOR =
            Pattern.compile("(lineage|infinity|yaap)_([a-z0-9]+)-(?:user|userdebug|eng)");

    /**
     * The flavor identifies every ROM, since LineageOS and Infinity-X report the fingerprint of the
     * stock system. YAAP has its own fingerprint, which also covers its variants.
     *
     * @param fingerprint {@code Build.FINGERPRINT}
     * @param flavor {@link BuildFlavor#read()}
     * @return null when the phone or the ROM is not supported
     */
    public static Target find(int sdk, String fingerprint, String flavor) {
        Target target = fromFlavor(flavor);
        if (target == null) target = fromYaapFingerprint(fingerprint);
        return target != null
                        && sdk >= target.rom.minSdk
                        && target.rom.phones.contains(target.codename)
                ? target
                : null;
    }

    private static Target fromFlavor(String flavor) {
        if (flavor == null) return null;
        Matcher match = FLAVOR.matcher(flavor);
        if (!match.matches()) return null;
        Rom rom =
                switch (match.group(1)) {
                    case "lineage" -> Rom.LINEAGE;
                    case "infinity" -> Rom.INFINITY;
                    default -> Rom.YAAP;
                };
        return new Target(match.group(2), rom);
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
                ? new Target(parts[2], Rom.YAAP)
                : null;
    }

    /** The name the phone is sold under. */
    public String phone() {
        return PHONES.get(codename);
    }

    /** Whether the maintainer runs the module on this phone with this ROM. */
    public boolean tested() {
        return rom == Rom.YAAP && codename.equals("waffle")
                || rom == Rom.INFINITY && codename.equals("guacamoleb");
    }
}
