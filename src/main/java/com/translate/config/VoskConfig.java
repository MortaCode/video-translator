package com.translate.config;

import com.translate.asr.VoskRecognizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration
public class VoskConfig {

    @Value("${vosk.model-path:vosk-model}")
    private String modelPath;

    @Value("${vosk.sample-rate:16000}")
    private float sampleRate;

    @Bean
    @Conditional(VoskModelCondition.class)
    public VoskRecognizer voskRecognizer() throws IOException {
        return new VoskRecognizer(modelPath, sampleRate);
    }
}
