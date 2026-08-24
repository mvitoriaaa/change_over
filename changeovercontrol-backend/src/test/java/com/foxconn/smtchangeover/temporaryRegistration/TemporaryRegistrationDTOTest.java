package com.foxconn.smtchangeover.temporaryRegistration;

import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.dto.UserDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TemporaryRegistrationDTO Tests")
public class TemporaryRegistrationDTOTest {

    @Nested
    @DisplayName("Request DTO Tests")
    class RequestTests {

        @Test
        @DisplayName("Should create Request DTO using builder")
        void shouldCreateRequestUsingBuilder() {
            TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(Arrays.asList("user001", "user002"))
                    .build();

            assertThat(request).isNotNull();
            assertThat(request.getRegistrationNumbers()).containsExactly("user001", "user002");
        }

        @Test
        @DisplayName("Should create Request with single registration number")
        void shouldCreateRequestWithSingleUserId() {
            TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(List.of("user001"))
                    .build();

            assertThat(request.getRegistrationNumbers()).hasSize(1);
            assertThat(request.getRegistrationNumbers().get(0)).isEqualTo("user001");
        }

        @Test
        @DisplayName("Should create Request with empty registrationNumbers")
        void shouldCreateRequestWithEmptyUserIdList() {
            TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(List.of())
                    .build();

            assertThat(request.getRegistrationNumbers()).isEmpty();
        }

        @Test
        @DisplayName("Should create Request with null registrationNumbers")
        void shouldCreateRequestWithNullUserIdList() {
            TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(null)
                    .build();

            assertThat(request.getRegistrationNumbers()).isNull();
        }

        @Test
        @DisplayName("Should support setters")
        void shouldSupportSetters() {
            TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder().build();

            request.setRegistrationNumbers(Arrays.asList("user001", "user002"));

            assertThat(request.getRegistrationNumbers()).containsExactly("user001", "user002");
        }

        @Test
        @DisplayName("Should support equality")
        void shouldSupportEquality() {
            TemporaryRegistrationDTO.Request request1 = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(List.of("user001", "user002"))
                    .build();

            TemporaryRegistrationDTO.Request request2 = TemporaryRegistrationDTO.Request.builder()
                    .registrationNumbers(List.of("user001", "user002"))
                    .build();

            assertThat(request1).isEqualTo(request2);
            assertThat(request1.hashCode()).isEqualTo(request2.hashCode());
        }
    }

    @Nested
    @DisplayName("Response DTO Tests")
    class ResponseTests {

        @Test
        @DisplayName("Should create Response DTO using builder")
        void shouldCreateResponseUsingBuilder() {
            LocalDateTime now = LocalDateTime.now();
            UserDTO.Resume user = UserDTO.Resume.builder()
                    .registrationNumber("user001")
                    .fullName("John Doe")
                    .build();

            TemporaryRegistrationDTO.Response response = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(user)
                    .createdAt(now)
                    .createdBy("admin")
                    .build();

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getUser()).isEqualTo(user);
            assertThat(response.getUser().getRegistrationNumber()).isEqualTo("user001");
            assertThat(response.getCreatedAt()).isEqualTo(now);
            assertThat(response.getCreatedBy()).isEqualTo("admin");
        }

        @Test
        @DisplayName("Should create Response with null user")
        void shouldCreateResponseWithNullUser() {
            TemporaryRegistrationDTO.Response response = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(null)
                    .createdBy("admin")
                    .build();

            assertThat(response.getUser()).isNull();
        }

        @Test
        @DisplayName("Should support all fields via getters and setters")
        void shouldSupportAllFieldsViaGettersAndSetters() {
            TemporaryRegistrationDTO.Response response = TemporaryRegistrationDTO.Response.builder().build();
            LocalDateTime now = LocalDateTime.now();
            UserDTO.Resume user = UserDTO.Resume.builder().registrationNumber("user001").build();

            response.setId(1L);
            response.setUser(user);
            response.setCreatedAt(now);
            response.setCreatedBy("admin");

            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getUser()).isEqualTo(user);
            assertThat(response.getCreatedAt()).isEqualTo(now);
            assertThat(response.getCreatedBy()).isEqualTo("admin");
        }

        @Test
        @DisplayName("Should support equality")
        void shouldSupportEquality() {
            LocalDateTime now = LocalDateTime.now();
            UserDTO.Resume user = UserDTO.Resume.builder().registrationNumber("user001").build();

            TemporaryRegistrationDTO.Response response1 = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(user)
                    .createdAt(now)
                    .createdBy("admin")
                    .build();

            TemporaryRegistrationDTO.Response response2 = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(user)
                    .createdAt(now)
                    .createdBy("admin")
                    .build();

            assertThat(response1).isEqualTo(response2);
            assertThat(response1.hashCode()).isEqualTo(response2.hashCode());
        }

        @Test
        @DisplayName("Should handle null optional fields")
        void shouldHandleNullOptionalFields() {
            TemporaryRegistrationDTO.Response response = TemporaryRegistrationDTO.Response.builder()
                    .id(1L)
                    .user(null)
                    .createdAt(null)
                    .createdBy("admin")
                    .build();

            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getUser()).isNull();
            assertThat(response.getCreatedAt()).isNull();
        }
    }

    @Nested
    @DisplayName("Update DTO Tests")
    class UpdateTests {

        @Test
        @DisplayName("Should create Update DTO using builder")
        void shouldCreateUpdateUsingBuilder() {
            TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .registrationNumbers(Arrays.asList("user001", "user002"))
                    .build();

            assertThat(update).isNotNull();
            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getRegistrationNumbers()).containsExactly("user001", "user002");
        }

        @Test
        @DisplayName("Should create Update with required fields only")
        void shouldCreateUpdateWithRequiredFieldsOnly() {
            TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .build();

            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getRegistrationNumbers()).isNull();
        }

        @Test
        @DisplayName("Should support equality")
        void shouldSupportEquality() {
            TemporaryRegistrationDTO.Update update1 = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .registrationNumbers(List.of("user001"))
                    .build();

            TemporaryRegistrationDTO.Update update2 = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .registrationNumbers(List.of("user001"))
                    .build();

            assertThat(update1).isEqualTo(update2);
            assertThat(update1.hashCode()).isEqualTo(update2.hashCode());
        }

        @Test
        @DisplayName("Should support all fields via getters and setters")
        void shouldSupportAllFieldsViaGettersAndSetters() {
            TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder().build();

            update.setId(1L);
            update.setRegistrationNumbers(Arrays.asList("user001", "user002"));

            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getRegistrationNumbers()).containsExactly("user001", "user002");
        }

        @Test
        @DisplayName("Should handle null optional fields")
        void shouldHandleNullOptionalFields() {
            TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .registrationNumbers(null)
                    .build();

            assertThat(update.getId()).isEqualTo(1L);
            assertThat(update.getRegistrationNumbers()).isNull();
        }

        @Test
        @DisplayName("Should update individual fields")
        void shouldUpdateIndividualFields() {
            TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                    .id(1L)
                    .registrationNumbers(List.of("user001"))
                    .build();

            update.setRegistrationNumbers(Arrays.asList("user002", "user003"));

            assertThat(update.getRegistrationNumbers()).containsExactly("user002", "user003");
            assertThat(update.getId()).isEqualTo(1L);
        }
    }
}
