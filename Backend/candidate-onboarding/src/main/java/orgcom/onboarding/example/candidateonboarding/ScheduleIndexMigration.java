package orgcom.onboarding.example.candidateonboarding;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ScheduleIndexMigration implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    public ScheduleIndexMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public void run(String... args) {
        List<String> indexes = jdbc.queryForList("""
                SELECT index_name FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'training_schedule'
                  AND non_unique = 0 AND index_name <> 'PRIMARY'
                GROUP BY index_name
                HAVING COUNT(*) = 1 AND MAX(column_name) = 'day_number'
                """, String.class);
        for (String index : indexes) {
            String safeIndex = index.replace("`", "``");
            jdbc.execute("ALTER TABLE training_schedule DROP INDEX `" + safeIndex + "`");
        }
    }
}
