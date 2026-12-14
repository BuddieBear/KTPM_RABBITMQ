package vn.edu.pubsub;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Immutable event. Replays must preserve event_id. */
public record RegistrationEvent(String event_id, String student_id, String course_id, int credits) {
    static final String STUDENT_HINT = "Mã sinh viên gồm 8 chữ số, bắt đầu bằng 2402. Ví dụ 24020001.";

    static boolean validStudent(String id) {
        return id != null && id.matches("2402[0-9]{4}");
    }

    public RegistrationEvent {
        if (!validStudent(student_id)) throw new IllegalArgumentException(STUDENT_HINT);
        if (event_id == null || event_id.isBlank() || student_id == null || student_id.isBlank()
                || course_id == null || course_id.isBlank() || credits <= 0) {
            throw new IllegalArgumentException("event_id, student_id, course_id must be nonempty; credits > 0");
        }
    }

    public static RegistrationEvent fromJson(String json) {
        var root = JsonParser.parseString(json);
        if (!root.isJsonObject()) throw new IllegalArgumentException("Event must be a JSON object");
        JsonObject o = root.getAsJsonObject();
        String[] keys = {"event_id", "student_id", "course_id"};
        for (String key : keys) {
            var value = o.get(key);
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                throw new IllegalArgumentException("Invalid " + key);
        }
        var credits = o.get("credits");
        if (credits == null || !credits.isJsonPrimitive() || !credits.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("credits must be an integer");
        int count = credits.getAsBigDecimal().intValueExact();
        return new RegistrationEvent(o.get("event_id").getAsString(), o.get("student_id").getAsString(),
                o.get("course_id").getAsString(), count);
    }
}
