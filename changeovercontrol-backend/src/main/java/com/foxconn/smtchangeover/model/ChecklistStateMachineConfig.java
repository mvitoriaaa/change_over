package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import com.foxconn.smtchangeover.enums.ChecklistChangeState;
import com.foxconn.smtchangeover.event.emit.approvalUser.ChecklistStatusChangedToDraftEvent;
import com.foxconn.smtchangeover.event.emit.checkList.ChecklistRejectedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.action.Action;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.StateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

import java.util.EnumSet;

@Configuration
@Slf4j
@EnableStateMachineFactory(name = "assemblyStateMachineFactory")
@RequiredArgsConstructor
public class ChecklistStateMachineConfig extends StateMachineConfigurerAdapter<ChecklistAprovStatus, ChecklistChangeState> {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void configure(StateMachineStateConfigurer<ChecklistAprovStatus, ChecklistChangeState> states) throws Exception {
        states.withStates()
                .initial(ChecklistAprovStatus.DRAFT)
                .states(EnumSet.allOf(ChecklistAprovStatus.class));
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<ChecklistAprovStatus, ChecklistChangeState> transitions) throws Exception {
        transitions
                // Mover para aguardando aprovação
                .withExternal()
                .source(ChecklistAprovStatus.DRAFT)
                .target(ChecklistAprovStatus.PENDING)
                .event(ChecklistChangeState.PENDING)
                .action(syncStatusAction())

                // Aprovar Checklist
                .and()
                .withExternal()
                .source(ChecklistAprovStatus.PENDING)
                .target(ChecklistAprovStatus.APPROVED)
                .event(ChecklistChangeState.APPROVE)
                .action(syncStatusAction())

                // ReprovarDTO Checklist
                .and()
                .withExternal()
                .source(ChecklistAprovStatus.PENDING)
                .target(ChecklistAprovStatus.REJECTED)
                .event(ChecklistChangeState.REJECTED)
                .action(combinedActions(syncStatusAction(), checklistRejectedPublishEventAction()))

                .and()
                .withExternal()
                .source(ChecklistAprovStatus.REJECTED)
                .target(ChecklistAprovStatus.REJECTED)
                .event(ChecklistChangeState.REJECTED)
                .action(syncStatusAction())


                // Mudar para DRAFT sempre que modificar um item do checklist
                .and()
                .withExternal()
                .source(ChecklistAprovStatus.DRAFT)
                .target(ChecklistAprovStatus.DRAFT)
                .event(ChecklistChangeState.DRAFT)
                .action(combinedActions(syncStatusAction(), changetStatusToDraftPublishEventAction()))

                .and()
                .withExternal()
                .source(ChecklistAprovStatus.REJECTED)
                .target(ChecklistAprovStatus.DRAFT)
                .event(ChecklistChangeState.DRAFT)
                .action(combinedActions(syncStatusAction(), changetStatusToDraftPublishEventAction()));
    }

    @SafeVarargs
    private Action<ChecklistAprovStatus, ChecklistChangeState> combinedActions(Action<ChecklistAprovStatus, ChecklistChangeState>... actions) {
        return context -> {
            for (Action<ChecklistAprovStatus, ChecklistChangeState> action : actions) {
                action.execute(context);
            }
        };
    }

    private Action<ChecklistAprovStatus, ChecklistChangeState> changetStatusToDraftPublishEventAction() {
        return context -> {
            Checklist checklist = context.getMessageHeaders().get("checklist", Checklist.class);
            eventPublisher.publishEvent(new ChecklistStatusChangedToDraftEvent(checklist));
        };
    }

    private Action<ChecklistAprovStatus, ChecklistChangeState> checklistRejectedPublishEventAction() {
        return context -> {
            Checklist checklist = context.getMessageHeaders().get("checklist", Checklist.class);
            if (checklist != null) {
                eventPublisher.publishEvent(new ChecklistRejectedEvent(checklist));
            }
        };
    }

    private Action<ChecklistAprovStatus, ChecklistChangeState> syncStatusAction() {
        return context -> {
            Checklist checklist = context.getMessageHeaders().get("checklist", Checklist.class);
            if (checklist != null) {
                ChecklistAprovStatus nextStatus = context.getTarget().getId();
                checklist.syncStatus(nextStatus);
                log.info("Status sincronizado na entidade: {}", nextStatus);
            }
        };
    }
}