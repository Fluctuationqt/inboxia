package inboxia.inbox;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/inbox-events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InboxEventResource {

    @Inject
    InboxEventService service;

    @POST
    public InboxEvent save(InboxEvent event) {
        return service.save(event);
    }

    @GET
    public List<InboxEvent> list() {
        return service.list();
    }

    @GET
    @Path("/{id}")
    public InboxEvent get(@PathParam("id") Long id) {
        InboxEvent event = service.get(id);
        if (event == null) throw new NotFoundException();
        return event;
    }

    @PUT
    @Path("/{id}")
    public InboxEvent update(@PathParam("id") Long id, InboxEvent event) {
        InboxEvent updated = service.update(id, event);
        if (updated == null) throw new NotFoundException();
        return updated;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        return service.delete(id) ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
