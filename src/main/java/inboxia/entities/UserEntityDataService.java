package inboxia.entities;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class UserEntityDataService {

    @Inject
    UserEntityDataRepository repository;

    public List<String> listTables() {
        return repository.listTables();
    }

    public List<Map<String, Object>> getTableData(String tableName) {
        return repository.getTableData(tableName);
    }
}
