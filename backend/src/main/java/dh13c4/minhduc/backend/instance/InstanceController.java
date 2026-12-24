package dh13c4.minhduc.backend.instance;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Giao dien hoi day de biet dang mo ban nao (SRS D7). */
@RestController
@RequestMapping("/api/instance")
public class InstanceController {

    private final InstanceName instance;

    public InstanceController(InstanceName instance) {
        this.instance = instance;
    }

    @GetMapping
    public InstanceResponse instance() {
        return new InstanceResponse(instance.label());
    }
}
