package com.csm.mushafi;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BackupManagerTest {
    @Test
    public void includesAppPrefsButNotLibraryPrefs() throws Exception {
        java.lang.reflect.Method m = com.csm.mushafi.backup.BackupManager.class
                .getDeclaredMethod("included", String.class);
        m.setAccessible(true);
        assertTrue((Boolean) m.invoke(null, "mushafi_prayer"));
        assertTrue((Boolean) m.invoke(null, "reading_stats"));
        assertTrue((Boolean) m.invoke(null, "notes"));
        assertFalse((Boolean) m.invoke(null, "androidx.work.util.preferences"));
        assertFalse((Boolean) m.invoke(null, "WebViewChromiumPrefs"));
    }
}
