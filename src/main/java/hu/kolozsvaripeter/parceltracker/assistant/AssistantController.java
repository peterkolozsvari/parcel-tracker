package hu.kolozsvaripeter.parceltracker.assistant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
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
                service.ask(command.question().strip(), command.language(), request.getSession().getId(), command.history() == null ? List.of() : command.history()));
    }
    public record Question(@NotBlank @Size(max = 400) String question, @NotNull AssistantReply.Language language,
                           @Size(max = 6) List<@NotNull @Valid AssistantTurn> history) {
        @AssertTrue(message = "History must contain alternating user and assistant pairs")
        public boolean isHistoryValid() {
            if (history == null) return true;
            if (history.size() % 2 != 0) return false;
            for (int i = 0; i < history.size(); i++) {
                if (history.get(i) == null || history.get(i).role() != (i % 2 == 0 ? AssistantTurn.Role.USER : AssistantTurn.Role.ASSISTANT)) return false;
            }
            return true;
        }
    }
}
