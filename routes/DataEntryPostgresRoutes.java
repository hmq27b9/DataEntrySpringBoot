// routes/DataEntryPostgresRoutes.java
package routes;

import controllers.DataEntryPostgresController;
import controllers.DataEntryPostgresController.EntryDto;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class DataEntryPostgresRoutes {
    private static final String API = "/api/data-entry-postgres";
    private final DataEntryPostgresController ctrl;

    public DataEntryPostgresRoutes(DataEntryPostgresController ctrl) {
        this.ctrl = ctrl;
    }

    @GetMapping("/data-entry-postgres")
    ResponseEntity<Object> page() { return Views.read("dataEntryPostgresPages/dataEntryPostgres.html"); }

    @GetMapping(API)
    ResponseEntity<Object> list() { return ctrl.list(); }

    @PostMapping(API)
    ResponseEntity<Object> create(@RequestBody EntryDto dto) { return ctrl.create(dto); }

    @PutMapping(API + "/{id}")
    ResponseEntity<Object> update(@PathVariable("id") UUID id, @RequestBody EntryDto dto) {
        return ctrl.update(id, dto);
    }

    @DeleteMapping(API + "/{id}")
    ResponseEntity<Object> remove(@PathVariable("id") UUID id) { return ctrl.remove(id); }
}
