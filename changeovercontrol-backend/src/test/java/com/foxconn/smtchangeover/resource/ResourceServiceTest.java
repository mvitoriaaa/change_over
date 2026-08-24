package com.foxconn.smtchangeover.resource;

import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.Resource;
import com.foxconn.smtchangeover.repository.ResourceRepository;
import com.foxconn.smtchangeover.service.ResourceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ResourceService tests")
class ResourceServiceTest {

    @Mock
    private ResourceRepository resourceRepository;

    @InjectMocks
    private ResourceService resourceService;

    private Resource resource;

    @BeforeEach
    void setUp() {
        resource = Resource.builder()
                .id(1L)
                .description("Parafuso M8")
                .enable(true)
                .build();
    }

    // ---- searchByDescription ----

    @Test
    @DisplayName("searchByDescription deve retornar página com recursos correspondentes")
    void shouldReturnPageWithMatchingResources() {
        Page<Resource> repositoryPage = new PageImpl<>(List.of(resource), PageRequest.of(0, 10), 1);

        when(resourceRepository.findByDescriptionContainingIgnoreCaseAndEnableTrue(eq("Parafuso"), any(Pageable.class)))
                .thenReturn(repositoryPage);

        Pageable pageable = PageRequest.of(0, 10);
        Page<ResourceResponseDTO> result = resourceService.searchByDescription("Parafuso", pageable);

        assertThat(result).isNotNull();
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(1L);
        assertThat(result.getContent().get(0).getDescription()).isEqualTo("Parafuso M8");
        assertThat(result.getContent().get(0).isEnable()).isTrue();

        verify(resourceRepository).findByDescriptionContainingIgnoreCaseAndEnableTrue(eq("Parafuso"), any(Pageable.class));
    }

    @Test
    @DisplayName("searchByDescription com descrição null deve buscar com string vazia")
    void shouldSearchWithEmptyStringWhenDescriptionIsNull() {
        Page<Resource> repositoryPage = new PageImpl<>(List.of(resource), PageRequest.of(0, 10), 1);

        when(resourceRepository.findByDescriptionContainingIgnoreCaseAndEnableTrue(eq(""), any(Pageable.class)))
                .thenReturn(repositoryPage);

        Page<ResourceResponseDTO> result = resourceService.searchByDescription(null, PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(resourceRepository).findByDescriptionContainingIgnoreCaseAndEnableTrue(eq(""), any(Pageable.class));
    }

    @Test
    @DisplayName("searchByDescription deve retornar página vazia quando nenhum recurso encontrado")
    void shouldReturnEmptyPageWhenNoResourceFound() {
        when(resourceRepository.findByDescriptionContainingIgnoreCaseAndEnableTrue(eq("xyz"), any(Pageable.class)))
                .thenReturn(Page.empty());

        Page<ResourceResponseDTO> result = resourceService.searchByDescription("xyz", PageRequest.of(0, 10));

        assertThat(result).isEmpty();
        verify(resourceRepository).findByDescriptionContainingIgnoreCaseAndEnableTrue(eq("xyz"), any(Pageable.class));
    }

    // ---- toggleEnable ----

    @Test
    @DisplayName("toggleEnable deve alterar enable de true para false")
    void shouldToggleEnableFromTrueToFalse() {
        resource.setEnable(true);
        when(resourceRepository.findById(1L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));

        ResourceResponseDTO result = resourceService.toggleEnable(1L);

        assertThat(result.isEnable()).isFalse();
        assertThat(result.getId()).isEqualTo(1L);
        verify(resourceRepository).findById(1L);
        verify(resourceRepository).save(resource);
    }

    @Test
    @DisplayName("toggleEnable deve alterar enable de false para true")
    void shouldToggleEnableFromFalseToTrue() {
        resource.setEnable(false);
        when(resourceRepository.findById(1L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));

        ResourceResponseDTO result = resourceService.toggleEnable(1L);

        assertThat(result.isEnable()).isTrue();
        verify(resourceRepository).findById(1L);
        verify(resourceRepository).save(resource);
    }

    @Test
    @DisplayName("toggleEnable deve lançar EntityNotFoundException quando recurso não encontrado")
    void shouldThrowEntityNotFoundWhenToggleNonExistentResource() {
        when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> resourceService.toggleEnable(99L)
        );

        assertThat(exception.getMessage()).contains("99");
        verify(resourceRepository).findById(99L);
        verify(resourceRepository, never()).save(any());
    }

    // ---- updateDescription ----

    @Test
    @DisplayName("updateDescription deve atualizar a descrição do recurso com sucesso")
    void shouldUpdateResourceDescriptionSuccessfully() {
        ResourceRequestDTO dto = new ResourceRequestDTO();
        dto.setDescription("Parafuso M10 Inox");

        when(resourceRepository.findById(1L)).thenReturn(Optional.of(resource));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));

        ResourceResponseDTO result = resourceService.updateDescription(1L, dto);

        assertThat(result.getDescription()).isEqualTo("Parafuso M10 Inox");
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.isEnable()).isTrue();
        verify(resourceRepository).findById(1L);
        verify(resourceRepository).save(resource);
    }

    @Test
    @DisplayName("updateDescription deve lançar EntityNotFoundException quando recurso não encontrado")
    void shouldThrowEntityNotFoundWhenUpdatingNonExistentResource() {
        ResourceRequestDTO dto = new ResourceRequestDTO();
        dto.setDescription("Novo nome");

        when(resourceRepository.findById(99L)).thenReturn(Optional.empty());

        EntityNotFoundException exception = assertThrows(
                EntityNotFoundException.class,
                () -> resourceService.updateDescription(99L, dto)
        );

        assertThat(exception.getMessage()).contains("99");
        verify(resourceRepository).findById(99L);
        verify(resourceRepository, never()).save(any());
    }
}
