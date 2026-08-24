package com.foxconn.smtchangeover.absenceSign;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.mapper.AbsenceSignMapper;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
@DisplayName("AbsenceSignMapper Tests")
class AbsenceSignMapperTest {

    private AbsenceSignMapper mapper;

    @Mock
    private DepartmentMapperHelper departmentMapperHelper;

    @BeforeEach
    void setUp() throws Exception {
        mapper = Mappers.getMapper(AbsenceSignMapper.class);
        TemporaryRegistrationMapper temporaryRegistrationMapper = Mappers.getMapper(TemporaryRegistrationMapper.class);
        UserMapper userMapper = Mappers.getMapper(UserMapper.class);

        // Inject DepartmentMapperHelper into UserMapper (declared in the abstract class)
        injectField(userMapper, "departmentMapperHelper", departmentMapperHelper);

        // Inject UserMapper into TemporaryRegistrationMapper (traverses impl → abstract class)
        injectField(temporaryRegistrationMapper, "userMapper", userMapper);

        // Inject TemporaryRegistrationMapper into AbsenceSignMapper (traverses impl → abstract class)
        injectField(mapper, "temporaryRegistrationMapper", temporaryRegistrationMapper);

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
    @DisplayName("Should map RequestWithRegistrations to Entity ignoring temporaryRegistrations")
    void shouldMapRequestWithRegistrationsToEntity() {
        // given
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);

        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(startDate)
                .endDate(endDate)
                .registrationId(1L)
                .temporaryRegistrationsNumbers(List.of()) // should be ignored
                .build();

        // when
        AbsenceSign result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getStartDate()).isEqualTo(startDate);
        assertThat(result.getEndDate()).isEqualTo(endDate);
        assertThat(result.getTemporaryRegistrations()).isEmpty(); // ignored in mapping
    }

    @Test
    @DisplayName("Should map Update DTO to Entity")
    void shouldMapUpdateDtoToEntity() {
        // given
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .id(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build();

        // when
        AbsenceSign result = mapper.toEntity(update);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStartDate()).isEqualTo(startDate);
        assertThat(result.getEndDate()).isEqualTo(endDate);
        assertThat(result.getCreatedBy()).isNull(); // ignored in mapping
        assertThat(result.getTemporaryRegistrations()).isEmpty(); // ignored in mapping
    }

    @Test
    @DisplayName("Should map Entity to Response DTO")
    void shouldMapEntityToResponseDto() {
        // given
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedAt = LocalDateTime.now();

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(startDate)
                .endDate(endDate)
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");
        entity.setUpdatedAt(updatedAt);
        entity.setUpdatedBy("modifier");

        // when
        AbsenceSignDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStartDate()).isEqualTo(startDate);
        assertThat(result.getEndDate()).isEqualTo(endDate);
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        assertThat(result.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(result.getUpdatedBy()).isEqualTo("modifier");
    }

    @Test
    @DisplayName("Should map Entity to ResponseWithRegistrations DTO")
    void shouldMapEntityToResponseWithRegistrationsDto() {
        // given
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);
        LocalDateTime createdAt = LocalDateTime.now();

        User tempUser = User.builder()
                .registrationNumber("user001")
                .build();

        TemporaryRegistration tempReg = TemporaryRegistration.builder()
                .id(1L)
                .user(tempUser)
                .build();
        tempReg.setCreatedBy("admin");
        tempReg.setCreatedAt(createdAt);

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(startDate)
                .endDate(endDate)
                .temporaryRegistrations(List.of(tempReg))
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");

        // when
        AbsenceSignResponseWithRegistrationsDTO result = mapper.toResponseWithRegistrationsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStartDate()).isEqualTo(startDate);
        assertThat(result.getEndDate()).isEqualTo(endDate);
        assertThat(result.getCreatedAt()).isEqualTo(createdAt);
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        assertThat(result.getTemporaryRegistrations()).hasSize(1);
        assertThat(result.getTemporaryRegistrations().get(0).getId()).isEqualTo(1L);
        assertThat(result.getTemporaryRegistrations().get(0).getUser().getRegistrationNumber()).isEqualTo("user001");
    }

    @Test
    @DisplayName("Should update Entity from Update DTO")
    void shouldUpdateEntityFromDto() {
        // given
        LocalDate originalStartDate = LocalDate.of(2024, 1, 1);
        LocalDate originalEndDate = LocalDate.of(2024, 1, 31);
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedAt = LocalDateTime.now().minusHours(1);

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(originalStartDate)
                .endDate(originalEndDate)
                .temporaryRegistrations(new ArrayList<>())
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");
        entity.setUpdatedAt(updatedAt);
        entity.setUpdatedBy("modifier");

        LocalDate newStartDate = LocalDate.of(2024, 2, 1);
        LocalDate newEndDate = LocalDate.of(2024, 2, 28);

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .id(999L) // should be ignored
                .startDate(newStartDate)
                .endDate(newEndDate)
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L); // should not change
        assertThat(entity.getStartDate()).isEqualTo(newStartDate); // should change
        assertThat(entity.getEndDate()).isEqualTo(newEndDate); // should change
        assertThat(entity.getCreatedAt()).isEqualTo(createdAt); // should not change
        assertThat(entity.getCreatedBy()).isEqualTo("admin"); // should not change
        assertThat(entity.getUpdatedAt()).isEqualTo(updatedAt); // should not change (ignored in mapping)
        assertThat(entity.getUpdatedBy()).isEqualTo("modifier"); // should not change (ignored in mapping)
        assertThat(entity.getTemporaryRegistrations()).isEmpty(); // should not change
    }

    @Test
    @DisplayName("Should handle null input for RequestWithRegistrations to Entity")
    void shouldHandleNullInputForRequestWithRegistrationsToEntity() {
        // when
        AbsenceSign result = mapper.toEntity((AbsenceSignRequestWithRegistrationsDTO) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Update to Entity")
    void shouldHandleNullInputForUpdateToEntity() {
        // when
        AbsenceSign result = mapper.toEntity((AbsenceSignDTO.Update) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Entity to Response")
    void shouldHandleNullInputForEntityToResponse() {
        // when
        AbsenceSignDTO.Response result = mapper.toResponseDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Entity to ResponseWithRegistrations")
    void shouldHandleNullInputForEntityToResponseWithRegistrations() {
        // when
        AbsenceSignResponseWithRegistrationsDTO result = mapper.toResponseWithRegistrationsDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Should handle null input for Update Entity")
    void shouldHandleNullInputForUpdateEntity() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();
        entity.setCreatedBy("admin");

        LocalDate originalStartDate = entity.getStartDate();

        // when
        mapper.updateEntityFromDto(null, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getStartDate()).isEqualTo(originalStartDate);
    }

    @Test
    @DisplayName("Should throw exception when target entity is null for update")
    void shouldThrowExceptionWhenTargetEntityIsNullForUpdate() {
        // given
        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .build();

        // when & then
        assertThatThrownBy(() -> mapper.updateEntityFromDto(update, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Should handle null endDate in Request")
    void shouldHandleNullEndDateInRequest() {
        // given
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(null)
                .registrationId(1L)
                .build();

        // when
        AbsenceSign result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getStartDate()).isEqualTo(LocalDate.of(2024, 1, 1));
        assertThat(result.getEndDate()).isNull();
    }

    @Test
    @DisplayName("Should handle null endDate in Entity")
    void shouldHandleNullEndDateInEntity() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(null)
                .build();
        entity.setCreatedAt(LocalDateTime.now());
        entity.setCreatedBy("admin");

        // when
        AbsenceSignDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getStartDate()).isEqualTo(LocalDate.of(2024, 1, 1));
        assertThat(result.getEndDate()).isNull();
    }

    @Test
    @DisplayName("Should handle empty temporaryRegistrations list")
    void shouldHandleEmptyTemporaryRegistrationsList() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .temporaryRegistrations(List.of())
                .build();
        entity.setCreatedAt(LocalDateTime.now());
        entity.setCreatedBy("admin");

        // when
        AbsenceSignResponseWithRegistrationsDTO result = mapper.toResponseWithRegistrationsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTemporaryRegistrations()).isEmpty();
    }

    @Test
    @DisplayName("Should handle null temporaryRegistrations list")
    void shouldHandleNullTemporaryRegistrationsList() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .temporaryRegistrations(null)
                .build();
        entity.setCreatedAt(LocalDateTime.now());
        entity.setCreatedBy("admin");

        // when
        AbsenceSignResponseWithRegistrationsDTO result = mapper.toResponseWithRegistrationsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTemporaryRegistrations()).isNull();
    }

    @Test
    @DisplayName("Should update only startDate when endDate is null in Update DTO")
    void shouldUpdateOnlyStartDateWhenEndDateIsNull() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .build();
        entity.setCreatedBy("admin");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 2, 1))
                .endDate(null)
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getStartDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(entity.getEndDate()).isEqualTo(LocalDate.of(2024, 1, 31)); // should not change due to IGNORE strategy
    }

    @Test
    @DisplayName("Should update both dates when both provided")
    void shouldUpdateBothDatesWhenBothProvided() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .build();
        entity.setCreatedBy("admin");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 2, 1))
                .endDate(LocalDate.of(2024, 2, 28))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getStartDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(entity.getEndDate()).isEqualTo(LocalDate.of(2024, 2, 28));
    }

    @Test
    @DisplayName("Should map RequestWithRegistrations with null createdBy using IGNORE strategy")
    void shouldMapRequestWithRegistrationsWithNullCreatedBy() {
        // given
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .registrationId(1L)
                .build();

        // when
        AbsenceSign result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getCreatedBy()).isNull(); // null is preserved with IGNORE strategy
    }

    @Test
    @DisplayName("Should handle multiple temporaryRegistrations in ResponseWithRegistrations")
    void shouldHandleMultipleTemporaryRegistrations() {
        // given
        LocalDateTime createdAt = LocalDateTime.now();

        User tempUser1 = User.builder().registrationNumber("user001").build();
        User tempUser2 = User.builder().registrationNumber("user002").build();

        TemporaryRegistration tempReg1 = TemporaryRegistration.builder()
                .id(1L)
                .user(tempUser1)
                .build();
        tempReg1.setCreatedBy("admin");
        tempReg1.setCreatedAt(createdAt);

        TemporaryRegistration tempReg2 = TemporaryRegistration.builder()
                .id(2L)
                .user(tempUser2)
                .build();
        tempReg2.setCreatedBy("admin");
        tempReg2.setCreatedAt(createdAt);

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .temporaryRegistrations(List.of(tempReg1, tempReg2))
                .build();
        entity.setCreatedAt(createdAt);
        entity.setCreatedBy("admin");

        // when
        AbsenceSignResponseWithRegistrationsDTO result = mapper.toResponseWithRegistrationsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTemporaryRegistrations()).hasSize(2);
        assertThat(result.getTemporaryRegistrations().get(0).getId()).isEqualTo(1L);
        assertThat(result.getTemporaryRegistrations().get(1).getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Should not change temporaryRegistrations when updating entity")
    void shouldNotChangeTemporaryRegistrationsWhenUpdating() {
        // given
        TemporaryRegistration tempReg = TemporaryRegistration.builder()
                .id(1L)
                .build();
        tempReg.setCreatedBy("admin");

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .endDate(LocalDate.of(2024, 1, 31))
                .temporaryRegistrations(new ArrayList<>(List.of(tempReg)))
                .build();
        entity.setCreatedBy("admin");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 2, 1))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getTemporaryRegistrations()).hasSize(1);
        assertThat(entity.getTemporaryRegistrations().get(0).getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should preserve entity ID when updating")
    void shouldPreserveEntityIdWhenUpdating() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(100L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();
        entity.setCreatedBy("admin");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .id(999L)
                .startDate(LocalDate.of(2024, 2, 1))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getId()).isEqualTo(100L); // ID should not change
    }

    @Test
    @DisplayName("Should preserve createdAt when updating")
    void shouldPreserveCreatedAtWhenUpdating() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.of(2024, 1, 1, 10, 0);

        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();
        entity.setCreatedAt(originalCreatedAt);
        entity.setCreatedBy("admin");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 2, 1))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt); // should not change
    }

    @Test
    @DisplayName("Should preserve createdBy when updating")
    void shouldPreserveCreatedByWhenUpdating() {
        // given
        AbsenceSign entity = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.of(2024, 1, 1))
                .build();
        entity.setCreatedBy("originalUser");

        AbsenceSignDTO.Update update = AbsenceSignDTO.Update.builder()
                .startDate(LocalDate.of(2024, 2, 1))
                .build();

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getCreatedBy()).isEqualTo("originalUser"); // should not change
    }
}
