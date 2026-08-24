package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserResgistrationService {

    private final UserResgistrationRepository userResgistrationRepository;

    public List<UserRegistration> getAllUsersRegistrationByFlowId(Long approvalFlowId) {
        return userResgistrationRepository.findByFlowId(approvalFlowId);
    }
}