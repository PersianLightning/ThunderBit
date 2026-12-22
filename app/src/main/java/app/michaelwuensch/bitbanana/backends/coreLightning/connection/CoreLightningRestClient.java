package app.michaelwuensch.bitbanana.backends.coreLightning.connection;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import app.michaelwuensch.bitbanana.backendConfigs.BackendConfig;
import app.michaelwuensch.bitbanana.backends.DefaultSingle;
import app.michaelwuensch.bitbanana.connection.BlindHostnameVerifier;
import app.michaelwuensch.bitbanana.connection.BlindTrustManager;
import app.michaelwuensch.bitbanana.connection.CaBlocklistTrustManager;
import app.michaelwuensch.bitbanana.connection.tor.TorManager;
import app.michaelwuensch.bitbanana.util.BBLog;
import app.michaelwuensch.bitbanana.util.PrefsUtil;
import app.michaelwuensch.bitbanana.util.RefConstants;
import app.michaelwuensch.bitbanana.util.RemoteConnectUtil;
import io.reactivex.rxjava3.core.Single;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Lightweight HTTP JSON-RPC helper for Core Lightning's clnrest plugin using Rune authentication.
 */
public class CoreLightningRestClient {

    private static final String LOG_TAG = CoreLightningRestClient.class.getSimpleName();
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient BASE_CLIENT = new OkHttpClient();

    public static class ClnRestNotConfiguredException extends IllegalStateException {
        public ClnRestNotConfiguredException(String message) {
            super(message);
        }
    }

    /**
     * Normalizes a CLN REST base URL:
     * - trims whitespace and strips trailing slashes
     * - adds http:// for .onion hosts or https:// otherwise when scheme is omitted
     * - validates via OkHttp HttpUrl
     *
     * @return normalized base URL without trailing slash, or null if invalid.
     */
    public static String normalizeBaseUrl(String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        String trimmed = rawUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.isEmpty()) {
            return null;
        }

        String lower = trimmed.toLowerCase(Locale.ROOT);
        String candidate;
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            candidate = trimmed;
        } else if (lower.contains("://")) {
            // Unsupported scheme
            return null;
        } else {
            String hostPart = trimmed.split("/", 2)[0];
            String hostOnly = hostPart;
            if (hostPart.startsWith("[")) {
                int closing = hostPart.indexOf(']');
                hostOnly = closing > 0 ? hostPart.substring(1, closing) : hostPart;
            } else {
                int colon = hostPart.indexOf(':');
                if (colon >= 0) {
                    hostOnly = hostPart.substring(0, colon);
                }
            }
            if (RemoteConnectUtil.isTorHostAddress(hostOnly)) {
                candidate = "http://" + trimmed;
            } else {
                candidate = "https://" + trimmed;
            }
        }

        HttpUrl parsed = HttpUrl.parse(candidate);
        if (parsed == null || parsed.host().isEmpty()) {
            return null;
        }
        return candidate;
    }

    public static boolean isOnionUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            return false;
        }
        String normalized = normalizeBaseUrl(rawUrl);
        if (normalized != null) {
            HttpUrl parsed = HttpUrl.parse(normalized);
            if (parsed != null) {
                return RemoteConnectUtil.isTorHostAddress(parsed.host());
            }
        }
        return rawUrl.toLowerCase(Locale.ROOT).contains(".onion");
    }

    /**
     * Invokes a CLN RPC method via clnrest: POST &lt;baseUrl&gt;/v1/&lt;method&gt; with Rune header.
     */
    public static Single<JsonElement> callRpc(BackendConfig config, String method, JsonObject params) {
        return DefaultSingle.createDefault(emitter -> {
            if (config == null || !config.hasClnRestConfig()) {
                emitter.onError(new ClnRestNotConfiguredException("CLN REST URL and Rune are not configured."));
                return;
            }

            String baseUrl = normalizeBaseUrl(config.getClnRestUrl());
            if (baseUrl == null) {
                emitter.onError(new IllegalArgumentException("Invalid CLN REST URL."));
                return;
            }

            HttpUrl parsedBase = HttpUrl.parse(baseUrl);
            if (parsedBase == null) {
                emitter.onError(new IllegalArgumentException("Invalid CLN REST URL."));
                return;
            }

            boolean isOnion = RemoteConnectUtil.isTorHostAddress(parsedBase.host());
            boolean wantsTor = isOnion || config.getUseTor() || PrefsUtil.isTorEnabled();
            TorManager torManager = TorManager.getInstance();
            boolean torRunning = torManager.isProxyRunning() && torManager.getSocksProxyPort() > 0;

            if (isOnion && !torRunning) {
                emitter.onError(new IOException("Tor is required to reach .onion CLN REST endpoint, but Tor is not running."));
                return;
            }

            boolean useTorProxy = wantsTor && torRunning;
            long timeoutSeconds = (long) PrefsUtil.getBackendTimeout() * (useTorProxy ? RefConstants.TOR_TIMEOUT_MULTIPLIER : 1L);

            OkHttpClient.Builder clientBuilder = BASE_CLIENT.newBuilder()
                    .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
                    .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
                    .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
                    .callTimeout(timeoutSeconds, TimeUnit.SECONDS);

            if (useTorProxy) {
                Proxy torProxy = new Proxy(Proxy.Type.SOCKS, new InetSocketAddress("127.0.0.1", torManager.getSocksProxyPort()));
                clientBuilder.proxy(torProxy);
            }

            if (parsedBase.isHttps()) {
                if (isOnion || !config.getClnRestVerifyCertificate()) {
                    try {
                        X509TrustManager blindTrustManager = new BlindTrustManager() {
                            @Override
                            public X509Certificate[] getAcceptedIssuers() {
                                return new X509Certificate[0];
                            }
                        };
                        SSLContext sslContext = SSLContext.getInstance("TLS");
                        sslContext.init(null, new TrustManager[]{blindTrustManager}, new SecureRandom());
                        clientBuilder.sslSocketFactory(sslContext.getSocketFactory(), blindTrustManager);
                        clientBuilder.hostnameVerifier(new BlindHostnameVerifier());
                    } catch (Exception e) {
                        BBLog.w(LOG_TAG, "Failed to initialize blind TLS context for CLN REST: " + e.getMessage());
                        emitter.onError(e);
                        return;
                    }
                } else {
                    clientBuilder.sslSocketFactory(CaBlocklistTrustManager.getSystemSocketFactory(), CaBlocklistTrustManager.getSystemInstance());
                }
            }

            String jsonBody = params != null ? params.toString() : "{}";
            Request request = new Request.Builder()
                    .url(baseUrl + "/v1/" + method)
                    .header("Rune", config.getClnRestRune().trim())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                    .build();

            BBLog.d(LOG_TAG, "CLN REST RPC call: " + method + " (tor=" + useTorProxy + ")");

            Call call = clientBuilder.build().newCall(request);
            emitter.setCancellable(call::cancel);

            try (Response response = call.execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    String errorMessage = extractErrorMessage(responseBody, response.code(), response.message());
                    BBLog.w(LOG_TAG, "CLN REST RPC " + method + " failed: " + errorMessage);
                    if (!emitter.isDisposed()) {
                        emitter.onError(new IOException(errorMessage));
                    }
                    return;
                }

                JsonElement parsed;
                if (responseBody.trim().isEmpty()) {
                    parsed = new JsonObject();
                } else {
                    try {
                        parsed = JsonParser.parseString(responseBody);
                    } catch (JsonSyntaxException e) {
                        BBLog.w(LOG_TAG, "CLN REST RPC " + method + " returned invalid JSON: " + e.getMessage());
                        if (!emitter.isDisposed()) {
                            emitter.onError(new IOException("Invalid JSON response from CLN REST.", e));
                        }
                        return;
                    }
                }

                if (!emitter.isDisposed()) {
                    emitter.onSuccess(parsed);
                }
            } catch (Exception e) {
                BBLog.w(LOG_TAG, "CLN REST RPC " + method + " error: " + e.getMessage());
                if (!emitter.isDisposed()) {
                    emitter.onError(e);
                }
            }
        });
    }

    private static String extractErrorMessage(String responseBody, int httpCode, String httpMessage) {
        if (responseBody != null && !responseBody.trim().isEmpty()) {
            try {
                JsonElement element = JsonParser.parseString(responseBody);
                if (element != null && element.isJsonObject()) {
                    JsonObject obj = element.getAsJsonObject();
                    String msg = (obj.has("message") && !obj.get("message").isJsonNull())
                            ? obj.get("message").getAsString()
                            : null;
                    String code = (obj.has("code") && !obj.get("code").isJsonNull())
                            ? obj.get("code").getAsString()
                            : null;
                    if (msg != null && !msg.isEmpty()) {
                        return (code != null && !code.isEmpty()) ? msg + " (code " + code + ")" : msg;
                    }
                    if (code != null && !code.isEmpty()) {
                        return "CLN REST error (code " + code + ")";
                    }
                }
            } catch (JsonSyntaxException ignored) {
            }
        }
        return "HTTP " + httpCode + (httpMessage != null && !httpMessage.isEmpty() ? " " + httpMessage : "");
    }
}
