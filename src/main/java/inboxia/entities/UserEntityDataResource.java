package inboxia.entities;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

@Path("/user-entities/data")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserEntityDataResource {

    @Inject
    UserEntityDataService service;

    @GET
    @Path("/tables")
    public List<String> listTables() {
        return service.listTables();
    }

    @GET
    @Path("/{table}")
    public Response getTableData(@PathParam("table") String table) {
        try {
            List<Map<String, Object>> data = service.getTableData(table);
            return Response.ok(data).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        } catch (RuntimeException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", e.getMessage()))
                    .build();
        }
    }
}
