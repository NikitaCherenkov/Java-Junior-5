import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ChatClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private JFrame frame;
    private JTextArea messageArea;
    private JTextField inputField;
    private JTextField nicknameField;
    private JButton connectButton;
    private JButton sendButton;
    private boolean isConnected = false;
    private String currentNickname;

    public ChatClient() {
        createGUI();
    }

    private void createGUI() {
        frame = new JFrame("Chat Client");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(500, 400);
        frame.setLayout(new BorderLayout());

        JPanel connectPanel = new JPanel(new FlowLayout());
        connectPanel.add(new JLabel("Никнейм:"));
        nicknameField = new JTextField(15);
        connectPanel.add(nicknameField);
        connectButton = new JButton("Подключиться");
        connectPanel.add(connectButton);

        messageArea = new JTextArea();
        messageArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(messageArea);

        JPanel inputPanel = new JPanel(new BorderLayout());
        JLabel hintLabel = new JLabel("Личное сообщение: @никнейм сообщение");
        hintLabel.setForeground(Color.GRAY);
        hintLabel.setFont(new Font("Arial", Font.ITALIC, 10));

        inputField = new JTextField();
        inputField.setEnabled(false);
        sendButton = new JButton("Отправить");
        sendButton.setEnabled(false);

        JPanel inputContainer = new JPanel(new BorderLayout());
        inputContainer.add(hintLabel, BorderLayout.NORTH);
        inputContainer.add(inputField, BorderLayout.CENTER);
        inputContainer.add(sendButton, BorderLayout.EAST);

        inputPanel.add(inputContainer, BorderLayout.CENTER);

        frame.add(connectPanel, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);
        frame.add(inputPanel, BorderLayout.SOUTH);

        connectButton.addActionListener(e -> toggleConnection());
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });
    }

    private void toggleConnection() {
        if (isConnected) {
            disconnect();
        } else {
            connect();
        }
    }

    private void connect() {
        String nickname = nicknameField.getText().trim();
        if (nickname.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Введите никнейм");
            return;
        }

        if (nickname.contains(" ")) {
            JOptionPane.showMessageDialog(frame, "Никнейм не должен содержать пробелов");
            return;
        }

        currentNickname = nickname;

        new Thread(() -> {
            try {
                int port = 33333;
                socket = new Socket("localhost", port);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                out.println(nickname);

                isConnected = true;
                SwingUtilities.invokeLater(() -> {
                    connectButton.setText("Отключиться");
                    nicknameField.setEnabled(false);
                    inputField.setEnabled(true);
                    sendButton.setEnabled(true);
                    messageArea.append("Подключено к серверу\n");
                    messageArea.append("Для отправки личного сообщения введите: @никнейм ваше_сообщение\n");
                });

                String message;
                while ((message = in.readLine()) != null) {
                    String finalMessage = message;
                    SwingUtilities.invokeLater(() -> {
                        messageArea.append(finalMessage + "\n");
                        messageArea.setCaretPosition(messageArea.getDocument().getLength());
                    });
                }

            } catch (ConnectException e) {
                SwingUtilities.invokeLater(() -> {
                    messageArea.append("Не удалось подключиться к серверу\n");
                });
            } catch (IOException e) {
                if (isConnected) {
                    SwingUtilities.invokeLater(() -> {
                        messageArea.append("Ошибка соединения: " + e.getMessage() + "\n");
                    });
                }
            } finally {
                disconnect();
            }
        }).start();
    }

    private void disconnect() {
        isConnected = false;
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
        }

        SwingUtilities.invokeLater(() -> {
            connectButton.setText("Подключиться");
            nicknameField.setEnabled(true);
            inputField.setEnabled(false);
            sendButton.setEnabled(false);
            messageArea.append("Отключено от сервера\n");
        });
    }

    private void sendMessage() {
        String message = inputField.getText().trim();
        if (!message.isEmpty() && out != null) {
            if (message.startsWith("@")) {
                int spaceIndex = message.indexOf(' ');
                if (spaceIndex > 1) {
                    String recipient = message.substring(1, spaceIndex).trim();
                    if (recipient.equalsIgnoreCase(currentNickname)) {
                        messageArea.append("[Система] Нельзя отправить ЛС себе\n");
                        inputField.setText("");
                        return;
                    }
                }
            }

            out.println(message);
            inputField.setText("");
        }
    }

    public void startClient() {
        frame.setVisible(true);
    }
}