package vn.edu.pubsub;

public final class EmailService {
    public static void main(String[] args) throws Exception {
        Subscriber.run("email", args, EmailService::handle);
    }

    static String handle(SubscriberStore store, RegistrationEvent event, boolean isNew) throws java.sql.SQLException {
        return isNew
                ? "Đã gửi email cho " + event.student_id() + " về môn " + event.course_id()
                : "Bỏ qua tin trùng của " + event.student_id() + " | " + event.course_id();
    }
}
