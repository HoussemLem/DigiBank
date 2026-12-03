package com.digibank.notification.service;

import com.digibank.notification.domain.enums.NotificationChannel;
import com.digibank.notification.domain.enums.NotificationType;
import com.digibank.notification.domain.model.NotificationTemplate;
import com.digibank.notification.domain.model.RenderedMessage;
import com.digibank.notification.dto.CreateTemplateRequest;
import com.digibank.notification.dto.NotificationTemplateResponse;
import com.digibank.notification.dto.UpdateTemplateRequest;
import com.digibank.notification.exception.BusinessValidationException;
import com.digibank.notification.exception.ResourceNotFoundException;
import com.digibank.notification.repository.NotificationTemplateRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class TemplateService {

    private final NotificationTemplateRepository templateRepository;
    private final String defaultLanguage;

    public TemplateService(NotificationTemplateRepository templateRepository,
                           @Value("${notification.template.default-language:fr}") String defaultLanguage) {
        this.templateRepository = templateRepository;
        this.defaultLanguage = normalizeLanguage(defaultLanguage, "fr");
    }

    public NotificationTemplateResponse createTemplate(CreateTemplateRequest request) {
        String language = normalizeLanguage(request.getLanguage(), defaultLanguage);
        if (templateRepository.existsByCodeAndChannelAndLanguage(request.getCode(), request.getChannel(), language)) {
            throw new BusinessValidationException("DUPLICATE_TEMPLATE",
                    "A template already exists for code '" + request.getCode() + "', channel "
                            + request.getChannel() + " and language '" + language + "'.");
        }
        NotificationTemplate template = new NotificationTemplate(
                request.getCode(),
                request.getNotificationType(),
                request.getChannel(),
                request.getSubject(),
                request.getBody(),
                language,
                request.isActive()
        );
        return new NotificationTemplateResponse(templateRepository.save(template));
    }

    public NotificationTemplateResponse updateTemplate(UUID id, UpdateTemplateRequest request) {
        NotificationTemplate template = getTemplateEntity(id);
        template.updateContent(request.getSubject(), request.getBody());
        if (request.getActive() != null) {
            if (request.getActive()) {
                template.activate();
            } else {
                template.deactivate();
            }
        }
        return new NotificationTemplateResponse(templateRepository.save(template));
    }

    @Transactional(readOnly = true)
    public NotificationTemplateResponse getTemplateById(UUID id) {
        return new NotificationTemplateResponse(getTemplateEntity(id));
    }

    @Transactional(readOnly = true)
    public NotificationTemplate getTemplateEntity(UUID id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification template not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<NotificationTemplateResponse> getTemplatesByCode(String code) {
        List<NotificationTemplate> templates = templateRepository.findByCode(code);
        if (templates.isEmpty()) {
            throw new ResourceNotFoundException("No notification template found with code: " + code);
        }
        return templates.stream().map(NotificationTemplateResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<NotificationTemplateResponse> getTemplates(NotificationType type, Boolean active, Pageable pageable) {
        Page<NotificationTemplate> page;
        if (type != null) {
            page = templateRepository.findByNotificationType(type, pageable);
        } else if (active != null) {
            page = templateRepository.findByActive(active, pageable);
        } else {
            page = templateRepository.findAll(pageable);
        }
        return page.map(NotificationTemplateResponse::new);
    }

    public NotificationTemplateResponse activateTemplate(UUID id) {
        NotificationTemplate template = getTemplateEntity(id);
        template.activate();
        return new NotificationTemplateResponse(templateRepository.save(template));
    }

    public NotificationTemplateResponse deactivateTemplate(UUID id) {
        NotificationTemplate template = getTemplateEntity(id);
        template.deactivate();
        return new NotificationTemplateResponse(templateRepository.save(template));
    }

    /** Old notifications keep their copied title/message, so deleting a template is safe. */
    public void deleteTemplate(UUID id) {
        templateRepository.delete(getTemplateEntity(id));
    }

    @Transactional(readOnly = true)
    public RenderedMessage preview(UUID id, Map<String, Object> variables) {
        return getTemplateEntity(id).render(variables);
    }

    /**
     * Finds the active template to use. Fallback order:
     * exact (code, channel, language) -> (code, channel, default language)
     * -> same code and language on any channel -> same code on any channel.
     */
    @Transactional(readOnly = true)
    public Optional<NotificationTemplate> resolve(String code, NotificationChannel channel, String language) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String lang = normalizeLanguage(language, defaultLanguage);
        return templateRepository.findByCodeAndChannelAndLanguageAndActiveTrue(code, channel, lang)
                .or(() -> templateRepository.findByCodeAndChannelAndLanguageAndActiveTrue(code, channel, defaultLanguage))
                .or(() -> {
                    List<NotificationTemplate> anyChannel = templateRepository.findByCodeAndActiveTrue(code);
                    return anyChannel.stream().filter(t -> lang.equals(t.getLanguage())).findFirst()
                            .or(() -> anyChannel.stream().findFirst());
                });
    }

    public String getDefaultLanguage() {
        return defaultLanguage;
    }

    private static String normalizeLanguage(String language, String fallback) {
        if (language == null || language.isBlank()) {
            return fallback;
        }
        return language.trim().toLowerCase(Locale.ROOT);
    }
}
