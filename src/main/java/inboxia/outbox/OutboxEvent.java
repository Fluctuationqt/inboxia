package inboxia.outbox;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference to Processor or Source ID (depending on your flow)
    @Column(name = "processor_id", nullable = false)
    private Long processor;

    @Column(nullable = false, length = 512)
    private String address;

    @Column(columnDefinition = "text", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private OutboxEventType type;

    @Column(nullable = false)
    private boolean processed;

    @Column(columnDefinition = "text")
    private String failure;
}

