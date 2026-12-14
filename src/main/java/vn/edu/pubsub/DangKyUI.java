package vn.edu.pubsub;

import com.rabbitmq.client.Connection;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class DangKyUI extends JFrame {
    private static final String EXCHANGE = Broker.EXCHANGE + ".ui";
    private static final String[] ROLES = {"email", "hocphi", "tkb"};
    private static final String[] LABELS = {"Email", "Học phí", "Thời khóa biểu"};
    private static final Subscriber.Handler[] HANDLERS = {
        EmailService::handle, HocPhiService::handle, ThoiKhoaBieuService::handle
    };

    private final JTextField student = new JTextField(14);
    private final JTextField course = new JTextField(14);
    private final JSpinner credits = new JSpinner(new SpinnerNumberModel(3, 1, Integer.MAX_VALUE, 1));
    private final JButton submit = new JButton("Đăng ký");
    private final JButton replay = new JButton("Gửi lại");
    private final JButton retry = new JButton("Kết nối lại");
    private final JLabel status = new JLabel();
    private final JLabel current = new JLabel("Chưa có đăng ký");
    private final JTextField eventId = new JTextField();
    private final JTextArea[] results = new JTextArea[3];
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Timer timeout = new Timer(10000, e -> offline("Chưa nhận đủ kết quả. Hãy kết nối lại rồi gửi lại tin."));
    private Connection connection;
    private RegistrationEvent last;
    private boolean sending;
    private boolean confirmed;
    private int received;
    private int session;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { /* Dùng giao diện mặc định của Java. */ }
            new DangKyUI().setVisible(true);
        });
    }

    DangKyUI() {
        super("Đăng ký môn học");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        var page = new JPanel(new BorderLayout(0, 16));
        page.setBorder(new EmptyBorder(20, 24, 18, 24));
        setContentPane(page);

        var top = new JPanel(new BorderLayout(0, 14));
        var title = new JLabel("Đăng ký môn học");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        top.add(title, BorderLayout.NORTH);
        var fields = new JPanel(new GridLayout(1, 3, 16, 0));
        fields.add(field("Mã sinh viên (2402xxxx)", student));
        fields.add(field("Mã môn", course));
        fields.add(field("Số tín chỉ", credits));
        top.add(fields, BorderLayout.CENTER);
        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.add(submit);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(replay);
        actions.add(Box.createHorizontalStrut(16));
        actions.add(new JLabel(HocPhiService.unitPrice()));
        top.add(actions, BorderLayout.SOUTH);
        page.add(top, BorderLayout.NORTH);

        var middle = new JPanel(new BorderLayout(0, 10));
        var summary = new JPanel(new BorderLayout(0, 5));
        summary.add(new JSeparator(), BorderLayout.NORTH);
        current.setFont(current.getFont().deriveFont(Font.BOLD, 15f));
        summary.add(current, BorderLayout.CENTER);
        eventId.setEditable(false);
        eventId.setBorder(null);
        eventId.setOpaque(false);
        eventId.setForeground(new Color(70, 80, 90));
        summary.add(eventId, BorderLayout.SOUTH);
        middle.add(summary, BorderLayout.NORTH);
        var rows = new JPanel(new GridLayout(3, 1, 0, 6));
        for (int i = 0; i < results.length; i++) {
            var row = new JPanel(new BorderLayout(12, 0));
            var label = new JLabel(LABELS[i]);
            label.setPreferredSize(new Dimension(128, 30));
            label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
            row.add(label, BorderLayout.WEST);
            var text = new JTextArea("—", 2, 32);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setEditable(false);
            text.setFont(student.getFont().deriveFont(14f));
            text.setMargin(new Insets(9, 10, 9, 10));
            results[i] = text;
            row.add(new JScrollPane(text), BorderLayout.CENTER);
            rows.add(row);
        }
        middle.add(rows, BorderLayout.CENTER);
        page.add(middle, BorderLayout.CENTER);
        var bottom = new JPanel(new BorderLayout(8, 0));
        bottom.add(status, BorderLayout.CENTER);
        bottom.add(retry, BorderLayout.EAST);
        page.add(bottom, BorderLayout.SOUTH);
        submit.addActionListener(e -> send(false));
        replay.addActionListener(e -> send(true));
        replay.setToolTipText("Gửi lại đúng thông báo gần nhất, giữ nguyên mã tin");
        retry.addActionListener(e -> connect());
        getRootPane().setDefaultButton(submit);
        timeout.setRepeats(false);
        pack();
        setMinimumSize(new Dimension(Math.max(660, getWidth()), Math.max(480, getHeight())));
        setSize(Math.max(740, getWidth()), Math.max(510, getHeight()));
        setLocationRelativeTo(null);
        connect();
    }

    private JPanel field(String name, JComponent input) {
        var panel = new JPanel(new BorderLayout(0, 5));
        var label = new JLabel(name);
        label.setLabelFor(input);
        panel.add(label, BorderLayout.NORTH);
        input.setFont(student.getFont().deriveFont(15f));
        input.setPreferredSize(new Dimension(140, 32));
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private void connect() {
        int token = ++session;
        retry.setVisible(false);
        submit.setEnabled(false);
        replay.setEnabled(false);
        status.setText("Đang kết nối RabbitMQ…");
        worker.execute(() -> {
            try {
                Connection broker = Broker.connect();
                connection = broker;
                broker.addShutdownListener(cause -> disconnected(token));
                for (int i = 0; i < ROLES.length; i++) listen(broker, i, token);
                SwingUtilities.invokeLater(() -> {
                    if (token != session) return;
                    status.setText("Đã kết nối RabbitMQ. Ba chương trình nhận đã sẵn sàng.");
                    submit.setEnabled(true);
                    replay.setEnabled(last != null);
                    student.requestFocusInWindow();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (token == session) offline("Không kết nối được. Kiểm tra RabbitMQ và đóng cửa sổ đăng ký khác.");
                });
            }
        });
    }

    private void listen(Connection broker, int index, int token) throws Exception {
        var ch = broker.createChannel();
        String queue = Broker.queue(ch, EXCHANGE, ROLES[index]);
        ch.basicQos(1);
        ch.addShutdownListener(cause -> disconnected(token));
        // Mỗi queue chỉ có một cửa sổ nhận, tránh chia tin giữa hai phiên mở cùng lúc.
        ch.basicConsume(queue, false, "", false, true, null, (tag, delivery) -> {
            long id = delivery.getEnvelope().getDeliveryTag();
            RegistrationEvent event;
            try {
                event = RegistrationEvent.fromJson(new String(delivery.getBody(), StandardCharsets.UTF_8));
            } catch (RuntimeException invalid) {
                ch.basicReject(id, false);
                return;
            }
            try (var store = new SubscriberStore(Path.of("data", "ui", ROLES[index] + ".sqlite3"))) {
                String result = HANDLERS[index].handle(store, event, store.save(event));
                ch.basicAck(id, false);
                SwingUtilities.invokeLater(() -> {
                    if (session != token || !sending || !event.equals(last)) return;
                    results[index].setText(result);
                    results[index].setCaretPosition(0);
                    received |= 1 << index;
                    updateStatus();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (token == session) offline("Lỗi xử lý tại " + LABELS[index] + ". Kiểm tra dữ liệu rồi kết nối lại.");
                });
            }
        }, tag -> disconnected(token));
    }

    private void disconnected(int token) {
        SwingUtilities.invokeLater(() -> {
            if (token == session) offline("Mất kết nối RabbitMQ. Kiểm tra broker rồi kết nối lại.");
        });
    }

    private void offline(String message) {
        session++;
        sending = false;
        timeout.stop();
        submit.setEnabled(false);
        replay.setEnabled(false);
        retry.setVisible(true);
        status.setText(message);
        worker.execute(() -> {
            if (connection != null) connection.abort();
            connection = null;
        });
    }

    private void send(boolean resend) {
        if (sending) return;
        if (!resend) {
            String sv = student.getText().strip();
            String mon = course.getText().strip();
            if (sv.isEmpty() || mon.isEmpty()) {
                status.setText("Nhập đủ mã sinh viên và mã môn.");
                (sv.isEmpty() ? student : course).requestFocusInWindow();
                return;
            }
            if (!RegistrationEvent.validStudent(sv)) {
                status.setText(RegistrationEvent.STUDENT_HINT);
                student.requestFocusInWindow();
                student.selectAll();
                return;
            }
            try {
                credits.commitEdit();
                last = new RegistrationEvent(UUID.randomUUID().toString(), sv, mon, (Integer) credits.getValue());
            } catch (ParseException | IllegalArgumentException ex) {
                status.setText("Số tín chỉ phải là số nguyên dương.");
                return;
            }
        }
        RegistrationEvent event = last;
        int token = session;
        sending = true;
        confirmed = false;
        received = 0;
        submit.setEnabled(false);
        replay.setEnabled(false);
        current.setText((resend ? "Gửi lại · " : "") + event.student_id() + "  /  " + event.course_id()
                + "  /  " + event.credits() + " tín chỉ");
        eventId.setText("Mã tin: " + event.event_id());
        for (var result : results) result.setText("Đang chờ…");
        status.setText("Đang gửi đăng ký…");
        timeout.restart();
        worker.execute(() -> {
            try {
                DangKy.send(connection, EXCHANGE, event);
                SwingUtilities.invokeLater(() -> {
                    if (token != session) return;
                    confirmed = true;
                    updateStatus();
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (token == session) offline("Chưa xác nhận được lần gửi. Kết nối lại rồi bấm Gửi lại.");
                });
            }
        });
    }

    private void updateStatus() {
        if (received == 7 && confirmed) {
            timeout.stop();
            sending = false;
            submit.setEnabled(true);
            replay.setEnabled(true);
            status.setText("Đã nhận đủ 3 kết quả.");
        } else {
            status.setText("Đã nhận " + Integer.bitCount(received) + "/3 kết quả…");
        }
    }
}
