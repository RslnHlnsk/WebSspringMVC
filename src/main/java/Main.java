import java.io.BufferedOutputStream;

public class Main {
    public static void main(String[] args) throws Exception {
        final Server server = new Server();

        // добавление обработчиков
        server.addHandler("GET", "/messages", (request, responseStream) -> {
            String responseBody = "GET /messages handler response";
            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Length: " + responseBody.length() + "\r\n" +
                    "\r\n" +
                    responseBody;
            responseStream.write(response.getBytes());
        });

        server.addHandler("POST", "/messages", (request, responseStream) -> {
            // например, читаем тело POST-запроса
            String body = new String(request.getBody().readAllBytes());
            String responseBody = "Received POST /messages with body: " + body;
            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Length: " + responseBody.length() + "\r\n" +
                    "\r\n" +
                    responseBody;
            responseStream.write(response.getBytes());
        });

        //server.listen(9999);

        // Регистрация GET обработчика по пути "/hello"
        server.registerHandler("GET", "/hello", (request, responseStream) -> {
            String body = "Hello, World!";
            String responseHeaders = "HTTP/1.1 200 OK\r\n" +
                    "Content-Length: " + body.length() + "\r\n" +
                    "Content-Type: text/plain\r\n\r\n";
            responseStream.write(responseHeaders.getBytes());
            responseStream.write(body.getBytes());
        });

        // Регистрация POST обработчика по пути "/echo"
        server.registerHandler("POST", "/echo", (request, responseStream) -> {
            String bodyContent = new String(request.getBody().readAllBytes());
            String responseHeaders = "HTTP/1.1 200 OK\r\n" +
                    "Content-Length: " + bodyContent.length() + "\r\n" +
                    "Content-Type: text/plain\r\n\r\n";
            responseStream.write(responseHeaders.getBytes());
            responseStream.write(bodyContent.getBytes());
        });

        // Запуск сервера
        server.start(9999);
    }
}