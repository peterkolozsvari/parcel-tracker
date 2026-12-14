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

class GeminiTopicClientTest {
    final HttpClient http = mock(HttpClient.class);
    final JsonMapper json = JsonMapper.builder().build();
    final AssistantProperties properties = new AssistantProperties(true,"secret-key",30);
    final GeminiTopicClient client = new GeminiTopicClient(properties,json,http);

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
    @Test void requestUsesFixedHttpsEndpointHeaderKeyAndOnlyAllowedTopicHints() throws Exception {
        respond(200,response("{\"topic\":\"PROFILE\"}","STOP"));
        assertEquals(HelpTopic.PROFILE,client.select(List.of(HelpTopic.PROFILE,HelpTopic.LOGIN)));
        var request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        assertEquals(GeminiTopicClient.ENDPOINT,request.getValue().uri());
        assertNull(request.getValue().uri().getQuery());
        assertEquals("secret-key",request.getValue().headers().firstValue("x-goog-api-key").orElseThrow());
        assertEquals(8,request.getValue().timeout().orElseThrow().toSeconds());
        String body = body(request.getValue());
        assertTrue(body.contains("PROFILE"));
        assertTrue(body.contains("LOGIN"));
        assertFalse(body.contains("secret-key"));
        assertFalse(body.contains("tools"));
        assertTrue(body.contains("responseJsonSchema"));
        assertFalse(properties.toString().contains("secret-key"));
    }
    @Test void rateLimitsFailClosedWithoutRetryingOrChangingModel() throws Exception {
        respond(429,"private upstream failure");
        assertThrows(IOException.class,()->client.select(List.of(HelpTopic.LOGIN)));
        verify(http).send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
    }
    @Test void malformedBlockedOrInjectedResponsesAreRejected() throws Exception {
        for (String text : List.of("not json", "{\"topic\":\"https://evil.example\"}", "{\"topic\":\"PROFILE\"}", "{\"topic\":\"LOGIN\",\"url\":\"/admin/users\"}")) {
            respond(200,response(text,"STOP"));
            assertThrows(Exception.class,()->client.select(List.of(HelpTopic.LOGIN)));
        }
        respond(200,response("{\"topic\":\"LOGIN\"}","MAX_TOKENS"));
        assertThrows(IOException.class,()->client.select(List.of(HelpTopic.LOGIN)));
        respond(200,"{\"candidates\":[]}");
        assertThrows(IOException.class,()->client.select(List.of(HelpTopic.LOGIN)));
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
