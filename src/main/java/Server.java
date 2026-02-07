import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private final Map<String, Map<String, Handler>> handlers = new HashMap<>();
    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public Server() {

    }

    public void addHandler(String method, String path, Handler handler) {
        // Обеспечиваем потокобезопасность
        handlers.computeIfAbsent(method.toUpperCase(), k -> new ConcurrentHashMap<>())
                .put(path, handler);
    }

    /**
     * Запуск сервера old- версия
     */
    public void listen(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Server is listening on port " + port);
        while (running) {
            Socket socket = serverSocket.accept();
            // Обработка каждого клиента в отдельном потоке
            new Thread(() -> handleClient(socket)).start();
        }
    }

    // Остановка сервера.
    public void stop() throws IOException {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
    }

    public void start(int port) throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                handleClient(socket);
            }
        }
    }

    /**
     * Обработка клиента.
     */
    private void handleClient(Socket socket) {
        try (socket;
             BufferedInputStream inputStream = new BufferedInputStream(socket.getInputStream());
             BufferedOutputStream outputStream = new BufferedOutputStream(socket.getOutputStream())) {

            // Парсим запрос
            Request request = parseRequest(inputStream);

            // хендлер по методу и пути
            Handler handler = getHandler(request.getMethod(), request.getPath());

            if (handler != null) {
                handler.handle(request, outputStream);
            } else {
                // Обработка 404
                String response = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n";
                outputStream.write(response.getBytes());
            }
            outputStream.flush();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Handler getHandler(String method, String path) {
        Map<String, Handler> methodHandlers = handlers.get(method.toUpperCase());
        if (methodHandlers != null) {
            return methodHandlers.get(path);
        }
        return null;
    }

    private Request parseRequest(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

        // Читаем строку запроса
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            throw new IOException("Empty request");
        }

        String[] parts = requestLine.split(" ");
        if (parts.length < 3) {
            throw new IOException("Invalid request line");
        }

        String method = parts[0];
        String path = parts[1];

        // Читаем заголовки
        Map<String, String> headers = new HashMap<>();
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonPos = line.indexOf(":");
            if (colonPos != -1) {
                String headerName = line.substring(0, colonPos).trim();
                String headerValue = line.substring(colonPos + 1).trim();
                headers.put(headerName, headerValue);
            }
        }

        // Читаем тело, если есть
        String body = null;
        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)) {
            String contentLengthStr = headers.get("Content-Length");
            if (contentLengthStr != null) {
                int contentLength = Integer.parseInt(contentLengthStr);
                byte[] bodyBytes = new byte[contentLength];
                int totalRead = 0;
                while (totalRead < contentLength) {
                    int read = inputStream.read(bodyBytes, totalRead, contentLength - totalRead);
                    if (read == -1) break;
                    totalRead += read;
                }
                body = new String(bodyBytes);
            }
        }

        return new Request(
                method,
                path,
                headers,
                body != null ? new ByteArrayInputStream(body.getBytes()) : InputStream.nullInputStream()
        );
    }

    // Метод регистрации обработчиков
    public void registerHandler(String method, String path, Handler handler) {
        handlers.computeIfAbsent(method.toUpperCase(), k -> new HashMap<>()).put(path, handler);
    }
}