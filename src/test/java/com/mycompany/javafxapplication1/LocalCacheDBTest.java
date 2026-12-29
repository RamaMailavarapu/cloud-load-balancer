package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalCacheDBTest {

    private LocalCacheDB cache;

    @BeforeEach
    void setup() {
        cache = new LocalCacheDB();
    }

    @Test
    void databaseInitializesSuccessfully() {
        assertDoesNotThrow(() -> cache.init());
    }

    @Test
    void sessionIsCachedAndRetrievedCorrectly() {
        cache.cacheSession("user1", "standard");

        LocalCacheDB.CachedSession session = cache.getCachedSession();

        assertNotNull(session);
        assertEquals("user1", session.getUsername());
        assertEquals("standard", session.getRole());
        assertNotNull(session.getLastLoginUtc());
    }

    @Test
    void cachedRoleIsReturnedForCorrectUser() {
        cache.cacheSession("admin", "admin");

        String role = cache.getCachedRole("admin");
        assertEquals("admin", role);
    }

    @Test
    void cachedRoleReturnsNullForDifferentUser() {
        cache.cacheSession("userA", "standard");

        assertNull(cache.getCachedRole("userB"));
    }

    @Test
    void hasCachedSessionReturnsTrueWhenSessionExists() {
        cache.cacheSession("offlineUser", "standard");

        assertTrue(cache.hasCachedSession("offlineUser"));
    }

    @Test
    void hasCachedSessionReturnsFalseWhenNoSession() {
        assertFalse(cache.hasCachedSession("ghost"));
    }

    @Test
    void fileMetadataIsCachedAndRetrieved() {
        List<LocalCacheDB.FileMeta> files = List.of(
                new LocalCacheDB.FileMeta(
                        "test.txt",
                        "/tmp/test.txt",
                        "2026-01-15T00:00:00Z",
                        null,
                        "owner"
                )
        );

        cache.cacheFilesForUser("user1", files);

        List<LocalCacheDB.FileMeta> cached =
                cache.getCachedFilesForUser("user1");

        assertEquals(1, cached.size());
        assertEquals("test.txt", cached.get(0).getFileName());
        assertEquals("owner", cached.get(0).getPermission());
    }

    @Test
    void emptyFileCacheReturnsEmptyList() {
        List<LocalCacheDB.FileMeta> cached =
                cache.getCachedFilesForUser("nouser");

        assertNotNull(cached);
        assertTrue(cached.isEmpty());
    }
}
