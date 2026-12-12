package fi.vamk.companybrain.repo;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

import com.zaxxer.hikari.HikariDataSource;

@Configuration
@Profile("mariadb")
public class MariaDbConfig {

    @Bean
    DataSource dataSource(
            @Value("${DB_HOST:10.0.3.127}") String host,
            @Value("${DB_PORT:3306}") int port,
            @Value("${DB_NAME:school_project}") String database,
            @Value("${DB_USER:backend_user}") String user,
            @Value("${DB_PASSWORD:}") String password
    ) {
        if (password.isBlank()) {
            throw new IllegalStateException("DB_PASSWORD is required for the mariadb profile");
        }
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl("jdbc:mariadb://" + host + ":" + port + "/" + database);
        dataSource.setUsername(user);
        dataSource.setPassword(password);
        return dataSource;
    }

    @Bean
    CompanyRepository companyRepository(DataSource dataSource) {
        return new MariaDbCompanyRepository(new JdbcTemplate(dataSource));
    }
}
