package github.soltaufintel.amalia.rest;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Consumer;

import org.apache.http.HttpHost;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpEntityEnclosingRequestBase;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.FileEntity;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.pmw.tinylog.Logger;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

/**
 * REST call via http
 */
public class REST {
    private final URI uri;
    private String authorization = null;
    private Consumer<CloseableHttpResponse> errorHandler = response -> {
        final int status = response.getStatusLine().getStatusCode();
        if (status == HttpStatus.SC_INTERNAL_SERVER_ERROR) {
            try {
                String entityStr = EntityUtils.toString(response.getEntity());
                Logger.debug("REST error response: " + entityStr);
                ErrorMessage msg = new Gson().fromJson(entityStr, ErrorMessage.class);
                if (msg != null) {
                    throw new RestException(msg, status);
                }
            } catch (JsonSyntaxException | IOException fallthru) {
            }
        }
        if (status < HttpStatus.SC_OK || status > 299) { // Status 2xx is okay.
            throw new RestStatusException(status);
        }
    };
    private CloseableHttpClient client = null;
    
    public REST(String url) {
        this(URI.create(url));
    }

    public REST(URI uri) {
        this.uri = uri;
    }
    
    public REST withAuthorization(String authorization) {
        REST rest = new REST(uri);
        rest.authorization = authorization;
        rest.errorHandler = errorHandler;
        rest.client = client;
        return rest;
    }
    
    public REST withAuthorizationAndErrorHandling(String authorization, Consumer<CloseableHttpResponse> errorHandler) {
        REST rest = new REST(uri);
        rest.authorization = authorization;
        rest.errorHandler = errorHandler;
        rest.client = client;
        return rest;
    }

    /**
     * Sets Authorization header with "Basic Base64{username:password}".
     * @param username or login
     * @param password or token
     * @return new REST instance
     */
    public REST withBasicAuthorization(String username, String password) {
        String creds = username + ":" + password;
        String authHeader = "Basic " + Base64.getEncoder().encodeToString(creds.getBytes(StandardCharsets.UTF_8));
        return withAuthorization(authHeader);
    }

    public REST withoutErrorHandling() {
        REST rest = new REST(uri);
        rest.authorization = authorization;
        rest.errorHandler = null;
        rest.client = client;
        return rest;
    }
    
    public REST withClient(CloseableHttpClient client) {
        REST rest = new REST(uri);
        rest.authorization = authorization;
        rest.errorHandler = errorHandler;
        rest.client = client;
        return rest;
    }

    public RestResponse get() {
        return doRequest(new HttpGet(uri));
    }
    
    public RestResponse post(String str) {
        return request(new HttpPost(uri), str);
    }
    public RestResponse post(String str, ContentType contentType) {
        return request(new HttpPost(uri), str, contentType);
    }
    public RestResponse post(Object object) {
        return request(new HttpPost(uri), object);
    }
    
    public RestResponse put(String str) {
        return request(new HttpPut(uri), str);
    }
    public RestResponse put(String str, ContentType contentType) {
        return request(new HttpPut(uri), str, contentType);
    }
    public RestResponse put(Object object) {
        return request(new HttpPut(uri), object);
    }
    
    public RestResponse patch(String str) {
        return request(new HttpPatch(uri), str);
    }
    public RestResponse patch(String str, ContentType contentType) {
        return request(new HttpPatch(uri), str, contentType);
    }
    public RestResponse patch(Object object) {
        return request(new HttpPatch(uri), object);
    }
    
    public RestResponse delete() {
        return doRequest(new HttpDelete(uri));
    }
    
    /**
     * Upload a .zip file.
     * content type: APPLICATION_OCTET_STREAM,
     * verb: POST
     * @param zipFile -
     */
    public void uploadZip(File zipFile) {
        HttpPost request = new HttpPost(uri);
        request.setEntity(new FileEntity(zipFile, ContentType.APPLICATION_OCTET_STREAM));
        doRequest(request).close();
    }
    
    protected RestResponse request(HttpEntityEnclosingRequestBase request, String str) {
        return request(request, str, null);
    }

    /**
     * @param request -
     * @param str data, often JSON string
     * @param contentType can be null, see json_utf8() and json_cp1252()
     * @return RestResponse
     */
    protected RestResponse request(HttpEntityEnclosingRequestBase request, String str, ContentType contentType) {
        request.setEntity(new StringEntity(str, contentType));
        return doRequest(request);
    }

    /**
     * Content-Type: getJsonContentType() will be used, default: "application/json"
     * @param request -
     * @param object will be converted to JSON
     * @return RestResponse
     */
    protected RestResponse request(HttpEntityEnclosingRequestBase request, Object object) {
        return request(request, new Gson().toJson(object), getJsonContentType());
    }
    
    /**
     * You may want to set the content type to <code>ContentType.create("application/json", Charset.forName("cp1252"))</code>
     * @return JSON content type
     */
    protected ContentType getJsonContentType() {
        return ContentType.create("application/json");
    }
    
    protected RestResponse doRequest(HttpRequestBase request) {
        initRequest(request);
        CloseableHttpClient httpClient = client == null ? createClient() : client;
        CloseableHttpResponse response;
        try {
            response = httpClient.execute(new HttpHost(uri.getHost(), uri.getPort(), uri.getScheme()),
                    request, HttpClientContext.create());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        if (errorHandler != null) {
            errorHandler.accept(response);
        }
        return new RestResponse(response, client == null ? httpClient : null);
    }
    
    protected void initRequest(HttpRequestBase request) {
        if (authorization != null) {
            request.setHeader("Authorization", authorization);
        }
    }

    protected CloseableHttpClient createClient() {
        return HttpClients.custom().build();
    }

    public static String get(String url) {
        return new REST(url).get().response();
    }
    
    public static void post(String url, Object data) {
        new REST(url).post(data).close();
    }
    
    public static void post_cp1252(String url, Object data) {
        new REST(url) {
            @Override
            protected ContentType getJsonContentType() {
                return json_cp1252();
            }
        }.post(data).close();
    }
    
    public static void put(String url, Object data) {
        new REST(url).put(data).close();
    }
    
    public static void put_cp1252(String url, Object data) {
        new REST(url) {
            @Override
            protected ContentType getJsonContentType() {
                return json_cp1252();
            }
        }.put(data).close();
    }
    
    public static void patch(String url, Object data) {
        new REST(url).patch(data).close();
    }
    
    public static void delete(String url) {
        new REST(url).delete().close();
    }
    
    public static ContentType json_cp1252() {
        return ContentType.create("application/json", Charset.forName("cp1252"));
    }
    
    /**
     * @return ContentType.APPLICATION_JSON
     */
    public static ContentType json_utf8() {
        return ContentType.APPLICATION_JSON;
    }

    /**
     * Retrieve JSON UTF-8 data with GET.
     * @param url -
     * @return UTF-8 String response
     */
    public static String utf8_get(String url) {
        return utf8_get(url, null);
    }
    
    /**
     * Call GET and retrieve JSON UTF-8 response.
     * @param url -
     * @param token Authorization Bearer token, can be null
     * @return UTF-8 String response
     */
    public static String utf8_get(String url, String token) {
        return auth_AcceptJSON(url, token)
            .get()
            .response(StandardCharsets.UTF_8);
    }

    /**
     * Call DELETE and retrieve JSON UTF-8 response.
     * @param url -
     * @param token Authorization Bearer token, can be null
     * @return UTF-8 String response
     */
    public static String utf8_delete(String url, String token) {
        return auth_AcceptJSON(url, token)
            .delete()
            .response(StandardCharsets.UTF_8);
    }

    /**
     * POST JSON data and retrieve JSON response. Everything in UTF-8.
     * @param url -
     * @param token Authorization Bearer token, can be null
     * @param body UTF-8 String body
     * @return UTF-8 String response
     */
    public static String utf8_post(String url, String token, String body) {
        return auth_AcceptJSON(url, token)
            .post(body, ContentType.APPLICATION_JSON) // "Content-Type"="application/json", UTF-8
            .response(StandardCharsets.UTF_8);
    }
    
    /**
     * PUT JSON data and retrieve JSON response. Everything in UTF-8.
     * @param url -
     * @param token Authorization Bearer token, can be null
     * @param body UTF-8 String body
     * @return UTF-8 String response
     */
    public static String utf8_put(String url, String token, String body) {
        return auth_AcceptJSON(url, token)
            .put(body, ContentType.APPLICATION_JSON) // "Content-Type"="application/json", UTF-8
            .response(StandardCharsets.UTF_8);
    }
    
    /**
     * PATCH JSON data and retrieve JSON response. Everything in UTF-8.
     * @param url -
     * @param token Authorization Bearer token, can be null
     * @param body UTF-8 String body
     * @return UTF-8 String response
     */
    public static String utf8_patch(String url, String token, String body) {
        return auth_AcceptJSON(url, token)
            .patch(body, ContentType.APPLICATION_JSON) // "Content-Type"="application/json", UTF-8
            .response(StandardCharsets.UTF_8);
    }
    
    private static REST auth_AcceptJSON(String url, String token) {
        return new REST(url) {
            @Override
            protected void initRequest(HttpRequestBase request) {
                if (token != null) {
                    request.addHeader("Authorization", "Bearer " + token);
                }
                request.addHeader("Accept", "application/json");
            };
        };
    }

    public void setErrorHandler(Consumer<CloseableHttpResponse> errorHandler) {
        this.errorHandler = errorHandler;
    }
}
