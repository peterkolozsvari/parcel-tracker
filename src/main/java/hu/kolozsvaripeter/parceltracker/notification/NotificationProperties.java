package hu.kolozsvaripeter.parceltracker.notification;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import java.net.URI;

@Validated
@ConfigurationProperties("app.notifications")
public record NotificationProperties(@NotBlank @Email String from, URI frontendBaseUrl) {
    public NotificationProperties {
        if (frontendBaseUrl == null || frontendBaseUrl.getHost() == null
                || !("https".equals(frontendBaseUrl.getScheme()) || "http".equals(frontendBaseUrl.getScheme()))
                || frontendBaseUrl.getUserInfo() != null || frontendBaseUrl.getQuery() != null || frontendBaseUrl.getFragment() != null) {
            throw new IllegalArgumentException("Frontend base URL must be an absolute HTTP(S) URL without credentials, query or fragment");
        }
    }
    public String frontendLink(String path) {
        return frontendBaseUrl.toString().replaceAll("/+$", "") + path;
    }
}
