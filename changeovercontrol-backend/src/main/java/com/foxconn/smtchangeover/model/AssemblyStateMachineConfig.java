package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.AssemblyChangeState;
import com.foxconn.smtchangeover.enums.AssemblyStatus;
import com.foxconn.smtchangeover.repository.AssemblyPausedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.action.Action;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.StateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumSet;

@Configuration
@Slf4j
@EnableStateMachineFactory(name = "checklistStateMachineFactory")
@RequiredArgsConstructor
public class AssemblyStateMachineConfig extends StateMachineConfigurerAdapter<AssemblyStatus, AssemblyChangeState> {
    private final AssemblyPausedRepository assemblyPausedRepository;

    @Override
    public void configure(StateMachineStateConfigurer<AssemblyStatus, AssemblyChangeState> states) throws Exception {
        states.withStates()
                .initial(AssemblyStatus.NO_STARTED)
                .states(EnumSet.allOf(AssemblyStatus.class));
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<AssemblyStatus, AssemblyChangeState> transitions) throws Exception {
        transitions
                // Fluxo Principal
                .withExternal()
                .source(AssemblyStatus.NO_STARTED)
                .target(AssemblyStatus.IN_PROGRESS)
                .event(AssemblyChangeState.START)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.IN_PROGRESS)
                .target(AssemblyStatus.PAUSED)
                .event(AssemblyChangeState.PAUSE)
                .action(combinedActions(syncStatusAction(), pauseAction()))

                .and()
                .withExternal()
                .source(AssemblyStatus.PAUSED)
                .target(AssemblyStatus.IN_PROGRESS)
                .event(AssemblyChangeState.RESUME)
                .action(combinedActions(syncStatusAction(), resumeAction()))


                .and()
                .withExternal()
                .source(AssemblyStatus.IN_PROGRESS)
                .target(AssemblyStatus.COMPLETED)
                .event(AssemblyChangeState.FINISH)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.IN_PROGRESS)
                .target(AssemblyStatus.NO_STARTED)
                .event(AssemblyChangeState.RESET)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.PAUSED)
                .target(AssemblyStatus.NO_STARTED)
                .event(AssemblyChangeState.RESET)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.COMPLETED).target(AssemblyStatus.NO_STARTED)
                .event(AssemblyChangeState.RESET)
                .action(syncStatusAction())

                // Fluxos de Exceção
                .and()
                .withExternal()
                .source(AssemblyStatus.NO_STARTED)
                .target(AssemblyStatus.CANCELLED)
                .event(AssemblyChangeState.CANCEL)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.IN_PROGRESS)
                .target(AssemblyStatus.CANCELLED)
                .event(AssemblyChangeState.CANCEL)
                .action(syncStatusAction())

                .and()
                .withExternal()
                .source(AssemblyStatus.PAUSED)
                .target(AssemblyStatus.CANCELLED)
                .event(AssemblyChangeState.CANCEL)
                .action(syncStatusAction());
    }

    @SafeVarargs
    private Action<AssemblyStatus, AssemblyChangeState> combinedActions(Action<AssemblyStatus, AssemblyChangeState>... actions) {
        return context -> {
            for (Action<AssemblyStatus, AssemblyChangeState> action : actions) {
                action.execute(context);
            }
        };
    }

    private Action<AssemblyStatus, AssemblyChangeState> pauseAction() {
        return context -> {
            Assembly assembly = context.getMessageHeaders().get("assembly", Assembly.class);

            if (assembly == null) return;

            LocalDateTime lastRunningPoint = assemblyPausedRepository
                    .findTopByAssemblyAndResumedAtIsNotNullOrderByIdDesc(assembly)
                    .map(AssemblyPaused::getResumedAt)
                    .orElse(assembly.getStartTime());

            long minutesElapsed = Duration.between(lastRunningPoint, LocalDateTime.now()).toMinutes();

            long currentRemaining = (assembly.getRemainingTimeMinutes() != null)
                    ? assembly.getRemainingTimeMinutes()
                    : assembly.getStandardCycleTime();

            assembly.setRemainingTimeMinutes(Math.max(0, currentRemaining - minutesElapsed));

            assemblyPausedRepository.save(
                    AssemblyPaused.builder()
                            .pausedAt(LocalDateTime.now())
                            .assembly(assembly)
                            .pausedBy(User.getLoggedUser().getUsername())
                            .build()
            );

            log.info("Histórico de pausa iniciado para Assembly ID: {}", assembly.getId());
        };
    }

    private Action<AssemblyStatus, AssemblyChangeState> resumeAction() {
        return context -> {
            Assembly assembly = context.getMessageHeaders().get("assembly", Assembly.class);
            if (assembly != null) {
                assemblyPausedRepository.findTopByAssemblyAndResumedAtIsNull(assembly)
                        .ifPresent(paused -> {
                            paused.setResumedAt(LocalDateTime.now());
                            paused.setResumedBy(User.getLoggedUser().getUsername());
                            assemblyPausedRepository.save(paused);
                        });
                log.info("Histórico de pausa finalizado para Assembly ID: {}", assembly.getId());
            }
        };
    }

    private Action<AssemblyStatus, AssemblyChangeState> syncStatusAction() {
        return context -> {
            Assembly a = context.getMessageHeaders().get("assembly", Assembly.class);
            if (a != null) {
                // Pega o estado de destino (target) definido na transição da máquina
                AssemblyStatus nextStatus = context.getTarget().getId();
                a.syncStatus(nextStatus);
                log.info("Status sincronizado na entidade: {}", nextStatus);
            }
        };
    }
}