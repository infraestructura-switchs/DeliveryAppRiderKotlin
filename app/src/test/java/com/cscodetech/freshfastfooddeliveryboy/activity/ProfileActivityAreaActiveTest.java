package com.cscodetech.freshfastfooddeliveryboy.activity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ProfileActivityAreaActiveTest {

    @Test
    public void nullOrBlankStatusIsActive() {
        assertTrue(ProfileActivity.isAreaActive(null));
        assertTrue(ProfileActivity.isAreaActive(""));
        assertTrue(ProfileActivity.isAreaActive("   "));
    }

    @Test
    public void activoVariantsAreActive() {
        assertTrue(ProfileActivity.isAreaActive("Activo"));
        assertTrue(ProfileActivity.isAreaActive("activo"));
        assertTrue(ProfileActivity.isAreaActive("Active"));
        assertTrue(ProfileActivity.isAreaActive("1"));
    }

    @Test
    public void inactiveVariantsAreExcluded() {
        assertFalse(ProfileActivity.isAreaActive("Inactivo"));
        assertFalse(ProfileActivity.isAreaActive("inactive"));
        assertFalse(ProfileActivity.isAreaActive("0"));
        assertFalse(ProfileActivity.isAreaActive("false"));
    }
}
