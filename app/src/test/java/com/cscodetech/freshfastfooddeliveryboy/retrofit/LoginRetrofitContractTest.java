package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.google.gson.JsonObject;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicReference;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Verifies Retrofit login call matches the working curl contract.
 */
public class LoginRetrofitContractTest {

    private String previousBaseUrl;

    @Before
    public void setUp() {
        previousBaseUrl = APIClient.baseUrl;
        APIClient.resetForTests();
    }

    @After
    public void tearDown() {
        APIClient.resetForTests();
        APIClient.baseUrl = previousBaseUrl;
    }

    @Test
    public void login_postsJsonToRapiLoginPhp_likeCurl() throws Exception {
        AtomicReference<Request> captured = new AtomicReference<>();

        String successJson = "{"
                + "\"ResponseCode\":\"200\","
                + "\"Result\":\"true\","
                + "\"ResponseMsg\":\"Login Successfully\","
                + "\"token\":\"synthetic-session-token-001\","
                + "\"currency\":\"$\","
                + "\"rider\":{\"id\":\"10\",\"name\":\"Test\",\"mobile\":\"correo@correo.com\",\"status\":\"1\"}"
                + "}";

        UserService service = createService(captured, successJson);

        JsonObject body = LoginApi.buildRequestBody("correo@correo.com", "1234", "test-postman");
        Response<JsonObject> response = service.getLogin(body).execute();

        assertTrue(response.isSuccessful());
        assertNotNull(response.body());
        assertEquals("true", response.body().get("Result").getAsString());
        assertTrue(LoginApi.isSuccess(LoginApi.parseResponse(response.body())));

        Request recorded = captured.get();
        assertNotNull(recorded);
        assertEquals("POST", recorded.method());
        assertEquals("/rapi/login.php", recorded.url().encodedPath());
        assertEquals("application/json", recorded.header("Accept"));
        assertNotNull(recorded.body());
        assertNotNull(recorded.body().contentType());
        assertEquals("application/json; charset=UTF-8", recorded.body().contentType().toString());

        Buffer buffer = new Buffer();
        recorded.body().writeTo(buffer);
        String sent = buffer.readUtf8();
        assertTrue(sent.contains("\"mobile\":\"correo@correo.com\""));
        assertTrue(sent.contains("\"password\":\"1234\""));
        assertTrue(sent.contains("\"imei\":\"test-postman\""));
    }

    @Test
    public void login_withPhone_3155421552_sendsCorrectPayload_andHandlesRejection() throws Exception {
        AtomicReference<Request> captured = new AtomicReference<>();
        UserService service = createService(
                captured,
                "{\"ResponseCode\":\"401\",\"Result\":\"false\",\"ResponseMsg\":\"Something Went Wrong!\"}"
        );

        JsonObject body = LoginApi.buildRequestBody("3155421552", "1234", "test-imei");
        Response<JsonObject> response = service.getLogin(body).execute();

        assertTrue(response.isSuccessful());
        assertNotNull(response.body());
        assertEquals("401", response.body().get("ResponseCode").getAsString());
        assertEquals("false", response.body().get("Result").getAsString());
        assertEquals("Something Went Wrong!", response.body().get("ResponseMsg").getAsString());
        assertTrue(!LoginApi.isSuccess(LoginApi.parseResponse(response.body())));

        Request recorded = captured.get();
        assertNotNull(recorded);
        assertEquals("POST", recorded.method());
        assertEquals("/rapi/login.php", recorded.url().encodedPath());

        Buffer buffer = new Buffer();
        assertNotNull(recorded.body());
        recorded.body().writeTo(buffer);
        String sent = buffer.readUtf8();
        assertTrue(sent.contains("\"mobile\":\"3155421552\""));
        assertTrue(sent.contains("\"password\":\"1234\""));
        assertTrue(sent.contains("\"imei\":\"test-imei\""));
    }

    @Test
    public void login_http200WithResultFalse_isParsedAsRejection() throws Exception {
        AtomicReference<Request> captured = new AtomicReference<>();
        UserService service = createService(
                captured,
                "{\"ResponseCode\":\"401\",\"Result\":\"false\",\"ResponseMsg\":\"Something Went Wrong!\"}"
        );

        JsonObject body = LoginApi.buildRequestBody("3155421552", "1234", "test-imei");
        Response<JsonObject> response = service.getLogin(body).execute();

        assertTrue(response.isSuccessful());
        assertNotNull(response.body());
        assertEquals("false", response.body().get("Result").getAsString());
        assertTrue(!LoginApi.isSuccess(LoginApi.parseResponse(response.body())));
    }

    @Test
    public void login_withoutToken_isRejectedAsIncompleteSession() throws Exception {
        AtomicReference<Request> captured = new AtomicReference<>();
        String noTokenJson = "{"
                + "\"ResponseCode\":\"200\","
                + "\"Result\":\"true\","
                + "\"ResponseMsg\":\"Login Successfully\","
                + "\"rider\":{\"id\":\"10\",\"name\":\"Test\",\"mobile\":\"correo@correo.com\",\"status\":\"1\"}"
                + "}";
        UserService service = createService(captured, noTokenJson);
        JsonObject body = LoginApi.buildRequestBody("correo@correo.com", "1234", "test-postman");
        Response<JsonObject> response = service.getLogin(body).execute();

        assertTrue(response.isSuccessful());
        assertNotNull(response.body());
        assertTrue(!LoginApi.isSuccess(LoginApi.parseResponse(response.body())));
    }

    private static UserService createService(AtomicReference<Request> captured, String responseJson) {
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request request = chain.request().newBuilder()
                            .header("Accept", "application/json")
                            .build();
                    captured.set(request);
                    return new okhttp3.Response.Builder()
                            .request(request)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(ResponseBody.create(responseJson, MediaType.get("application/json")))
                            .build();
                })
                .build();

        return new Retrofit.Builder()
                .baseUrl("https://delivery-test1.switchs.co/")
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
                .create(UserService.class);
    }
}
