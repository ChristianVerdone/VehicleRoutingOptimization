package sch.solver;

import ai.timefold.solver.core.api.solver.SolverManager;
import ai.timefold.solver.core.api.solver.SolverStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sch.domain.SOptSolution;

import java.util.List;

@ApplicationScoped
public class SOptSolver {

    @Inject
    SolverManager<SOptSolution, String> solverManager;

    @Inject
    SolverJobStore store;

    public void startSolving(String jobId, SOptSolution problem) {
        // 1. Segniamo nello store che stiamo iniziando
        store.markSolving(jobId);

        // 2. Usiamo solveBuilder() come richiesto dall'interfaccia Timefold
        solverManager.solveBuilder()
                .withProblemId(jobId)
                .withProblem(problem)

                // ASCOLTATORE INTERMEDIO (Best Solution Consumer):
                // Viene chiamato ogni volta che Timefold trova una soluzione migliore.
                // Aggiorniamo lo store così il frontend può vedere i progressi.
                .withBestSolutionConsumer(bestSolution -> {
                    store.addSolution(jobId, bestSolution);
                })

                // ASCOLTATORE FINALE (Final Best Solution Consumer):
                // Viene chiamato una volta sola alla fine (timeout o ottimo raggiunto).
                .withFinalBestSolutionConsumer(finalSolution -> {
                    store.addSolution(jobId, finalSolution);
                    store.markCompleted(jobId);
                })

                // GESTORE ERRORI (Exception Handler):
                // Se il solver crasha per dati sporchi o errori imprevisti.
                .withExceptionHandler((id, throwable) -> {
                    store.markFailed(id);
                    throwable.printStackTrace(); // Logga l'errore nella console
                })

                // Avvia il job in background
                .run();
    }

    // Recupera la soluzione dallo STORE (la nostra cache), non dal Manager
    public SOptSolution getSolution(String jobId) {
        return store.getSolution(jobId);
    }

    public List<SOptSolution> getSolutions(String jobId) {
        return store.getSolutions(jobId);
    }

    // Gestione intelligente dello stato
    public SolverJobStatus getStatus(String jobId) {
        // Chiediamo a Timefold se sta lavorando
        SolverStatus timefoldStatus = solverManager.getSolverStatus(jobId);

        if (timefoldStatus == SolverStatus.NOT_SOLVING) {
            // Se Timefold ha finito, controlliamo il nostro store.
            // Se lo store dice ancora "SOLVING", significa che ha appena finito
            // e dobbiamo allineare lo stato.
            SolverJobStatus storeStatus = store.getStatus(jobId);
            if (storeStatus == SolverJobStatus.SOLVING) {
                store.markCompleted(jobId);
                return SolverJobStatus.COMPLETED;
            }
            return storeStatus;
        }

        // Se Timefold sta lavorando, ritorniamo SOLVING
        return SolverJobStatus.SOLVING;
    }

    // Metodo per fermare manualmente (usa l'interfaccia terminateEarly)
    public void stopSolving(String jobId) {
        solverManager.terminateEarly(jobId);
        store.markCompleted(jobId);
    }
}