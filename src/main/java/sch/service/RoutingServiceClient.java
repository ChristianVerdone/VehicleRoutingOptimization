package sch.service;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import sch.api.dto.routing.RoutingResponseDTO; // Dovrai creare questo DTO

import java.util.List;

@RegisterRestClient(configKey = "routing-api")
@Path("/")
public interface RoutingServiceClient {

    @GET
    @Path("/GetWeatherAndTrafficInfo")
    RoutingResponseDTO getRouteInfo(
       @QueryParam("coords") String coords,
       @QueryParam("requestType") String requestType,
       @QueryParam("radius") int radius
    );
}