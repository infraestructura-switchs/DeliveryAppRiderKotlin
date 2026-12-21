package com.cscodetech.freshfastfooddeliveryboy.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.cscodetech.freshfastfooddeliveryboy.model.User;

import org.junit.Test;

public class SessionManagerLoginLogicTest {

    @Test
    public void loggedInRequiresFlagAndUserId() {
        assertFalse(hasValidSession(false, userWithId("1")));
        assertFalse(hasValidSession(true, null));
        assertFalse(hasValidSession(true, userWithId("")));
        assertTrue(hasValidSession(true, userWithId("1")));
    }

    /** Mirrors SessionManager.isLoggedIn() decision without Android prefs. */
    static boolean hasValidSession(boolean loggedInFlag, User user) {
        if (!loggedInFlag) {
            return false;
        }
        return user != null && user.getId() != null && !user.getId().trim().isEmpty();
    }

    private static User userWithId(String id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}
