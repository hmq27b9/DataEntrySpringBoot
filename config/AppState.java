// config/AppState.java
package config;

import com.mongodb.client.MongoDatabase;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public record AppState(JdbcClient pg, MongoDatabase mongo) {}
