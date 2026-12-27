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

    public UserEntityDataRepository.PaginatedResult getTableData(String tableName, int page, int size) {
        return repository.getTableData(tableName, page, size);
    }
}
