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

        server.listen(9999);
    }
}