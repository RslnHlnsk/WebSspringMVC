import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URLEncodedUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import java.io.InputStream;
import java.util.*;

public class Request {
    private String method;
    private String path; // без query
    private Map<String, String> headers;
    private InputStream body;

    private Map<String, String> queryParams; // новые

    public Request(String method, String path, Map<String, String> headers, InputStream body) {
        this.method = method;
        this.headers = headers;
        this.body = body;

        // Разделение path и query string
        int questionMarkIndex = path.indexOf('?');
        if (questionMarkIndex != -1) {
            this.path = path.substring(0, questionMarkIndex);
            String queryString = path.substring(questionMarkIndex + 1);
            // парсим query параметры
            this.queryParams = parseQueryParams(queryString);
        } else {
            this.path = path;
            this.queryParams = new HashMap<>();
        }
    }

    private Map<String, String> parseQueryParams(String queryString) {
        Map<String, String> params = new HashMap<>();
        if (queryString == null || queryString.isEmpty()) {
            return params;
        }

        List<NameValuePair> pairs = URLEncodedUtils.parse(queryString, StandardCharsets.UTF_8);
        for (NameValuePair pair : pairs) {
            params.put(pair.getName(), pair.getValue());
        }
        return params;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public InputStream getBody() {
        return body;
    }

    public String getQueryParam(String name) {
        return queryParams.get(name);
    }

    public Map<String, String> getQueryParams() {
        return Collections.unmodifiableMap(queryParams);
    }

    private Request parseRequest(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            throw new IOException("Empty request");
        }

        String[] parts = requestLine.split(" ");
        if (parts.length < 3) {
            throw new IOException("Invalid request line");
        }

        String method = parts[0];
        String url = parts[1]; // полный путь, возможно с query

        // читаем заголовки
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

        // читаем тело, если есть
        String bodyContent = null;
        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)) {
            String contentLengthStr = headers.get("Content-Length");
            if (contentLengthStr != null) {
                int contentLength;
                try {
                    contentLength = Integer.parseInt(contentLengthStr);
                } catch (NumberFormatException e) {
                    throw new IOException("Invalid Content-Length");
                }

                byte[] bodyBytes = new byte[contentLength];
                int totalRead = 0;
                while (totalRead < contentLength) {
                    int read = inputStream.read(bodyBytes, totalRead, contentLength - totalRead);
                    if (read == -1) {
                        break;
                    }
                    totalRead += read;
                }
                bodyContent = new String(bodyBytes);
            }
        }

        InputStream bodyStream = bodyContent != null ? new ByteArrayInputStream(bodyContent.getBytes()) : InputStream.nullInputStream();

        return new Request(method, url, headers, bodyStream);
    }
}