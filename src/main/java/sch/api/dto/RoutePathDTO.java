package sch.api.dto;

import java.util.List;

public class RoutePathDTO {

    private String solutionId;
    private List<RouteNodeDTO> path;
    private String score;

    public String getSolutionId() {
        return solutionId;
    }

    public void setSolutionId(String solutionId) {
        this.solutionId = solutionId;
    }

    public List<RouteNodeDTO> getPath() {
        return path;
    }

    public void setPath(List<RouteNodeDTO> path) {
        this.path = path;
    }

    public String getScore() {
        return score;
    }

    public void setScore(String score) {
        this.score = score;
    }

    public RoutePathDTO(String solutionId, List<RouteNodeDTO> path, String score) {
        this.solutionId = solutionId;
        this.path = path;
        this.score = score;
    }
}
