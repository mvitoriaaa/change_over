package com.foxconn.smtchangeover.user;

import com.foxconn.smtchangeover.enums.UserStatus;
import com.foxconn.smtchangeover.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("User model tests")
class UserTest {

    @Test
    @DisplayName("Builder creates user with expected fields")
    void shouldBuildUserWithAllFields() {
        LocalDateTime now = LocalDateTime.now();
        User user = User.builder()
                .registrationNumber("abc123")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .lastLoginAt(now)
                .build();

        assertThat(user.getRegistrationNumber()).isEqualTo("abc123");
        assertThat(user.getPasswordHash()).isEqualTo("hashed");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getLastLoginAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("getUsername returns registrationNumber")
    void shouldReturnRegistrationNumberAsUsername() {
        User user = User.builder().registrationNumber("emp001").build();
        assertThat(user.getUsername()).isEqualTo("emp001");
    }

    @Test
    @DisplayName("getPassword returns passwordHash")
    void shouldReturnPasswordHashAsPassword() {
        User user = User.builder().passwordHash("secret").build();
        assertThat(user.getPassword()).isEqualTo("secret");
    }

    @Test
    @DisplayName("getAuthorities with roles returns role authorities")
    void shouldReturnRoleAuthoritiesWhenRolesPresent() {
        Role role = Role.builder()
                .roleId(1)
                .internalValue("ROLE_ADMIN")
                .displayName("Admin")
                .build();
        ChangeOverModule module = ChangeOverModule.builder()
                .id(1L)
                .internalValue("MODULE_TEST")
                .roleBlacklist("")
                .build();
        UserRole userRole = UserRole.builder()
                .role(role)
                .module(module)
                .build();
        User user = User.builder()
                .registrationNumber("admin")
                .roles(List.of(userRole))
                .build();

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        assertThat(authorities).hasSize(2); // USER + ROLE_ADMIN_MODULE_TEST
        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("USER", "ROLE_ADMIN_MODULE_TEST");
    }

    @Test
    @DisplayName("getAuthorities without roles returns default USER")
    void shouldReturnDefaultRoleUserWhenNoRoles() {
        User user = User.builder().registrationNumber("emp001").roles(null).build();

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        assertThat(authorities).hasSize(1);
        assertThat(authorities.iterator().next().getAuthority()).isEqualTo("USER");
    }

    @Test
    @DisplayName("getAuthorities with empty roles list returns default USER")
    void shouldReturnDefaultRoleUserWhenRolesEmpty() {
        User user = User.builder().registrationNumber("emp001").roles(List.of()).build();

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        assertThat(authorities).hasSize(1);
        assertThat(authorities.iterator().next().getAuthority()).isEqualTo("USER");
    }

    @Test
    @DisplayName("loadTranscient populates userRoles from authorities")
    void shouldPopulateUserRolesOnLoadTranscient() {
        Role role = Role.builder().roleId(1).internalValue("ROLE_OPERATOR").displayName("Op").build();
        ChangeOverModule module = ChangeOverModule.builder().id(1L).internalValue("MODULE_TEST").roleBlacklist("").build();
        UserRole userRole = UserRole.builder().role(role).module(module).build();
        User user = User.builder()
                .registrationNumber("op001")
                .roles(List.of(userRole))
                .build();

        user.loadTranscient();

        assertThat(user.getUserRoles()).containsExactlyInAnyOrder("ROLE_OPERATOR_MODULE_TEST", "USER");
    }

    @Test
    @DisplayName("loadTranscient with null roles sets default USER")
    void shouldSetDefaultRoleOnLoadTranscientWithNullRoles() {
        User user = User.builder().registrationNumber("emp001").roles(null).build();
        user.loadTranscient();
        assertThat(user.getUserRoles()).containsExactly("USER");
    }

    @Test
    @DisplayName("Equality is based on registrationNumber")
    void shouldBeEqualWhenSameRegistrationNumber() {
        User u1 = User.builder().registrationNumber("abc123").status(UserStatus.ACTIVE).build();
        User u2 = User.builder().registrationNumber("abc123").status(UserStatus.INACTIVE).build();

        assertThat(u1).isEqualTo(u2);
        assertThat(u1.hashCode()).isEqualTo(u2.hashCode());
    }

    @Test
    @DisplayName("Different registrationNumbers are not equal")
    void shouldNotBeEqualWithDifferentRegistrationNumbers() {
        User u1 = User.builder().registrationNumber("abc123").build();
        User u2 = User.builder().registrationNumber("xyz999").build();

        assertThat(u1).isNotEqualTo(u2);
    }

    @Test
    @DisplayName("NoArgs constructor creates empty user")
    void shouldCreateEmptyUserWithNoArgsConstructor() {
        User user = new User();
        assertThat(user).isNotNull();
        assertThat(user.getRegistrationNumber()).isNull();
        assertThat(user.getStatus()).isNull();
    }

    @Test
    @DisplayName("UserSettings and Employee can be set")
    void shouldSetUserSettingsAndEmployee() {
        Employee employee = Employee.builder()
                .registrationNumber("emp001")
                .fullName("John Doe")
                .corporateEmail("john@foxconn.com")
                .build();

        User user = User.builder().registrationNumber("emp001").build();
        user.setEmployee(employee);

        UserSettings settings = UserSettings.builder()
                .defaultLanguage("pt-BR")
                .build();
        user.setUserSettings(settings);

        assertThat(user.getEmployee().getFullName()).isEqualTo("John Doe");
        assertThat(user.getUserSettings().getDefaultLanguage()).isEqualTo("pt-BR");
    }

    @Test
    @DisplayName("getLoggedUser returns null when no security context")
    void shouldReturnNullWhenNoSecurityContext() {
        User loggedUser = User.getLoggedUser();
        assertThat(loggedUser).isNull();
    }

    @Test
    @DisplayName("Multiple roles produce distinct authorities")
    void shouldProduceDistinctAuthoritiesForDuplicateRoles() {
        Role role1 = Role.builder().roleId(1).internalValue("ROLE_ADMIN").displayName("Admin").build();
        Role role2 = Role.builder().roleId(2).internalValue("ROLE_ADMIN").displayName("Admin2").build();
        ChangeOverModule module = ChangeOverModule.builder().id(1L).internalValue("MODULE_TEST").roleBlacklist("").build();
        UserRole userRole1 = UserRole.builder().role(role1).module(module).build();
        UserRole userRole2 = UserRole.builder().role(role2).module(module).build();

        User user = User.builder()
                .registrationNumber("admin")
                .roles(List.of(userRole1, userRole2))
                .build();

        Collection<? extends GrantedAuthority> authorities = user.getAuthorities();

        assertThat(authorities).hasSize(2); // USER + ROLE_ADMIN_MODULE_TEST (deduplicated)
        assertThat(authorities).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("USER", "ROLE_ADMIN_MODULE_TEST");
    }
}
