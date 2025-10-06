package inboxia.processor.apis.javascript;

import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.proxy.ProxyObject;

import inboxia.processor.apis.DatabaseService;
import io.quarkus.arc.Arc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class JavascriptDatabaseFacade {

    @HostAccess.Export
    public List<ProxyObject> query(String sql) throws Exception {
        List<Map<String, Object>> rows = Arc.container().instance(DatabaseService.class).get().query(sql);

        List<ProxyObject> jsRows = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            jsRows.add(ProxyObject.fromMap(row));
        }
        return jsRows;
    }


    @HostAccess.Export
    public int execute(String sql) throws Exception {
        return Arc.container().instance(DatabaseService.class).get().execute(sql);
    }
}
