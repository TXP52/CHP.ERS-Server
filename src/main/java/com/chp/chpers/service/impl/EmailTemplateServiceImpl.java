package com.chp.chpers.service.impl;

import com.chp.chpers.service.EmailTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailTemplateServiceImpl implements EmailTemplateService {

    private final TemplateEngine templateEngine;

    @Override
    public String generateNotificationHtml(String title, String message, String ctaLink, String ctaText) {
        final Context context = new Context();
        // --- Dữ liệu cho fragment (notification-template) ---
        context.setVariable("title", title);
        context.setVariable("message", message);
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