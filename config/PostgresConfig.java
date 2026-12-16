// config/PostgresConfig.java
package config;

import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class PostgresConfig {
    @Bean
    DataSource dataSource(Environment env) {
        String value = env.getProperty("POSTGRES_URI", env.getProperty("PostgresConnection"));
        if (value == null) throw new IllegalStateException("POSTGRES_URI missing from .env");

        // JDBC can't read postgres://user:pass@host/db, so split it up.
        URI uri = URI.create(value);
        var ds = new HikariDataSource();
        int port = uri.getPort() == -1 ? 5432 : uri.getPort();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        ds.setJdbcUrl("jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getRawPath() + query);
        if (uri.getRawUserInfo() != null) {
            String[] user = uri.getRawUserInfo().split(":", 2);
            ds.setUsername(decode(user[0]));
            if (user.length == 2) ds.setPassword(decode(user[1]));
        }
        ds.setMaximumPoolSize(5);
        return ds;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
