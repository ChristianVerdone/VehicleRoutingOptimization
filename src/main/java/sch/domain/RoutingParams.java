package sch.domain;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class RoutingParams {
    private Set<String> blacklistedHubIds = new HashSet<>();

    private int maxStopsDesired;

    private int desiredMaxSocAtDestination;

    private LocalDateTime departureTime;

    public RoutingParams() {
    }

    public RoutingParams(int maxStopsDesired) {
        this.maxStopsDesired = maxStopsDesired;
    }

    public RoutingParams(RoutingParams other) {
        this.blacklistedHubIds = new HashSet<>(other.blacklistedHubIds);
        this.maxStopsDesired = other.maxStopsDesired;
        this.desiredMaxSocAtDestination = other.desiredMaxSocAtDestination;
        this.departureTime = other.departureTime;
    }

    public int getMaxStopsDesired() {
        return maxStopsDesired;
    }

    public void setMaxStopsDesired(int maxStopsDesired) {
        this.maxStopsDesired = maxStopsDesired;
    }

    public double getDesiredMaxSocAtDestination() {
        return desiredMaxSocAtDestination;
    }

    public Set<String> getBlacklistedHubIds() {
        return blacklistedHubIds;
    }

    public void setBlacklistedHubIds(Set<String> blacklistedHubIds) {
        this.blacklistedHubIds = blacklistedHubIds;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalDateTime departureTime) {
        this.departureTime = departureTime;
    }
}
