package com.foxconn.smtchangeover.checklist;

import com.foxconn.smtchangeover.dto.checklist.ChecklistItensResponseDTO;
import com.foxconn.smtchangeover.mapper.ChecklistItensMapper;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Department;
import com.foxconn.smtchangeover.model.Post;
import com.foxconn.smtchangeover.model.Requirements;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;

class ChecklistItensMapperTest {

    private final ChecklistItensMapper mapper = Mappers.getMapper(ChecklistItensMapper.class);

    @Test
    void toResponse_WhenMappingCompleteEntity_ShouldMapAllFields() {
        // Arrange
        ChecklistItens entity = new ChecklistItens();
        entity.setId(1L);
        entity.setPost(new Post(1L, "Printer", "Printer", "Roberto"));
        entity.setDepartment(Department.builder().id(1L).name("ENG").description("ENGENHARIA").build());
        entity.setDescription("Description Test");
        entity.setActivityTime(LocalTime.of(10, 0, 0));
        entity.setCreatedBy("User Test");
        entity.setPosition(1L);

        // Act
        ChecklistItensResponseDTO result = mapper.toResponse(entity);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());

        // Verify Post DTO fields individually
        assertThat(result.getPost().getId()).isEqualTo(entity.getPost().getId());
        assertThat(result.getPost().getName()).isEqualTo(entity.getPost().getName());
        assertThat(result.getPost().getDescription()).isEqualTo(entity.getPost().getDescription());

        // Verify Department DTO fields individually
        assertThat(result.getDepartment().getId()).isEqualTo(entity.getDepartment().getId());
        assertThat(result.getDepartment().getName()).isEqualTo(entity.getDepartment().getName());
        assertThat(result.getDepartment().getDescription()).isEqualTo(entity.getDepartment().getDescription());

        assertThat(result.getDescription()).isEqualTo(entity.getDescription());
        assertThat(result.getActivityTime()).isEqualTo(entity.getActivityTime());
        assertThat(result.getCreatedBy()).isEqualTo(entity.getCreatedBy());
        assertThat(result.getPosition()).isEqualTo(entity.getPosition());
    }

    @Test
    void getRequirements_WhenEntityHasNoRequirements_ShouldReturnEmptyList() {
        // Arrange
        ChecklistItens entity = new ChecklistItens();
        entity.setDependentRequirements(Set.of());

        // Act
        List<ChecklistItensResponseDTO.ChecklistItensRequirementDTO> result = mapper.getRequirements(entity);

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    void getRequirements_WhenEntityHasNullRequirements_ShouldReturnEmptyList() {
        // Arrange
        ChecklistItens entity = new ChecklistItens();
        entity.setDependentRequirements(null);

        // Act
        List<ChecklistItensResponseDTO.ChecklistItensRequirementDTO> result = mapper.getRequirements(entity);

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    void getRequirements_WhenEntityHasRequirements_ShouldMapCorrectly() {
        // Arrange
        Post post = new Post(1L, "Test Post", "Post Description", "Creator");
        Department department = Department.builder().id(1L).name("Test Dept").description("Department Description").build();
        
        ChecklistItens requiredItem = new ChecklistItens();
        requiredItem.setId(2L);
        requiredItem.setPost(post);
        requiredItem.setDepartment(department);
        requiredItem.setDescription("Required Item Description");

        Requirements requirement = new Requirements();
        requirement.setRequiredChecklistItem(requiredItem);

        ChecklistItens entity = new ChecklistItens();
        entity.setDependentRequirements(Set.of(requirement));

        // Act
        List<ChecklistItensResponseDTO.ChecklistItensRequirementDTO> result = mapper.getRequirements(entity);

        // Assert
        assertThat(result).hasSize(1);
        ChecklistItensResponseDTO.ChecklistItensRequirementDTO dto = result.getFirst();
        assertThat(dto.getId()).isEqualTo(requiredItem.getId());
        assertThat(dto.getPost()).isEqualTo(requiredItem.getPost().getName());
        assertThat(dto.getDepartment()).isEqualTo(requiredItem.getDepartment().getName());
        assertThat(dto.getDescription()).isEqualTo(requiredItem.getDescription());
    }
}