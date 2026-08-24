package com.foxconn.smtchangeover.flow;

import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.mapper.FlowMapper;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.mapper.UserRegistrationMapper;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.utils.DepartmentMapperHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class FlowMapperTest {

    private FlowMapper mapper;
    
    @Mock
    private DepartmentMapperHelper departmentMapperHelper;

    @BeforeEach
    void setUp() throws Exception {
        UserMapper userMapper = Mappers.getMapper(UserMapper.class);
        injectField(userMapper, "departmentMapperHelper", departmentMapperHelper);

        UserRegistrationMapper userRegistrationMapper = Mappers.getMapper(UserRegistrationMapper.class);
        injectField(userRegistrationMapper, "userMapper", userMapper);

        mapper = Mappers.getMapper(FlowMapper.class);

        // Inject UserRegistrationMapper into FlowMapper (traverses impl → abstract class)
        injectField(mapper, "userRegistrationMapper", userRegistrationMapper);

        // Inject DepartmentMapperHelper into FlowMapper (traverses impl → abstract class)
        injectField(mapper, "departmentMapperHelper", departmentMapperHelper);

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
    void shouldMapRequestDtoToEntity() {
        // given
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("Approval Flow Test")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .build();

        // when
        Flow result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo(request.getTitle());
        assertThat(result.getSequential()).isEqualTo(request.getSequential());
        assertThat(result.getUseTo()).isEqualTo(request.getUseTo());
        assertThat(result.getEnabled()).isEqualTo(request.getEnabled());
    }

    @Test
    void shouldMapEntityToResponseDto() {
        // given
        LocalDateTime createdTime = LocalDateTime.now().minusDays(1);
        LocalDateTime updatedTime = LocalDateTime.now();
        Flow entity = Flow.builder()
                .id(1L)
                .title("Approval Flow Test")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(true)
                .createdAt(createdTime)
                .createdBy("admin").build();
        entity.setUpdatedBy("modifier");
        entity.setUpdatedAt(updatedTime);

        // when
        FlowDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());
        assertThat(result.getTitle()).isEqualTo(entity.getTitle());
        assertThat(result.getSequential()).isEqualTo(entity.getSequential());
        assertThat(result.getUseTo()).isEqualTo(entity.getUseTo());
        assertThat(result.getEnabled()).isEqualTo(entity.getEnabled());
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        assertThat(result.getCreatedAt()).isEqualTo(createdTime);
        assertThat(result.getUpdatedBy()).isEqualTo("modifier");
        assertThat(result.getUpdatedAt()).isEqualTo(updatedTime);
    }

    @Test
    void shouldMapEntityToResponseWithItemsDto() {
        // given
        UserRegistration user1 = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .build();

        UserRegistration user2 = UserRegistration.builder()
                .id(2L)
                .responsibility(UserResponsibility.APPROVE)
                .build();

        LocalDateTime now = LocalDateTime.now();
        Flow entity = Flow.builder()
                .id(1L)
                .title("Approval Flow Test")
                .sequential(true)
                .useTo(UseToEnum.CHANGE_OVER_REPORT)
                .enabled(true)
                .createdAt(now)
                .registration(Arrays.asList(user1, user2))
                .createdBy("admin").build();

        // when
        FlowDTO.ResponseWithItems result = mapper.toResponseWithItemsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());
        assertThat(result.getTitle()).isEqualTo(entity.getTitle());
        assertThat(result.getSequential()).isEqualTo(entity.getSequential());
        assertThat(result.getUseTo()).isEqualTo(entity.getUseTo());
        assertThat(result.getEnabled()).isEqualTo(entity.getEnabled());
        assertThat(result.getCreatedBy()).isEqualTo(entity.getCreatedBy());
        assertThat(result.getCreatedAt()).isEqualTo(entity.getCreatedAt());
        assertThat(result.getRegistration()).hasSize(2);
    }

    @Test
    void shouldUpdateEntityFromDto() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        LocalDateTime originalUpdatedAt = LocalDateTime.now().minusHours(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();
        entity.setUpdatedBy("originalModifier");
        entity.setUpdatedAt(originalUpdatedAt);

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title("Updated Title")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .build();

        // when
        mapper.updateEntityFromDto(updateDto, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L); // should not change
        assertThat(entity.getTitle()).isEqualTo(updateDto.getTitle());
        assertThat(entity.getSequential()).isEqualTo(updateDto.getSequential());
        assertThat(entity.getUseTo()).isEqualTo(updateDto.getUseTo());
        assertThat(entity.getEnabled()).isEqualTo(updateDto.getEnabled());
        assertThat(entity.getCreatedBy()).isEqualTo("admin"); // should not change (ignored in mapping)
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt); // should not change
        assertThat(entity.getUpdatedBy()).isEqualTo("originalModifier"); // should not change (ignored in mapping)
        assertThat(entity.getUpdatedAt()).isEqualTo(originalUpdatedAt); // should not change (ignored in mapping)
    }

    @Test
    void shouldHandleNullInputForRequestToEntity() {
        // when
        Flow result = mapper.toEntity(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForEntityToResponse() {
        // when
        FlowDTO.Response result = mapper.toResponseDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForEntityToResponseWithItems() {
        // when
        FlowDTO.ResponseWithItems result = mapper.toResponseWithItemsDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForEntityToResponseWithDepartments() {
        // when
        FlowWithDepartmentsAndItemsResponseDTO result = mapper.toResponseWithDepartmentsDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldMapEntityToResponseWithDepartmentsDto() {
        // given
        com.foxconn.smtchangeover.model.Department dept1 = com.foxconn.smtchangeover.model.Department.builder()
                .id(1L)
                .name("IT")
                .build();

        com.foxconn.smtchangeover.model.Department dept2 = com.foxconn.smtchangeover.model.Department.builder()
                .id(2L)
                .name("HR")
                .build();

        User userEntity1 = User.builder()
                .registrationNumber("user1")
                .build();

        User userEntity2 = User.builder()
                .registrationNumber("user2")
                .build();

        UserRegistration user1 = UserRegistration.builder()
                .id(1L)
                .responsibility(UserResponsibility.APPROVE)
                .user(userEntity1)
                .build();

        UserRegistration user2 = UserRegistration.builder()
                .id(2L)
                .responsibility(UserResponsibility.APPROVE)
                .user(userEntity2)
                .build();

        LocalDateTime now = LocalDateTime.now();
        Flow entity = Flow.builder()
                .id(1L)
                .title("Approval Flow Test")
                .sequential(true)
                .useTo(UseToEnum.CHANGE_OVER_REPORT)
                .enabled(true)
                .createdAt(now)
                .registration(Arrays.asList(user1, user2))
                .createdBy("admin").build();

        // when
        FlowWithDepartmentsAndItemsResponseDTO result = mapper.toResponseWithDepartmentsDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());
        assertThat(result.getTitle()).isEqualTo(entity.getTitle());
        assertThat(result.getSequential()).isEqualTo(entity.getSequential());
        assertThat(result.getUseTo()).isEqualTo(entity.getUseTo());
        assertThat(result.getEnabled()).isEqualTo(entity.getEnabled());
        assertThat(result.getCreatedBy()).isEqualTo(entity.getCreatedBy());
        assertThat(result.getCreatedAt()).isEqualTo(entity.getCreatedAt());
        assertThat(result.getDepartments()).isNotNull();
    }

    @Test
    void shouldIgnoreNullValuesInUpdate() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title(null)
                .sequential(true)
                .useTo(null)
                .enabled(null)
                .build();

        // when
        mapper.updateEntityFromDto(updateDto, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getTitle()).isEqualTo("Original Title"); // should not change
        assertThat(entity.getSequential()).isTrue(); // should change
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.CHECKLIST); // should not change
        assertThat(entity.getEnabled()).isFalse(); // should not change (null ignored)
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void shouldReturnNullWhenDtoIsNullInUpdateEntityFromDto() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        // when
        mapper.updateEntityFromDto(null, entity);

        // then - entity should remain unchanged
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getTitle()).isEqualTo("Original Title");
        assertThat(entity.getSequential()).isFalse();
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.CHECKLIST);
        assertThat(entity.getEnabled()).isFalse();
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void shouldUpdateSequentialWhenDtoSequentialIsNotNull() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title(null)
                .sequential(true) // Definindo sequential explicitamente
                .useTo(null)
                .enabled(null)
                .build();

        // when
        mapper.updateEntityFromDto(updateDto, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getTitle()).isEqualTo("Original Title"); // nÃ£o deve mudar
        assertThat(entity.getSequential()).isTrue(); // deve mudar para true
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.CHECKLIST); // nÃ£o deve mudar
        assertThat(entity.getEnabled()).isFalse(); // nÃ£o deve mudar (null ignored)
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void shouldNotUpdateSequentialWhenDtoSequentialIsNull() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title("New Title")
                .sequential(null) // Sequential Ã© null
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .build();

        // when
        mapper.updateEntityFromDto(updateDto, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getTitle()).isEqualTo("New Title"); // deve mudar
        assertThat(entity.getSequential()).isFalse(); // nÃ£o deve mudar
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.FAI); // deve mudar
        assertThat(entity.getEnabled()).isTrue(); // deve mudar
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void shouldMapRequestWithNullValuesCorrectly() {
        // given
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("Test Title")
                .sequential(null) // null should be ignored
                .useTo(UseToEnum.FAI)
                .enabled(null) // null should be ignored
                .build();

        // when
        Flow result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo(request.getTitle());
        assertThat(result.getSequential()).isNull(); // should remain null due to IGNORE strategy
        assertThat(result.getUseTo()).isEqualTo(request.getUseTo());
        assertThat(result.getEnabled()).isNull(); // should remain null due to IGNORE strategy
    }

    @Test
    void shouldUpdateEnabledWhenNotNull() {
        // given
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title("Updated Title")
                .sequential(null)
                .useTo(null)
                .enabled(true) // Explicitly setting enabled to true
                .build();

        // when
        mapper.updateEntityFromDto(updateDto, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getTitle()).isEqualTo("Updated Title");
        assertThat(entity.getSequential()).isFalse(); // should not change
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.CHECKLIST); // should not change
        assertThat(entity.getEnabled()).isTrue(); // should change to true
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void shouldMapRequestWithAllUseToEnums() {
        FlowCreateWithItemsRequestDTO requestFAI = FlowCreateWithItemsRequestDTO.builder()
                .title("FAI Flow")
                .useTo(UseToEnum.FAI)
                .build();

        FlowCreateWithItemsRequestDTO requestChecklist = FlowCreateWithItemsRequestDTO.builder()
                .title("Checklist Flow")
                .useTo(UseToEnum.CHECKLIST)
                .build();

        FlowCreateWithItemsRequestDTO requestChangeOver = FlowCreateWithItemsRequestDTO.builder()
                .title("Change Over Flow")
                .useTo(UseToEnum.CHANGE_OVER_REPORT)
                .build();

        Flow result1 = mapper.toEntity(requestFAI);
        Flow result2 = mapper.toEntity(requestChecklist);
        Flow result3 = mapper.toEntity(requestChangeOver);

        assertThat(result1.getUseTo()).isEqualTo(UseToEnum.FAI);
        assertThat(result2.getUseTo()).isEqualTo(UseToEnum.CHECKLIST);
        assertThat(result3.getUseTo()).isEqualTo(UseToEnum.CHANGE_OVER_REPORT);
    }

    @Test
    void shouldUpdateOnlyTitleField() {
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Original Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title("New Title Only")
                .build();

        mapper.updateEntityFromDto(updateDto, entity);

        assertThat(entity.getTitle()).isEqualTo("New Title Only");
        assertThat(entity.getSequential()).isFalse();
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.CHECKLIST);
        assertThat(entity.getEnabled()).isFalse();
    }

    @Test
    void shouldMapEntityWithEmptyRegistrationList() {
        LocalDateTime now = LocalDateTime.now();
        Flow entity = Flow.builder()
                .id(1L)
                .title("Flow Without Registrations")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .createdAt(now)
                .registration(new java.util.ArrayList<>())
                .createdBy("admin").build();

        FlowDTO.ResponseWithItems result = mapper.toResponseWithItemsDTO(entity);

        assertThat(result).isNotNull();
        assertThat(result.getRegistration()).isEmpty();
    }

    @Test
    void shouldMapEntityWithNullRegistrationList() {
        LocalDateTime now = LocalDateTime.now();
        Flow entity = Flow.builder()
                .id(1L)
                .title("Flow With Null Registrations")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .createdAt(now)
                .registration(null)
                .createdBy("admin").build();

        FlowDTO.ResponseWithItems result = mapper.toResponseWithItemsDTO(entity);

        assertThat(result).isNotNull();
        assertThat(result.getRegistration()).isNull();
    }

    @Test
    void shouldUpdateSequentialToFalse() {
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Title")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(true)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .sequential(false)
                .build();

        mapper.updateEntityFromDto(updateDto, entity);

        assertThat(entity.getSequential()).isFalse();
    }

    @Test
    void shouldUpdateEnabledToFalse() {
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Title")
                .sequential(true)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(true)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .enabled(false)
                .build();

        mapper.updateEntityFromDto(updateDto, entity);

        assertThat(entity.getEnabled()).isFalse();
    }

    @Test
    void shouldMapRequestWithMinimalRequiredFields() {
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("Minimal Flow")
                .build();

        Flow result = mapper.toEntity(request);

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("Minimal Flow");
        assertThat(result.getSequential()).isNull();
        assertThat(result.getUseTo()).isNull();
        assertThat(result.getEnabled()).isNull();
    }

    @Test
    void shouldUpdateAllFieldsSimultaneously() {
        LocalDateTime originalCreatedAt = LocalDateTime.now().minusDays(1);
        Flow entity = Flow.builder()
                .id(1L)
                .title("Old Title")
                .sequential(false)
                .useTo(UseToEnum.CHECKLIST)
                .enabled(false)
                .createdAt(originalCreatedAt)
                .createdBy("admin").build();

        FlowUpdateWithItemsRequestDTO updateDto = FlowUpdateWithItemsRequestDTO.builder()
                .title("New Title")
                .sequential(true)
                .useTo(UseToEnum.FAI)
                .enabled(true)
                .build();

        mapper.updateEntityFromDto(updateDto, entity);

        assertThat(entity.getTitle()).isEqualTo("New Title");
        assertThat(entity.getSequential()).isTrue();
        assertThat(entity.getUseTo()).isEqualTo(UseToEnum.FAI);
        assertThat(entity.getEnabled()).isTrue();
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getCreatedBy()).isEqualTo("admin");
        assertThat(entity.getCreatedAt()).isEqualTo(originalCreatedAt);
    }
}
