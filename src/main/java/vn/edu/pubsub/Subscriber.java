package vn.edu.pubsub;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

final class Subscriber {
    @FunctionalInterface
    interface Handler {
        String handle(SubscriberStore store, RegistrationEvent event, boolean isNew) throws SQLException;
    }

    static void run(String role, String[] args, Handler handler) throws Exception {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("shared")))
            throw new IllegalArgumentException("Chỉ hỗ trợ tùy chọn shared");
        System.setOut(new java.io.PrintStream(System.out, true, StandardCharsets.UTF_8));
        boolean shared = args.length == 1;
        String suffix = shared ? "shared" : role;
        Path database = Path.of("data", shared ? "shared" : "normal", role + ".sqlite3");
        var finished = new CountDownLatch(1);
        var failure = new AtomicReference<Exception>();
        try (var store = new SubscriberStore(database);
             var connection = Broker.connect(); var channel = connection.createChannel()) {
            String queue = Broker.queue(channel, suffix);
            channel.basicQos(1);
            channel.addShutdownListener(cause -> finished.countDown());
            channel.basicConsume(queue, false, (tag, delivery) -> {
                long id = delivery.getEnvelope().getDeliveryTag();
                RegistrationEvent event;
                try {
                    event = RegistrationEvent.fromJson(new String(delivery.getBody(), StandardCharsets.UTF_8));
                } catch (RuntimeException invalid) {
                    System.err.println("JSON không hợp lệ: " + invalid.getMessage());
                    channel.basicReject(id, false);
                    return;
                }
                try {
                    boolean isNew = store.save(event);
                    String result = handler.handle(store, event, isNew);
                    System.out.printf("%s%n  Mã tin: %s%n", result, event.event_id());
                    channel.basicAck(id, false);
                } catch (Exception ex) {
                    // Đóng channel để RabbitMQ giao lại thông báo chưa ack.
                    failure.set(ex);
                    finished.countDown();
                }
            }, tag -> finished.countDown());
            String name = switch (role) {
                case "hocphi" -> "Học phí";
                case "tkb" -> "Thời khóa biểu";
                case "thongke" -> "Thống kê";
                default -> "Email";
            };
            System.out.printf("%s | Đang nghe %s%n", name, queue);
            finished.await();
            if (failure.get() != null) throw failure.get();
        }
    }
}
