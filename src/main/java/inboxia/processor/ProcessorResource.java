package inboxia.processor;

import java.util.List;

import inboxia.consumer.Consumer;
import inboxia.consumer.ConsumerService;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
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
    public List<Processor> list() {
        return service.list();
    }

    @GET
    @Path("/{id}")
    public Processor getById(@PathParam("id") Long id) {
        Processor processor = service.getById(id);
        if (processor == null) {
            throw new NotFoundException();
        }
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
                .id(id)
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
        return service.delete(id) ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
