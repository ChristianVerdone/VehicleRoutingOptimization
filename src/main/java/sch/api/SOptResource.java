package sch.api;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import sch.api.dto.*;
import sch.domain.SOptSolution;
import sch.mapping.RoutePathBuilder;
import sch.service.SOptSolutionFactory;
import sch.solver.SOptSolver;       // Usa il nostro wrapper
import sch.solver.SolverJobStatus;  // Usa il nostro enum

import java.util.List;

@Path("/ev")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class SOptResource {

    // CORREZIONE: Usiamo il nostro wrapper SOptSolver, non SolverManager direttamente.
    // Il wrapper gestisce lo store e il recupero della soluzione.
    @Inject
    SOptSolver solverService;

    @Inject
    SOptSolutionFactory solutionFactory;

    @POST
    @Path("/solve")
    public SolveResponse solve(SolveRequestDTO request) {
        if (request == null) {
            throw new WebApplicationException("Request body must not be null", 400);
        }

        // 1. Creazione del problema
        SOptSolution problem = solutionFactory.fromRequest(request);
        String jobId = problem.getSolutionId();

        // 2. Avvio del Solver tramite il nostro servizio wrapper
        // Questo popolerà lo store con gli aggiornamenti asincroni
        solverService.startSolving(jobId, problem);

        return new SolveResponse(jobId);
    }

    @GET
    @Path("/solution/{jobId}")
    public SolutionResponse getSolution(@PathParam("jobId") String jobId) {
        // 1. Recuperiamo lo stato attuale del Job
        SolverJobStatus status = solverService.getStatus(jobId);

        // 2. Recuperiamo la LISTA delle Top-3 soluzioni (invece di quella singola)
        List<SOptSolution> solutions = solverService.getSolutions(jobId);

        // Se non abbiamo soluzioni e il job è fallito, diamo errore
        if (solutions.isEmpty() && status == SolverJobStatus.FAILED) {
            throw new WebApplicationException("Job not found or failed: " + jobId, 404);
        }

        // 3. Mappiamo la lista di SOptSolution in una lista di RoutePathDTO
        List<RoutePathDTO> solutionDTOs = solutions.stream()
                .map(sol -> {
                    // Costruiamo il percorso per questa specifica soluzione
                    List<RouteNodeDTO> path = RoutePathBuilder.buildPath(sol);

                    // Formattiamo lo score
                    String scoreStr = (sol.getScore() != null)
                            ? sol.getScore().toString()
                            : "Initializing...";

                    // Creiamo il DTO (usa l'ID specifico dello snapshot, es. jobId_step_1)
                    return new RoutePathDTO(
                            sol.getSolutionId(),
                            path,
                            scoreStr
                    );
                })
                .toList(); // Collezioniamo in una lista (Java 16+)

        // 4. Restituiamo la risposta che ora contiene fino a 3 percorsi
        return new SolutionResponse(jobId, status, solutionDTOs);
    }
}