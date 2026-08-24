package com.foxconn.smtchangeover.absenceSign;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AbsenceSignDTO Tests")
public class AbsenceSignDTOTest {

    @Nested
    @DisplayName("Base DTO Tests")
    class BaseTests {

        @Test
        @DisplayName("Should create Base DTO using SuperBuilder")
        void shouldCreateBaseUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDate endDate = LocalDate.of(2024, 1, 31);

            AbsenceSignDTO.Base base = AbsenceSignDTO.Base.builder()
                    .startDate(startDate)
                    .endDate(endDate)
                    .build();

            assertThat(base).isNotNull();
            assertThat(base.getStartDate()).isEqualTo(startDate);
            assertThat(base.getEndDate()).isEqualTo(endDate);
        }

        @Test
        @DisplayName("Should handle null endDate")
        void shouldHandleNullEndDate() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);

            AbsenceSignDTO.Base base = AbsenceSignDTO.Base.builder()
                    .startDate(startDate)
                    .endDate(null)
                    .build();

            assertThat(base.getStartDate()).isEqualTo(startDate);
            assertThat(base.getEndDate()).isNull();
        }

        @Test
        @DisplayName("Should support Data annotation getters and setters")
        void shouldSupportGettersAndSetters() {
            AbsenceSignDTO.Base base = AbsenceSignDTO.Base.builder().build();
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDate endDate = LocalDate.of(2024, 1, 31);

            base.setStartDate(startDate);
            base.setEndDate(endDate);

            assertThat(base.getStartDate()).isEqualTo(startDate);
            assertThat(base.getEndDate()).isEqualTo(endDate);
        }
    }

    @Nested
    @DisplayName("Request DTO Tests")
    class RequestTests {

        @Test
        @DisplayName("Should create Request DTO using SuperBuilder")
        void shouldCreateRequestUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDate endDate = LocalDate.of(2024, 1, 31);

            AbsenceSignDTO.Request request = AbsenceSignDTO.Request.builder()
                    .startDate(startDate)
                    .endDate(endDate)
                    .registrationId(1L)
                    .build();

            assertThat(request).isNotNull();
            assertThat(request.getStartDate()).isEqualTo(startDate);
            assertThat(request.getEndDate()).isEqualTo(endDate);
            assertThat(request.getRegistrationId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should inherit fields from Base")
        void shouldInheritFieldsFromBase() {
            AbsenceSignDTO.Request request = AbsenceSignDTO.Request.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .endDate(LocalDate.of(2024, 1, 31))
                    .registrationId(1L)
                    .build();

            assertThat(request).isInstanceOf(AbsenceSignDTO.Base.class);
            assertThat(request.getStartDate()).isNotNull();
            assertThat(request.getEndDate()).isNotNull();
        }

        @Test
        @DisplayName("Should handle null registrationId")
        void shouldHandleNullRegistrationId() {
            AbsenceSignDTO.Request request = AbsenceSignDTO.Request.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .registrationId(null)
                    .build();

            assertThat(request.getRegistrationId()).isNull();
        }

        @Test
        @DisplayName("Should support equality with callSuper")
        void shouldSupportEqualityWithCallSuper() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);

            AbsenceSignDTO.Request request1 = AbsenceSignDTO.Request.builder()
                    .startDate(startDate)
                    .registrationId(1L)
                    .build();

            AbsenceSignDTO.Request request2 = AbsenceSignDTO.Request.builder()
                    .startDate(startDate)
                    .registrationId(1L)
                    .build();

            assertThat(request1).isEqualTo(request2);
            assertThat(request1.hashCode()).isEqualTo(request2.hashCode());
        }
    }

    @Nested
    @DisplayName("RequestWithRegistrations DTO Tests")
    class RequestWithRegistrationsTests {

        @Test
        @DisplayName("Should create RequestWithRegistrations using SuperBuilder")
        void shouldCreateRequestWithRegistrationsUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);

            AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                    .startDate(startDate)
                    .endDate(LocalDate.of(2024, 1, 31))
                    .registrationId(1L)
                    .temporaryRegistrationsNumbers(List.of("user001"))
                    .build();

            assertThat(request).isNotNull();
            assertThat(request.getStartDate()).isEqualTo(startDate);
            assertThat(request.getRegistrationId()).isEqualTo(1L);
            assertThat(request.getTemporaryRegistrationsNumbers()).containsExactly("user001");
        }

        @Test
        @DisplayName("Should inherit all fields from Request")
        void shouldInheritAllFieldsFromRequest() {
            AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .registrationId(1L)
                    .temporaryRegistrationsNumbers(new ArrayList<>())
                    .build();

            assertThat(request).isInstanceOf(AbsenceSignDTO.Request.class);
            assertThat(request).isInstanceOf(AbsenceSignDTO.Base.class);
        }

        @Test
        @DisplayName("Should handle empty temporaryRegistrationsNumbers list")
        void shouldHandleEmptyTemporaryRegistrationsList() {
            AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .registrationId(1L)
                    .temporaryRegistrationsNumbers(List.of())
                    .build();

            assertThat(request.getTemporaryRegistrationsNumbers()).isEmpty();
        }

        @Test
        @DisplayName("Should handle null temporaryRegistrationsNumbers list")
        void shouldHandleNullTemporaryRegistrationsList() {
            AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .registrationId(1L)
                    .temporaryRegistrationsNumbers(null)
                    .build();

            assertThat(request.getTemporaryRegistrationsNumbers()).isNull();
        }

        @Test
        @DisplayName("Should handle multiple temporaryRegistrationsNumbers")
        void shouldHandleMultipleTemporaryRegistrations() {
            AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                    .startDate(LocalDate.of(2024, 1, 1))
                    .registrationId(1L)
                    .temporaryRegistrationsNumbers(List.of("user001", "user002"))
                    .build();

            assertThat(request.getTemporaryRegistrationsNumbers()).hasSize(2);
            assertThat(request.getTemporaryRegistrationsNumbers()).containsExactly("user001", "user002");
        }
    }

    @Nested
    @DisplayName("Response DTO Tests")
    class ResponseTests {

        @Test
        @DisplayName("Should create Response DTO using SuperBuilder")
        void shouldCreateResponseUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDate endDate = LocalDate.of(2024, 1, 31);
            LocalDateTime createdAt = LocalDateTime.now();

            AbsenceSignDTO.Response response = AbsenceSignDTO.Response.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(endDate)
                    .createdAt(createdAt)
                    .createdBy("admin")
                    .build();

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getStartDate()).isEqualTo(startDate);
            assertThat(response.getEndDate()).isEqualTo(endDate);
            assertThat(response.getCreatedAt()).isEqualTo(createdAt);
            assertThat(response.getCreatedBy()).isEqualTo("admin");
        }

        @Test
        @DisplayName("Should inherit fields from Base")
        void shouldInheritFieldsFromBase() {
            AbsenceSignDTO.Response response = AbsenceSignDTO.Response.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .createdAt(LocalDateTime.now())
                    .createdBy("admin")
                    .build();

            assertThat(response).isInstanceOf(AbsenceSignDTO.Base.class);
            assertThat(response.getStartDate()).isNotNull();
        }

        @Test
        @DisplayName("Should support all fields via getters and setters")
        void shouldSupportAllFieldsViaGettersAndSetters() {
            AbsenceSignDTO.Response response = AbsenceSignDTO.Response.builder().build();
            LocalDateTime now = LocalDateTime.now();

            response.setId(100L);
            response.setStartDate(LocalDate.of(2024, 1, 1));
            response.setEndDate(LocalDate.of(2024, 1, 31));
            response.setCreatedAt(now);
            response.setCreatedBy("testuser");

            assertThat(response.getId()).isEqualTo(100L);
            assertThat(response.getStartDate()).isEqualTo(LocalDate.of(2024, 1, 1));
            assertThat(response.getEndDate()).isEqualTo(LocalDate.of(2024, 1, 31));
            assertThat(response.getCreatedAt()).isEqualTo(now);
            assertThat(response.getCreatedBy()).isEqualTo("testuser");
        }
    }

    @Nested
    @DisplayName("ResponseWithRegistrations DTO Tests")
    class ResponseWithRegistrationsTests {

        @Test
        @DisplayName("Should create ResponseWithRegistrations using SuperBuilder")
        void shouldCreateResponseWithRegistrationsUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDateTime createdAt = LocalDateTime.now();
            UserDTO.Resume user = UserDTO.Resume.builder().registrationNumber("user001").fullName("John Doe").build();
            TemporaryRegistrationDTO.Response tempReg = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(user)
                    .createdBy("admin")
                    .createdAt(createdAt)
                    .build();

            AbsenceSignResponseWithRegistrationsDTO response = AbsenceSignResponseWithRegistrationsDTO.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(LocalDate.of(2024, 1, 31))
                    .createdAt(createdAt)
                    .createdBy("admin")
                    .temporaryRegistrations(List.of(tempReg))
                    .build();

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getStartDate()).isEqualTo(startDate);
            assertThat(response.getCreatedAt()).isEqualTo(createdAt);
            assertThat(response.getCreatedBy()).isEqualTo("admin");
            assertThat(response.getTemporaryRegistrations()).hasSize(1);
            assertThat(response.getTemporaryRegistrations().get(0).getId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("Should inherit all fields from Response")
        void shouldInheritAllFieldsFromResponse() {
            AbsenceSignResponseWithRegistrationsDTO response = AbsenceSignResponseWithRegistrationsDTO.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .createdAt(LocalDateTime.now())
                    .createdBy("admin")
                    .temporaryRegistrations(List.of())
                    .build();

            assertThat(response).isInstanceOf(AbsenceSignDTO.Response.class);
            assertThat(response).isInstanceOf(AbsenceSignDTO.Base.class);
        }

        @Test
        @DisplayName("Should handle empty temporaryRegistrations list")
        void shouldHandleEmptyTemporaryRegistrationsList() {
            AbsenceSignResponseWithRegistrationsDTO response = AbsenceSignResponseWithRegistrationsDTO.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .createdAt(LocalDateTime.now())
                    .createdBy("admin")
                    .temporaryRegistrations(List.of())
                    .build();

            assertThat(response.getTemporaryRegistrations()).isEmpty();
        }

        @Test
        @DisplayName("Should handle multiple temporaryRegistrations")
        void shouldHandleMultipleTemporaryRegistrations() {
            LocalDateTime createdAt = LocalDateTime.now();
            UserDTO.Resume user1 = UserDTO.Resume.builder().registrationNumber("user001").build();
            UserDTO.Resume user2 = UserDTO.Resume.builder().registrationNumber("user002").build();
            TemporaryRegistrationDTO.Response tempReg1 = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(user1)
                    .createdBy("admin")
                    .createdAt(createdAt)
                    .build();

            TemporaryRegistrationDTO.Response tempReg2 = TemporaryRegistrationDTO.Response.builder()
                    .id(2L)
                    .user(user2)
                    .createdBy("admin")
                    .createdAt(createdAt)
                    .build();

            AbsenceSignResponseWithRegistrationsDTO response = AbsenceSignResponseWithRegistrationsDTO.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .createdAt(createdAt)
                    .createdBy("admin")
                    .temporaryRegistrations(List.of(tempReg1, tempReg2))
                    .build();

            assertThat(response.getTemporaryRegistrations()).hasSize(2);
            assertThat(response.getTemporaryRegistrations().get(0).getId()).isEqualTo(1L);
            assertThat(response.getTemporaryRegistrations().get(1).getId()).isEqualTo(2L);
        }
    }

    @Nested
    @DisplayName("Update DTO Tests")
    class UpdateTests {

        @Test
        @DisplayName("Should create Update DTO using SuperBuilder")
        void shouldCreateUpdateUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);
            LocalDate endDate = LocalDate.of(2024, 1, 31);

            AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(endDate)
                    .build();

            assertThat(update).isNotNull();
            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getStartDate()).isEqualTo(startDate);
            assertThat(update.getEndDate()).isEqualTo(endDate);
        }

        @Test
        @DisplayName("Should inherit fields from Base")
        void shouldInheritFieldsFromBase() {
            AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .build();

            assertThat(update).isInstanceOf(AbsenceSignDTO.Base.class);
            assertThat(update.getStartDate()).isNotNull();
        }

        @Test
        @DisplayName("Should handle null endDate")
        void shouldHandleNullEndDate() {
            AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .endDate(null)
                    .build();

            assertThat(update.getEndDate()).isNull();
        }

        @Test
        @DisplayName("Should support equality with callSuper")
        void shouldSupportEqualityWithCallSuper() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);

            AbsenceSignDTO.Update update1 = AbsenceSignDTO.Update.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(LocalDate.of(2024, 1, 31))
                    .build();

            AbsenceSignDTO.Update update2 = AbsenceSignDTO.Update.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(LocalDate.of(2024, 1, 31))
                    .build();

            assertThat(update1).isEqualTo(update2);
            assertThat(update1.hashCode()).isEqualTo(update2.hashCode());
        }
    }

    @Nested
    @DisplayName("UpdateWithRegistrations DTO Tests")
    class UpdateWithRegistrationsTests {

        @Test
        @DisplayName("Should create UpdateWithRegistrations using SuperBuilder")
        void shouldCreateUpdateWithRegistrationsUsingBuilder() {
            LocalDate startDate = LocalDate.of(2024, 1, 1);

            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(startDate)
                    .endDate(LocalDate.of(2024, 1, 31))
                    .temporaryRegistrationsNumbers(List.of("user001"))
                    .build();

            assertThat(update).isNotNull();
            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getStartDate()).isEqualTo(startDate);
            assertThat(update.getTemporaryRegistrationsNumbers()).hasSize(1);
            assertThat(update.getTemporaryRegistrationsNumbers().get(0)).isEqualTo("user001");
        }

        @Test
        @DisplayName("Should inherit all fields from Update")
        void shouldInheritAllFieldsFromUpdate() {
            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .temporaryRegistrationsNumbers(List.of())
                    .build();

            assertThat(update).isInstanceOf(AbsenceSignDTO.Update.class);
            assertThat(update).isInstanceOf(AbsenceSignDTO.Base.class);
        }

        @Test
        @DisplayName("Should handle empty temporaryRegistrationsNumbers list")
        void shouldHandleEmptyTemporaryRegistrationsList() {
            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .temporaryRegistrationsNumbers(List.of())
                    .build();

            assertThat(update.getTemporaryRegistrationsNumbers()).isEmpty();
        }

        @Test
        @DisplayName("Should handle null temporaryRegistrationsNumbers list")
        void shouldHandleNullTemporaryRegistrationsList() {
            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .temporaryRegistrationsNumbers(null)
                    .build();

            assertThat(update.getTemporaryRegistrationsNumbers()).isNull();
        }

        @Test
        @DisplayName("Should handle multiple temporaryRegistrationsNumbers")
        void shouldHandleMultipleTemporaryRegistrations() {
            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .temporaryRegistrationsNumbers(List.of("user001", "user002"))
                    .build();

            assertThat(update.getTemporaryRegistrationsNumbers()).hasSize(2);
            assertThat(update.getTemporaryRegistrationsNumbers()).containsExactly("user001", "user002");
        }

        @Test
        @DisplayName("Should support setter for temporaryRegistrationsNumbers")
        void shouldSupportSettersForTemporaryRegistrations() {
            AbsenceSignDTO.UpdateWithRegistrations update = AbsenceSignDTO.UpdateWithRegistrations.builder()
                    .id(1L)
                    .startDate(LocalDate.of(2024, 1, 1))
                    .build();

            update.setTemporaryRegistrationsNumbers(List.of("user001"));

            assertThat(update.getTemporaryRegistrationsNumbers()).hasSize(1);
            assertThat(update.getTemporaryRegistrationsNumbers().get(0)).isEqualTo("user001");
        }
    }
}
