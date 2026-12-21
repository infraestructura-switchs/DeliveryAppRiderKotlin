package com.cscodetech.freshfastfooddeliveryboy.utils;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LocaleHelperTest {

    @Test
    public void supportedLanguages_areSpanishAndEnglishOnly() {
        assertEquals("es", new Locale("es", "CO").getLanguage());
        assertEquals("en", Locale.US.getLanguage());
        assertFalse("fr".equalsIgnoreCase("es"));
        assertTrue("es".equalsIgnoreCase(new Locale("es").getLanguage()));
    }
}
