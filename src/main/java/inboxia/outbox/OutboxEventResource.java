package inboxia.outbox;

import inboxia.common.PaginatedResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/outbox-events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OutboxEventResource {

    @Inject
    OutboxEventService service;

    @POST
    public OutboxEvent save(OutboxEvent event) {
        return service.save(event);
    }

    @GET
    public PaginatedResponse<OutboxEvent> list(
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("10") int size) {
        return service.listPaged(page, size);
    }

    @GET
    @Path("/{id}")
    public OutboxEvent get(@PathParam("id") Long id) {
        OutboxEvent event = service.get(id);
        if (event == null) throw new NotFoundException();
        return event;
    }

    @PUT
    @Path("/{id}")
    public OutboxEvent update(@PathParam("id") Long id, OutboxEvent event) {
        OutboxEvent updated = service.update(id, event);
        if (updated == null) throw new NotFoundException();
        return updated;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        return service.delete(id)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }

    @GET
    @Path("/unprocessed")
    public Response listUnprocessed(@QueryParam("type") OutboxEventType type) {
        return Response.ok(service.findUnprocessedOfType(type)).build();
    }
}
