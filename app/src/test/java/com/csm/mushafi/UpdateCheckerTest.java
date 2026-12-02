package com.csm.mushafi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.csm.mushafi.update.UpdateChecker;

import org.junit.Test;

public class UpdateCheckerTest {
    private static final String REL = "{\"tag_name\":\"v0.18.0\",\"body\":\"ملاحظات\",\"assets\":["
            + "{\"name\":\"mushafi-0.18.0.aab\",\"browser_download_url\":\"https://x/a.aab\",\"size\":1},"
            + "{\"name\":\"mushafi-0.18.0.apk\",\"browser_download_url\":\"https://x/a.apk\",\"size\":42}]}";

    @Test
    public void compares_versions_numerically() {
        assertTrue(UpdateChecker.isNewer("0.10.0", "0.9.0"));
        assertTrue(UpdateChecker.isNewer("1.0", "0.17.0"));
        assertFalse(UpdateChecker.isNewer("0.17.0", "0.17.0"));
        assertFalse(UpdateChecker.isNewer("0.16.9", "0.17.0"));
    }

    @Test
    public void parses_newer_release_with_apk() throws Exception {
        UpdateChecker.Info i = UpdateChecker.parse(REL, "0.17.0");
        assertNotNull(i);
        assertEquals("0.18.0", i.version);
        assertEquals("https://x/a.apk", i.apkUrl);
        assertEquals(42, i.size);
    }

    @Test
    public void ignores_same_version_and_unversioned_tags() throws Exception {
        assertNull(UpdateChecker.parse(REL, "0.18.0"));
        assertNull(UpdateChecker.parse("[" + REL.replace("v0.18.0", "latest") + "]", "0.1.0"));
    }

    @Test
    public void includes_prereleases_and_picks_highest() throws Exception {
        String pre = REL.replace("{\"tag_name", "{\"prerelease\":true,\"tag_name").replace("0.18.0", "0.19.0");
        UpdateChecker.Info i = UpdateChecker.parse("[" + REL + "," + pre + "]", "0.17.0");
        assertEquals("0.19.0", i.version);
    }
}
