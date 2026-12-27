package inboxia.entities;

import inboxia.common.PaginatedResponse;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/user-entities")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserEntityResource {

    @Inject
    UserEntityService service;

    @POST
    public UserEntity save(UserEntity entity) {
        return service.save(entity);
    }

    // ✅ Pagination-aware endpoint
    @GET
    public PaginatedResponse<UserEntity> listPaged(
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("10") int size) {
        return service.listPaged(page, size);
    }

    @GET
    @Path("/{id}")
    public UserEntity get(@PathParam("id") Long id) {
        UserEntity e = service.get(id);
        if (e == null) throw new NotFoundException();
        return e;
    }

    @PUT
    @Path("/{id}")
    public UserEntity update(@PathParam("id") Long id, UserEntity entity) {
        UserEntity updated = service.update(id, entity);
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
}
