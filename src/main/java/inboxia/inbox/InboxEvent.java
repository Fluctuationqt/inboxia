package inboxia.inbox;

import java.util.List;
import org.graalvm.polyglot.HostAccess;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InboxEvent extends PanacheEntity {

    @Column(name = "consumer_id", nullable = false)
    private Long consumer;

    @Column(nullable = false, length = 512)
    private String address;

    @Column(columnDefinition = "text", nullable = false)
    private String payload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<Long> linkedEntities;

    @Column(nullable = false)
    private boolean processed;

    @Column(columnDefinition = "text")
    private String failure;

    public static List<InboxEvent> failedOrUnprocessed() {
        return list("failure IS NOT NULL OR processed = false");
    }
}
