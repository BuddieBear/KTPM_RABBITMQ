package vn.edu.pubsub;

import java.util.Locale;

public final class HocPhiService {
    private static final long DON_GIA = 1_000_000L;
    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    static String unitPrice() {
        return String.format(VI, "%,d đ / tín chỉ", DON_GIA);
    }

    public static void main(String[] args) throws Exception {
        Subscriber.run("hocphi", args, HocPhiService::handle);
    }

    static String handle(SubscriberStore store, RegistrationEvent event, boolean isNew) throws java.sql.SQLException {
        String credits = store.query("SELECT SUM(credits) FROM registrations WHERE student=?", event.student_id());
        long total = Long.parseLong(credits) * DON_GIA;
        String change = isNew ? String.format(VI, "+%,d đ", event.credits() * DON_GIA) : "Bỏ qua tin trùng";
        return String.format(VI, "%s | %s | %s | Tổng %,d đ", event.student_id(), event.course_id(), change, total);

    }
}
