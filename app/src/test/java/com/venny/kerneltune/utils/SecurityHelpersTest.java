package com.venny.kerneltune.utils;

import com.venny.kerneltune.utils.root.RootUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class SecurityHelpersTest {

    @Test
    public void shellQuoteEscapesSingleQuotes() {
        assertEquals("'simple'", RootUtils.shellQuote("simple"));
        assertEquals("'/sys/class/power_supply/battery'", RootUtils.shellQuote("/sys/class/power_supply/battery"));
        assertEquals("'foo'\\''bar'", RootUtils.shellQuote("foo'bar"));
        assertEquals("'a'\\''; rm -rf / #'\\'''", RootUtils.shellQuote("a'; rm -rf / #'"));
    }

    @Test
    public void passwordHashUsesUniqueSaltAndVerifiesCorrectly() {
        String hash1 = AppSettings.hashPassword("secret123");
        String hash2 = AppSettings.hashPassword("secret123");

        assertTrue(hash1.startsWith("pbkdf2$"));
        assertNotEquals(hash1, hash2);
        assertTrue(AppSettings.verifyPassword("secret123", hash1));
        assertTrue(AppSettings.verifyPassword("secret123", hash2));
        assertFalse(AppSettings.verifyPassword("wrong", hash1));
        assertFalse(AppSettings.verifyPassword("secret123", "invalid"));
        assertFalse(AppSettings.verifyPassword(null, hash1));
        assertFalse(AppSettings.verifyPassword("secret123", null));
    }
}
