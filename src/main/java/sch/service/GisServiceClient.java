package sch.service;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import sch.api.dto.gis.MatrixRequestDTO;
import sch.api.dto.gis.MatrixResponseDTO;

// configKey serve per configurare l'URL nel file properties
@RegisterRestClient(configKey = "gis-api")
@Path("/gis")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface GisServiceClient {

    @POST
    @Path("/matrix")
    MatrixResponseDTO getMatrix(MatrixRequestDTO request);

}