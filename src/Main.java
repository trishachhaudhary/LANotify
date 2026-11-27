import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;

public class Main {
    // LANotify blue-and-white theme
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

    static int messagesSent = 0;
    static JLabel totalValue, onlineValue, messageValue, serverStatus;
    static JButton serverButton;
    static DefaultTableModel clientModel, historyModel;
    static JComboBox<String> recipient;
    static JRadioButton privateMessage;
    static LANServer lanServer;
    static JFrame frame;
    static CardLayout pageLayout;
    static JPanel pagePanel;
    static JButton[] navButtons;
    static final String[] PAGE_KEYS = {"overview", "compose", "clients", "history"};

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createDashboard);
    }

    public static void createDashboard() {
        frame = new JFrame("LANotify | Administrator");
        java.net.URL iconUrl = Main.class.getResource("/assets/LANotify_Icon.png");
        if (iconUrl != null) {
            frame.setIconImage(new ImageIcon(iconUrl).getImage());
        }
        frame.setSize(1240, 820);
        frame.setMinimumSize(new Dimension(1050, 700));
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BACKGROUND);

        // Shared data models are created before the pages.
        clientModel = new DefaultTableModel(
            new String[]{"Client Name", "IP Address", "Status"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        historyModel = new DefaultTableModel(
            new String[]{"Message Type", "Priority", "Message"}, 0) {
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
        pagePanel.add(buildDashboardPage(), PAGE_KEYS[0]);
        pagePanel.add(buildComposePage(), PAGE_KEYS[1]);
        pagePanel.add(buildClientsPage(), PAGE_KEYS[2]);
        pagePanel.add(buildHistoryPage(), PAGE_KEYS[3]);
        mainArea.add(pagePanel, BorderLayout.CENTER);

        frame.add(sidebar, BorderLayout.WEST);
        frame.add(mainArea, BorderLayout.CENTER);

        lanServer = new LANServer();
        lanServer.setClientUpdateListener(Main::refreshClients);
        serverButton.addActionListener(e -> toggleServer());

        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                if (lanServer.isRunning()) lanServer.stopServer();
                frame.dispose();
            }
        });

        frame.setVisible(true);
        showPage(0);
    }

    private static JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(WHITE);
        sidebar.setPreferredSize(new Dimension(238, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(229, 235, 242)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 19));
        brand.setBackground(WHITE);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel logoMark = new JLabel();
        logoMark.setIcon(new BrandIcon());
        JPanel brandWords = new JPanel(new GridLayout(2, 1));
        brandWords.setOpaque(false);
        JLabel brandName = new JLabel("LANotify");
        brandName.setFont(new Font("Segoe UI", Font.BOLD, 23));
        brandName.setForeground(BLUE_DARK);
        JLabel brandSub = new JLabel("LAN NOTICE SYSTEM");
        brandSub.setFont(new Font("Segoe UI", Font.BOLD, 9));
        brandSub.setForeground(MUTED);
        brandWords.add(brandName);
        brandWords.add(brandSub);
        brand.add(logoMark);
        brand.add(brandWords);
        sidebar.add(brand);

        JPanel sectionRow = new JPanel(new BorderLayout());
        sectionRow.setOpaque(false);
        sectionRow.setBorder(BorderFactory.createEmptyBorder(22, 22, 12, 0));
        sectionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        sectionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel section = new JLabel("WORKSPACE");
        section.setFont(new Font("Segoe UI", Font.BOLD, 10));
        section.setForeground(MUTED);
        sectionRow.add(section, BorderLayout.WEST);
        sidebar.add(sectionRow);

        String[] names = {"Overview", "Send Notification", "Online Clients", "Notification History"};
        navButtons = new JButton[names.length];
        for (int i = 0; i < names.length; i++) {
            final int page = i;
            JButton button = new JButton(names[i], new NavIcon(i));
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setIconTextGap(13);
            button.setForeground(TEXT);
            button.setBackground(WHITE);
            button.setFocusPainted(false);
            button.setBorderPainted(false);
            button.setOpaque(true);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 12));
            button.addActionListener(e -> showPage(page));

            JPanel buttonHolder = new JPanel(new BorderLayout());
            buttonHolder.setOpaque(false);
            buttonHolder.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));
            buttonHolder.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
            buttonHolder.setAlignmentX(Component.LEFT_ALIGNMENT);
            buttonHolder.add(button, BorderLayout.CENTER);
            navButtons[i] = button;
            sidebar.add(buttonHolder);
        }

        sidebar.add(Box.createVerticalGlue());
        JLabel footer = new JLabel("<html><b>ADMINISTRATOR</b><br><font color='#8997A7'>LANotify Desktop</font></html>");
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        footer.setForeground(BLUE_DARK);
        footer.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 10));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(footer);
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
        JLabel title = new JLabel("ADMINISTRATOR DASHBOARD");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel("Welcome back. Here's what's happening on your network.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(MUTED);
        titles.add(title);
        titles.add(subtitle);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 2));
        controls.setOpaque(false);
        serverStatus = new JLabel("● Server Offline");
        serverStatus.setFont(new Font("Segoe UI", Font.BOLD, 12));
        serverStatus.setForeground(RED);
        serverButton = roundedButton("Start Server", GREEN, WHITE);
        controls.add(serverStatus);
        controls.add(serverButton);
        top.add(titles, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);
        return top;
    }

    private static JPanel buildDashboardPage() {
        // Use BorderLayout for the page itself. The heading occupies the
        // complete content width, so its centre is the centre of the window's
        // dashboard area rather than the centre of a narrow BoxLayout child.
        JPanel page = new JPanel(new BorderLayout(0, 18));
        page.setBackground(BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        JPanel heading = new JPanel(new GridBagLayout());
        heading.setOpaque(false);
        heading.setPreferredSize(new Dimension(100, 82));

        JPanel headingText = new JPanel(new GridLayout(2, 1, 0, 4));
        headingText.setOpaque(false);
        JLabel overviewTitle = new JLabel("OVERVIEW", SwingConstants.CENTER);
        overviewTitle.setFont(new Font("Segoe UI", Font.BOLD, 25));
        overviewTitle.setForeground(TEXT);
        JLabel overviewSubtitle = new JLabel("A quick look at your LANotify activity.", SwingConstants.CENTER);
        overviewSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        overviewSubtitle.setForeground(MUTED);
        headingText.add(overviewTitle);
        headingText.add(overviewSubtitle);
        heading.add(headingText, new GridBagConstraints());

        JPanel content = new JPanel();
        content.setBackground(BACKGROUND);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setOpaque(false);
        totalValue = statValue();
        onlineValue = statValue();
        messageValue = statValue();
        stats.add(statCard("TOTAL CLIENTS", totalValue, new Color(211, 115, 165), new Color(253, 239, 247)));
        stats.add(statCard("ONLINE CLIENTS", onlineValue, GREEN, new Color(234, 249, 241)));
        stats.add(statCard("MESSAGES SENT", messageValue, ORANGE, new Color(255, 247, 228)));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(stats);
        content.add(Box.createVerticalStrut(20));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.add(buildQuickActions());
        lower.add(buildRecentActivity());
        lower.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(lower);
        content.add(Box.createVerticalGlue());

        page.add(heading, BorderLayout.NORTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static JPanel buildQuickActions() {
        JPanel card = cardPanel();
        card.add(sectionTitle("QUICK ACTIONS"));
        card.add(Box.createVerticalStrut(10));

        JLabel hint = new JLabel("<html><div style='width:300px'>Send an announcement to every connected student or reach one student privately.</div></html>");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        hint.setForeground(MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(hint);
        card.add(Box.createVerticalStrut(22));

        JButton compose = roundedButton("COMPOSE NOTIFICATION", BLUE, WHITE);
        compose.setIcon(new SendActionIcon(WHITE));
        compose.setIconTextGap(10);
        compose.setHorizontalAlignment(SwingConstants.CENTER);
        compose.setAlignmentX(Component.LEFT_ALIGNMENT);
        compose.addActionListener(e -> showPage(1));
        card.add(compose);

        card.add(Box.createVerticalStrut(10));
        JButton viewClients = roundedButton("VIEW CONNECTED CLIENTS", BLUE_PALE, BLUE_DARK);
        viewClients.setAlignmentX(Component.LEFT_ALIGNMENT);
        viewClients.addActionListener(e -> showPage(2));
        card.add(viewClients);
        return card;
    }

    private static JPanel buildRecentActivity() {
        JPanel card = cardPanel();
        card.add(fullWidthHeading("RECENT NOTIFICATIONS", SwingConstants.LEFT));
        card.add(Box.createVerticalStrut(12));
        JTable table = new JTable(historyModel);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(500, 300));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(225, 233, 242)));
        card.add(scroll);
        return card;
    }

    private static JPanel buildComposePage() {
        JPanel page = verticalPage();
        page.add(pageHeading("SEND NOTIFICATION", "Compose a broadcast or a private message."));

        JPanel card = cardPanel();
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        card.add(fullWidthHeading("COMPOSE NOTIFICATION", SwingConstants.LEFT));
        card.add(Box.createVerticalStrut(16));

        JRadioButton broadcast = new JRadioButton("Broadcast to all connected students");
        privateMessage = new JRadioButton("Send to one student");
        broadcast.setOpaque(false);
        privateMessage.setOpaque(false);
        broadcast.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        privateMessage.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        broadcast.setSelected(true);
        ButtonGroup group = new ButtonGroup();
        group.add(broadcast);
        group.add(privateMessage);

        JPanel modes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        modes.setOpaque(false);
        modes.setAlignmentX(Component.LEFT_ALIGNMENT);
        modes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        modes.add(broadcast);
        modes.add(privateMessage);
        card.add(modes);

        recipient = new JComboBox<>();
        recipient.addItem("No clients connected");
        recipient.setEnabled(false);
        recipient.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        recipient.setPreferredSize(new Dimension(320, 36));
        broadcast.addActionListener(e -> updateRecipientEnabled());
        privateMessage.addActionListener(e -> updateRecipientEnabled());

        JPanel recipientRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        recipientRow.setOpaque(false);
        recipientRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        recipientRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel recipientLabel = new JLabel("RECIPIENT");
        recipientLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        recipientLabel.setForeground(TEXT);
        recipientLabel.setPreferredSize(new Dimension(105, 32));
        recipientRow.add(recipientLabel);
        recipientRow.add(recipient);
        card.add(recipientRow);

        JComboBox<String> priority = new JComboBox<>(new String[]{"Normal", "High Priority", "Urgent"});
        priority.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        priority.setPreferredSize(new Dimension(320, 36));
        JPanel priorityRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        priorityRow.setOpaque(false);
        priorityRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        priorityRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JLabel priorityLabel = new JLabel("PRIORITY");
        priorityLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        priorityLabel.setForeground(TEXT);
        priorityLabel.setPreferredSize(new Dimension(105, 32));
        priorityRow.add(priorityLabel);
        priorityRow.add(priority);
        card.add(priorityRow);

        card.add(Box.createVerticalStrut(12));
        JLabel messageLabel = sectionTitle("MESSAGE");
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(messageLabel);
        card.add(Box.createVerticalStrut(7));

        JTextArea messageArea = new JTextArea(8, 50);
        messageArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setBorder(BorderFactory.createEmptyBorder(11, 13, 11, 13));
        messageArea.setBackground(new Color(252, 253, 255));
        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        messageScroll.setPreferredSize(new Dimension(900, 190));
        messageScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        messageScroll.setBorder(BorderFactory.createLineBorder(new Color(213, 225, 238)));
        card.add(messageScroll);
        card.add(Box.createVerticalStrut(16));

        JButton send = roundedButton("SEND NOTIFICATION", BLUE, WHITE);
        send.setIcon(new SendActionIcon(WHITE));
        send.setIconTextGap(9);
        send.setAlignmentX(Component.LEFT_ALIGNMENT);
        send.addActionListener(e -> sendNotification(broadcast.isSelected(), priority, messageArea));
        card.add(send);

        page.add(card);
        page.add(Box.createVerticalGlue());
        return page;
    }

    private static JPanel buildClientsPage() {
        JPanel page = verticalPage();
        page.add(pageHeading("ONLINE CLIENTS", "Students currently connected to the LANotify server."));
        JPanel card = cardPanel();
        card.add(fullWidthHeading("CONNECTED STUDENTS", SwingConstants.LEFT));
        card.add(Box.createVerticalStrut(12));
        JTable table = new JTable(clientModel);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(900, 480));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(225, 233, 242)));
        card.add(scroll);
        page.add(card);
        return page;
    }

    private static JPanel buildHistoryPage() {
        JPanel page = verticalPage();
        page.add(pageHeading("NOTIFICATION HISTORY", "A session record of notifications sent successfully."));
        JPanel card = cardPanel();
        card.add(fullWidthHeading("SENT NOTIFICATIONS", SwingConstants.LEFT));
        card.add(Box.createVerticalStrut(12));
        JTable table = new JTable(historyModel);
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(900, 480));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(225, 233, 242)));
        card.add(scroll);
        page.add(card);
        return page;
    }

    private static JPanel fullWidthHeading(String text, int alignment) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        JLabel label = sectionTitle(text);
        label.setHorizontalAlignment(alignment);
        row.add(label, alignment == SwingConstants.CENTER ? BorderLayout.CENTER : BorderLayout.WEST);
        return row;
    }

    private static void showPage(int index) {
        pageLayout.show(pagePanel, PAGE_KEYS[index]);
        for (int i = 0; i < navButtons.length; i++) {
            boolean selected = i == index;
            navButtons[i].setBackground(selected ? BLUE_PALE : WHITE);
            navButtons[i].setForeground(selected ? BLUE : TEXT);
            navButtons[i].setBorder(BorderFactory.createCompoundBorder(
                selected ? BorderFactory.createMatteBorder(0, 4, 0, 0, BLUE)
                         : BorderFactory.createEmptyBorder(0, 4, 0, 0),
                BorderFactory.createEmptyBorder(12, 13, 12, 8)
            ));
        }
        String[] titles = {"ADMINISTRATOR DASHBOARD", "SEND NOTIFICATION", "ONLINE CLIENTS", "NOTIFICATION HISTORY"};
        // Update the top-bar heading without changing the server controls.
        Component top = ((BorderLayout) frame.getContentPane().getLayout()).getLayoutComponent(BorderLayout.CENTER);
        if (top instanceof JPanel) {
            Component north = ((BorderLayout) ((JPanel) top).getLayout()).getLayoutComponent(BorderLayout.NORTH);
            if (north instanceof JPanel) {
                JPanel topBar = (JPanel) north;
                Component west = ((BorderLayout) topBar.getLayout()).getLayoutComponent(BorderLayout.WEST);
                if (west instanceof JPanel && ((JPanel) west).getComponentCount() > 0
                        && ((JPanel) west).getComponent(0) instanceof JLabel) {
                    ((JLabel) ((JPanel) west).getComponent(0)).setText(titles[index]);
                }
            }
        }
    }

    private static void toggleServer() {
        if (serverButton.getText().equals("Start Server")) {
            lanServer.startServer();
            if (lanServer.isRunning()) {
                serverStatus.setText("● Server Running");
                serverStatus.setForeground(GREEN);
                serverButton.setText("Stop Server");
                serverButton.setBackground(RED);
            } else {
                JOptionPane.showMessageDialog(frame, "Unable to start server. Check whether port 5000 is already in use.");
            }
        } else {
            lanServer.stopServer();
            serverStatus.setText("● Server Offline");
            serverStatus.setForeground(RED);
            serverButton.setText("Start Server");
            serverButton.setBackground(GREEN);
            refreshClients(lanServer.getConnectedClients());
        }
    }

    private static void sendNotification(boolean isBroadcast, JComboBox<String> priority, JTextArea messageArea) {
        String message = messageArea.getText().trim();
        if (message.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter a notification message.");
            return;
        }
        if (!lanServer.isRunning()) {
            JOptionPane.showMessageDialog(frame, "Please start the server first.");
            return;
        }

        String selectedPriority = String.valueOf(priority.getSelectedItem());
        boolean sent;
        String type;
        if (isBroadcast) {
            int count = lanServer.broadcastMessage(selectedPriority, message);
            sent = count > 0;
            type = "Broadcast";
            if (sent) {
                JOptionPane.showMessageDialog(frame, "Notification broadcast to " + count + " connected student(s).");
            } else {
                JOptionPane.showMessageDialog(frame, "No students are connected. Connect a student first.");
            }
        } else {
            Object selected = recipient.getSelectedItem();
            if (selected == null || "No clients connected".equals(selected)) {
                JOptionPane.showMessageDialog(frame, "There are no connected students to message.");
                return;
            }
            String student = selected.toString();
            sent = lanServer.sendPrivateMessage(student, selectedPriority, message);
            type = "Private (" + student + ")";
            if (sent) {
                JOptionPane.showMessageDialog(frame, "Private notification sent to " + student + ".");
            } else {
                JOptionPane.showMessageDialog(frame, "Could not send message. The student may have disconnected.");
                refreshClients(lanServer.getConnectedClients());
            }
        }

        if (sent) {
            historyModel.addRow(new Object[]{type, selectedPriority, message});
            messagesSent++;
            messageValue.setText(String.valueOf(messagesSent));
            messageArea.setText("");
        }
    }

    private static void refreshClients(List<LANServer.ClientInfo> clients) {
        SwingUtilities.invokeLater(() -> {
            clientModel.setRowCount(0);
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            for (LANServer.ClientInfo client : clients) {
                clientModel.addRow(new Object[]{client.name, client.ipAddress, "Online"});
                model.addElement(client.name);
            }
            if (model.getSize() == 0) model.addElement("No clients connected");
            recipient.setModel(model);
            updateRecipientEnabled();
            onlineValue.setText(String.valueOf(clients.size()));
            totalValue.setText(String.valueOf(lanServer.getTotalClientCount()));
        });
    }

    private static void updateRecipientEnabled() {
        if (recipient != null && privateMessage != null) {
            recipient.setEnabled(privateMessage.isSelected()
                && recipient.getItemCount() > 0
                && !"No clients connected".equals(recipient.getItemAt(0)));
        }
    }

    private static JPanel verticalPage() {
        JPanel page = new JPanel();
        page.setBackground(BACKGROUND);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        return page;
    }

    private static JPanel pageHeading(String titleText, String subtitleText) {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 4));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel title = new JLabel(titleText.toUpperCase());
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(TEXT);
        JLabel subtitle = new JLabel(subtitleText);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);
        panel.add(title);
        panel.add(subtitle);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        return panel;
    }

    private static JPanel pageHeadingCentered(String titleText, String subtitleText) {
        // BorderLayout makes the heading span the full available content width,
        // so CENTER means the centre of the dashboard content area (not a
        // narrow preferred-width panel that can appear shifted to the right).
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 4));
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel(titleText.toUpperCase(), SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        title.setForeground(TEXT);

        JLabel subtitle = new JLabel(subtitleText, SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        panel.add(title);
        panel.add(subtitle);
        panel.setPreferredSize(new Dimension(1100, 70));
        panel.setMinimumSize(new Dimension(0, 70));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        return panel;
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
        JLabel icon = new JLabel(new StatIcon(title.startsWith("TOTAL") ? 0 : title.startsWith("ONLINE") ? 1 : 2, accent));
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

    private static JPanel cardPanel() {
        RoundedPanel panel = roundedCard();
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        return panel;
    }

    private static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(new Font("Segoe UI", Font.BOLD, 17));
        label.setForeground(TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JButton roundedButton(String text, Color background, Color foreground) {
        RoundedButton button = new RoundedButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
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

    public static void styleTable(JTable table) {
        table.setRowHeight(38);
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
        header.setPreferredSize(new Dimension(100, 39));
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(new Color(239, 245, 251));
        headerRenderer.setForeground(BLUE_DARK);
        headerRenderer.setFont(new Font("Segoe UI", Font.BOLD, 12));
        headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        headerRenderer.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        header.setDefaultRenderer(headerRenderer);
    }

    // Small custom-drawn icons avoid missing-glyph boxes on Windows.
    static class BrandIcon implements Icon {
        public int getIconWidth() { return 28; }
        public int getIconHeight() { return 28; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BLUE);
            g2.fillRoundRect(x + 2, y + 4, 22, 17, 6, 6);
            g2.fillRoundRect(x + 5, y + 17, 6, 7, 3, 3);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 7, y + 10, x + 18, y + 10);
            g2.drawLine(x + 7, y + 15, x + 18, y + 15);
            g2.setColor(new Color(255, 255, 255));
            g2.fillOval(x + 17, y + 1, 10, 10);
            g2.setColor(BLUE);
            g2.fillOval(x + 20, y + 4, 4, 4);
            g2.dispose();
        }
    }

    static class NavIcon implements Icon {
        private final int type;
        NavIcon(int type) { this.type = type; }
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case 0: // dashboard / home
                    g2.drawLine(x + 2, y + 8, x + 9, y + 2);
                    g2.drawLine(x + 9, y + 2, x + 16, y + 8);
                    g2.drawRect(x + 4, y + 8, 10, 8);
                    g2.drawRect(x + 8, y + 11, 3, 5);
                    break;
                case 1: // send
                    g2.drawRoundRect(x + 1, y + 3, 15, 11, 2, 2);
                    g2.drawLine(x + 2, y + 4, x + 9, y + 10);
                    g2.drawLine(x + 15, y + 4, x + 9, y + 10);
                    break;
                case 2: // users
                    g2.drawOval(x + 6, y + 1, 6, 6);
                    g2.drawArc(x + 3, y + 8, 12, 9, 0, 180);
                    g2.drawArc(x, y + 6, 8, 10, 35, 110);
                    break;
                default: // history
                    g2.drawRoundRect(x + 2, y + 2, 14, 14, 2, 2);
                    g2.drawLine(x + 5, y + 6, x + 13, y + 6);
                    g2.drawLine(x + 5, y + 9, x + 13, y + 9);
                    g2.drawLine(x + 5, y + 12, x + 11, y + 12);
            }
            g2.dispose();
        }
    }

    static class StatIcon implements Icon {
        private final int type;
        private final Color color;
        StatIcon(int type, Color color) { this.type = type; this.color = color; }
        public int getIconWidth() { return 24; }
        public int getIconHeight() { return 24; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (type == 0) {
                g2.drawOval(x + 8, y + 2, 8, 8);
                g2.drawArc(x + 4, y + 12, 16, 10, 0, 180);
            } else if (type == 1) {
                g2.drawOval(x + 7, y + 2, 10, 10);
                g2.drawArc(x + 3, y + 12, 18, 10, 0, 180);
                g2.drawLine(x + 18, y + 4, x + 22, y + 4);
                g2.drawLine(x + 20, y + 2, x + 20, y + 6);
            } else {
                g2.drawRoundRect(x + 3, y + 4, 18, 14, 3, 3);
                g2.drawLine(x + 5, y + 6, x + 12, y + 12);
                g2.drawLine(x + 19, y + 6, x + 12, y + 12);
            }
            g2.dispose();
        }
    }

    static class SendActionIcon implements Icon {
        private final Color color;
        SendActionIcon(Color color) { this.color = color; }
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 9, x + 15, y + 3);
            g2.drawLine(x + 2, y + 9, x + 15, y + 15);
            g2.drawLine(x + 2, y + 9, x + 15, y + 9);
            g2.drawLine(x + 15, y + 3, x + 15, y + 15);
            g2.dispose();
        }
    }

    // Rounded card surface with a subtle outline.
    static class RoundedPanel extends JPanel {
        private final int radius;
        RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }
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

    // Rounded buttons with a small hover response.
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
}
