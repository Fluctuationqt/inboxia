package inboxia.consumer;

import java.util.List;

import inboxia.common.PaginatedResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/consumers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ConsumerResource {

    @Inject
    ConsumerService service;

    @POST
    public Consumer save(Consumer consumer) {
        return service.save(consumer);
    }

//    @GET
//    public List<Consumer> list() {
//        return service.list();
//    }

    @GET
    public Response listPaged(
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("10") int size
    ) {
        // Panache uses 0-based pages
        List<Consumer> consumers = service.listPaged(page - 1, size);
        long total = service.countAll();

        return Response.ok(new PaginatedResponse<>(consumers, total, page, size)).build();
    }

    @GET
    @Path("/filter")
    public List<Consumer> listByType(@QueryParam("type") ConsumerType type) {
        if (type == null) {
            throw new BadRequestException("Missing or invalid 'type' query parameter. Must be REST or AMQP.");
        }
        return service.listByType(type);
    }


    @GET
    @Path("/{id}")
    public Consumer get(@PathParam("id") Long id) {
        Consumer c = service.get(id);
        if (c == null) throw new NotFoundException();
        return c;
    }

    @PUT
    @Path("/{id}")
    public Consumer update(@PathParam("id") Long id, Consumer consumer) {
        Consumer updated = service.update(id, consumer);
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