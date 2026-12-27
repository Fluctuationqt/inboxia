package inboxia.processor;

import inboxia.consumer.Consumer;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "processors")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Processor extends PanacheEntity {

    @Column(nullable = false)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "consumer_id", nullable = false)
    private Consumer consumes;

    @Column(columnDefinition = "TEXT")
    private String definition;

    public static List<Processor> findByConsumer(Long consumerId) {
        return find("consumes.id", consumerId).list();
    }
}
