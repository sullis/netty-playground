package io.github.sullis.netty.playground;

import com.aayushatharva.brotli4j.Brotli4jLoader;
import com.aayushatharva.brotli4j.decoder.DirectDecompress;
import io.github.nettyplus.leakdetector.junit.NettyLeakDetectorExtension;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.client5.http.ssl.TrustAllStrategy;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Content-encoding matrix: every supported encoding, against every client flavor,
 * plus Accept-Encoding negotiation edge cases.
 */
@ExtendWith(NettyLeakDetectorExtension.class)
public class HttpCompressionTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Set<String> SUPPORTED = Set.of("gzip", "deflate", "br", "zstd");

    enum ClientType { APACHE, JDK_HTTP_1_1, JDK_HTTP_2 }

    record Result(int status, Optional<String> contentEncoding, String contentType, byte[] body) { }

    private static HttpServer server;

    @BeforeAll
    static void startServer() throws Exception {
        Brotli4jLoader.ensureAvailability();
        server = new HttpServer(NettyTransport.NIO);
        server.start();
    }

    @AfterAll
    static void stopServer() {
        server.stop();
    }

    // ---- matrix: encoding x client -------------------------------------------------------

    static Stream<Arguments> encodingByClient() {
        return SUPPORTED.stream().sorted().flatMap(enc ->
                Stream.of(ClientType.values()).map(client -> Arguments.of(enc, client)));
    }

    @ParameterizedTest(name = "{0} via {1}")
    @MethodSource("encodingByClient")
    void singleEncoding(String encoding, ClientType client) throws Exception {
        Result r = get(client, encoding);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.contentEncoding()).contains(encoding);
        assertThat(r.contentType()).startsWith("text/plain");
        assertThat(decode(encoding, r.body())).isEqualTo(TestConstants.CONTENT);
    }

    @ParameterizedTest(name = "no Accept-Encoding via {0}")
    @MethodSource("clients")
    void noAcceptEncodingHeaderMeansNoCompression(ClientType client) throws Exception {
        Result r = get(client, null);
        assertUncompressed(r);
    }

    static Stream<ClientType> clients() {
        return Stream.of(ClientType.values());
    }

    // ---- negotiation ---------------------------------------------------------------------

    @ParameterizedTest(name = "identity-ish: \"{0}\"")
    @ValueSource(strings = { "identity", "foo", "compress", "gzip;q=0", "gzip;q=0, deflate;q=0, br;q=0, zstd;q=0" })
    void noAcceptableEncodingYieldsUncompressedResponse(String acceptEncoding) throws Exception {
        assertUncompressed(get(ClientType.JDK_HTTP_1_1, acceptEncoding));
    }

    @ParameterizedTest(name = "multiple: \"{0}\"")
    @ValueSource(strings = {
        "gzip, deflate",
        "gzip, br, zstd",
        "zstd, br, gzip, deflate",
        "br;q=1.0, gzip;q=0.5",
        "gzip;q=0.1, zstd;q=0.9",
        "foo, gzip",
        " gzip , br "
    })
    void multipleEncodingsPicksOneOfferedAndBodyDecodes(String acceptEncoding) throws Exception {
        Result r = get(ClientType.JDK_HTTP_1_1, acceptEncoding);
        assertThat(r.status()).isEqualTo(200);
        String chosen = r.contentEncoding().orElseThrow(
                () -> new AssertionError("expected a compressed response for: " + acceptEncoding));
        assertThat(SUPPORTED).contains(chosen);
        assertThat(acceptEncoding.toLowerCase(Locale.ROOT)).contains(chosen);
        assertThat(decode(chosen, r.body())).isEqualTo(TestConstants.CONTENT);
    }

    /**
     * Characterization test: RFC 9110 says content codings are case-insensitive, but Netty's
     * HttpContentCompressor matches Accept-Encoding tokens case-sensitively, so "GZIP" gets no compression.
     * If this starts failing after a Netty upgrade, Netty fixed it; flip the assertion.
     */
    @ParameterizedTest(name = "upper-case token \"{0}\" is not matched (current Netty behavior)")
    @ValueSource(strings = { "GZIP", "Br", "ZSTD" })
    void upperCaseEncodingTokenIsNotMatched(String acceptEncoding) throws Exception {
        assertUncompressed(get(ClientType.JDK_HTTP_1_1, acceptEncoding));
    }

    @ParameterizedTest(name = "q-value excludes encoding: \"{0}\"")
    @MethodSource("qValueExclusions")
    void zeroQualityEncodingIsNeverChosen(String acceptEncoding, String excluded) throws Exception {
        Result r = get(ClientType.JDK_HTTP_1_1, acceptEncoding);
        assertThat(r.contentEncoding()).isNotEqualTo(Optional.of(excluded));
        assertThat(decode(r.contentEncoding().orElse(null), r.body())).isEqualTo(TestConstants.CONTENT);
    }

    static Stream<Arguments> qValueExclusions() {
        return Stream.of(
                Arguments.of("gzip;q=0, deflate", "gzip"),
                Arguments.of("br;q=0, gzip", "br"),
                Arguments.of("zstd;q=0, br;q=0, gzip", "zstd"));
    }

    @ParameterizedTest(name = "repeat requests on one connection via {0}")
    @MethodSource("clients")
    void repeatedRequestsKeepWorking(ClientType client) throws Exception {
        for (int i = 0; i < 5; i++) {
            Result r = get(client, "gzip");
            assertThat(decode("gzip", r.body())).isEqualTo(TestConstants.CONTENT);
        }
    }

    // ---- helpers -------------------------------------------------------------------------

    private static void assertUncompressed(Result r) {
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.contentEncoding()).isEmpty();
        assertThat(new String(r.body(), TestConstants.CHARSET)).isEqualTo(TestConstants.CONTENT);
    }

    private static String decode(String encoding, byte[] body) throws IOException {
        byte[] plain;
        if (encoding == null) {
            plain = body;
        } else {
            plain = switch (encoding) {
                case "gzip" -> new GZIPInputStream(new ByteArrayInputStream(body)).readAllBytes();
                case "deflate" -> new InflaterInputStream(new ByteArrayInputStream(body)).readAllBytes();
                case "br" -> DirectDecompress.decompress(body).getDecompressedData();
                case "zstd" -> com.github.luben.zstd.Zstd.decompress(body, 50_000);
                default -> throw new IllegalArgumentException("unknown encoding " + encoding);
            };
        }
        return new String(plain, TestConstants.CHARSET);
    }

    private static Result get(ClientType type, String acceptEncoding) throws Exception {
        return switch (type) {
            case APACHE -> getWithApache(acceptEncoding);
            case JDK_HTTP_1_1 -> getWithJdk(HttpClient.Version.HTTP_1_1, acceptEncoding);
            case JDK_HTTP_2 -> getWithJdk(HttpClient.Version.HTTP_2, acceptEncoding);
        };
    }

    private static Result getWithJdk(HttpClient.Version version, String acceptEncoding) throws Exception {
        HttpClient client = HttpUtil.createJdkHttpClient(version);
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(server.getDefaultUrl()))
                .timeout(TIMEOUT);
        if (acceptEncoding != null) {
            b.setHeader("Accept-Encoding", acceptEncoding);
        }
        HttpResponse<byte[]> resp = client.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
        return new Result(resp.statusCode(),
                resp.headers().firstValue("content-encoding"),
                resp.headers().firstValue("content-type").orElse(""),
                resp.body());
    }

    private static Result getWithApache(String acceptEncoding) throws Exception {
        var sslContext = SSLContextBuilder.create().loadTrustMaterial(TrustAllStrategy.INSTANCE).build();
        var socketFactory = SSLConnectionSocketFactoryBuilder.create()
                .setHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                .setSslContext(sslContext)
                .build();
        var connManager = PoolingHttpClientConnectionManagerBuilder.create()
                .setSSLSocketFactory(socketFactory)
                .build();
        try (CloseableHttpClient client = HttpClients.custom()
                .setConnectionManager(connManager)
                .disableContentCompression()
                .build()) {
            HttpGet get = new HttpGet(server.getDefaultUrl());
            if (acceptEncoding != null) {
                get.setHeader("Accept-Encoding", acceptEncoding);
            }
            return client.execute(get, resp -> new Result(
                    resp.getCode(),
                    Optional.ofNullable(resp.getFirstHeader("content-encoding")).map(h -> h.getValue()),
                    resp.getEntity().getContentType(),
                    EntityUtils.toByteArray(resp.getEntity())));
        }
    }
}
