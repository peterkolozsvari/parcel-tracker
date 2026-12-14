package hu.kolozsvaripeter.parceltracker.assistant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final AssistantService service;
    public AssistantController(AssistantService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<AssistantReply> ask(@RequestBody @Valid Question command, HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                service.ask(command.question().strip(), command.language(), request.getSession().getId()));
    }
    public record Question(@NotBlank @Size(max = 400) String question, @NotNull AssistantReply.Language language) {}
}
