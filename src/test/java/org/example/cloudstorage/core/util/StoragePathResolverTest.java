package org.example.cloudstorage.core.util;

import org.example.cloudstorage.core.database.entity.User;
import org.example.cloudstorage.core.security.CurrentUserProvider;
import org.example.cloudstorage.core.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StoragePathResolverTest {

    private final StoragePathResolver storagePathResolver = new StoragePathResolver(new CurrentUserProvider());

    @BeforeEach
    void setUp() {
        CustomUserDetails userDetails = new CustomUserDetails(
                User.builder().username("test").password("password").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void buildAbsolutePathAppendsRootPathDirectlyToPrefix() {
        assertEquals("user-test-files/", storagePathResolver.buildAbsolutePath("/"));
    }

    @Test
    void buildAbsolutePathInsertsSlashBetweenPrefixAndPath() {
        assertEquals("user-test-files/docs", storagePathResolver.buildAbsolutePath("docs"));
    }

    @Test
    void buildAbsolutePathWithFileNameForRootPath() {
        assertEquals("user-test-files/report.txt", storagePathResolver.buildAbsolutePath("/", "report.txt"));
    }

    @Test
    void buildAbsolutePathWithFileNameForNestedPath() {
        assertEquals("user-test-files/docs/report.txt", storagePathResolver.buildAbsolutePath("docs/", "report.txt"));
    }
}
