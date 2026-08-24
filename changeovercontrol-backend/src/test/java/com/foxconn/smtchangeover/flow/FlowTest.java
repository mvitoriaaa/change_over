package com.foxconn.smtchangeover.flow;

import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.UserRegistration;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class FlowTest {

    @Test
    void shouldCreateApprovalFlow_NoArgs() {
        // Ensure no-args constructor and setters work
        Flow flow = new Flow();
        flow.setId(1L);
        flow.setTitle("Test Flow");
        flow.setSequential(true);
        flow.setUseTo(UseToEnum.FAI);
        flow.setCreatedBy("admin");

        // Verify getters
        assertThat(flow.getId()).isEqualTo(1L);
        assertThat(flow.getTitle()).isEqualTo("Test Flow");
        assertThat(flow.getSequential()).isTrue();
        assertThat(flow.getUseTo()).isEqualTo(UseToEnum.FAI);
        assertThat(flow.getCreatedBy()).isEqualTo("admin");

        // Verify default list initialization
        assertThat(flow.getRegistration()).isNotNull();
    }

    @Test
    void shouldCreateApprovalFlow_Builder() {
        // Test Builder pattern and @Builder.Default for list
        Flow flow = Flow.builder()
                .id(1L)
                .title("Test Flow")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .createdBy("admin")
                .build();

        assertThat(flow.getId()).isEqualTo(1L);
        assertThat(flow.getRegistration()).isNotNull().isEmpty();
    }

    @Test
    void shouldManageRegistrationList() {
        // Verify list management and relationship
        Flow flow = new Flow();
        UserRegistration user1 = new UserRegistration();
        UserRegistration user2 = new UserRegistration();

        flow.setRegistration(Arrays.asList(user1, user2));

        assertThat(flow.getRegistration()).hasSize(2);
        assertThat(flow.getRegistration()).containsExactly(user1, user2);
    }

    @Test
    void shouldTestEqualsAndHashCode_Exhaustive() {
        // 1. Happy Path: Same ID (equality depends ONLY on ID per annotation)
        Flow flow1 = Flow.builder().id(1L).title("A").build();
        Flow flow2 = Flow.builder().id(1L).title("B").build();

        // This implicitly calls 'canEqual', satisfying coverage requirements
        assertThat(flow1).isEqualTo(flow2);
        assertThat(flow1.hashCode()).isEqualTo(flow2.hashCode());

        // 2. Diff ID
        Flow flow3 = Flow.builder().id(2L).title("A").build();
        assertThat(flow1).isNotEqualTo(flow3);
        assertThat(flow1.hashCode()).isNotEqualTo(flow3.hashCode());

        // 3. Null ID vs Null ID (Should be equal)
        Flow flowNull1 = Flow.builder().id(null).build();
        Flow flowNull2 = Flow.builder().id(null).build();
        assertThat(flowNull1).isEqualTo(flowNull2);
        assertThat(flowNull1.hashCode()).isEqualTo(flowNull2.hashCode());

        // 4. Null ID vs Value ID
        assertThat(flowNull1).isNotEqualTo(flow1);
        assertThat(flow1).isNotEqualTo(flowNull1);

        // 5. Identity and Type checks
        assertThat(flow1).isEqualTo(flow1); // Identity
        assertThat(flow1).isNotEqualTo(null); // Null check
        assertThat(flow1).isNotEqualTo(new Object()); // Type check
    }

    @Test
    void shouldTestToString() {
        // Verify toString generation and @ToString.Exclude on list
        Flow flow = Flow.builder().id(1L).title("String Test").build();

        String result = flow.toString();

        assertThat(result).contains("id=1", "title=String Test");
        assertThat(result).doesNotContain("UserRegistration"); // Excluded field
    }

    @Test
    void shouldCreateWithAllArgsConstructor() {
        // Cover @AllArgsConstructor generated code
        LocalDateTime now = LocalDateTime.now();
        Flow flow = new Flow(1L, "Title", true, true, UseToEnum.FAI, false, true, null, new ArrayList<>(), "User", now);
        assertThat(flow.getId()).isEqualTo(1L);
    }

    @Test
    void shouldHandleNullRegistrationList() {
        Flow flow = new Flow();
        flow.setRegistration(null);
        assertThat(flow.getRegistration()).isNull();
    }

    @Test
    void shouldHandleEmptyRegistrationList() {
        Flow flow = Flow.builder()
                .id(1L)
                .title("Test Flow")
                .registration(new ArrayList<>())
                .build();
        assertThat(flow.getRegistration()).isEmpty();
    }

    @Test
    void shouldSupportAllUseToEnumValues() {
        Flow flow1 = Flow.builder().useTo(UseToEnum.FAI).build();
        Flow flow2 = Flow.builder().useTo(UseToEnum.CHECKLIST).build();
        Flow flow3 = Flow.builder().useTo(UseToEnum.CHANGE_OVER_REPORT).build();

        assertThat(flow1.getUseTo()).isEqualTo(UseToEnum.FAI);
        assertThat(flow2.getUseTo()).isEqualTo(UseToEnum.CHECKLIST);
        assertThat(flow3.getUseTo()).isEqualTo(UseToEnum.CHANGE_OVER_REPORT);
    }

    @Test
    void shouldHaveDefaultValuesForEnabledAndSequential() {
        Flow flow = new Flow();
        flow.setTitle("Test Flow");
        flow.setUseTo(UseToEnum.FAI);

        assertThat(flow.getEnabled()).isTrue();
        assertThat(flow.getSequential()).isFalse();
    }

    @Test
    void shouldSetEnabledAndSequentialExplicitly() {
        Flow flow = Flow.builder()
                .title("Test Flow")
                .enabled(false)
                .sequential(true)
                .build();

        assertThat(flow.getEnabled()).isFalse();
        assertThat(flow.getSequential()).isTrue();
    }

    @Test
    void shouldOverrideDefaultValues() {
        Flow flow = new Flow();
        flow.setEnabled(false);
        flow.setSequential(true);

        assertThat(flow.getEnabled()).isFalse();
        assertThat(flow.getSequential()).isTrue();
    }

    @Test
    void shouldHandleAllFieldsWithBuilder() {
        LocalDateTime now = LocalDateTime.now();
        Flow flow = Flow.builder()
                .id(1L)
                .title("Complete Flow")
                .sequential(true)
                .enabled(true)
                .useTo(UseToEnum.CHECKLIST)
                .createdBy("user")
                .createdAt(now)
                .build();

        assertThat(flow.getId()).isEqualTo(1L);
        assertThat(flow.getTitle()).isEqualTo("Complete Flow");
        assertThat(flow.getSequential()).isTrue();
        assertThat(flow.getEnabled()).isTrue();
        assertThat(flow.getUseTo()).isEqualTo(UseToEnum.CHECKLIST);
        assertThat(flow.getCreatedBy()).isEqualTo("user");
        assertThat(flow.getCreatedAt()).isEqualTo(now);
    }
}