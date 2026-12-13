package it.polimi.tiw.configurator.web.view.html;

import jakarta.servlet.ServletContext;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HtmlTemplateEngine {
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private HtmlTemplateEngine() {
    }

    public static String render(ServletContext context, String templatePath, Map<String, String> values) {
        String template = CACHE.computeIfAbsent(templatePath, path -> loadTemplate(context, path));
        String rendered = template;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String token = "{{" + entry.getKey() + "}}";
            rendered = rendered.replace(token, entry.getValue() == null ? "" : entry.getValue());
        }
        return rendered;
    }

    private static String loadTemplate(ServletContext context, String templatePath) {
        try (InputStream in = context.getResourceAsStream(templatePath)) {
            if (in == null) {
                throw new IllegalStateException("Template not found: " + templatePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read template: " + templatePath, e);
        }
    }
}

