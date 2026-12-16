// config/MongoConfig.java
package config;

import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class MongoConfig {
    private static String uri(Environment env) {
        String uri = env.getProperty("MONGODB_URI", env.getProperty("MONGO_URI"));
        if (uri == null) throw new IllegalStateException("MONGODB_URI missing from .env");
        return uri;
    }

    @Bean
    MongoClient mongoClient(Environment env) {
        return MongoClients.create(uri(env));
    }

    @Bean
    MongoDatabase mongoDatabase(MongoClient client, Environment env) {
        String name = new ConnectionString(uri(env)).getDatabase();
        if (name == null) name = env.getProperty("MONGODB_DB", "dataentry_mongo");
        return client.getDatabase(name);
    }
}
