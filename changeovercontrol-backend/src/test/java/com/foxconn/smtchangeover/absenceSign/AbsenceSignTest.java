package com.foxconn.smtchangeover.absenceSign;

import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AbsenceSignTest {

    @Test
    void shouldCreateAbsenceSignWithBuilder() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate end = LocalDate.of(2024, 1, 31);
        LocalDateTime now = LocalDateTime.now();

        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(start)
                .endDate(end)
                .build();
        absenceSign.setCreatedAt(now);
        absenceSign.setCreatedBy("admin");

        assertThat(absenceSign).isNotNull();
        assertThat(absenceSign.getStartDate()).isEqualTo(start);
        assertThat(absenceSign.getEndDate()).isEqualTo(end);
        assertThat(absenceSign.getCreatedAt()).isEqualTo(now);
        assertThat(absenceSign.getCreatedBy()).isEqualTo("admin");
    }

    @Test
    void shouldInitializeTemporaryRegistrationsAsEmptyList() {
        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .build();

        assertThat(absenceSign.getTemporaryRegistrations()).isNotNull();
        assertThat(absenceSign.getTemporaryRegistrations()).isEmpty();
    }

    @Test
    void shouldHandleNullEndDate() {
        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .endDate(null)
                .build();

        assertThat(absenceSign.getEndDate()).isNull();
    }

    @Test
    void shouldSetTemporaryRegistrationsList() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        List<TemporaryRegistration> registrations = new ArrayList<>();
        registrations.add(TemporaryRegistration.builder()
                .user(user)
                .build());

        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .temporaryRegistrations(registrations)
                .build();

        assertThat(absenceSign.getTemporaryRegistrations()).hasSize(1);
        assertThat(absenceSign.getTemporaryRegistrations().get(0).getUser().getUsername()).isEqualTo("user001");
    }

    @Test
    void shouldSetUserRegistration() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .position(1)
                .user(user)
                .build();

        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .userRegistration(userReg)
                .build();

        assertThat(absenceSign.getUserRegistration()).isNotNull();
        assertThat(absenceSign.getUserRegistration().getId()).isEqualTo(1L);
        assertThat(absenceSign.getUserRegistration().getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(absenceSign.getUserRegistration().getUser().getUsername()).isEqualTo("user001");
    }

    @Test
    void shouldUseOnlyIdForEquality() {
        AbsenceSign sign1 = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();

        AbsenceSign sign2 = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 12, 31))
                .build();

        assertThat(sign1).isEqualTo(sign2);
        assertThat(sign1.hashCode()).isEqualTo(sign2.hashCode());
    }

    @Test
    void shouldNotBeEqualWithDifferentIds() {
        AbsenceSign sign1 = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .build();

        AbsenceSign sign2 = AbsenceSign.builder()
                .id(2L)
                .startDate(LocalDate.now())
                .build();

        assertThat(sign1).isNotEqualTo(sign2);
    }

    @Test
    void shouldHandleNullIdEquality() {
        AbsenceSign sign1 = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .build();

        AbsenceSign sign2 = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .build();

        assertThat(sign1).isEqualTo(sign2);
    }

    @Test
    void shouldCreateWithNoArgsConstructor() {
        AbsenceSign absenceSign = new AbsenceSign();

        assertThat(absenceSign).isNotNull();
        assertThat(absenceSign.getId()).isNull();
        assertThat(absenceSign.getStartDate()).isNull();
    }

    @Test
    void shouldCreateWithAllArgsConstructor() {
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(30);
        LocalDateTime created = LocalDateTime.now();
        List<TemporaryRegistration> regs = new ArrayList<>();

        AbsenceSign absenceSign = new AbsenceSign(1L, start, end, regs, null);
        absenceSign.setCreatedAt(created);
        absenceSign.setCreatedBy("admin");

        assertThat(absenceSign.getId()).isEqualTo(1L);
        assertThat(absenceSign.getStartDate()).isEqualTo(start);
        assertThat(absenceSign.getEndDate()).isEqualTo(end);
        assertThat(absenceSign.getCreatedAt()).isEqualTo(created);
        assertThat(absenceSign.getCreatedBy()).isEqualTo("admin");
        assertThat(absenceSign.getTemporaryRegistrations()).isEqualTo(regs);
    }

    @Test
    void shouldExcludeTemporaryRegistrationsFromToString() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        List<TemporaryRegistration> registrations = new ArrayList<>();
        registrations.add(TemporaryRegistration.builder()
                .user(user)
                .build());

        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .temporaryRegistrations(registrations)
                .build();

        String toString = absenceSign.toString();

        assertThat(toString).doesNotContain("temporaryRegistrations");
        assertThat(toString).contains("id=1");
    }

    @Test
    void shouldExcludeUserRegistrationFromToString() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .build();

        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .userRegistration(userReg)
                .build();

        String toString = absenceSign.toString();

        assertThat(toString).doesNotContain("userRegistration");
    }

    @Test
    void shouldAllowMutableTemporaryRegistrationsList() {
        AbsenceSign absenceSign = AbsenceSign.builder()
                .startDate(LocalDate.now())
                .build();

        User user1 = User.builder().registrationNumber("user1").build();
        User user2 = User.builder().registrationNumber("user2").build();

        List<TemporaryRegistration> mutableList = new ArrayList<>();
        mutableList.add(TemporaryRegistration.builder()
                .user(user1)
                .build());

        absenceSign.setTemporaryRegistrations(mutableList);

        assertThat(absenceSign.getTemporaryRegistrations()).hasSize(1);

        mutableList.add(TemporaryRegistration.builder()
                .user(user2)
                .build());

        assertThat(absenceSign.getTemporaryRegistrations()).hasSize(2);
    }

    @Test
    void shouldHandleDateRangeScenarios() {
        LocalDate start = LocalDate.of(2024, 1, 1);

        AbsenceSign singleDay = AbsenceSign.builder()
                .startDate(start)
                .endDate(start)
                .build();

        assertThat(singleDay.getStartDate()).isEqualTo(singleDay.getEndDate());

        AbsenceSign openEnded = AbsenceSign.builder()
                .startDate(start)
                .endDate(null)
                .build();

        assertThat(openEnded.getEndDate()).isNull();

        AbsenceSign multiDay = AbsenceSign.builder()
                .startDate(start)
                .endDate(start.plusDays(7))
                .build();

        assertThat(multiDay.getEndDate()).isAfter(multiDay.getStartDate());
    }

    @Test
    void shouldHandleTemporaryRegistrationsWithUserRelationship() {
        User user1 = User.builder()
                .registrationNumber("user001")
                .build();

        User user2 = User.builder()
                .registrationNumber("user002")
                .build();

        TemporaryRegistration tempReg1 = TemporaryRegistration.builder()
                .id(1L)
                .user(user1)
                .build();

        TemporaryRegistration tempReg2 = TemporaryRegistration.builder()
                .id(2L)
                .user(user2)
                .build();

        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .temporaryRegistrations(List.of(tempReg1, tempReg2))
                .build();

        assertThat(absenceSign.getTemporaryRegistrations()).hasSize(2);
        assertThat(absenceSign.getTemporaryRegistrations().get(0).getUser().getUsername()).isEqualTo("user001");
        assertThat(absenceSign.getTemporaryRegistrations().get(1).getUser().getUsername()).isEqualTo("user002");
    }
}
