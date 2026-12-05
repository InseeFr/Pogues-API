package fr.insee.pogues.configuration.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.authentication.TestingAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthorityPrivilegesTest {

    private static Authentication user(String... authorities) {
        return new TestingAuthenticationToken("user", null, AuthorityUtils.createAuthorityList(authorities));
    }

    @Test
    void hasUserPrivileges() {
        assertTrue(AuthorityPrivileges.hasUserPrivileges(user("ROLE_ADMIN")));
        assertTrue(AuthorityPrivileges.hasUserPrivileges(user("ROLE_DESIGNER")));
        assertTrue(AuthorityPrivileges.hasUserPrivileges(user("ROLE_DESIGNER_ALTERNATIVE")));
        assertTrue(AuthorityPrivileges.hasUserPrivileges(user("ROLE_WEBCLIENT")));
        assertFalse(AuthorityPrivileges.hasUserPrivileges(user()));
        assertFalse(AuthorityPrivileges.hasUserPrivileges(user("ROLE_OTHER", "PREA_s1001_SUFA")));
        assertFalse(AuthorityPrivileges.hasUserPrivileges(null));
    }

    @Test
    void hasAdminPrivileges() {
        assertTrue(AuthorityPrivileges.hasAdminPrivileges(user("ROLE_ADMIN")));
        assertTrue(AuthorityPrivileges.hasAdminPrivileges(user("ROLE_DESIGNER", "ROLE_ADMIN")));
        assertFalse(AuthorityPrivileges.hasAdminPrivileges(user("ROLE_DESIGNER")));
        assertFalse(AuthorityPrivileges.hasAdminPrivileges(user("ROLE_WEBCLIENT")));
        assertFalse(AuthorityPrivileges.hasAdminPrivileges(user("ADMIN")));
        assertFalse(AuthorityPrivileges.hasAdminPrivileges(null));
    }
}
