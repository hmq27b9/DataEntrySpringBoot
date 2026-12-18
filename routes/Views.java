// routes/Views.java
package routes;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class Views {
    static ResponseEntity<Object> read(String rel) {
        var file = new FileSystemResource("viewsWebVanilla/" + rel);
        return file.exists()
                ? ResponseEntity.ok().contentType(MediaType.parseMediaType("text/html;charset=UTF-8")).body(file)
                : ResponseEntity.status(404).body("view not found");
    }
}
