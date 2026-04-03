package util;

import config.ApiConfig;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public class HttpUtil {

	private static final HttpClient client = HttpClient.newBuilder()
	        .connectTimeout(Duration.ofSeconds(10))
	        .sslContext(createTrustAllSSLContext())
	        .sslParameters(trustAllSslParameters()) 
	        .build();

    private static HttpRequest.Builder base(String endpoint) {
        var b = HttpRequest.newBuilder()
                .uri(URI.create(ApiConfig.BASE_URL + endpoint))
                .header("Content-Type", "application/json");
        if (ApiConfig.token != null)
            b.header("Cookie", "token=" + ApiConfig.token);
        return b;
    }

    public static HttpResponse<String> get(String ep) throws IOException, InterruptedException {
        return client.send(base(ep).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    public static HttpResponse<String> post(String ep, String body) throws IOException, InterruptedException {
        return client.send(base(ep).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    public static HttpResponse<String> postPublic(String ep, String body) throws IOException, InterruptedException {
        return client.send(
                HttpRequest.newBuilder()
                        .uri(URI.create(ApiConfig.BASE_URL + ep))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    public static HttpResponse<String> put(String ep, String body) throws IOException, InterruptedException {
        return client.send(base(ep).PUT(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    public static HttpResponse<String> delete(String ep) throws IOException, InterruptedException {
        return client.send(base(ep).DELETE().build(), HttpResponse.BodyHandlers.ofString());
    }
    
    private static javax.net.ssl.SSLContext createTrustAllSSLContext() {
        try {
            javax.net.ssl.TrustManager[] trustAll = new javax.net.ssl.TrustManager[]{
                new javax.net.ssl.X509ExtendedTrustManager() {
                    public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[0]; }
                    public void checkClientTrusted(java.security.cert.X509Certificate[] c, String a) {}
                    public void checkServerTrusted(java.security.cert.X509Certificate[] c, String a) {}
                    public void checkClientTrusted(java.security.cert.X509Certificate[] c, String a, java.net.Socket s) {}
                    public void checkServerTrusted(java.security.cert.X509Certificate[] c, String a, java.net.Socket s) {}
                    public void checkClientTrusted(java.security.cert.X509Certificate[] c, String a, javax.net.ssl.SSLEngine e) {}
                    public void checkServerTrusted(java.security.cert.X509Certificate[] c, String a, javax.net.ssl.SSLEngine e) {}
                }
            };
            javax.net.ssl.SSLContext sc = javax.net.ssl.SSLContext.getInstance("TLS");
            sc.init(null, trustAll, new java.security.SecureRandom());
            return sc;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    private static javax.net.ssl.SSLParameters trustAllSslParameters() {
        javax.net.ssl.SSLParameters params = new javax.net.ssl.SSLParameters();
        params.setEndpointIdentificationAlgorithm("");  // désactive la vérification hostname
        return params;
    }
}
