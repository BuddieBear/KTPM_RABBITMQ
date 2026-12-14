package vn.edu.pubsub;

public final class ThoiKhoaBieuService {
    public static void main(String[] args) throws Exception {
        Subscriber.run("tkb", args, ThoiKhoaBieuService::handle);
    }

    static String handle(SubscriberStore store, RegistrationEvent event, boolean isNew) throws java.sql.SQLException {
        String courses = store.query("""
                SELECT group_concat(course, ', ') FROM
                (SELECT DISTINCT course FROM registrations WHERE student=? ORDER BY course)
                """, event.student_id());
        return event.student_id() + " | Danh sách môn: " + courses;

    }
}
