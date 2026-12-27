package inboxia.outbox;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent extends PanacheEntity {

    @Column(name = "processor_id", nullable = false)
    private Long processor;

    @Column(nullable = false, length = 512)
    private String address;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OutboxEventType type;

    @Column(nullable = false)
    private boolean processed;

    @Column(columnDefinition = "TEXT")
    private String failure;

    // ✅ Panache static helpers
    public static List<OutboxEvent> listPaged(int page, int size) {
        return findAll().page(page, size).list();
    }

    public static long countAll() {
        return count();
    }

    public static List<OutboxEvent> findUnprocessedOfType(OutboxEventType type) {
        return find("processed = false and type = ?1 order by id asc", type)
                .page(0, 50)
                .list();
    }
}
