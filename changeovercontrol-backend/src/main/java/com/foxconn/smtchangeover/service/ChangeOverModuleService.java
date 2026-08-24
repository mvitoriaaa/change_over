package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.ChangeOverModuleDTO;
import com.foxconn.smtchangeover.mapper.UserMapper;
import com.foxconn.smtchangeover.repository.ChangeOverModuleRepository;
import com.foxconn.smtchangeover.repository.NotificationModulesRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChangeOverModuleService {

    private final ChangeOverModuleRepository moduleRepository;
    private final NotificationModulesRepository notificationModulesRepository;
    private final UserMapper userMapper;

    public List<ChangeOverModuleDTO> findAll() {
        Set<Long> notificationModuleIds = new HashSet<>(notificationModulesRepository.findAllModuleIds());
        return moduleRepository.findAll()
                .stream()
                .filter(module -> !"ADMINS".equals(module.getInternalValue()))
                .map(module -> {
                    ChangeOverModuleDTO dto = userMapper.toModuleDTO(module);
                    dto.setHasNotification(notificationModuleIds.contains(module.getId()));
                    return dto;
                })
                .toList();
    }
}
