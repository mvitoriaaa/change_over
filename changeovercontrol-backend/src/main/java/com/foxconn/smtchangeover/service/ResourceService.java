package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.resource.ResourceRequestDTO;
import com.foxconn.smtchangeover.dto.resource.ResourceResponseDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.Resource;
import com.foxconn.smtchangeover.repository.ResourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceService {

    private final ResourceRepository resourceRepository;

    public Page<ResourceResponseDTO> searchByDescription(String description, Pageable pageable) {
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.ASC, "description");
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        return resourceRepository
                .findByDescriptionContainingIgnoreCaseAndEnableTrue(description != null ? description : "", sortedPageable)
                .map(ResourceResponseDTO::fromEntity);
    }

    public Page<ResourceResponseDTO> listDisabled(String description, Pageable pageable) {
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.ASC, "description");
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        return resourceRepository
                .findByDescriptionContainingIgnoreCaseAndEnableFalse(description != null ? description : "", sortedPageable)
                .map(ResourceResponseDTO::fromEntity);
    }

    public List<ResourceResponseDTO> getAllEnableResources() {
        return resourceRepository.findByEnableTrue().stream()
                .map(ResourceResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public ResourceResponseDTO toggleEnable(Long id) {
        Resource resource = getResourceById(id);
        resource.setEnable(!resource.isEnable());
        return ResourceResponseDTO.fromEntity(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceResponseDTO updateDescription(Long id, ResourceRequestDTO dto) {
        Resource resource = getResourceById(id);
        resource.setDescription(dto.getDescription());
        resource.setCategory(dto.getCategory());
        return ResourceResponseDTO.fromEntity(resourceRepository.save(resource));
    }

    public Resource getResourceById(Long resourceId) {
        return resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Recurso não encontrado com ID: " + resourceId));
    }

    @Transactional
    public ResourceResponseDTO createResource(ResourceRequestDTO requestDTO) {
        Resource savedResource = resourceRepository.save(
                Resource.builder()
                        .description(requestDTO.getDescription())
                        .category(requestDTO.getCategory())
                        .build()
        );

        return ResourceResponseDTO.fromEntity(savedResource);
    }

    @Transactional
    public void deleteResource(Long id) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Recurso não encontrado: " + id));
        resourceRepository.delete(resource);
    }
}