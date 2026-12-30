// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.juanmacasado.musicvisualizer.core.Target.Family;
import java.util.HashSet;
import org.junit.Test;

public final class TargetTest {
    // LineageOS and most ROMs based on it report a fingerprint like this one.
    private static final String STOCK =
            "OnePlus/OnePlus7/OnePlus7:12/SKQ1.211113.001/P.202303230244:user/release-keys";
    private static final String YAAP = "OnePlus/yaap_waffle/waffle:17/a/b:user/release-keys";

    private static Target lineage(String flavor) {
        return Target.find(37, STOCK, flavor, true);
    }

    private static Target other(String flavor) {
        return Target.find(37, STOCK, flavor, false);
    }

    @Test
    public void recognizesTheTestedPhones() {
        Target op12 = Target.find(37, YAAP, "yaap_waffle-user", false);
        assertEquals(new Target("waffle", Family.YAAP, "YAAP"), op12);
        assertEquals("OnePlus 12", op12.phone());
        assertTrue(op12.tested());

        Target op7 = lineage("infinity_guacamoleb-user");
        assertEquals(new Target("guacamoleb", Family.LINEAGE, "Infinity-X"), op7);
        assertEquals("OnePlus 7", op7.phone());
        assertTrue(op7.tested());
    }

    @Test
    public void recognizesAnyRomBasedOnLineage() {
        // crDroid and Evolution X build under the name of LineageOS.
        assertEquals(
                new Target("lemonade", Family.LINEAGE, ""), lineage("lineage_lemonade-userdebug"));
        assertEquals(new Target("dodge", Family.LINEAGE, "newrom"), lineage("newrom_dodge-user"));
        assertNotNull("the name alone is enough", other("lineage_lemonade-userdebug"));
        assertNull("another name needs the mark", other("newrom_dodge-user"));
        assertNull("another name needs the mark", other("infinity_guacamoleb-user"));
    }

    @Test
    public void yaapFingerprintIsEnoughAndCoversVariants() {
        assertEquals(new Target("waffle", Family.YAAP, "YAAP"), Target.find(35, YAAP, "", false));
        assertNotNull(yaap("OnePlus/yaap_waffle_gapps/waffle:18/x/y:user/release-keys"));
        assertNull(yaap("OnePlus/yaap_waffle/other:17/a/b:user/release-keys"));
        assertNull(yaap("OnePlus/yaap_wafflex/waffle:17/a/b:user/release-keys"));
        assertNull(yaap("Other/yaap_waffle/waffle:17/a/b:user/release-keys"));
    }

    private static Target yaap(String fingerprint) {
        return Target.find(37, fingerprint, null, false);
    }

    @Test
    public void everyPhoneIsFoundInBothFamilies() {
        for (String phone : Target.PHONES.keySet()) {
            assertEquals(Family.LINEAGE, lineage("lineage_" + phone + "-userdebug").family());
            assertEquals(Family.YAAP, other("yaap_" + phone + "-user").family());
            assertTrue(phone, lineage("lineage_" + phone + "-user").phone().startsWith("OnePlus "));
        }
        assertEquals(
                "two phones with the same name",
                Target.PHONES.size(),
                new HashSet<>(Target.PHONES.values()).size());
    }

    @Test
    public void aTestedRomDoesNotVouchForTheOthers() {
        assertFalse(lineage("lineage_waffle-userdebug").tested());
        assertFalse(lineage("lineage_guacamoleb-userdebug").tested());
        assertFalse(lineage("infinity_lemonade-user").tested());
        assertFalse(other("yaap_guacamoleb-user").tested());
    }

    @Test
    public void rejectsEverythingElse() {
        assertNull("Android 14", Target.find(34, STOCK, "lineage_waffle-user", true));
        assertNull("stock", other("OnePlus7-user"));
        assertNull("unreadable", other(""));
        assertNull("nothing", Target.find(37, null, null, true));
        assertNull("side sensor", lineage("lineage_larry-userdebug"));
        assertNull("another brand", lineage("lineage_husky-userdebug"));
        assertNull("variant", lineage("lineage_waffle_custom-user"));
        assertNull("build type", lineage("lineage_waffle-test"));
    }
}
