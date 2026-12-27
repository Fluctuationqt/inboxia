package inboxia.processor;

import java.util.List;

import inboxia.common.PaginatedResponse;
import inboxia.consumer.Consumer;
import inboxia.consumer.ConsumerService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/processors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProcessorResource {

    @Inject
    ProcessorService service;

    @Inject
    ConsumerService consumerService;

    @POST
    public Processor save(ProcessorRequest request) {
        if (request.consumes == null) {
            throw new BadRequestException("Field 'consumes' (consumer ID) is required");
        }

        Consumer consumer = consumerService.get(request.consumes);
        if (consumer == null) {
            throw new NotFoundException("Consumer with ID " + request.consumes + " not found");
        }

        Processor processor = Processor.builder()
                .name(request.name)
                .consumes(consumer)
                .definition(request.definition)
                .build();

        return service.save(processor);
    }

    @GET
    public Response listPaged(
            @QueryParam("page") @DefaultValue("1") int page,
            @QueryParam("size") @DefaultValue("10") int size) {

        List<Processor> processors = service.listPaged(page - 1, size);
        long total = service.countAll();

        return Response.ok(new PaginatedResponse<>(processors, total, page, size)).build();
    }

    @GET
    @Path("/{id}")
    public Processor getById(@PathParam("id") Long id) {
        Processor processor = service.getById(id);
        if (processor == null) throw new NotFoundException();
        return processor;
    }

    @PUT
    @Path("/{id}")
    public Processor update(@PathParam("id") Long id, ProcessorRequest request) {
        Consumer consumer = consumerService.get(request.consumes);
        if (consumer == null) {
            throw new NotFoundException("Consumer with ID " + request.consumes + " not found");
        }

        Processor updated = Processor.builder()
                .name(request.name)
                .consumes(consumer)
                .definition(request.definition)
                .build();

        Processor result = service.update(id, updated);
        if (result == null) throw new NotFoundException();
        return result;
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        return service.delete(id)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
