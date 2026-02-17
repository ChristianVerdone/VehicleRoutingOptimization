package sch.domain;

public class StartNode implements RouteNode {

    private Location location;

    public StartNode() {
        // richiesto da Jackson
    }

    public StartNode(Location location) {
        this.location = location;
    }

    @Override
    public String getNodeId() {
        return "START";
    }

    @Override
    public Location getLocation() {
        if (location == null) {
            throw new IllegalStateException("StartNode.location is null");
        }
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }
}
