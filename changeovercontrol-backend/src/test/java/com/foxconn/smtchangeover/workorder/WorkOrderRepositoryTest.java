package com.foxconn.smtchangeover.workorder;

import com.foxconn.smtchangeover.audit.AuditingDateTimeProvider;
import com.foxconn.smtchangeover.enums.Status;
import com.foxconn.smtchangeover.model.WorkOrder;
import com.foxconn.smtchangeover.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MSSQLServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;


@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(AuditingDateTimeProvider.class)
public class WorkOrderRepositoryTest {
    @Container
    static MSSQLServerContainer<?> sqlServerContainer =
            new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2019-latest").acceptLicense();

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", sqlServerContainer::getJdbcUrl);
        registry.add("spring.datasource.username", sqlServerContainer::getUsername);
        registry.add("spring.datasource.password", sqlServerContainer::getPassword);
    }

    @Autowired
    private WorkOrderRepository workOrderRepository;

    private WorkOrder wo1, wo2, wo3;

    @BeforeEach
    void setUp() {
        wo1 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(10L)
                .woSapNumber("WO-SAP-101")
                .woNumber("WO-101")
                .partNumber("PN-ABC")
                .smtLine("LINE-01")
                .group("GROUP-A")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now().minusDays(1))
                .finalizedAt(LocalDateTime.now().plusDays(1))
                .build();

        wo2 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(11L)
                .woSapNumber("WO-SAP-102")
                .woNumber("WO-102")
                .partNumber("PN-DEF")
                .smtLine("LINE-3")
                .group("GROUP-B")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now().minusDays(2))
                .finalizedAt(LocalDateTime.now().plusDays(2))
                .build();

        wo3 = WorkOrder.builder()
                .bom(null)
                .feederList(null)
                .externalIdWorkOrder(12L)
                .woSapNumber("WO-SAP-103")
                .woNumber("WO-103")
                .partNumber("PN-ABC")
                .smtLine("LINE-01")
                .group("GROUP-C")
                .priority(0)
                .quantity(100)
                .initialPPID(8L)
                .finalPPID(100000L)
                .status(Status.OPENED)
                .userCreation("test.user")
                .openedAt(LocalDateTime.now())
                .finalizedAt(LocalDateTime.now())
                .build();

        workOrderRepository.saveAll(Arrays.asList(wo1, wo2, wo3));
    }

    @Test
    @DisplayName("Verificar se o contexto da aplicação está sendo carregado")
    void testDeContexto() {
        System.out.println("Contexto de teste carregado com sucesso!");
    }

    @Test
    @DisplayName("Deve encontrar uma WorkOrder pelo woNumber quando ela existir")
    void findByWoNumberAndWoNumber_IsNotNull_deveEncontrarWorkOrder_quandoExistir() {
        // ACT
        Optional<WorkOrder> found = workOrderRepository.findByWoNumberAndWoNumberIsNotNull("WO-101");

        // ASSERT
        assertThat(found).isPresent();
        assertThat(found.get().getWoNumber()).isEqualTo("WO-101");
    }

    @Test
    @DisplayName("Deve retornar vazio ao procurar por um woNumber que não existe")
    void findByWoNumberAndWoNumber_IsNotNull_deveRetornarVazio_quandoNaoExistir() {
        // ACT
        Optional<WorkOrder> found = workOrderRepository.findByWoNumberAndWoNumberIsNotNull("WO-NON-EXISTENT");

        // ASSERT
        assertThat(found).isNotPresent();
    }

    @Test
    @DisplayName("Deve encontrar por ID quando um dos dois parâmetros corresponde")
    void findByIdOrWoNumber_deveEncontrarPorId() {
        // ACT
        Optional<WorkOrder> found = workOrderRepository.findByIdOrWoNumber(wo1.getId(), "WO-DIFFERENT");

        // ASSERT
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(wo1.getId());
    }

    @Test
    @DisplayName("Deve encontrar por woNumber quando um dos dois parâmetros corresponde")
    void findByIdOrWoNumber_deveEncontrarPorWoNumber() {
        // ACT
        Optional<WorkOrder> found = workOrderRepository.findByIdOrWoNumber(999L, "WO-101");

        // ASSERT
        assertThat(found).isPresent();
        assertThat(found.get().getWoNumber()).isEqualTo("WO-101");
    }

    @Test
    @DisplayName("existsBy... deve retornar true quando a combinação existir")
    void existsByExternalIdWorkOrderAndWoNumber_deveRetornarTrue_quandoExistir() {
        // ACT
        boolean exists = workOrderRepository.existsByExternalIdWorkOrderOrWoNumber(10L, "WO-101");

        // ASSERT
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("findAllDistinctPartNumbers deve retornar part numbers distintos e ordenados pela data de abertura mais recente")
    void findAllDistinctPartNumbers_deveRetornarListaCorreta() {
        // ACT
        List<String> partNumbers = workOrderRepository.findAllDistinctPartNumbers();

        // ASSERT
        // A query ordena por MAX(openedAt) DESC, então PN-ABC (com wo3) deve vir primeiro
        assertThat(partNumbers).hasSize(2).containsExactly(wo3.getPartNumber(), wo2.getPartNumber());
    }

    @Test
    @DisplayName("findAllDistinctSmtLines deve retornar SMT Lines distintas e ordenadas alfabeticamente")
    void findAllDistinctSmtLines_deveRetornarListaCorreta() {
        // ACT
        List<String> smtLines = workOrderRepository.findAllDistinctSmtLines();

        // ASSERT
        // A query ordena por smtLine ASC
        assertThat(smtLines).hasSize(2).containsExactly(wo1.getSmtLine(), wo2.getSmtLine());
    }
}