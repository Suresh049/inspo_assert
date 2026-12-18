package com.stanbic.botswana.assetmonitor.platform.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces {{variable}} placeholders in email subjects and HTML bodies (ported from FuelBee TemplateProcessorService).
 */
@Service
public class TemplateProcessorService {

    private static final Logger log = LoggerFactory.getLogger(TemplateProcessorService.class);
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([a-zA-Z0-9_.-]+)\\}\\}");

    public String process(String template, Map<String, Object> variables) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        String result = template;
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                String placeholder = "{{" + entry.getKey() + "}}";
                String value = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
                result = result.replace(placeholder, value);
            }
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(result);
        if (matcher.find()) {
            log.warn("Unresolved placeholder '{}' found in email template; stripping remaining placeholders", matcher.group(1));
            result = matcher.replaceAll("");
        }
        return result;
    }
}
