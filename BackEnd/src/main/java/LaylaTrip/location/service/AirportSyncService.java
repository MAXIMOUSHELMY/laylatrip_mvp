package LaylaTrip.location.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;

@Service
public class AirportSyncService {

    private final JdbcTemplate jdbcTemplate;

    public AirportSyncService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record AirportData(
            String code,
            String name,
            String city,
            String country
    ) {
    }

    @Transactional
    public void sync(Collection<AirportData> airports) {

        for (AirportData airport : airports) {

            Long cityId = jdbcTemplate.queryForObject(
                    """
                    INSERT INTO cities (name, country_code)
                    VALUES (?, ?)
                    ON CONFLICT (name, country_code)
                    DO UPDATE SET name = EXCLUDED.name
                    RETURNING id
                    """,
                    Long.class,
                    airport.city(),
                    airport.country()
            );

            jdbcTemplate.update(
                    """
                    INSERT INTO airports
                    (iata_code, name, city_id)
                    VALUES (?, ?, ?)
                    ON CONFLICT (iata_code)
                    DO NOTHING
                    """,
                    airport.code(),
                    airport.name(),
                    cityId
            );
        }
    }
}