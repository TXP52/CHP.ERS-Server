package com.chp.chpers.service.impl;

import com.chp.chpers.service.EmailTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class EmailTemplateServiceImpl implements EmailTemplateService {

    private final TemplateEngine templateEngine;

    private String formatMessage(String message) {
        if (message == null) {
            return "";
        }
        Pattern pattern = Pattern.compile("(\\*\\*\"|'|\")(.*?)(\"\\*\\*'|\"|')");
        Matcher matcher = pattern.matcher(message);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb, "<b>" + matcher.group(2) + "</b>");
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    @Override
    public String generateNotificationHtml(String title, String message, String ctaLink, String ctaText) {
        final Context context = new Context();
        // --- Dữ liệu cho fragment (notification-template) ---
        context.setVariable("title", title);
        context.setVariable("message", formatMessage(message)); // Áp dụng định dạng tại đây
        context.setVariable("ctaLink", ctaLink);
        context.setVariable("ctaText", ctaText);

        // --- Dữ liệu cho layout (base-layout) ---
        context.setVariable("subject", title); // Tiêu đề của email
        context.setVariable("contentTemplatePath", "email/notification-template");

        // Luôn render từ base-layout để đảm bảo có header/footer
        return templateEngine.process("email/base-layout", context);
    }

    @Override
    public String generateTableReportHtml(String title, List<String> headers, List<List<String>> rows) {
        Context context = new Context();
        context.setVariable("title", title);
        context.setVariable("headers", headers);
        context.setVariable("rows", rows);
        context.setVariable("contentTemplate", "email/report-template :: content");
        return templateEngine.process("email/base-layout", context);
    }

    @Override
    public String generateHtmlFromTemplate(String templateName, Map<String, Object> contextData) {
        Context context = new Context();
        if (contextData != null) {
            contextData.forEach(context::setVariable);
        }
        context.setVariable("contentTemplate", "email/" + templateName + " :: content");
        return templateEngine.process("email/base-layout", context);
    }
}