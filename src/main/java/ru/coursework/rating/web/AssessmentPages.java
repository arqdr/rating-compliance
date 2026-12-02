package ru.coursework.rating.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.RedirectView;
import ru.coursework.rating.domain.Descriptor;
import ru.coursework.rating.service.AssessmentService;

import java.util.EnumMap;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static ru.coursework.rating.domain.Assessment.*;

@Controller
public class AssessmentPages {
    private final AssessmentService service;

    public AssessmentPages(AssessmentService service) { this.service = service; }

    @GetMapping("/")
    public String home() { return "home"; }

    @GetMapping("/check")
    public String form(@RequestParam(defaultValue = "apple-global") String profile, Model model) {
        return form(model, profile, new org.springframework.util.LinkedMultiValueMap<>());
    }

    @PostMapping("/check")
    public Object submit(@RequestParam MultiValueMap<String, String> fields, Model model,
                         jakarta.servlet.http.HttpServletResponse response) {
        String profile = fields.getFirst("profile");
        try {
            var content = new EnumMap<Descriptor, Level>(Descriptor.class);
            for (Descriptor descriptor : Descriptor.values()) {
                String value = fields.getFirst(descriptor.name());
                if (value != null && !value.isBlank()) {
                    try {
                        content.put(descriptor, Level.valueOf(value));
                    } catch (IllegalArgumentException badLevel) {
                        throw new IllegalArgumentException("Проверьте выраженность признака «" + descriptor.label() + "».");
                    }
                }
            }
            var input = new Request(fields.getFirst("game"), fields.getFirst("build"), profile,
                    fields.getFirst("target"), content, flag(fields.getFirst("chat")), flag(fields.getFirst("purchases")));
            var redirect = new RedirectView("/history/" + service.create(input).id());
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            return redirect;
        } catch (IllegalArgumentException error) {
            response.setStatus(400);
            model.addAttribute("problem", error.getMessage());
            return form(model, profile, fields);
        }
    }

    private Boolean flag(String value) {
        if ("yes".equals(value)) { return true; }
        if ("no".equals(value)) { return false; }
        return null;
    }

    private String form(Model model, String profile, MultiValueMap<String, String> fields) {
        var profiles = service.profiles();
        var selected = profiles.stream().filter(p -> p.code().equals(profile)).findFirst().orElse(profiles.getFirst());
        model.addAttribute("profiles", profiles);
        model.addAttribute("selected", selected);
        model.addAttribute("descriptors", Descriptor.values());
        model.addAttribute("levels", Level.values());
        model.addAttribute("fields", fields.toSingleValueMap());
        return "check";
    }

    @GetMapping("/history")
    public String history(Model model) {
        model.addAttribute("history", service.recent());
        return "history";
    }

    @GetMapping("/history/{id}")
    public String result(@PathVariable UUID id, Model model) {
        try {
            model.addAttribute("result", service.find(id));
            return "result";
        } catch (AssessmentService.AssessmentMissing missing) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/profiles")
    public String profiles(Model model) {
        model.addAttribute("profiles", service.profiles().stream().map(profile -> new PolicyView(profile,
                Arrays.stream(Descriptor.values()).map(descriptor -> new RuleView(descriptor.label(),
                        profile.grades().get(profile.rules().get(descriptor).get(Level.MILD)).label(),
                        profile.grades().get(profile.rules().get(descriptor).get(Level.STRONG)).label())).toList())).toList());
        return "profiles";
    }

    public record PolicyView(Profile profile, List<RuleView> rules) {}
    public record RuleView(String label, String mild, String strong) {}
}
