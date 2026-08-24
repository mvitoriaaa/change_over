package com.foxconn.smtchangeover.temporaryRegistration;

import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.mapper.TemporaryRegistrationMapper;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.model.AbsenceSign;
import com.foxconn.smtchangeover.model.TemporaryRegistration;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.utils.DepartmentMapperHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TemporaryRegistrationMapper Tests")
class TemporaryRegistrationMapperTest {

    private TemporaryRegistrationMapper mapper;
    
    @Mock
    private DepartmentMapperHelper departmentMapperHelper;

    @BeforeEach
    void setUp() throws Exception {
        mapper = Mappers.getMapper(TemporaryRegistrationMapper.class);
        UserMapper userMapper = Mappers.getMapper(UserMapper.class);

        // Inject DepartmentMapperHelper into UserMapper (declared in the abstract class)
        injectField(userMapper, "departmentMapperHelper", departmentMapperHelper);

        // Inject UserMapper into TemporaryRegistrationMapper (traverses impl → abstract class)
        injectField(mapper, "userMapper", userMapper);

        // Mock default behavior using lenient to avoid UnnecessaryStubbing warnings
        lenient().when(departmentMapperHelper.mapActiveDepartments(any())).thenReturn(new ArrayList<>());
    }

    private static void injectField(Object target, String fieldName, Object value) throws Exception {
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field f = clazz.getDeclaredField(fieldName);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    @Test
    @DisplayName("Should map Request DTO to Entity - user and registrationNumbers are ignored")
    void shouldMapRequestDtoToEntity() {
        // given
        TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                .registrationNumbers(Arrays.asList("user001", "user002"))
                .build();

        // when
        TemporaryRegistration result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getCreatedBy()).isNull(); // Request has no createdBy field
        assertThat(result.getUser()).isNull(); // ignored in mapping
        assertThat(result.getId()).isNull();
        assertThat(result.getCreatedAt()).isNull();
    }

    @Test
    @DisplayName("Should map Request with null registrationNumbers")
    void shouldMapRequestWithNullCreatedBy() {
        // given
        TemporaryRegistrationDTO.Request request = TemporaryRegistrationDTO.Request.builder()
                .registrationNumbers(null)
                .build();

        // when
        TemporaryRegistration result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getCreatedBy()).isNull();
    }

    @Test
    @DisplayName("Should map Update DTO to Entity - only id is mapped")
    void shouldMapUpdateDtoToEntity() {
        // given
        TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                .id(1L)
                .registrationNumbers(List.of("user001", "user002"))
                .build();

        // when
        TemporaryRegistration result = mapper.toEntity(update);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCreatedBy()).isNull(); // Update has no createdBy field
        assertThat(result.getUser()).isNull(); // ignored in mapping
        assertThat(result.getCreatedAt()).isNull(); // ignored in mapping
    }

    @Test
    @DisplayName("Should map Update with null registrationNumbers")
    void shouldMapUpdateWithNullCreatedBy() {
        // given
        TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                .id(1L)
                .registrationNumbers(null)
                .build();

        // when
        TemporaryRegistration result = mapper.toEntity(update);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCreatedBy()).isNull();
    }

    @Test
    @DisplayName("Should map Entity to Response DTO")
    void shouldMapEntityToResponseDto() {
        // given
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedAt = LocalDateTime.now();
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        TemporaryRegistration entity = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");
        entity.setUpdatedAt(updatedAt);
        entity.setUpdatedBy("modifier");

        // when
        TemporaryRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        assertThat(result.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(result.getUpdatedBy()).isEqualTo("modifier");
        assertThat(result.getUser()).isNotNull();
        assertThat(result.getUser().getRegistrationNumber()).isEqualTo("user001");
    }

    @Test
    @DisplayName("Should map Entity with null user to Response DTO")
    void shouldMapEntityWithNullUserToResponseDto() {
        // given
        LocalDateTime createdAt = LocalDateTime.now();

        TemporaryRegistration entity = TemporaryRegistration.builder()
                .id(1L)
                .user(null)
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");

        // when
        TemporaryRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUser()).isNull();
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
        assertThat(result.getCreatedBy()).isEqualTo("admin");
    }

    @Test
    @DisplayName("Should handle null input for Request to Entity")
    void shouldHandleNullInputForRequestToEntity() {
        // when
        TemporaryRegistration result = mapper.toEntity((TemporaryRegistrationDTO.Request) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Update to Entity")
    void shouldHandleNullInputForUpdateToEntity() {
        // when
        TemporaryRegistration result = mapper.toEntity((TemporaryRegistrationDTO.Update) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Entity to Response")
    void shouldHandleNullInputForEntityToResponse() {
        // when
        TemporaryRegistrationDTO.Response result = mapper.toResponseDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Update Entity")
    void shouldHandleNullInputForUpdateEntity() {
        // given
        TemporaryRegistration entity = TemporaryRegistration.builder()
                .id(1L)
                .build();
        entity.setCreatedBy("admin");

        String originalCreatedBy = entity.getCreatedBy();

        // when
        mapper.updateEntityFromDto(null, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getCreatedBy()).isEqualTo(originalCreatedBy);
    }

    @Test
    @DisplayName("Should not throw when target entity is null for update (all targets are ignored)")
    void shouldThrowExceptionWhenTargetEntityIsNullForUpdate() {
        // given
        TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                .id(1L)
                .build();

        // when & then - all mapping targets are ignored, so entity is never touched and no NPE
        assertThatCode(() -> mapper.updateEntityFromDto(update, null)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should not change entity when updating - all targets are ignored")
    void shouldNotChangeEntityWhenUpdating() {
        // given
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedAt = LocalDateTime.now().minusHours(1);
        User user = User.builder().registrationNumber("user001").build();
        AbsenceSign absenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .build();
        absenceSign.setCreatedBy("admin");

        TemporaryRegistration entity = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .absenceSign(absenceSign)
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("originalUser");
        entity.setUpdatedAt(updatedAt);
        entity.setUpdatedBy("originalModifier");

        TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                .id(999L)        // ignored
                .registrationNumbers(List.of("user002", "user003"))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then - all fields should remain unchanged because all targets are ignored
        assertThat(entity.getId()).isEqualTo(1L);               // should not change
        assertThat(entity.getCreatedBy()).isEqualTo("originalUser"); // should not change
        assertThat(entity.getCreatedAt()).isEqualTo(createdAt); // should not change
        assertThat(entity.getUpdatedBy()).isEqualTo("originalModifier"); // should not change (ignored in mapping)
        assertThat(entity.getUpdatedAt()).isEqualTo(updatedAt); // should not change (ignored in mapping)
        assertThat(entity.getAbsenceSign()).isEqualTo(absenceSign); // should not change
    }

    @Test
    @DisplayName("Should preserve ID when calling toEntity(Update)")
    void shouldPreserveIdWhenCallingToEntityWithUpdate() {
        // given
        TemporaryRegistrationDTO.Update update = TemporaryRegistrationDTO.Update.builder()
                .id(42L)
                .build();

        // when
        TemporaryRegistration result = mapper.toEntity(update);

        // then
        assertThat(result.getId()).isEqualTo(42L);
    }

    @Test
    @DisplayName("Should map user registrationNumber from Entity to Response")
    void shouldMapAllUserFieldsFromEntityToResponse() {
        // given
        User user = User.builder()
                .registrationNumber("user005")
                .build();

        TemporaryRegistration entity = TemporaryRegistration.builder()
                .id(1L)
                .user(user)
                .build();
        entity.setCreatedBy("admin");

        // when
        TemporaryRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result.getUser().getRegistrationNumber()).isEqualTo("user005");
    }
}
