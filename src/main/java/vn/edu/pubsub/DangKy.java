package vn.edu.pubsub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.rabbitmq.client.AMQP;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public final class DangKy {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private DangKy() {}
    private static void publish(RegistrationEvent event, boolean resend) throws Exception {
        try (var connection = Broker.connect()) {
            send(connection, Broker.EXCHANGE, event);
            System.out.printf("%s đăng ký của %s | %s | %d tín chỉ%n  Mã tin: %s%n",
                    resend ? "Đã gửi lại" : "Đã gửi", event.student_id(), event.course_id(), event.credits(), event.event_id());
        }
    }

    static void send(com.rabbitmq.client.Connection connection, String exchange, RegistrationEvent event) throws Exception {
        try (var channel = connection.createChannel()) {
            channel.exchangeDeclare(exchange, "fanout", true);
            AtomicReference<String> returned = new AtomicReference<>();
            channel.addReturnListener(r -> returned.set(r.getReplyText()));
            channel.confirmSelect();
            var properties = new AMQP.BasicProperties.Builder().contentType("application/json")
                    .contentEncoding("UTF-8").deliveryMode(2).messageId(event.event_id()).build();
            channel.basicPublish(exchange, "", true, properties,
                    JSON.toJson(event).getBytes(StandardCharsets.UTF_8));
            channel.waitForConfirmsOrDie(5000);
            if (returned.get() != null) throw new IllegalStateException("Chưa có hàng đợi nhận tin. Hãy chạy các chương trình nhận trước.");
        }
    }
    public static void main(String[] args) throws Exception {
        System.setOut(new java.io.PrintStream(System.out, true, StandardCharsets.UTF_8));
        if ((args.length == 4 || args.length == 5) && args[0].equals("new")) {
            var event = new RegistrationEvent(UUID.randomUUID().toString(), args[1], args[2], Integer.parseInt(args[3]));
            Path file = Path.of(args.length == 5 ? args[4] : "data/last-event.json").toAbsolutePath();
            Files.createDirectories(file.getParent());
            // Save before publishing, so a timeout can be retried with the SAME event_id.
            Files.writeString(file, JSON.toJson(event), StandardCharsets.UTF_8);
            publish(event, false);
        } else if ((args.length == 1 || args.length == 2) && args[0].equals("resend")) {
            Path file = Path.of(args.length == 2 ? args[1] : "data/last-event.json");
            publish(RegistrationEvent.fromJson(Files.readString(file, StandardCharsets.UTF_8)), true);
        } else {
            throw new IllegalArgumentException("Usage: new STUDENT COURSE CREDITS [FILE] | resend [FILE]");
        }
    }
}
