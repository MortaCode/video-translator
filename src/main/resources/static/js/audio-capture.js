/**
 * Audio Capture module using Web Audio API.
 * Captures audio from a video element, resamples to 16kHz mono,
 * and delivers PCM Int16 chunks via callback.
 * Audio is passed through to speakers so the video stays audible.
 */
class AudioCapture {
    constructor(videoElement) {
        this.video = videoElement;
        this.audioCtx = null;
        this.sourceNode = null;
        this.processorNode = null;
        this.running = false;
    }

    /**
     * Start capturing audio.
     * @param {function(Int16Array)} callback - receives 16kHz mono PCM data chunks
     */
    async start(callback) {
        const TARGET_RATE = 16000;

        // Create AudioContext at browser default rate (don't force 16k — many browsers ignore it)
        this.audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        const actualRate = this.audioCtx.sampleRate;

        // Connect video audio to processing graph
        this.sourceNode = this.audioCtx.createMediaElementSource(this.video);

        // ScriptProcessorNode: 4096 samples buffer, 1 input channel, 1 output channel
        this.processorNode = this.audioCtx.createScriptProcessor(4096, 1, 1);

        this.processorNode.onaudioprocess = (event) => {
            if (!this.running) return;

            const inputData = event.inputBuffer.getChannelData(0);
            const outputData = event.outputBuffer.getChannelData(0);

            // Passthrough: copy input to output so audio plays through speakers
            outputData.set(inputData);

            // Resample to 16kHz mono for Vosk
            const resampled = actualRate !== TARGET_RATE
                ? this._resample(inputData, actualRate, TARGET_RATE)
                : inputData;

            // Convert Float32 (-1..1) to Int16 PCM and send
            const pcm = this._floatToInt16(resampled);
            callback(pcm);
        };

        // Audio graph: source → processor → speakers
        this.sourceNode.connect(this.processorNode);
        this.processorNode.connect(this.audioCtx.destination);

        this.running = true;
    }

    /**
     * Stop capturing and clean up.
     */
    stop() {
        this.running = false;
        if (this.processorNode) {
            this.processorNode.disconnect();
            this.processorNode = null;
        }
        if (this.sourceNode) {
            this.sourceNode.disconnect();
            this.sourceNode = null;
        }
        if (this.audioCtx) {
            this.audioCtx.close().catch(() => {});
            this.audioCtx = null;
        }
    }

    /**
     * Linear interpolation resampling.
     */
    _resample(input, fromRate, toRate) {
        const ratio = fromRate / toRate;
        const newLength = Math.round(input.length / ratio);
        const result = new Float32Array(newLength);
        for (let i = 0; i < newLength; i++) {
            const srcIndex = i * ratio;
            const srcFloor = Math.floor(srcIndex);
            const srcCeil = Math.min(srcFloor + 1, input.length - 1);
            const t = srcIndex - srcFloor;
            result[i] = input[srcFloor] * (1 - t) + input[srcCeil] * t;
        }
        return result;
    }

    /**
     * Convert Float32Array (-1..1) to Int16Array.
     */
    _floatToInt16(floatArray) {
        const int16 = new Int16Array(floatArray.length);
        for (let i = 0; i < floatArray.length; i++) {
            const s = Math.max(-1, Math.min(1, floatArray[i]));
            int16[i] = s < 0 ? s * 0x8000 : s * 0x7FFF;
        }
        return int16;
    }
}
