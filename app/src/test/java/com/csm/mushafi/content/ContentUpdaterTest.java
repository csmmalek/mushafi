package com.csm.mushafi.content;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class ContentUpdaterTest {
    @Test
    public void sha256MatchesKnownVector() throws Exception {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                ContentUpdater.sha256("abc".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void validatesJson() {
        assertTrue(ContentUpdater.validJson("[{\"id\":1}]".getBytes(StandardCharsets.UTF_8)));
        assertTrue(ContentUpdater.validJson("{\"id\":1}".getBytes(StandardCharsets.UTF_8)));
        assertFalse(ContentUpdater.validJson("<html>".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    public void onlyWhitelistedNames() {
        assertTrue(ContentStore.allowed("adhkar.json"));
        assertFalse(ContentStore.allowed("../x.json"));
        assertFalse(ContentStore.allowed("classes.dex"));
    }
}
