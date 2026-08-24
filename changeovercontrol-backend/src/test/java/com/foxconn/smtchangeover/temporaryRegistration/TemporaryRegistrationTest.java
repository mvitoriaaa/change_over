package com.foxconn.smtchangeover.temporaryRegistration;

import com.foxconn.smtchangeover.model.AbsenceSign;
import com.foxconn.smtchangeover.model.TemporaryRegistration;
import com.foxconn.smtchangeover.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TemporaryRegistration Entity Tests")
public class TemporaryRegistrationTest {

    @Test
    @DisplayName("Should create TemporaryRegistration using builder")
    void shouldCreateTemporaryRegistrationUsingBuilder() {
        LocalDateTime now = LocalDateTime.now();
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .build();
        registration.setCreatedAt(now);
        registration.setCreatedBy("admin");

        assertThat(registration).isNotNull();
        assertThat(registration.getId()).isEqualTo(1L);
        assertThat(registration.getUser()).isEqualTo(user);
        assertThat(registration.getCreatedAt()).isEqualTo(now);
        assertThat(registration.getCreatedBy()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Should create TemporaryRegistration using AllArgsConstructor")
    void shouldCreateTemporaryRegistrationUsingAllArgsConstructor() {
        LocalDateTime now = LocalDateTime.now();
        User user = User.builder().registrationNumber("user001").build();
        AbsenceSign absenceSign = AbsenceSign.builder().id(1L).startDate(LocalDate.now()).build();

        TemporaryRegistration registration = new TemporaryRegistration(1L, user, absenceSign);
        registration.setCreatedAt(now);
        registration.setCreatedBy("admin");

        assertThat(registration).isNotNull();
        assertThat(registration.getId()).isEqualTo(1L);
        assertThat(registration.getUser()).isEqualTo(user);
        assertThat(registration.getCreatedAt()).isEqualTo(now);
        assertThat(registration.getCreatedBy()).isEqualTo("admin");
        assertThat(registration.getAbsenceSign()).isEqualTo(absenceSign);
    }

    @Test
    @DisplayName("Should create TemporaryRegistration using NoArgsConstructor")
    void shouldCreateTemporaryRegistrationUsingNoArgsConstructor() {
        TemporaryRegistration registration = new TemporaryRegistration();

        assertThat(registration).isNotNull();
        assertThat(registration.getId()).isNull();
        assertThat(registration.getUser()).isNull();
        assertThat(registration.getCreatedAt()).isNull();
        assertThat(registration.getCreatedBy()).isNull();
    }

    @Test
    @DisplayName("Should create TemporaryRegistration with only required fields")
    void shouldCreateTemporaryRegistrationWithOnlyRequiredFields() {
        LocalDateTime now = LocalDateTime.now();

        TemporaryRegistration registration = TemporaryRegistration.builder().build();
        registration.setCreatedAt(now);
        registration.setCreatedBy("admin");

        assertThat(registration).isNotNull();
        assertThat(registration.getCreatedAt()).isEqualTo(now);
        assertThat(registration.getCreatedBy()).isEqualTo("admin");
        assertThat(registration.getUser()).isNull();
        assertThat(registration.getAbsenceSign()).isNull();
    }

    @Test
    @DisplayName("Should use only id for equality comparison")
    void shouldUseOnlyIdForEquality() {
        User user1 = User.builder().registrationNumber("user001").build();
        User user2 = User.builder().registrationNumber("user002").build();

        TemporaryRegistration reg1 = TemporaryRegistration.builder()
                .id(1L)
                .user(user1)
                .build();

        TemporaryRegistration reg2 = TemporaryRegistration.builder()
                .id(1L)
                .user(user2)
                .build();

        assertThat(reg1).isEqualTo(reg2);
        assertThat(reg1.hashCode()).isEqualTo(reg2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when ids are different")
    void shouldNotBeEqualWhenIdsAreDifferent() {
        TemporaryRegistration reg1 = TemporaryRegistration.builder()
                .id(1L)
                .build();

        TemporaryRegistration reg2 = TemporaryRegistration.builder()
                .id(2L)
                .build();

        assertThat(reg1).isNotEqualTo(reg2);
        assertThat(reg1.hashCode()).isNotEqualTo(reg2.hashCode());
    }

    @Test
    @DisplayName("Should be equal to itself")
    void shouldBeEqualToItself() {
        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .build();

        assertThat(registration).isEqualTo(registration);
        assertThat(registration.hashCode()).isEqualTo(registration.hashCode());
    }

    @Test
    @DisplayName("Should not be equal to null")
    void shouldNotBeEqualToNull() {
        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .build();

        assertThat(registration).isNotEqualTo(null);
    }

    @Test
    @DisplayName("Should exclude absenceSign from toString")
    void shouldExcludeAbsenceSignFromToString() {
        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();

        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .absenceSign(absenceSign)
                .build();

        String toString = registration.toString();

        assertThat(toString).doesNotContain("absenceSign");
        assertThat(toString).contains("id=1");
    }

    @Test
    @DisplayName("Should exclude user from toString")
    void shouldExcludeUserFromToString() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .build();

        String toString = registration.toString();

        assertThat(toString).doesNotContain("user");
        assertThat(toString).contains("id=1");
    }

    @Test
    @DisplayName("Should set relationship with AbsenceSign")
    void shouldSetRelationshipWithAbsenceSign() {
        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();

        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .absenceSign(absenceSign)
                .build();

        assertThat(registration.getAbsenceSign()).isNotNull();
        assertThat(registration.getAbsenceSign()).isEqualTo(absenceSign);
        assertThat(registration.getAbsenceSign().getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should allow null absenceSign")
    void shouldAllowNullAbsenceSign() {
        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .absenceSign(null)
                .build();

        assertThat(registration.getAbsenceSign()).isNull();
    }

    @Test
    @DisplayName("Should set user relationship")
    void shouldSetUserRelationship() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .build();

        assertThat(registration.getUser()).isNotNull();
        assertThat(registration.getUser().getUsername()).isEqualTo("user001");
    }

    @Test
    @DisplayName("Should allow null user")
    void shouldAllowNullUser() {
        TemporaryRegistration registration = TemporaryRegistration.builder()
                .id(1L)
                .user(null)
                .build();

        assertThat(registration.getUser()).isNull();
    }

    @Test
    @DisplayName("Should support Data annotation getters and setters")
    void shouldSupportDataAnnotationGettersAndSetters() {
        TemporaryRegistration registration = new TemporaryRegistration();
        LocalDateTime now = LocalDateTime.now();
        User user = User.builder().registrationNumber("user001").build();

        registration.setId(1L);
        registration.setUser(user);
        registration.setCreatedAt(now);
        registration.setCreatedBy("admin");

        assertThat(registration.getId()).isEqualTo(1L);
        assertThat(registration.getUser()).isEqualTo(user);
        assertThat(registration.getCreatedAt()).isEqualTo(now);
        assertThat(registration.getCreatedBy()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Should set absenceSign using setter")
    void shouldSetAbsenceSignUsingSetter() {
        TemporaryRegistration registration = new TemporaryRegistration();
        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();

        registration.setAbsenceSign(absenceSign);

        assertThat(registration.getAbsenceSign()).isEqualTo(absenceSign);
    }

    @Test
    @DisplayName("Should handle null ids for equality")
    void shouldHandleNullIdsForEquality() {
        TemporaryRegistration reg1 = TemporaryRegistration.builder().build();
        TemporaryRegistration reg2 = TemporaryRegistration.builder().build();

        // Both have null id, so they are equal by @EqualsAndHashCode(of = "id")
        assertThat(reg1).isEqualTo(reg2);
    }
}
