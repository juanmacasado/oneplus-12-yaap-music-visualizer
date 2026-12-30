// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.juanmacasado.musicvisualizer.core.Target.Rom;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public final class TargetTest {
    // LineageOS and Infinity-X report a fingerprint like this one.
    private static final String STOCK =
            "OnePlus/OnePlus7/OnePlus7:12/SKQ1.211113.001/P.202303230244:user/release-keys";
    private static final String YAAP = "OnePlus/yaap_waffle/waffle:17/a/b:user/release-keys";

    @Test
    public void recognizesTheTestedPhones() {
        Target op12 = Target.find(37, YAAP, "yaap_waffle-user");
        assertEquals(new Target("waffle", Rom.YAAP), op12);
        assertEquals("OnePlus 12", op12.phone());
        assertTrue(op12.tested());

        Target op7 = Target.find(37, STOCK, "infinity_guacamoleb-user");
        assertEquals(new Target("guacamoleb", Rom.INFINITY), op7);
        assertEquals("OnePlus 7", op7.phone());
        assertTrue(op7.tested());
    }

    @Test
    public void yaapFingerprintIsEnoughAndCoversVariants() {
        assertEquals(new Target("waffle", Rom.YAAP), Target.find(35, YAAP, ""));
        assertNotNull(
                Target.find(38, "OnePlus/yaap_waffle_gapps/waffle:18/x/y:user/release-keys", null));
        assertNull(Target.find(37, "OnePlus/yaap_waffle/other:17/a/b:user/release-keys", ""));
        assertNull(Target.find(37, "OnePlus/yaap_wafflex/waffle:17/a/b:user/release-keys", ""));
        assertNull(Target.find(37, "Other/yaap_waffle/waffle:17/a/b:user/release-keys", ""));
    }

    @Test
    public void everyListedPhoneIsFoundAndHasAName() {
        Set<String> used = new HashSet<>();
        for (Rom rom : Rom.values())
            for (String phone : rom.phones) {
                used.add(phone);
                String flavor = flavorPrefix(rom) + phone + "-userdebug";
                Target target = Target.find(rom.minSdk, STOCK, flavor);
                assertEquals(flavor, new Target(phone, rom), target);
                assertTrue(flavor, target.phone().startsWith("OnePlus "));
                assertNull(flavor, Target.find(rom.minSdk - 1, STOCK, flavor));
            }
        assertEquals("a phone without ROMs", used, Target.PHONES.keySet());
        assertEquals(
                "two phones with the same name",
                Target.PHONES.size(),
                new HashSet<>(Target.PHONES.values()).size());
    }

    private static String flavorPrefix(Rom rom) {
        return switch (rom) {
            case YAAP -> "yaap_";
            case LINEAGE -> "lineage_";
            case INFINITY -> "infinity_";
        };
    }

    @Test
    public void otherPhonesAreNotTested() {
        assertFalse(Target.find(37, STOCK, "lineage_waffle-userdebug").tested());
        assertFalse(Target.find(37, STOCK, "lineage_guacamoleb-userdebug").tested());
        assertFalse(Target.find(37, STOCK, "yaap_guacamoleb-user").tested());
    }

    @Test
    public void rejectsEverythingElse() {
        assertNull("stock", Target.find(37, STOCK, "OnePlus7-user"));
        assertNull("unreadable", Target.find(37, STOCK, ""));
        assertNull("nothing", Target.find(37, null, null));
        assertNull("side sensor", Target.find(37, STOCK, "lineage_larry-userdebug"));
        assertNull("another brand", Target.find(37, STOCK, "lineage_husky-userdebug"));
        assertNull("not in this ROM", Target.find(37, STOCK, "infinity_waffle-user"));
        assertNull("prefix", Target.find(37, STOCK, "xlineage_waffle-user"));
        assertNull("variant", Target.find(37, STOCK, "lineage_waffle_custom-user"));
        assertNull("build type", Target.find(37, STOCK, "lineage_waffle-test"));
    }
}
