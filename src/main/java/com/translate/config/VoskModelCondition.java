package com.translate.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Only enables Vosk beans when the model directory exists on disk.
 */
public class VoskModelCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        String modelPath = context.getEnvironment().getProperty("vosk.model-path", "vosk-model");
        if (!StringUtils.hasText(modelPath)) {
            return false;
        }
        return Files.isDirectory(Path.of(modelPath));
    }
}
