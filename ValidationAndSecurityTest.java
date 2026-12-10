package com.friendfinder;

import com.friendfinder.model.FriendSuggestion;
import com.friendfinder.model.User;
import com.friendfinder.util.PasswordUtil;
import com.friendfinder.util.RecommendationUtil;
import com.friendfinder.util.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationAndSecurityTest {

    @Test
    void testPasswordHashingAndVerification() {
        String hash = PasswordUtil.hashPassword("Secret123");
        assertNotEquals("Secret123", hash);
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$"));
        assertTrue(PasswordUtil.verifyPassword("Secret123", hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash));
        assertFalse(PasswordUtil.verifyPassword("Secret123", "not-a-bcrypt-hash"));
    }

    @Test
    void testValidationHelpers() {
        assertTrue(ValidationUtil.isValidEmail("alice.smith@example.com"));
        assertFalse(ValidationUtil.isValidEmail("invalid-email"));

        assertTrue(ValidationUtil.isValidUsername("alice_99.dev"));
        assertFalse(ValidationUtil.isValidUsername("ab"));
        assertFalse(ValidationUtil.isValidUsername("bad user!"));

        assertTrue(ValidationUtil.isValidPassword("123456"));
        assertFalse(ValidationUtil.isValidPassword("12345"));

        assertTrue(ValidationUtil.isValidAge(25));
        assertFalse(ValidationUtil.isValidAge(12));
        assertFalse(ValidationUtil.isValidAge(121));

        assertTrue(ValidationUtil.isValidGender("Non-binary"));
        assertFalse(ValidationUtil.isValidGender("Unknown"));

        assertEquals("Coding, Music, Hiking",
                ValidationUtil.normalizeInterests(" coding , Music, CODING,  Hiking , "));
    }

    @Test
    void testRecommendationsPrioritizeSharedInterestsAndCity() {
        User current = new User();
        current.setUserId(1);
        current.setFullName("Current User");
        current.setCity("Austin");
        current.setAge(25);
        current.setInterests("Coding, Hiking, Music");

        User bestMatch = new User();
        bestMatch.setUserId(2);
        bestMatch.setFullName("Bob");
        bestMatch.setCity("Austin");
        bestMatch.setAge(26);
        bestMatch.setInterests("Coding, Music, Photography");
        bestMatch.setRelationshipStatus("NONE");

        User mediumMatch = new User();
        mediumMatch.setUserId(3);
        mediumMatch.setFullName("Cara");
        mediumMatch.setCity("Seattle");
        mediumMatch.setAge(24);
        mediumMatch.setInterests("Hiking, Cooking");
        mediumMatch.setRelationshipStatus("NONE");

        User alreadyFriend = new User();
        alreadyFriend.setUserId(4);
        alreadyFriend.setFullName("Dan");
        alreadyFriend.setCity("Austin");
        alreadyFriend.setAge(25);
        alreadyFriend.setInterests("Coding, Hiking, Music");
        alreadyFriend.setRelationshipStatus("FRIENDS");

        List<FriendSuggestion> ranked = RecommendationUtil.rankSuggestions(
                current, List.of(current, mediumMatch, alreadyFriend, bestMatch), 10);

        assertEquals(2, ranked.size());
        assertEquals("Bob", ranked.get(0).getUser().getFullName());
        assertTrue(ranked.get(0).isSameCity());
        assertEquals(2, ranked.get(0).getSharedInterests().size());
        assertEquals("Cara", ranked.get(1).getUser().getFullName());
    }
}
