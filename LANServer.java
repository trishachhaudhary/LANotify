
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class LANServer {

    private ServerSocket serverSocket;
    private volatile boolean running = false;

    private final ConcurrentHashMap<String, ClientHandler> clients =
            new ConcurrentHashMap<>();

    private final Set<String> knownClients =
            ConcurrentHashMap.newKeySet();

    private volatile Consumer<List<ClientInfo>> clientUpdateListener =
            list -> { };

    public static class ClientInfo {
        public final String name;
        public final String ipAddress;

        public ClientInfo(String name, String ipAddress) {
            this.name = name;
            this.ipAddress = ipAddress;
        }
    }

    public void setClientUpdateListener(
            Consumer<List<ClientInfo>> listener) {
        clientUpdateListener =
                listener == null ? list -> { } : listener;
    }

    public synchronized void startServer() {

        if (running) return;

        try {
            final ServerSocket listeningSocket =
                    new ServerSocket(5000);

            serverSocket = listeningSocket;
            running = true;

            System.out.println("LANotify Server Started");
            System.out.println("Port: 5000");

            Thread serverThread = new Thread(() -> {

                while (running && !listeningSocket.isClosed()) {
                    try {
                        Socket socket = listeningSocket.accept();

                        if (!running) {
                            socket.close();
                            break;
                        }

                        new ClientHandler(socket).start();

                    } catch (IOException e) {
                        if (running) {
                            System.out.println(
                                    "Connection error: " + e.getMessage());
                        }
                    }
                }

            }, "LANotify-Accept-Thread");

            serverThread.setDaemon(true);
            serverThread.start();

        } catch (IOException e) {
            running = false;
            serverSocket = null;

            System.out.println(
                    "Could not start server: " + e.getMessage());
        }
    }

    private class ClientHandler extends Thread {

        private final Socket socket;
        private PrintWriter output;
        private String clientName;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {

            try {
                BufferedReader input = new BufferedReader(
                        new InputStreamReader(
                                socket.getInputStream(),
                                StandardCharsets.UTF_8));

                output = new PrintWriter(
                        new OutputStreamWriter(
                                socket.getOutputStream(),
                                StandardCharsets.UTF_8), true);

                clientName = input.readLine();

                if (clientName == null ||
                        clientName.trim().isEmpty()) {
                    return;
                }

                clientName = clientName.trim();

                ClientHandler old;

                synchronized (LANServer.this) {

                    if (!running) return;

                    old = clients.put(clientName, this);
                    knownClients.add(clientName);
                }

                if (old != null && old != this) {
                    old.closeConnection();
                }

                System.out.println(
                        clientName + " connected from " +
                        socket.getInetAddress().getHostAddress());

                output.println("CONNECTED");

                notifyClientList();

                while (input.readLine() != null) {
                    // No application messages are required
                    // from the student client.
                }

            } catch (IOException e) {

                if (clientName != null) {
                    System.out.println(
                            "Client disconnected: " + clientName);
                }

            } finally {

                if (clientName != null) {
                    clients.remove(clientName, this);
                    notifyClientList();
                }

                closeConnection();
            }
        }

        synchronized boolean sendNotification(
                String priority, String message) {

            if (output == null || socket.isClosed()) {
                return false;
            }

            String encoded = Base64.getEncoder().encodeToString(
                    message.getBytes(StandardCharsets.UTF_8));

            output.println(
                    "NOTIFY|" + priority.replace("|", " ") +
                    "|" + encoded);

            return !output.checkError();
        }

        void closeConnection() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public int broadcastMessage(
            String priority, String message) {

        int delivered = 0;

        for (ClientHandler client : clients.values()) {
            if (client.sendNotification(priority, message)) {
                delivered++;
            }
        }

        return delivered;
    }

    public boolean sendPrivateMessage(
            String studentName,
            String priority,
            String message) {

        ClientHandler client = clients.get(studentName);

        return client != null &&
                client.sendNotification(priority, message);
    }

    public List<ClientInfo> getConnectedClients() {

        List<ClientInfo> result = new ArrayList<>();

        for (Map.Entry<String, ClientHandler> entry :
                clients.entrySet()) {

            Socket socket = entry.getValue().socket;

            if (!socket.isClosed()) {
                result.add(new ClientInfo(
                        entry.getKey(),
                        socket.getInetAddress().getHostAddress()));
            }
        }

        result.sort(Comparator.comparing(
                info -> info.name,
                String.CASE_INSENSITIVE_ORDER));

        return result;
    }

    private void notifyClientList() {

        try {
            clientUpdateListener.accept(getConnectedClients());
        } catch (RuntimeException e) {
            System.out.println(
                    "Client list update error: " + e.getMessage());
        }
    }

    public int getOnlineClientCount() {
        return clients.size();
    }

    public int getTotalClientCount() {
        return knownClients.size();
    }

    public boolean isRunning() {
        return running;
    }

    public synchronized void stopServer() {

        running = false;

        for (ClientHandler client : clients.values()) {
            client.closeConnection();
        }

        clients.clear();

        try {
            if (serverSocket != null) {
                serverSocket.close();
                serverSocket = null;
            }
        } catch (IOException e) {
            System.out.println(
                    "Error stopping server: " + e.getMessage());
        }

        notifyClientList();

        System.out.println("LANotify Server Stopped");
    }
}
