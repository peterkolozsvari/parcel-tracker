package hu.kolozsvaripeter.parceltracker.assistant;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;
import java.io.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeminiHelpClientTest {
    final HttpClient http = mock(HttpClient.class);
    final JsonMapper json = JsonMapper.builder().build();
    final AssistantProperties properties = new AssistantProperties(true,"secret-key",30);
    final GeminiHelpClient client = new GeminiHelpClient(properties,json,http);

    @SuppressWarnings("unchecked")
    void respond(int status, String body) throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        when(http.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(response);
    }
    String response(String text, String finish) {
        return json.writeValueAsString(java.util.Map.of("candidates", List.of(java.util.Map.of("finishReason",finish,"content", java.util.Map.of("parts",List.of(java.util.Map.of("text",text)))))));
    }
    @Test void sendsActualQuestionHistoryAndPublicGuideAndReturnsNewlyGeneratedAnswer() throws Exception {
        respond(200,response("{\"answer\":\"Open your profile to edit the saved pickup address.\",\"topics\":[\"PROFILE\"]}","STOP"));
        var history=List.of(new AssistantTurn(AssistantTurn.Role.USER,"Where can I change it?"),new AssistantTurn(AssistantTurn.Role.ASSISTANT,"Which detail do you mean?"));
        var reply=client.answer("My pickup address",AssistantReply.Language.EN,history);
        assertEquals("Open your profile to edit the saved pickup address.",reply.answer());
        assertEquals("/my-profile",reply.links().getFirst().path());
        assertEquals(AssistantReply.Source.AI,reply.source());
        var request=ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        var payload=json.readTree(body(request.getValue()));
        assertEquals("My pickup address",payload.path("contents").path(2).path("parts").path(0).path("text").asText());
        assertEquals("model",payload.path("contents").path(1).path("role").asText());
        assertTrue(payload.path("systemInstruction").toString().contains("public guide".toUpperCase()));
        assertEquals(GeminiHelpClient.ENDPOINT,request.getValue().uri());
        assertEquals("secret-key",request.getValue().headers().firstValue("x-goog-api-key").orElseThrow());
        assertFalse(body(request.getValue()).contains("secret-key"));
        assertFalse(payload.has("tools")); assertFalse(properties.toString().contains("secret-key"));
    }
    @Test void naturalGreetingCanHaveNoNavigationLinks() throws Exception {
        respond(200,response("{\"answer\":\"Szia! Miben segíthetek?\",\"topics\":[]}","STOP"));
        var reply=client.answer("Szia",AssistantReply.Language.HU,List.of());
        assertTrue(reply.links().isEmpty()); assertEquals("Szia! Miben segíthetek?",reply.answer());
    }
    @Test void quotaFailureDoesNotRetryOrChooseAPaidModel() throws Exception {
        respond(429,"private failure");
        assertThrows(IOException.class,()->client.answer("hello",AssistantReply.Language.EN,List.of()));
        verify(http).send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
    }
    @Test void providerHttpStatusIsPreservedWithoutTheResponseBody() throws Exception {
        for (int status : List.of(400, 401, 403, 404, 429, 500, 503)) {
            respond(status, "private upstream response including secret-key");
            var failure = assertThrows(AssistantProviderException.class,
                () -> client.answer("private question", AssistantReply.Language.EN, List.of()));
            assertEquals(AssistantProviderException.Failure.HTTP_ERROR, failure.failure());
            assertEquals(status, failure.httpStatus());
            assertEquals("HTTP_ERROR", failure.getMessage());
            assertNull(failure.getCause());
        }
    }
    @Test void tokenLimitAndMalformedOutputHaveSeparateSafeDiagnostics() throws Exception {
        respond(200, response("private incomplete output", "MAX_TOKENS"));
        var limited = assertThrows(AssistantProviderException.class,
            () -> client.answer("hi", AssistantReply.Language.EN, List.of()));
        assertEquals(AssistantProviderException.Failure.TOKEN_LIMIT, limited.failure());
        respond(200, "private malformed output secret-key");
        var invalid = assertThrows(AssistantProviderException.class,
            () -> client.answer("hi", AssistantReply.Language.EN, List.of()));
        assertEquals(AssistantProviderException.Failure.INVALID_RESPONSE, invalid.failure());
        assertNull(invalid.getCause());
        assertEquals("INVALID_RESPONSE", invalid.getMessage());
    }
    @Test void invalidTextAndNonAllowlistedLinksAreRejected() throws Exception {
        for(String text:List.of("not json", "{\"answer\":\"hello\",\"topics\":[\"/admin/users\"]}",
            "{\"answer\":\"https://evil.example\",\"topics\":[]}","{\"answer\":\"<script>alert(1)</script>\",\"topics\":[]}",
            "{\"answer\":12,\"topics\":[]}","{\"answer\":\"hello\",\"topics\":[],\"url\":\"/admin/users\"}")) {
            respond(200,response(text,"STOP"));
            assertThrows(Exception.class,()->client.answer("hello",AssistantReply.Language.EN,List.of()));
        }
        respond(200,response("{\"answer\":\"hello\",\"topics\":[]}","MAX_TOKENS"));
        assertThrows(IOException.class,()->client.answer("hello",AssistantReply.Language.EN,List.of()));
    }
    private String body(HttpRequest request) throws Exception {
        var result = new CompletableFuture<String>(); var bytes = new ByteArrayOutputStream();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            public void onSubscribe(Flow.Subscription subscription) {subscription.request(Long.MAX_VALUE);}
            public void onNext(ByteBuffer buffer) {byte[] value=new byte[buffer.remaining()];buffer.get(value);bytes.writeBytes(value);}
            public void onError(Throwable error) {result.completeExceptionally(error);}
            public void onComplete() {result.complete(bytes.toString(StandardCharsets.UTF_8));}
        });
        return result.get(2,TimeUnit.SECONDS);
    }
}
