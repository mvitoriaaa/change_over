package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.repository.FlowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterService {

    private final FlowRepository flowRepository;

    public List<Flow> getAllApprovalFlow() {
        return flowRepository.findByUseTo(UseToEnum.CHECKLIST);
    }

    public List<Flow> getAllApprovalFlowWithRegistrations(UseToEnum useTo, boolean onlyEnabled) {
        List<Flow> flow = getAllFlowsByUseTo(useTo, onlyEnabled);
        return flow.stream().filter(fll -> !fll.getRegistration().isEmpty()).toList();
    }

    public List<Flow> getAllFlowsByUseTo(UseToEnum useTo, boolean onlyEnabled) {
        if (onlyEnabled) {
            return flowRepository.findByUseToAndEnabledTrue(useTo);
        }
        return flowRepository.findByUseTo(useTo);
    }
}