package org.example.cloudstorage.core.security;

import org.example.cloudstorage.core.database.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CurrentUserProviderTest {

    private final CurrentUserProvider currentUserProvider = new CurrentUserProvider();

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getUserPrefixReturnsPrefixWithUsernameForAuthenticatedUser() {
        CustomUserDetails userDetails = new CustomUserDetails(
                User.builder().username("test").password("password").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities()));

        assertEquals("user-test-files", currentUserProvider.getUserPrefix());
    }

    @Test
    void getUserPrefixThrowsWhenAuthenticationIsMissing() {
        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> currentUserProvider.getUserPrefix());
    }

    @Test
    void getUserPrefixThrowsWhenPrincipalIsNotCustomUserDetails() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("plain-string-principal", null));

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> currentUserProvider.getUserPrefix());
    }
}
