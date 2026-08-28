package kg.wedding.guests.repo;

import kg.wedding.guests.dto.GuestResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class GuestRepository {

    private static final String INSERT_SQL = """
            insert into guests (name, wishes, attendance)
            values (?, ?, ?)
            """;

    /** Ровно тот запрос, который просил фронт. */
    private static final String SELECT_ATTENDING_SQL = """
            select * from guests where attendance = true and rdt is null order by id
            """;

    private static final RowMapper<GuestResponse> MAPPER = (rs, rowNum) -> new GuestResponse(
            rs.getLong("id"),
            rs.getObject("cdt", OffsetDateTime.class),
            rs.getObject("rdt", OffsetDateTime.class),
            rs.getString("name"),
            rs.getString("wishes"),
            rs.getBoolean("attendance"),
            rs.getString("table_name"),
            rs.getObject("table_number") == null ? null : rs.getInt("table_number")
    );

    private final JdbcTemplate jdbc;

    public GuestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Сохраняет гостя и возвращает сгенерированный id.
     */
    public long insert(String name, String wishes, boolean attendance) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_SQL, new String[]{"id"});
            ps.setString(1, name);
            if (wishes == null) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, wishes);
            }
            ps.setBoolean(3, attendance);
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return key == null ? -1L : key.longValue();
    }

    /**
     * Гости, которые придут и не удалены логически.
     */
    public List<GuestResponse> findAttending() {
        return jdbc.query(SELECT_ATTENDING_SQL, MAPPER);
    }
}
