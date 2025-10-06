package inboxia.entities;

import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.olingo.commons.api.edm.provider.CsdlEntityType;
import org.apache.olingo.commons.api.edm.provider.CsdlProperty;
import org.apache.olingo.commons.api.edm.provider.CsdlPropertyRef;
import org.apache.olingo.commons.api.edm.provider.CsdlSchema;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.agroal.api.AgroalDataSource;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserEntitySynchronizer {

    private static final Logger log = Logger.getLogger(UserEntitySynchronizer.class);

    @Inject
    UserEntityService userEntityService;

    @Inject
    AgroalDataSource dataSource;

    private final ObjectMapper mapper = new ObjectMapper();

    @Scheduled(every = "5s")
    void scheduledSync() {
        log.info("⏰ Scheduled sync for UserEntities");

        List<UserEntity> unsynced = userEntityService.list()
                .stream()
                .filter(u -> !u.isSynced())
                .toList();

        for (UserEntity ue : unsynced) {
            try {
                log.infof("🔎 Syncing definition for %s", ue.getName());
                List<CsdlSchema> schemas = parseJsonDefinition(ue.getDefinition());

                try (Connection conn = dataSource.getConnection();
                     Statement stmt = conn.createStatement()) {

                    for (CsdlSchema schema : schemas) {
                        for (CsdlEntityType et : schema.getEntityTypes()) {
                            String tableName = et.getName().toLowerCase();

                            // 1. Ensure table exists
                            StringBuilder ddl = new StringBuilder("CREATE TABLE IF NOT EXISTS ")
                                    .append(tableName).append(" (");
                            for (CsdlProperty prop : et.getProperties()) {
                                String colName = prop.getName().toLowerCase();
                                String sqlType = mapEdmTypeToSql(prop.getType());
                                ddl.append(colName).append(" ").append(sqlType).append(", ");
                            }
                            ddl.setLength(ddl.length() - 2);
                            ddl.append(");");

                            stmt.executeUpdate(ddl.toString());

                            // 2. Ensure missing columns are added
                            for (CsdlProperty prop : et.getProperties()) {
                                String colName = prop.getName().toLowerCase();
                                String sqlType = mapEdmTypeToSql(prop.getType());
                                String alter = String.format(
                                        "ALTER TABLE %s ADD COLUMN IF NOT EXISTS %s %s",
                                        tableName, colName, sqlType
                                );
                                stmt.executeUpdate(alter);
                            }
                        }
                    }
                }

                // ✅ mark as synced
                userEntityService.updateNoResync(ue.getId(), ue);


            } catch (Exception e) {
                log.errorf(e, "❌ Failed to sync UserEntity %s", ue.getName());
            }
        }
    }

    private List<CsdlSchema> parseJsonDefinition(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        List<CsdlSchema> schemas = new ArrayList<>();

        Iterator<String> fieldNames = root.fieldNames();
        while (fieldNames.hasNext()) {
            String ns = fieldNames.next();
            if (ns.equals("$Version")) continue;

            JsonNode model = root.get(ns);
            CsdlSchema schema = new CsdlSchema().setNamespace(ns);

            List<CsdlEntityType> entityTypes = new ArrayList<>();
            if (model.has("EntityTypes")) {
                Iterator<String> etNames = model.get("EntityTypes").fieldNames();
                while (etNames.hasNext()) {
                    String etName = etNames.next();
                    JsonNode etNode = model.get("EntityTypes").get(etName);

                    CsdlEntityType et = new CsdlEntityType().setName(etName);

                    // Keys
                    if (etNode.has("Key")) {
                        List<CsdlPropertyRef> keys = new ArrayList<>();
                        for (JsonNode keyNode : etNode.get("Key")) {
                            keys.add(new CsdlPropertyRef().setName(keyNode.asText()));
                        }
                        et.setKey(keys);
                    }

                    // Properties
                    if (etNode.has("Properties")) {
                        List<CsdlProperty> props = new ArrayList<>();
                        Iterator<String> propNames = etNode.get("Properties").fieldNames();
                        while (propNames.hasNext()) {
                            String propName = propNames.next();
                            JsonNode propNode = etNode.get("Properties").get(propName);

                            CsdlProperty cp = new CsdlProperty()
                                    .setName(propName)
                                    .setType(propNode.get("Type").asText())
                                    .setNullable(!propNode.has("Nullable") || propNode.get("Nullable").asBoolean());

                            props.add(cp);
                        }
                        et.setProperties(props);
                    }

                    entityTypes.add(et);
                }
            }
            schema.setEntityTypes(entityTypes);
            schemas.add(schema);
        }

        return schemas;
    }

    private String mapEdmTypeToSql(String edmType) {
        return switch (edmType) {
            case "Edm.String" -> "VARCHAR(255)";
            case "Edm.Int32" -> "INTEGER";
            case "Edm.Int64" -> "BIGINT";
            case "Edm.Boolean" -> "BOOLEAN";
            case "Edm.DateTimeOffset" -> "TIMESTAMP";
            case "Edm.Double" -> "DOUBLE PRECISION";
            default -> "TEXT";
        };
    }
}
