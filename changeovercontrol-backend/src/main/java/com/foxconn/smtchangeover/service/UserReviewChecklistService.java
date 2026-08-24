package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.enums.UserReviewChecklistChangeState;
import com.foxconn.smtchangeover.enums.UserReviewChecklistStatus;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.UserReviewChecklistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.support.DefaultStateMachineContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserReviewChecklistService {

    private final UserResgistrationService userResgistrationService;
    private final UserReviewChecklistRepository userReviewChecklistRepository;
    private final StateMachineFactory<UserReviewChecklistStatus, UserReviewChecklistChangeState> stateMachineFactory;

    private boolean isUserReviewChecklistByChecklistAndUser(Checklist checklist, User user) {
        return userReviewChecklistRepository.findByChecklistAndUser(checklist, user).isPresent();
    }

    private void sendEventToStateMachine(UserReviewChecklist userReviewChecklist, UserReviewChecklistChangeState event) {
        // 1. Restaura a máquina no estado atual da entidade
        StateMachine<UserReviewChecklistStatus, UserReviewChecklistChangeState> sm = stateMachineFactory.getStateMachine(userReviewChecklist.getId().toString());
        sm.stop();
        sm.getStateMachineAccessor().doWithAllRegions(accessor ->
                accessor.resetStateMachine(new DefaultStateMachineContext<>(userReviewChecklist.getStatus(), null, null, null)));
        sm.start();

        // 2. Cria a mensagem levando a entidade no Header para as Actions usarem
        Message<UserReviewChecklistChangeState> message = MessageBuilder
                .withPayload(event)
                .setHeader("userReviewChecklist", userReviewChecklist)
                .build();


        // 3. Dispara o evento
        boolean result = sm.sendEvent(message);

        if (result) {
            // Se a máquina aceitou, atualizamos o status e salvamos (Envers captura aqui)
            userReviewChecklistRepository.save(userReviewChecklist);
        } else {
            throw new IllegalStateException("Transição inválida para " + userReviewChecklist.getStatus());
        }
    }

    @Transactional
    public void createUserReviewChecklist(Checklist checklist) {
        LocalDate currentDate = LocalDate.now();
        Flow flow = checklist.getFlow();

        List<UserRegistration> userRegistrationList = userResgistrationService.getAllUsersRegistrationByFlowId(flow.getId());

        List<UserReviewChecklist> userReviewChecklistList = new ArrayList<>();

        userRegistrationList.forEach(userRegistration -> {
            if (isUserReviewChecklistByChecklistAndUser(checklist, userRegistration.getUser())) return;

            TemporaryRegistration activeTemporaryRegistration = getActiveTemporaryRegistrationForUser(userRegistration, currentDate);

            userReviewChecklistList.add(
                    UserReviewChecklist.builder()
                            .checklist(checklist)
                            .flow(flow)
                            .user(userRegistration.getUser())
                            .responsibilty(userRegistration.getResponsibility())
                            .temporaryRegistration(activeTemporaryRegistration)
                            .build()
            );
        });

        userReviewChecklistRepository.saveAll(userReviewChecklistList);
    }

    private TemporaryRegistration getActiveTemporaryRegistrationForUser(UserRegistration userRegistration, LocalDate currentDate) {
        List<AbsenceSign> absenceSigns = userRegistration.getAbsenceSigns();

        if (absenceSigns == null || absenceSigns.isEmpty()) {
            return null;
        }

        // Busca ausências ativas na data atual
        AbsenceSign activeAbsence = absenceSigns.stream()
                .filter(absenceSign -> isAbsenceSignActiveOnDate(absenceSign, currentDate))
                .filter(absenceSign -> absenceSign.getTemporaryRegistrations() != null
                        && !absenceSign.getTemporaryRegistrations().isEmpty())
                .max(Comparator.comparing(AbsenceSign::getStartDate))
                .orElse(null);

        if (activeAbsence == null) {
            log.debug("Usuário {} não possui ausências ativas com substitutos para a data {}",
                    userRegistration.getUser().getUsername(), currentDate);
            return null;
        }

        // Retorna o primeiro substituto da ausência ativa (poderia ter lógica mais sofisticada aqui)
        return activeAbsence.getTemporaryRegistrations().stream()
                .filter(tempReg -> tempReg.getUser() != null)
                .findFirst()
                .orElse(null);
    }


    private boolean isAbsenceSignActiveOnDate(AbsenceSign absenceSign, LocalDate checkDate) {
        LocalDate startDate = absenceSign.getStartDate();
        LocalDate endDate = absenceSign.getEndDate();

        boolean isAfterOrEqualStart = startDate.isBefore(checkDate) || startDate.isEqual(checkDate);
        boolean isBeforeOrEqualEnd = endDate == null || endDate.isAfter(checkDate) || endDate.isEqual(checkDate);

        return isAfterOrEqualStart && isBeforeOrEqualEnd;
    }



    @Transactional
    public void userReviewRejectChecklistWithSubstitute(String justification, Checklist checklist, User approvalUser, String substituteUserId) {
        UserReviewChecklist userReviewChecklist = userReviewChecklistRepository
                .findByChecklistAndUser(checklist, approvalUser)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não é um aprovador para este checklist"));

        if (userReviewChecklist.getResponsibilty() != UserResponsibility.APPROVE) {
            throw new IllegalStateException("Apenas usuários com responsabilidade aprovação podem reprovar este checklist.");
        }

        sendEventToStateMachine(userReviewChecklist, UserReviewChecklistChangeState.REJECT);
        userReviewChecklist.setObservation(justification);

        userReviewChecklistRepository.save(userReviewChecklist);
    }

    @Transactional
    public void userReviewApproveChecklistWithSubstitute(Checklist checklist, User approvalUser, String substituteUserId) {
        UserReviewChecklist userReviewChecklist = userReviewChecklistRepository
                .findByChecklistAndUser(checklist, approvalUser)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não é um aprovador para este checklist"));

        if (userReviewChecklist.getResponsibilty() != UserResponsibility.APPROVE) {
            throw new IllegalStateException("Apenas usuários com responsabilidade de aprovação podem aprovar este checklist.");
        }

        sendEventToStateMachine(userReviewChecklist, UserReviewChecklistChangeState.APPROVE);

        userReviewChecklistRepository.save(userReviewChecklist);
    }

    @Transactional
    public void userReviewRejectChecklist(String justification, Checklist checklist, User user) {
        UserReviewChecklist userReviewChecklist = userReviewChecklistRepository
                .findByChecklistAndUser(checklist, user)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não é um aprovador para este checklist"));

        if (userReviewChecklist.getResponsibilty() != UserResponsibility.APPROVE) {
            throw new IllegalStateException("Apenas usuários com responsabilidade aprovação podem reprovar este checklist.");
        }

        sendEventToStateMachine(userReviewChecklist, UserReviewChecklistChangeState.REJECT);
        userReviewChecklist.setObservation(justification);

        userReviewChecklistRepository.save(userReviewChecklist);
    }

    public boolean existsPendingUserReviewProcess(Checklist checklist) {
        return userReviewChecklistRepository.existsPendingByChecklist(checklist);
    }

    public boolean isAllUsersReviewAgree(Checklist checklist) {
        return userReviewChecklistRepository.isAllApprovedByChecklist(checklist);
    }

    public List<UserReviewChecklist> getAllUsersReviewChecklistByFlowAndChecklist(Checklist checklist) {
        return userReviewChecklistRepository.findAllByChecklist(checklist);
    }

    @Transactional
    public void changeStatusUsersReviewChecklistToPending(Checklist checklist) {
        List<UserReviewChecklist> userReviewChecklistList = getAllUsersReviewChecklistByFlowAndChecklist(checklist);

        userReviewChecklistList.forEach(userReview -> {
            sendEventToStateMachine(userReview, UserReviewChecklistChangeState.RESTART);
        });
    }

    public boolean isUserApproverInFlow(Checklist checklist, User user) {
        if (user == null) return false;

        // When UserReviewChecklist records exist, use the frozen snapshot
        List<UserReviewChecklist> reviews = userReviewChecklistRepository.findAllByChecklist(checklist);
        if (!reviews.isEmpty()) {
            return reviews.stream()
                    .filter(ur -> UserResponsibility.APPROVE.equals(ur.getResponsibilty()))
                    .anyMatch(ur -> ur.getUser().getUsername().equals(user.getUsername())
                            || (ur.getTemporaryRegistration() != null
                            && ur.getTemporaryRegistration().getUser().getUsername().equals(user.getUsername())));
        }

        // Fallback to Flow for DRAFT checklists without a snapshot yet
        if (checklist.getFlow() == null) return false;
        List<UserRegistration> registrations = userResgistrationService.getAllUsersRegistrationByFlowId(checklist.getFlow().getId());
        return registrations.stream().anyMatch(ur ->
                ur.getUser().getUsername().equals(user.getUsername())
                        && UserResponsibility.APPROVE.equals(ur.getResponsibility())
        );
    }
}