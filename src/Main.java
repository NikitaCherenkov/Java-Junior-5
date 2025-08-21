import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("Меню:");
            System.out.println("1 - Запустить сервер");
            System.out.println("2 - Запустить клиент");
            System.out.println("0 - Выход");
            System.out.print("Выберите действие: ");

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {
                case 1:
                    startServer();
                    break;
                case 2:
                    startClient();
                    break;
                case 0:
                    scanner.close();
                    System.exit(0);
                    return;
                default:
                    System.out.println("Неверный выбор");
            }
        }
    }

    private static void startServer() {
        System.out.println("Запуск сервера");
        ChatServer server = new ChatServer();
        server.startServer();
    }

    private static void startClient() {
        System.out.println("Запуск клиента");
        ChatClient client = new ChatClient();
        client.startClient();
    }
}