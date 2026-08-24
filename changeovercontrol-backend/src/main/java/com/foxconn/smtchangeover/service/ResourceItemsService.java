package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.resource.ResourceItemsRequestDTO;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ResourceNotEnabled;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Resource;
import com.foxconn.smtchangeover.model.ResourceItems;
import com.foxconn.smtchangeover.repository.ResourceItemsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResourceItemsService {
    private final ResourceItemsRepository resourceItemsRepository;

    public ResourceItems getResourceItemsById(Long resourceItemId) {
        return resourceItemsRepository.findById(resourceItemId)
                .orElseThrow(() -> new EntityNotFoundException("ResourceItems não encontrado com ID: " + resourceItemId));
    }

    public List<ResourceItems> getAllResourcesByChecklistItemId(Long checklistId) {
        return resourceItemsRepository.findAllByChecklistItens_Id(checklistId);
    }

    @Transactional
    public ResourceItems createResourceItem(
            Resource resource,
            ChecklistItens checklistItens,
            ResourceItemsRequestDTO requestDTO
    ) {
        if (!resource.isEnable()) {
            throw new ResourceNotEnabled("This resource is not available.");
        }

        return resourceItemsRepository.save(
                ResourceItems.builder()
                        .resource(resource)
                        .checklistItens(checklistItens)
                        .quantity(requestDTO.getQuantity())
                        .build()
        );
    }

    @Transactional
    public void deleteResourceItem(Long resourceItemId) {
        ResourceItems resourceItem = getResourceItemsById(resourceItemId);

        resourceItemsRepository.delete(resourceItem);
    }

    @Transactional
    public void copyResources(Map<Long, ChecklistItens> itemMap) {
        List<ResourceItems> allNewResourceItems = new ArrayList<>();

        itemMap.forEach((oldItemId, newItem) -> {

            List<ResourceItems> oldResources = getAllResourcesByChecklistItemId(oldItemId);

            oldResources.forEach(
                    oldResource -> {
                        ResourceItems newResourceItems = ResourceItems.builder()
                                .resource(oldResource.getResource())
                                .quantity(oldResource.getQuantity())
                                .checklistItens(newItem)
                                .build();
                        allNewResourceItems.add(newResourceItems);
                        newItem.getResourceItems().add(newResourceItems);
                    });
        });

        resourceItemsRepository.saveAll(allNewResourceItems);
    }
}