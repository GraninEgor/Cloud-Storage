package org.example.cloudstorage.core.security;

import org.example.cloudstorage.core.database.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomUserDetailsTest {

    private final User user = User.builder().username("bob").password("secret").build();
    private final CustomUserDetails details = new CustomUserDetails(user);

    @Test
    void getPassword_returnsUserPassword() {
        assertEquals("secret", details.getPassword());
    }

    @Test
    void getUsername_returnsUserUsername() {
        assertEquals("bob", details.getUsername());
    }

    @Test
    void getAuthorities_returnsEmptyList() {
        List<? extends GrantedAuthority> authorities = details.getAuthorities().stream().toList();
        assertTrue(authorities.isEmpty());
    }

    @Test
    void isAccountNonExpired_returnsTrue() {
        assertTrue(details.isAccountNonExpired());
    }

    @Test
    void isAccountNonLocked_returnsTrue() {
        assertTrue(details.isAccountNonLocked());
    }

    @Test
    void isCredentialsNonExpired_returnsTrue() {
        assertTrue(details.isCredentialsNonExpired());
    }

    @Test
    void isEnabled_returnsTrue() {
        assertTrue(details.isEnabled());
    }

    @Test
    void userAccessor_returnsWrappedUser() {
        assertEquals(user, details.user());
    }
}