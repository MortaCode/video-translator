package com.translate.asr;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vosk.Model;
import org.vosk.Recognizer;

import jakarta.annotation.PreDestroy;
import java.io.IOException;

/**
 * Wraps the Vosk offline speech recognition engine.
 * Accepts 16-bit mono PCM audio at the configured sample rate.
 */
public class VoskRecognizer {

    private static final Logger log = LoggerFactory.getLogger(VoskRecognizer.class);

    private final Model model;
    private final float sampleRate;

    public VoskRecognizer(String modelPath, float sampleRate) throws IOException {
        log.info("Loading Vosk model from: {}", modelPath);
        this.model = new Model(modelPath);
        this.sampleRate = sampleRate;
        log.info("Vosk model loaded successfully (sampleRate={} Hz)", sampleRate);
    }

    public Recognizer createRecognizer() throws IOException {
        return new Recognizer(model, sampleRate);
    }

    /**
     * Convenience: feed PCM bytes and get partial/final result.
     * Returns null if no result is available yet.
     */
    public String acceptWaveForm(Recognizer recognizer, byte[] pcm, int length) {
        if (recognizer.acceptWaveForm(pcm, length)) {
            return recognizer.getResult();
        }
        String partial = recognizer.getPartialResult();
        return partial.isEmpty() ? null : partial;
    }

    @PreDestroy
    public void shutdown() {
        log.info("Closing Vosk model");
        model.close();
    }
}
