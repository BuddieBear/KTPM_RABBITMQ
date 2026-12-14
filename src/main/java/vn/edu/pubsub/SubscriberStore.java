package vn.edu.pubsub;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Mỗi subscriber lưu riêng các đăng ký đã nhận. */
final class SubscriberStore implements AutoCloseable {
    private final Connection db;

    SubscriberStore(Path file) throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
        db = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (var statement = db.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS registrations (
                    event_id TEXT PRIMARY KEY, student TEXT NOT NULL,
                    course TEXT NOT NULL, credits INTEGER NOT NULL
                )
                """);
        }
    }

    // Một lần ghi vừa lưu dữ liệu vừa chống trùng. SQLite tự commit trước khi trả về.
    boolean save(RegistrationEvent event) throws SQLException {
        try (var insert = db.prepareStatement("""
                INSERT INTO registrations VALUES (?, ?, ?, ?)
                ON CONFLICT(event_id) DO NOTHING
                """)) {
            insert.setString(1, event.event_id());
            insert.setString(2, event.student_id());
            insert.setString(3, event.course_id());
            insert.setInt(4, event.credits());
            return insert.executeUpdate() == 1;
        }
    }

    String query(String sql, String key) throws SQLException {
        try (var statement = db.prepareStatement(sql)) {
            statement.setString(1, key);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("Không có kết quả");
                return rows.getString(1);
            }
        }
    }

    @Override public void close() throws SQLException { db.close(); }
}
