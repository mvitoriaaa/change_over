package com.foxconn.smtchangeover.service.pdf;

import com.foxconn.smtchangeover.exceptions.PdfQueueFullException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;

/**
 * Fila de geração de PDFs com controle de concorrência.
 *
 * Garante que no máximo N gerações ocorram em paralelo (configurável via
 * app.pdf.max-concurrent-generations). Requisições acima da capacidade da fila
 * recebem HTTP 503 via PdfQueueFullException.
 *
 * Uso nos controllers de relatório:
 *   byte[] pdf = pdfGenerationQueueService.submit(() -> xxxPdfService.generateReport(id));
 *
 * Todos os relatórios compartilham a mesma fila — ponto único de controle de carga.
 */
@Service
public class PdfGenerationQueueService {

    private final Executor pdfGenerationExecutor;

    public PdfGenerationQueueService(
            @Qualifier("pdfGenerationExecutor") Executor pdfGenerationExecutor) {
        this.pdfGenerationExecutor = pdfGenerationExecutor;
    }

    /**
     * Submete uma tarefa de geração à fila e bloqueia o thread HTTP até a conclusão.
     *
     * @param task lambda que executa a geração do PDF
     * @return bytes do PDF gerado
     * @throws PdfQueueFullException se a fila estiver em capacidade máxima (→ HTTP 503)
     */
    public byte[] submit(Callable<byte[]> task) {
        try {
            return CompletableFuture
                    .supplyAsync(() -> {
                        try {
                            return task.call();
                        } catch (RuntimeException e) {
                            throw e;                        // preserva tipo original (ex: ForbiddenOperationException)
                        } catch (Exception e) {
                            throw new RuntimeException(e); // só enrola exceções checked
                        }
                    }, pdfGenerationExecutor)
                    .get();
        } catch (RejectedExecutionException e) {
            throw new PdfQueueFullException("Server busy generating reports. Please try again shortly.");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) throw re;
            throw new RuntimeException("Falha na geração do relatório PDF", cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Geração de PDF interrompida", e);
        }
    }
}
