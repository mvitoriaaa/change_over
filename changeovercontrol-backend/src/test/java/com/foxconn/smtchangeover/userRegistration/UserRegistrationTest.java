package com.foxconn.smtchangeover.userRegistration;

import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.model.*;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class UserRegistrationTest {

    @Test
    void shouldCreateUserRegistrationWithSetters() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        Flow flow = Flow.builder()
                .id(1L)
                .title("Test Flow")
                .build();

        UserRegistration userReg = new UserRegistration();
        userReg.setId(1L);
        userReg.setResponsibility(UserResponsibility.APPROVE);
        userReg.setPosition(1);
        userReg.setUser(user);
        userReg.setFlow(flow);

        assertThat(userReg.getId()).isEqualTo(1L);
        assertThat(userReg.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(userReg.getPosition()).isEqualTo(1);
        assertThat(userReg.getUser()).isEqualTo(user);
        assertThat(userReg.getUser().getUsername()).isEqualTo("user001");
        assertThat(userReg.getFlow()).isEqualTo(flow);
    }

    @Test
    void shouldCreateUserRegistrationWithBuilder() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .position(1)
                .user(user)
                .build();

        assertThat(userReg.getId()).isEqualTo(1L);
        assertThat(userReg.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(userReg.getPosition()).isEqualTo(1);
        assertThat(userReg.getUser().getUsername()).isEqualTo("user001");
    }

    @Test
    void shouldTestEqualsAndHashCodeBranches() {
        User user1 = User.builder().registrationNumber("user1").build();
        User user2 = User.builder().registrationNumber("user2").build();

        UserRegistration userReg1 = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user1)
                .build();

        UserRegistration userReg2 = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.OBSERVER)
                .user(user2)
                .build();

        UserRegistration userReg3 = UserRegistration.builder()
                .id(2L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user1)
                .build();

        assertThat(userReg1).isEqualTo(userReg1);
        assertThat(userReg1).isEqualTo(userReg2);
        assertThat(userReg1.hashCode()).isEqualTo(userReg2.hashCode());
        assertThat(userReg1).isNotEqualTo(userReg3);
        assertThat(userReg1.hashCode()).isNotEqualTo(userReg3.hashCode());
        assertThat(userReg1).isNotEqualTo(null);
        assertThat(userReg1).isNotEqualTo(new Object());
    }

    @Test
    void shouldTestEqualsWithNullIds() {
        User user = User.builder().registrationNumber("user1").build();

        UserRegistration userRegNullId1 = UserRegistration.builder()
                .id(null)
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .build();

        UserRegistration userRegNullId2 = UserRegistration.builder()
                .id(null)
                .responsibility(UserResponsibility.OBSERVER)
                .user(user)
                .build();

        UserRegistration userRegWithId = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .build();

        assertThat(userRegNullId1).isEqualTo(userRegNullId2);
        assertThat(userRegNullId1.hashCode()).isEqualTo(userRegNullId2.hashCode());
        assertThat(userRegNullId1).isNotEqualTo(userRegWithId);
        assertThat(userRegWithId).isNotEqualTo(userRegNullId1);
    }

    @Test
    void shouldTestToStringAndExclusions() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        Flow flow = Flow.builder()
                .id(5L)
                .title("Test Flow")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .position(1)
                .user(user)
                .flow(flow)
                .build();

        String result = userReg.toString();

        assertThat(result).contains("UserRegistration", "id=1", "responsibility=APPROVE", "position=1");
        assertThat(result).doesNotContain("user=User");
        assertThat(result).doesNotContain("flow=Flow");
    }

    @Test
    void shouldCreateWithAllFields() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        Flow flow = Flow.builder()
                .id(1L)
                .title("Test Flow")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .position(1)
                .user(user)
                .flow(flow)
                .build();

        assertThat(userReg.getId()).isEqualTo(1L);
        assertThat(userReg.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(userReg.getPosition()).isEqualTo(1);
        assertThat(userReg.getUser()).isEqualTo(user);
        assertThat(userReg.getFlow()).isEqualTo(flow);
    }

    @Test
    void shouldHandleNullUser() {
        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(null)
                .build();

        assertThat(userReg.getUser()).isNull();
    }

    @Test
    void shouldHandleNullFlow() {
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .flow(null)
                .build();

        assertThat(userReg.getFlow()).isNull();
    }

    @Test
    void shouldSupportAllResponsibilityEnums() {
        User user = User.builder().registrationNumber("user").build();

        UserRegistration userReg1 = UserRegistration.builder()
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .build();

        UserRegistration userReg2 = UserRegistration.builder()
                .responsibility(UserResponsibility.OBSERVER)
                .user(user)
                .build();

        assertThat(userReg1.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(userReg2.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER);
    }

    @Test
    void shouldHandleNullOptionalFields() {
        User user = User.builder().registrationNumber("user").build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .position(null)
                .user(user)
                .flow(null)
                .build();

        assertThat(userReg.getPosition()).isNull();
        assertThat(userReg.getFlow()).isNull();
    }

    @Test
    void shouldUpdateFieldsAfterCreation() {
        User user1 = User.builder().registrationNumber("user1").build();
        User user2 = User.builder().registrationNumber("user2").build();

        UserRegistration userReg = new UserRegistration();
        userReg.setResponsibility(UserResponsibility.APPROVE);
        userReg.setUser(user1);

        userReg.setResponsibility(UserResponsibility.OBSERVER);
        userReg.setUser(user2);

        assertThat(userReg.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER);
        assertThat(userReg.getUser()).isEqualTo(user2);
    }

    @Test
    void shouldMaintainBidirectionalRelationship() {
        User user = User.builder().registrationNumber("user").build();
        Flow flow = Flow.builder().id(1L).title("Test Flow").build();

        UserRegistration userReg = new UserRegistration();
        userReg.setUser(user);
        userReg.setFlow(flow);

        assertThat(userReg.getUser()).isEqualTo(user);
        assertThat(userReg.getFlow()).isEqualTo(flow);
    }

    @Test
    void shouldInitializeAbsenceSignsAsEmptyList() {
        UserRegistration userReg = UserRegistration.builder()
                .responsibility(UserResponsibility.APPROVE)
                .build();

        assertThat(userReg.getAbsenceSigns()).isNotNull();
        assertThat(userReg.getAbsenceSigns()).isEmpty();
    }

    @Test
    void shouldHandleAbsenceSignsRelationship() {
        User user = User.builder().registrationNumber("user").build();

        UserRegistration userReg = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(user)
                .absenceSigns(new ArrayList<>())
                .build();

        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(java.time.LocalDate.now())
                .userRegistration(userReg)
                .build();
        absenceSign.setCreatedBy("admin");

        userReg.getAbsenceSigns().add(absenceSign);

        assertThat(userReg.getAbsenceSigns()).hasSize(1);
        assertThat(userReg.getAbsenceSigns().get(0)).isEqualTo(absenceSign);
    }
}
