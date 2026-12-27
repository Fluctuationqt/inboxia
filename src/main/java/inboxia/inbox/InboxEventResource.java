package inboxia.inbox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/inbox-events")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InboxEventResource {

    @Inject
    InboxEventService service;

    @GET
    public Map<String, Object> listPaged(
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("10") int size
    ) {
        List<InboxEvent> items = service.listPaged(page, size);
        long total = service.countAll();

        Map<String, Object> res = new HashMap<>();
        res.put("items", items);
        res.put("total", total);
        res.put("page", page);
        res.put("size", size);
        return res;
    }

    @POST
    public InboxEvent save(InboxEvent event) {
        return service.save(event);
    }

    @GET
    @Path("/{id}")
    public InboxEvent get(@PathParam("id") Long id) {
        InboxEvent event = InboxEvent.findById(id);
        if (event == null) throw new NotFoundException("InboxEvent not found");
        return event;
    }

    @PUT
    @Path("/{id}")
    public InboxEvent update(@PathParam("id") Long id, InboxEvent event) {
        InboxEvent updated = service.update(id, event);
        if (updated == null) throw new NotFoundException("InboxEvent not found");
        return updated;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        return service.delete(id)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
