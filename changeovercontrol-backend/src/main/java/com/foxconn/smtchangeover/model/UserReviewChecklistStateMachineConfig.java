package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.UserReviewChecklistChangeState;
import com.foxconn.smtchangeover.enums.UserReviewChecklistStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.action.Action;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.StateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

import java.util.EnumSet;

@Configuration
@Slf4j
@EnableStateMachineFactory(name = "UserReviewChecklistStateMachineFactory")
@RequiredArgsConstructor
public class UserReviewChecklistStateMachineConfig extends StateMachineConfigurerAdapter<UserReviewChecklistStatus, UserReviewChecklistChangeState> {

    @Override
    public void configure(StateMachineStateConfigurer<UserReviewChecklistStatus, UserReviewChecklistChangeState> states) throws Exception {
        states.withStates()
                .initial(UserReviewChecklistStatus.PENDING)
                .states(EnumSet.allOf(UserReviewChecklistStatus.class));
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<UserReviewChecklistStatus, UserReviewChecklistChangeState> transitions) throws Exception {
        transitions
                // Aprovar Checklist
                .withExternal()
                .source(UserReviewChecklistStatus.PENDING)
                .target(UserReviewChecklistStatus.APPROVED)
                .event(UserReviewChecklistChangeState.APPROVE)
                .action(syncStatusAction())

                // Reprovar Checklist
                .and()
                .withExternal()
                .source(UserReviewChecklistStatus.PENDING)
                .target(UserReviewChecklistStatus.REJECTED)
                .event(UserReviewChecklistChangeState.REJECT)
                .action(syncStatusAction())

                // Reiniciar vindo de Aprovado
                .and()
                .withExternal()
                .source(UserReviewChecklistStatus.APPROVED)
                .target(UserReviewChecklistStatus.PENDING)
                .event(UserReviewChecklistChangeState.RESTART)
                .action(syncStatusAction())

                // Reiniciar mesmo antes de uma escolha ter sido feita
                .and()
                .withExternal()
                .source(UserReviewChecklistStatus.PENDING)
                .target(UserReviewChecklistStatus.PENDING)
                .event(UserReviewChecklistChangeState.RESTART)
                .action(syncStatusAction())

                // Reiniciar vindo de Reprovado
                .and()
                .withExternal()
                .source(UserReviewChecklistStatus.REJECTED)
                .target(UserReviewChecklistStatus.PENDING)
                .event(UserReviewChecklistChangeState.RESTART)
                .action(syncStatusAction());
    }

    private Action<UserReviewChecklistStatus, UserReviewChecklistChangeState> syncStatusAction() {
        return context -> {
            UserReviewChecklist userReviewChecklist = context.getMessageHeaders().get("userReviewChecklist", UserReviewChecklist.class);
            if (userReviewChecklist != null) {
                UserReviewChecklistStatus nextStatus = context.getTarget().getId();
                userReviewChecklist.syncStatus(nextStatus);
                log.info("Status sincronizado na entidade: {}", nextStatus);
            }
        };
    }
}