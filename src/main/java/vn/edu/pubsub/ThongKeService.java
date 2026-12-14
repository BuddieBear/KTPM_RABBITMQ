package vn.edu.pubsub;

public final class ThongKeService {
    public static void main(String[] args) throws Exception {
        Subscriber.run("thongke", args, (store, event, isNew) -> {
            String count = store.query("SELECT COUNT(DISTINCT student) FROM registrations WHERE course=?", event.course_id());
            return "Sĩ số " + event.course_id() + " = " + count;
        });
    }
}
