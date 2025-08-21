import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;

public class ChatServer {
    private ServerSocket serverSocket;
    private boolean isRunning = false;
    private JFrame frame;
    private JTextArea logArea;
    private JButton startButton;
    private JButton stopButton;
    private List<String> messageHistory = new ArrayList<>();
    private List<ClientHandler> clients = new ArrayList<>();

    public ChatServer() {
        createGUI();
    }

    private void createGUI() {
        frame = new JFrame("Chat Server");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(600, 400);
        frame.setLayout(new BorderLayout());

        JPanel controlPanel = new JPanel();
        startButton = new JButton("Запустить сервер");
        stopButton = new JButton("Остановить сервер");
        stopButton.setEnabled(false);

        controlPanel.add(startButton);
        controlPanel.add(stopButton);

        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);

        frame.add(controlPanel, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);

        startButton.addActionListener(e -> startServer());
        stopButton.addActionListener(e -> stopServer());

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopServer();
            }
        });
        frame.setVisible(true);
    }

    public void startServer() {
        if (isRunning) {
            log("Сервер уже запущен");
            return;
        }

        new Thread(() -> {
            try {
                int port = 33333;
                serverSocket = new ServerSocket(port);
                isRunning = true;
                SwingUtilities.invokeLater(() -> {
                    startButton.setEnabled(false);
                    stopButton.setEnabled(true);
                    log("Сервер запущен на порту " + port);
                });

                while (isRunning) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        ClientHandler clientHandler = new ClientHandler(clientSocket);
                        clients.add(clientHandler);
                        new Thread(clientHandler).start();
                    } catch (IOException e) {
                        if (isRunning) {
                            log("Ошибка при попытке соединения: " + e.getMessage());
                        }
                    }
                }
            } catch (IOException e) {
                log("Ошибка запуска сервера: " + e.getMessage());
            }
        }).start();
    }

    public void stopServer() {
        if (!isRunning) return;

        isRunning = false;
        try {
            for (ClientHandler client : new ArrayList<>(clients)) {
                client.disconnect();
            }

            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            SwingUtilities.invokeLater(() -> {
                startButton.setEnabled(true);
                stopButton.setEnabled(false);
                log("Сервер остановлен");
            });
        } catch (IOException e) {
            log("Ошибка при остановке сервера: " + e.getMessage());
        }
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
        });
    }

    private void broadcastMessage(String message) {
        messageHistory.add(message);
        log("Отправлено всем: " + message);

        for (ClientHandler client : new ArrayList<>(clients)) {
            client.sendMessage(message);
        }
    }

    private void sendPrivateMessage(String sender, String recipient, String message) {
        String privateMessage = "[ЛС] получено от " + sender + " : " + message;
        String logMessage = "ЛС от " + sender + " для " + recipient + ": " + message;

        log(logMessage);

        boolean recipientFound = false;
        for (ClientHandler client : new ArrayList<>(clients)) {
            if (client.getNickname().equalsIgnoreCase(recipient)) {
                client.sendMessage(privateMessage);
                recipientFound = true;
                break;
            }
        }

        for (ClientHandler client : new ArrayList<>(clients)) {
            if (client.getNickname().equalsIgnoreCase(sender)) {
                if (recipientFound) {
                    client.sendMessage("[Система] [ЛС] отправлено " + recipient + " : " + message);
                } else {
                    client.sendMessage("[Система] Пользователь " + recipient + " не найден");
                }
                break;
            }
        }
    }

    private class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String nickname;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public String getNickname() {
            return nickname;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                nickname = in.readLine();
                log("Клиент подключился: " + nickname + " (" + socket.getInetAddress() + ")");

                for (String message : messageHistory) {
                    out.println(message);
                }

                broadcastMessage("SYSTEM: " + nickname + " присоединился к чату");

                String message;
                while ((message = in.readLine()) != null) {
                    if (message.startsWith("@")) {
                        int spaceIndex = message.indexOf(' ');
                        if (spaceIndex > 1) {
                            String recipient = message.substring(1, spaceIndex).trim();
                            String privateMessage = message.substring(spaceIndex + 1).trim();

                            if (!privateMessage.isEmpty()) {
                                sendPrivateMessage(nickname, recipient, privateMessage);
                            }
                        }
                    } else {
                        String formattedMessage = nickname + ": " + message;
                        broadcastMessage(formattedMessage);
                    }
                }

            } catch (IOException e) {
                log("Ошибка с клиентом " + nickname + ": " + e.getMessage());
            } finally {
                disconnect();
            }
        }

        public void sendMessage(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        public void disconnect() {
            try {
                if (out != null) out.close();
                if (in != null) in.close();
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }

                clients.remove(this);
                if (nickname != null) {
                    broadcastMessage("SYSTEM: " + nickname + " покинул чат");
                    log("Клиент отключился: " + nickname);
                }
            } catch (IOException e) {
                log("Ошибка при отключении клиента: " + e.getMessage());
            }
        }
    }
}