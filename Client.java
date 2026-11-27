import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

public class Client {
    // LANotify blue-and-white theme, matching the Administrator Dashboard.
    static final Color BLUE = new Color(55, 132, 222);
    static final Color BLUE_DARK = new Color(35, 76, 119);
    static final Color BLUE_PALE = new Color(231, 242, 255);
    static final Color BACKGROUND = new Color(245, 248, 252);
    static final Color TEXT = new Color(43, 57, 73);
    static final Color MUTED = new Color(125, 139, 154);
    static final Color GREEN = new Color(42, 166, 112);
    static final Color RED = new Color(218, 82, 82);
    static final Color ORANGE = new Color(222, 155, 57);
    static final Color WHITE = Color.WHITE;

    static JTextField studentNameField, serverAddressField;
    static JLabel connectionStatus, latestPriority, latestMessage, latestTime;
    static JLabel studentNameDisplay, receivedCountValue;
    static DefaultTableModel historyModel;
    static JButton connectButton;
    static JComboBox<String> priorityFilter;
    static Socket socket;
    static volatile boolean connected = false;
    static JFrame frame;
    static CardLayout pageLayout;
    static JPanel pagePanel;
    static JButton[] navButtons;
    static int receivedCount = 0;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Client::createClientWindow);
    }

    public static void createClientWindow() {
        frame = new JFrame("LANotify | Student");
        java.net.URL iconUrl = Client.class.getResource("/assets/LANotify_Icon.png");
        if (iconUrl != null) {
            frame.setIconImage(new ImageIcon(iconUrl).getImage());
        }
        frame.setSize(1180, 780);
        frame.setMinimumSize(new Dimension(1000, 680));
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.getContentPane().setBackground(BACKGROUND);

        historyModel = new DefaultTableModel(
            new String[]{"RECEIVED AT", "PRIORITY", "NOTIFICATION"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        JPanel sidebar = buildSidebar();
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(BACKGROUND);
        mainArea.add(buildTopBar(), BorderLayout.NORTH);

        pageLayout = new CardLayout();
        pagePanel = new JPanel(pageLayout);
        pagePanel.setBackground(BACKGROUND);
        pagePanel.setBorder(BorderFactory.createEmptyBorder(24, 28, 26, 28));
        pagePanel.add(buildOverviewPage(), "overview");
        pagePanel.add(buildLatestPage(), "latest");
        pagePanel.add(buildHistoryPage(), "history");
        mainArea.add(pagePanel, BorderLayout.CENTER);

        frame.add(sidebar, BorderLayout.WEST);
        frame.add(mainArea, BorderLayout.CENTER);

        connectButton.addActionListener(e -> {
            if (connected) disconnectFromServer();
            else connectToServer();
        });

        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                disconnectFromServer();
                frame.dispose();
            }
        });

        frame.setVisible(true);
        showPage(0);
        updateConnectionUI(false);
    }

    private static JPanel buildSidebar() {
        // BorderLayout + a full-width GridLayout navigation panel prevents
        // BoxLayout from centering the menu items inside the sidebar.
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(WHITE);
        sidebar.setPreferredSize(new Dimension(238, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(229, 235, 242)));

        JPanel top = new JPanel();
        top.setBackground(WHITE);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 19));
        brand.setBackground(WHITE);
        brand.setPreferredSize(new Dimension(238, 88));
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel logo = new JLabel(new BrandIcon(BLUE));
        JPanel words = new JPanel(new GridLayout(2, 1));
        words.setOpaque(false);
        JLabel name = new JLabel("LANotify");
        name.setFont(new Font("Segoe UI", Font.BOLD, 23));
        name.setForeground(BLUE_DARK);
        JLabel sub = new JLabel("LAN NOTICE SYSTEM");
        sub.setFont(new Font("Segoe UI", Font.BOLD, 9));
        sub.setForeground(MUTED);
        words.add(name);
        words.add(sub);
        brand.add(logo);
        brand.add(words);
        top.add(brand);

        JLabel section = new JLabel("WORKSPACE");
        section.setFont(new Font("Segoe UI", Font.BOLD, 10));
        section.setForeground(MUTED);
        section.setBorder(BorderFactory.createEmptyBorder(22, 22, 12, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        top.add(section);

        String[] names = {"Overview", "Latest Notification", "Notification History"};
        Icon[] icons = {new HomeIcon(TEXT), new BellIcon(TEXT), new HistoryIcon(TEXT)};
        navButtons = new JButton[names.length];

        JPanel navigation = new JPanel(new GridLayout(names.length, 1, 0, 6));
        navigation.setBackground(WHITE);
        navigation.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.setMaximumSize(new Dimension(Integer.MAX_VALUE, names.length * 52));

        for (int i = 0; i < names.length; i++) {
            final int page = i;
            JButton button = new JButton(names[i], icons[i]);
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setVerticalAlignment(SwingConstants.CENTER);
            button.setIconTextGap(13);
            button.setForeground(TEXT);
            button.setBackground(WHITE);
            button.setFocusPainted(false);
            button.setBorderPainted(false);
            button.setOpaque(true);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 10));
            button.setPreferredSize(new Dimension(210, 46));
            button.addActionListener(e -> showPage(page));
            navButtons[i] = button;
            navigation.add(button);
        }
        top.add(navigation);
        sidebar.add(top, BorderLayout.NORTH);

        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 22, 18));
        footerPanel.setBackground(WHITE);
        JLabel footer = new JLabel("<html><b>STUDENT PORTAL</b><br><font color='#8997A7'>LANotify Desktop</font></html>");
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        footer.setForeground(BLUE_DARK);
        footerPanel.add(footer);
        sidebar.add(footerPanel, BorderLayout.SOUTH);
        return sidebar;
    }

    private static JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(229, 235, 242)),
            BorderFactory.createEmptyBorder(17, 28, 17, 26)
        ));
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.setOpaque(false);
        JLabel title = new JLabel("STUDENT DASHBOARD");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("Stay updated with important LAN notifications.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        titles.add(title);
        titles.add(subtitle);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 2));
        controls.setOpaque(false);
        connectionStatus = new JLabel("● NOT CONNECTED");
        connectionStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        connectionStatus.setForeground(RED);
        connectButton = roundedButton("CONNECT TO SERVER", GREEN, WHITE);
        controls.add(connectionStatus);
        controls.add(connectButton);
        top.add(titles, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);
        return top;
    }

    private static JPanel buildOverviewPage() {
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(BACKGROUND);

        JPanel heading = headingPanel("OVERVIEW", "Your connection and latest LANotify updates.");
        page.add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setBackground(BACKGROUND);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel stats = new JPanel(new GridLayout(1, 2, 16, 0));
        stats.setOpaque(false);
        studentNameDisplay = statValue();
        receivedCountValue = statValue();
        stats.add(statCard("STUDENT ID", studentNameDisplay, BLUE, BLUE_PALE));
        stats.add(statCard("NOTIFICATIONS RECEIVED", receivedCountValue, GREEN, new Color(234, 249, 241)));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(stats);
        content.add(Box.createVerticalStrut(18));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.add(buildConnectionCard());
        lower.add(buildLatestPreviewCard());
        lower.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lower);
        content.add(Box.createVerticalGlue());

        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static JPanel buildConnectionCard() {
        RoundedPanel card = roundedCard();
        card.add(sectionTitle("STUDENT DETAILS"));
        card.add(Box.createVerticalStrut(14));

        JLabel nameLabel = fieldLabel("STUDENT NAME / ID");
        card.add(nameLabel);
        card.add(Box.createVerticalStrut(5));
        studentNameField = styledTextField("Student-01", 20);
        card.add(studentNameField);
        card.add(Box.createVerticalStrut(13));

        JLabel ipLabel = fieldLabel("ADMINISTRATOR SERVER IP");
        card.add(ipLabel);
        card.add(Box.createVerticalStrut(5));
        serverAddressField = styledTextField("127.0.0.1", 20);
        card.add(serverAddressField);
        card.add(Box.createVerticalStrut(18));

        JLabel note = new JLabel("<html><div style='width:300px'>Enter your student ID and the server IP provided by the administrator, then connect to receive notifications.</div></html>");
        note.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        note.setForeground(MUTED);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(note);
        return card;
    }

    private static JPanel buildLatestPreviewCard() {
        RoundedPanel card = roundedCard();
        card.add(sectionTitle("LATEST NOTIFICATION"));
        card.add(Box.createVerticalStrut(14));
        latestPriority = new JLabel("NO PRIORITY");
        latestPriority.setFont(new Font("Segoe UI", Font.BOLD, 11));
        latestPriority.setForeground(GREEN);
        latestPriority.setOpaque(true);
        latestPriority.setBackground(new Color(234, 249, 241));
        latestPriority.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        latestPriority.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(latestPriority);
        card.add(Box.createVerticalStrut(14));

        latestMessage = new JLabel("<html><div style='width:330px'>No notifications received yet.</div></html>");
        latestMessage.setFont(new Font("Segoe UI", Font.BOLD, 17));
        latestMessage.setForeground(TEXT);
        latestMessage.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(latestMessage);
        card.add(Box.createVerticalStrut(14));

        latestTime = new JLabel("WAITING FOR NOTIFICATIONS");
        latestTime.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        latestTime.setForeground(MUTED);
        latestTime.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(latestTime);
        card.add(Box.createVerticalGlue());

        JButton viewAll = roundedButton("VIEW NOTIFICATION HISTORY", BLUE_PALE, BLUE_DARK);
        viewAll.setAlignmentX(Component.LEFT_ALIGNMENT);
        viewAll.addActionListener(e -> showPage(2));
        card.add(Box.createVerticalStrut(14));
        card.add(viewAll);
        return card;
    }

    private static JPanel buildLatestPage() {
        JPanel page = verticalPage();
        page.add(pageHeading("LATEST NOTIFICATION", "The most recent message received from the administrator."));
        JPanel card = roundedCard();
        card.add(sectionTitle("NOTIFICATION DETAILS"));
        card.add(Box.createVerticalStrut(18));
        latestPriority.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(latestPriority);
        card.add(Box.createVerticalStrut(18));
        latestMessage.setFont(new Font("Segoe UI", Font.BOLD, 21));
        card.add(latestMessage);
        card.add(Box.createVerticalStrut(18));
        card.add(latestTime);
        page.add(card);
        page.add(Box.createVerticalGlue());
        return page;
    }

    private static JPanel buildHistoryPage() {
        JPanel page = verticalPage();
        page.add(pageHeading("NOTIFICATION HISTORY", "A record of notifications received during this session."));
        RoundedPanel card = roundedCard();
        card.add(sectionTitle("RECEIVED NOTIFICATIONS"));
        card.add(Box.createVerticalStrut(12));
        JTable table = new JTable(historyModel);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(900, 460));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(225, 233, 242)));
        card.add(scroll);
        page.add(card);
        return page;
    }

    private static JPanel headingPanel(String title, String subtitle) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 4));
        text.setOpaque(false);
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 25));
        heading.setForeground(TEXT);
        JLabel sub = new JLabel(subtitle, SwingConstants.CENTER);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(MUTED);
        text.add(heading);
        text.add(sub);
        panel.add(text);
        panel.setPreferredSize(new Dimension(100, 70));
        return panel;
    }

    private static JPanel pageHeading(String title, String subtitle) {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 4));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel heading = new JLabel(title.toUpperCase());
        heading.setFont(new Font("Segoe UI", Font.BOLD, 25));
        heading.setForeground(TEXT);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(MUTED);
        panel.add(heading);
        panel.add(sub);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        return panel;
    }

    private static void showPage(int index) {
        String[] keys = {"overview", "latest", "history"};
        pageLayout.show(pagePanel, keys[index]);
        for (int i = 0; i < navButtons.length; i++) {
            boolean selected = i == index;
            navButtons[i].setBackground(selected ? BLUE_PALE : WHITE);
            navButtons[i].setForeground(selected ? BLUE : TEXT);
            navButtons[i].setBorder(BorderFactory.createCompoundBorder(
                selected ? BorderFactory.createMatteBorder(0, 4, 0, 0, BLUE)
                         : BorderFactory.createEmptyBorder(0, 4, 0, 0),
                BorderFactory.createEmptyBorder(12, 13, 12, 8)
            ));
            navButtons[i].setIcon(new Icon[] {
                new HomeIcon(selected ? BLUE : TEXT),
                new BellIcon(selected ? BLUE : TEXT),
                new HistoryIcon(selected ? BLUE : TEXT)
            }[i]);
        }
    }

    private static void connectToServer() {
        String name = studentNameField.getText().trim();
        String host = serverAddressField.getText().trim();
        if (name.isEmpty() || host.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter your student name/ID and the server IP.");
            return;
        }
        setFieldsEnabled(false);
        connectButton.setEnabled(false);
        Thread worker = new Thread(() -> {
            Socket newSocket = new Socket();
            try {
                newSocket.connect(new InetSocketAddress(host, 5000), 5000);
                PrintWriter newOutput = new PrintWriter(
                    new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader input = new BufferedReader(
                    new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
                newOutput.println(name);
                String response = input.readLine();
                if (!"CONNECTED".equals(response)) throw new IOException("Server did not confirm the connection.");

                socket = newSocket;
                connected = true;
                SwingUtilities.invokeLater(() -> {
                    studentNameDisplay.setText(name);
                    updateConnectionUI(true);
                });
                String line;
                while ((line = input.readLine()) != null) {
                    if (line.startsWith("NOTIFY|")) handleNotification(line);
                }
            } catch (IOException ex) {
                if (!newSocket.isClosed()) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        frame, "Could not connect to " + host + ":5000.\nMake sure the Administrator server is running and the IP is correct."));
                }
            } finally {
                try { newSocket.close(); } catch (IOException ignored) { }
                if (socket == newSocket) {
                    socket = null;
                    connected = false;
                    SwingUtilities.invokeLater(() -> updateConnectionUI(false));
                } else if (!connected) {
                    SwingUtilities.invokeLater(() -> updateConnectionUI(false));
                }
            }
        }, "LANotify-Client-Receiver");
        worker.setDaemon(true);
        worker.start();
    }

    private static void disconnectFromServer() {
        connected = false;
        Socket current = socket;
        socket = null;
        if (current != null) {
            try { current.close(); } catch (IOException ignored) { }
        }
        updateConnectionUI(false);
    }

    private static void updateConnectionUI(boolean isConnected) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateConnectionUI(isConnected));
            return;
        }
        connectionStatus.setText(isConnected ? "● CONNECTED" : "● NOT CONNECTED");
        connectionStatus.setForeground(isConnected ? GREEN : RED);
        connectButton.setText(isConnected ? "DISCONNECT" : "CONNECT TO SERVER");
        connectButton.setBackground(isConnected ? RED : GREEN);
        connectButton.setEnabled(true);
        setFieldsEnabled(!isConnected);
    }

    private static void setFieldsEnabled(boolean enabled) {
        if (studentNameField != null) studentNameField.setEnabled(enabled);
        if (serverAddressField != null) serverAddressField.setEnabled(enabled);
    }

    private static void handleNotification(String line) {
        try {
            String[] parts = line.split("\\|", 3);
            if (parts.length != 3) return;
            String priority = parts[1];
            String message = new String(Base64.getDecoder().decode(parts[2]), StandardCharsets.UTF_8);
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            SwingUtilities.invokeLater(() -> {
                latestMessage.setText("<html><div style='width:500px'>" + escapeHtml(message) + "</div></html>");
                latestPriority.setText(priority.toUpperCase());
                latestPriority.setForeground("URGENT".equalsIgnoreCase(priority) ? RED :
                    ("HIGH PRIORITY".equalsIgnoreCase(priority) ? ORANGE : GREEN));
                latestPriority.setBackground("URGENT".equalsIgnoreCase(priority) ? new Color(255, 237, 237) :
                    ("HIGH PRIORITY".equalsIgnoreCase(priority) ? new Color(255, 247, 228) : new Color(234, 249, 241)));
                latestTime.setText("RECEIVED AT " + time);
                historyModel.insertRow(0, new Object[]{time, priority, message});
                receivedCount++;
                receivedCountValue.setText(String.valueOf(receivedCount));
            });
        } catch (IllegalArgumentException ex) {
            System.out.println("Received an invalid notification.");
        }
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static JPanel verticalPage() {
        JPanel page = new JPanel();
        page.setBackground(BACKGROUND);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        return page;
    }

    private static JLabel statValue() {
        JLabel label = new JLabel("0");
        label.setFont(new Font("Segoe UI", Font.BOLD, 29));
        label.setForeground(TEXT);
        return label;
    }

    private static JPanel statCard(String title, JLabel value, Color accent, Color tint) {
        RoundedPanel card = roundedCard();
        JPanel row = new JPanel(new BorderLayout(13, 0));
        row.setOpaque(false);
        JPanel iconTile = new JPanel(new GridBagLayout());
        iconTile.setBackground(tint);
        iconTile.setPreferredSize(new Dimension(46, 46));
        JLabel icon = new JLabel(title.startsWith("STUDENT") ? new PersonIcon(accent) : new BellIcon(accent));
        iconTile.add(icon);
        row.add(iconTile, BorderLayout.WEST);
        JPanel words = new JPanel(new GridLayout(2, 1, 0, 4));
        words.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 10));
        heading.setForeground(MUTED);
        words.add(heading);
        words.add(value);
        row.add(words, BorderLayout.CENTER);
        card.add(row);
        return card;
    }

    private static RoundedPanel roundedCard() {
        RoundedPanel panel = new RoundedPanel(18);
        panel.setBackground(WHITE);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(19, 20, 19, 20));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(new Font("Segoe UI", Font.BOLD, 17));
        label.setForeground(TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JTextField styledTextField(String value, int columns) {
        JTextField field = new JTextField(value, columns);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(213, 225, 238)),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    private static JButton roundedButton(String text, Color background, Color foreground) {
        RoundedButton button = new RoundedButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 17, 10, 17));
        return button;
    }

    private static void styleTable(JTable table) {
        table.setRowHeight(39);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(TEXT);
        table.setBackground(WHITE);
        table.setGridColor(new Color(235, 240, 246));
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(BLUE_PALE);
        table.setSelectionForeground(BLUE_DARK);
        table.setFillsViewportHeight(true);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                Component component = super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                component.setBackground(selected ? BLUE_PALE : (row % 2 == 0 ? WHITE : new Color(249, 251, 254)));
                component.setForeground(TEXT);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return component;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(100, 40));
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(new Color(239, 245, 251));
        headerRenderer.setForeground(BLUE_DARK);
        headerRenderer.setFont(new Font("Segoe UI", Font.BOLD, 11));
        headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        headerRenderer.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        header.setDefaultRenderer(headerRenderer);
    }

    static class RoundedPanel extends JPanel {
        private final int radius;
        RoundedPanel(int radius) { this.radius = radius; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(25, 55, 85, 13));
            g2.fillRoundRect(2, 3, getWidth() - 4, getHeight() - 4, radius, radius);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, radius, radius);
            g2.setColor(new Color(229, 236, 244));
            g2.drawRoundRect(0, 0, getWidth() - 4, getHeight() - 5, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class RoundedButton extends JButton {
        RoundedButton(String text) { super(text); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getBackground();
            if (getModel().isPressed()) fill = fill.darker();
            else if (getModel().isRollover()) fill = fill.brighter();
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Small vector icons: no special-font glyphs are required.
    static class BrandIcon implements Icon {
        private final Color color;
        BrandIcon(Color color) { this.color = color; }
        public int getIconWidth() { return 30; }
        public int getIconHeight() { return 30; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(color);
            g2.fillRoundRect(x + 2, y + 4, 24, 19, 5, 5);
            g2.fillRoundRect(x + 7, y + 20, 7, 6, 2, 2);
            g2.setColor(WHITE);
            g2.fillRoundRect(x + 7, y + 9, 13, 2, 2, 2);
            g2.fillRoundRect(x + 7, y + 14, 16, 2, 2, 2);
            g2.fillOval(x + 21, y + 7, 3, 3);
            g2.dispose();
        }
    }

    static class HomeIcon implements Icon {
        private final Color color;
        HomeIcon(Color c) { color = c; }
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D a = (Graphics2D) g.create();
            a.setColor(color); a.setStroke(new BasicStroke(1.8f));
            a.drawLine(x+2,y+9,x+10,y+2); a.drawLine(x+10,y+2,x+18,y+9);
            a.drawRect(x+4,y+8,12,10); a.drawRect(x+8,y+12,4,6); a.dispose();
        }
    }

    static class BellIcon implements Icon {
        private final Color color;
        BellIcon(Color c) { color = c; }
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D a = (Graphics2D) g.create();
            a.setColor(color); a.setStroke(new BasicStroke(1.8f));
            a.drawArc(x+4,y+3,12,14,0,180); a.drawLine(x+4,y+10,x+4,y+15);
            a.drawLine(x+16,y+10,x+16,y+15); a.drawLine(x+3,y+15,x+17,y+15);
            a.drawArc(x+8,y+14,4,5,180,180); a.dispose();
        }
    }

    static class HistoryIcon implements Icon {
        private final Color color;
        HistoryIcon(Color c) { color = c; }
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D a = (Graphics2D) g.create();
            a.setColor(color); a.setStroke(new BasicStroke(1.8f));
            a.drawRoundRect(x+3,y+2,14,16,2,2);
            a.drawLine(x+6,y+7,x+14,y+7); a.drawLine(x+6,y+10,x+14,y+10);
            a.drawLine(x+6,y+13,x+12,y+13); a.dispose();
        }
    }

    static class PersonIcon implements Icon {
        private final Color color;
        PersonIcon(Color c) { color = c; }
        public int getIconWidth() { return 22; }
        public int getIconHeight() { return 22; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D a = (Graphics2D) g.create();
            a.setColor(color); a.setStroke(new BasicStroke(2f));
            a.drawOval(x+7,y+2,8,8); a.drawArc(x+3,y+12,16,10,0,180); a.dispose();
        }
    }

    static class BellSmallIcon implements Icon {
        private final Color color;
        BellSmallIcon(Color c) { color = c; }
        public int getIconWidth() { return 22; }
        public int getIconHeight() { return 22; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            new BellIcon(color).paintIcon(c, g, x+1, y+1);
        }
    }
}
