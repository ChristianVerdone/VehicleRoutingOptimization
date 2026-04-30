package sch.solver;

import jakarta.enterprise.context.ApplicationScoped;
import sch.domain.SOptSolution;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class SolverJobStore {

    private static final int MAX_SOLUTIONS = 3;

    // jobId -> lista delle migliori soluzioni
    private final Map<String, List<SOptSolution>> solutionMap = new ConcurrentHashMap<>();

    // jobId -> stato
    private final Map<String, SolverJobStatus> statusMap = new ConcurrentHashMap<>();

    public void markSolving(String jobId) {
        statusMap.put(jobId, SolverJobStatus.SOLVING);
        // Inizializza la lista se non esiste
        solutionMap.computeIfAbsent(jobId, k -> new ArrayList<>());
    }

    public void markCompleted(String jobId) {
        statusMap.put(jobId, SolverJobStatus.COMPLETED);
    }

    public void markFailed(String jobId) {
        statusMap.put(jobId, SolverJobStatus.FAILED);
    }

    public SolverJobStatus getStatus(String jobId) {
        return statusMap.getOrDefault(jobId, SolverJobStatus.FAILED); // Default safety
    }

    /**
     * Aggiunge una nuova best solution e mantiene solo le top-K.
     */
    public synchronized void addSolution(String jobId, SOptSolution solution) {
        List<SOptSolution> solutions =
                solutionMap.computeIfAbsent(jobId, k -> new ArrayList<>());

        // ✅ CORREZIONE: Usiamo il Copy Constructor invece di deepCopy()
        SOptSolution copy = new SOptSolution(solution);

        // Assegna un ID univoco allo snapshot per distinguerlo nel frontend
        //copy.setSolutionId(jobId + "_step_" + (solutions.size() + 1));

        solutions.add(copy);

        // Ordina: Score migliore per primo (HardSoftLongScore implementa Comparable)
        solutions.sort(Comparator.comparing(SOptSolution::getScore).reversed());

        // Mantieni solo le prime MAX_SOLUTIONS
        if (solutions.size() > MAX_SOLUTIONS) {
            solutions.subList(MAX_SOLUTIONS, solutions.size()).clear();
        }
    }

    public List<SOptSolution> getSolutions(String jobId) {
        // Restituisce una copia difensiva della lista per evitare ConcurrentModificationException
        List<SOptSolution> list = solutionMap.get(jobId);
        return list != null ? new ArrayList<>(list) : List.of();
    }

    public SOptSolution getSolution(String jobId) {
        List<SOptSolution> solutions = solutionMap.get(jobId);
        return (solutions != null && !solutions.isEmpty()) ? solutions.get(0) : null;
    }
}