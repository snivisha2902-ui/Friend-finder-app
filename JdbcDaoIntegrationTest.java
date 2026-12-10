package com.friendfinder;

import com.friendfinder.dao.FriendRequestDAO;
import com.friendfinder.dao.FriendshipDAO;
import com.friendfinder.dao.UserDAO;
import com.friendfinder.model.FriendRequest;
import com.friendfinder.model.Friendship;
import com.friendfinder.model.User;
import com.friendfinder.model.UserSearchFilter;
import com.friendfinder.util.DBConnection;
import com.friendfinder.util.PasswordUtil;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcDaoIntegrationTest {

    private final UserDAO userDAO = new UserDAO();
    private final FriendRequestDAO requestDAO = new FriendRequestDAO();
    private final FriendshipDAO friendshipDAO = new FriendshipDAO();

    @BeforeAll
    static void setupDb() throws SQLException {
        DBConnection.configure(
                "jdbc:h2:mem:ff_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "sa",
                "",
                "org.h2.Driver"
        );
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    user_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    full_name VARCHAR(100) NOT NULL,
                    email VARCHAR(150) NOT NULL UNIQUE,
                    username VARCHAR(50) NOT NULL UNIQUE,
                    password_hash VARCHAR(255) NOT NULL,
                    age INT NOT NULL,
                    gender VARCHAR(30) NOT NULL,
                    city VARCHAR(100) NOT NULL,
                    interests VARCHAR(500) NOT NULL DEFAULT '',
                    bio VARCHAR(300) NOT NULL DEFAULT '',
                    profile_picture VARCHAR(255) DEFAULT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS friend_requests (
                    request_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    sender_id BIGINT NOT NULL,
                    receiver_id BIGINT NOT NULL,
                    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_fr_sender FOREIGN KEY (sender_id) REFERENCES users (user_id) ON DELETE CASCADE,
                    CONSTRAINT fk_fr_receiver FOREIGN KEY (receiver_id) REFERENCES users (user_id) ON DELETE CASCADE,
                    CONSTRAINT uq_fr_sender_receiver UNIQUE (sender_id, receiver_id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS friendships (
                    friendship_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    user1_id BIGINT NOT NULL,
                    user2_id BIGINT NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT fk_fs_user1 FOREIGN KEY (user1_id) REFERENCES users (user_id) ON DELETE CASCADE,
                    CONSTRAINT fk_fs_user2 FOREIGN KEY (user2_id) REFERENCES users (user_id) ON DELETE CASCADE,
                    CONSTRAINT uq_fs_pair UNIQUE (user1_id, user2_id)
                )
            """);
        }
    }

    @AfterAll
    static void tearDown() {
        DBConnection.resetConfiguration();
    }

    @BeforeEach
    void cleanTables() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement()) {
            st.execute("DELETE FROM friendships");
            st.execute("DELETE FROM friend_requests");
            st.execute("DELETE FROM users");
        }
    }

    private User createSampleUser(String name, String username, String email, int age, String gender, String city, String interests)
            throws SQLException {
        User u = new User();
        u.setFullName(name);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(PasswordUtil.hashPassword("Password123"));
        u.setAge(age);
        u.setGender(gender);
        u.setCity(city);
        u.setInterests(interests);
        u.setBio("Hello!");
        return userDAO.create(u);
    }

    @Test
    void testUserRegistrationLoginAndProfileUpdate() throws SQLException {
        User alice = createSampleUser("Alice Morgan", "alice_m", "alice@example.com", 24, "Female", "Boston", "Coding, Music");
        assertTrue(alice.getUserId() > 0);
        assertTrue(userDAO.existsByEmail("ALICE@example.com"));
        assertTrue(userDAO.existsByUsername("ALICE_M"));

        User byEmail = userDAO.findByEmailOrUsername("alice@example.com");
        assertNotNull(byEmail);
        assertTrue(PasswordUtil.verifyPassword("Password123", byEmail.getPasswordHash()));

        User byUsername = userDAO.findByEmailOrUsername("alice_m");
        assertNotNull(byUsername);
        assertEquals(alice.getUserId(), byUsername.getUserId());

        assertTrue(userDAO.updateProfile(alice.getUserId(), "Alice M.", 25, "Female", "Austin", "Coding, Hiking", "Updated bio"));
        assertTrue(userDAO.updateProfilePicture(alice.getUserId(), "avatar_1.png"));

        User updated = userDAO.findById(alice.getUserId());
        assertEquals("Austin", updated.getCity());
        assertEquals("Coding, Hiking", updated.getInterests());
        assertEquals("avatar_1.png", updated.getProfilePicture());
    }

    @Test
    void testDirectorySearchAndFilters() throws SQLException {
        User alice = createSampleUser("Alice", "alice", "alice@example.com", 24, "Female", "Austin", "Coding, Music");
        createSampleUser("Bob Builder", "bob_b", "bob@example.com", 29, "Male", "Austin", "Coding, Travel");
        createSampleUser("Clara Oswald", "clara_o", "clara@example.com", 22, "Female", "Chicago", "Reading, Art");

        List<User> allOthers = userDAO.findDirectoryUsers(alice.getUserId(), null);
        assertEquals(2, allOthers.size());

        UserSearchFilter filter = new UserSearchFilter();
        filter.setCity("Austin");
        filter.setMinAge(25);
        filter.setMaxAge(35);
        filter.setGender("Male");
        filter.setInterest("Coding");
        List<User> matched = userDAO.findDirectoryUsers(alice.getUserId(), filter);
        assertEquals(1, matched.size());
        assertEquals("bob_b", matched.get(0).getUsername());

        // Wildcard escaping test: '%' should not match everyone
        UserSearchFilter wildcardFilter = new UserSearchFilter();
        wildcardFilter.setQuery("%");
        assertTrue(userDAO.findDirectoryUsers(alice.getUserId(), wildcardFilter).isEmpty());
    }

    @Test
    void testFriendRequestAndFriendshipLifecycle() throws SQLException {
        User alice = createSampleUser("Alice", "alice", "alice@example.com", 24, "Female", "Austin", "Coding");
        User bob = createSampleUser("Bob", "bob", "bob@example.com", 26, "Male", "Austin", "Coding");

        // Self-request fails
        assertThrows(IllegalArgumentException.class, () -> requestDAO.sendRequest(alice.getUserId(), alice.getUserId()));

        // Send & prevent duplicate
        FriendRequest sent = requestDAO.sendRequest(alice.getUserId(), bob.getUserId());
        assertEquals(FriendRequest.STATUS_PENDING, sent.getStatus());
        assertThrows(IllegalStateException.class, () -> requestDAO.sendRequest(alice.getUserId(), bob.getUserId()));
        assertThrows(IllegalStateException.class, () -> requestDAO.sendRequest(bob.getUserId(), alice.getUserId()));

        assertEquals(1, requestDAO.countIncomingPending(bob.getUserId()));
        assertEquals(1, requestDAO.countOutgoingPending(alice.getUserId()));

        // Cancel & re-send
        assertTrue(requestDAO.cancelRequest(sent.getRequestId(), alice.getUserId()));
        assertEquals(0, requestDAO.countOutgoingPending(alice.getUserId()));

        FriendRequest resent = requestDAO.sendRequest(alice.getUserId(), bob.getUserId());
        assertTrue(requestDAO.acceptRequest(resent.getRequestId(), bob.getUserId()));

        assertTrue(friendshipDAO.areFriends(alice.getUserId(), bob.getUserId()));
        assertEquals(1, friendshipDAO.countFriends(alice.getUserId()));
        assertEquals(1, friendshipDAO.countFriends(bob.getUserId()));

        List<Friendship> aliceFriends = friendshipDAO.getFriends(alice.getUserId(), "bob");
        assertEquals(1, aliceFriends.size());
        assertEquals("Bob", aliceFriends.get(0).getFriend().getFullName());

        // Remove friend and allow re-connecting later
        assertTrue(friendshipDAO.removeFriend(alice.getUserId(), bob.getUserId()));
        assertFalse(friendshipDAO.areFriends(alice.getUserId(), bob.getUserId()));

        FriendRequest afterUnfriend = requestDAO.sendRequest(bob.getUserId(), alice.getUserId());
        assertEquals(FriendRequest.STATUS_PENDING, afterUnfriend.getStatus());
    }
}
