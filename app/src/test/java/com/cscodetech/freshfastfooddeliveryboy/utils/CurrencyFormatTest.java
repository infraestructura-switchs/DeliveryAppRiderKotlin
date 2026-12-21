package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.cscodetech.freshfastfooddeliveryboy.model.CurrencyConfig;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CurrencyFormatTest {

    private static CurrencyConfig cop() {
        CurrencyConfig cfg = new CurrencyConfig();
        cfg.setCurrencySymbol("$");
        cfg.setCurrencyCode("COP");
        cfg.setCurrencyPosition("left");
        cfg.setNoOfDecimal("2");
        cfg.setThousandSeparator(",");
        cfg.setDecimalSeparator(".");
        return cfg;
    }

    @Test
    public void formatsLeftWithoutSpace() {
        assertEquals("$1,234.50", CurrencyFormat.format(1234.5, cop()));
        assertEquals("$1,234.50", CurrencyFormat.format("1234.5", cop()));
    }

    @Test
    public void formatsRightWithSpace() {
        CurrencyConfig cfg = cop();
        cfg.setCurrencyPosition("right_with_space");
        cfg.setCurrencySymbol("COP");
        assertEquals("1,234.50 COP", CurrencyFormat.format(1234.5, cfg));
    }

    @Test
    public void formatsZeroDecimals() {
        CurrencyConfig cfg = cop();
        cfg.setNoOfDecimal("0");
        assertEquals("$1,234", CurrencyFormat.format(1234.0, cfg));
    }
}
