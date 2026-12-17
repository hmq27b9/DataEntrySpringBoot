// routes/DataEntryMongoRoutes.java
package routes;

import controllers.DataEntryMongoController;
import controllers.DataEntryMongoController.EntryDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class DataEntryMongoRoutes {
    private static final String API = "/api/data-entry-mongo";
    private final DataEntryMongoController ctrl;

    public DataEntryMongoRoutes(DataEntryMongoController ctrl) {
        this.ctrl = ctrl;
    }

    @GetMapping("/data-entry-mongo")
    ResponseEntity<Object> page() { return Views.read("dataEntryMongoPages/dataEntryMongo.html"); }

    @GetMapping(API)
    ResponseEntity<Object> list() { return ctrl.list(); }

    @PostMapping(API)
    ResponseEntity<Object> create(@RequestBody EntryDto dto) { return ctrl.create(dto); }

    @PutMapping(API + "/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody EntryDto dto) {
        return ctrl.update(id, dto);
    }

    @DeleteMapping(API + "/{id}")
    ResponseEntity<Object> remove(@PathVariable("id") String id) { return ctrl.remove(id); }
}
