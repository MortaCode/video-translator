/**
 * Subtitle display module.
 * Handles showing/hiding/updating subtitle text in the overlay elements.
 */
class SubtitleDisplay {
    constructor(originalElId, translatedElId) {
        this.originalEl = document.getElementById(originalElId);
        this.translatedEl = document.getElementById(translatedElId);
        this.hideTimer = null;
        this.fadeDuration = 3000; // Auto-hide after 3s of no updates
    }

    /**
     * Show subtitle text on the overlay.
     */
    show(original, translated) {
        if (this.originalEl) {
            this.originalEl.textContent = original;
            this.originalEl.style.opacity = '1';
        }
        if (this.translatedEl) {
            this.translatedEl.textContent = translated || '';
            this.translatedEl.style.opacity = '1';
        }

        // Reset auto-hide timer
        if (this.hideTimer) clearTimeout(this.hideTimer);
        this.hideTimer = setTimeout(() => this.fadeOut(), this.fadeDuration);
    }

    /**
     * Fade out the subtitle overlay.
     */
    fadeOut() {
        if (this.originalEl) {
            this.originalEl.style.transition = 'opacity 0.6s';
            this.originalEl.style.opacity = '0';
        }
        if (this.translatedEl) {
            this.translatedEl.style.transition = 'opacity 0.6s';
            this.translatedEl.style.opacity = '0';
        }
    }

    /**
     * Immediately clear all subtitle text.
     */
    clear() {
        if (this.hideTimer) clearTimeout(this.hideTimer);
        if (this.originalEl) {
            this.originalEl.textContent = '';
            this.originalEl.style.opacity = '0';
        }
        if (this.translatedEl) {
            this.translatedEl.textContent = '';
            this.translatedEl.style.opacity = '0';
        }
    }
}
