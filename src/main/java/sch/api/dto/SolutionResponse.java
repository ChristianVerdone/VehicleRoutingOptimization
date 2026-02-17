package sch.api.dto;

import sch.solver.SolverJobStatus;

import java.util.List;

public record SolutionResponse(String jobId, SolverJobStatus status, List<RoutePathDTO> solutions) {
}
