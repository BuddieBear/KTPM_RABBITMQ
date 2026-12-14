package vn.edu.pubsub;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import java.io.IOException;

final class Broker {
    static final String EXCHANGE = System.getenv().getOrDefault("EXCHANGE", "dangky.java");

    static Connection connect() throws Exception {
        var factory = new ConnectionFactory();
        factory.setUri(System.getenv().getOrDefault("AMQP_URL", "amqp://guest:guest@127.0.0.1:5673/%2F"));
        factory.setAutomaticRecoveryEnabled(false);
        return factory.newConnection();
    }

    static String queue(Channel channel, String suffix) throws IOException {
        return queue(channel, EXCHANGE, suffix);
    }

    static String queue(Channel channel, String exchange, String suffix) throws IOException {
        channel.exchangeDeclare(exchange, "fanout", true);
        String name = exchange + "." + suffix;
        channel.queueDeclare(name, true, false, false, null);
        channel.queueBind(name, exchange, "");
        return name;
    }
}
