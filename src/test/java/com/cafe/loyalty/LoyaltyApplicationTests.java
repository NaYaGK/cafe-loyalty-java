package com.cafe.loyalty;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoyaltyApplicationTests {

    @Test
    void acceptsValidTenDigitPhone() {
        assertTrue(LoyaltyController.isValidPhone("9876543210"));
    }

    @Test
    void rejectsInvalidPhoneNumbers() {
        assertFalse(LoyaltyController.isValidPhone("12345"));
        assertFalse(LoyaltyController.isValidPhone("987654321a"));
        assertFalse(LoyaltyController.isValidPhone(null));
    }
}
