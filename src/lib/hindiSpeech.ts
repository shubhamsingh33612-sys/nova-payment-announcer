// Browser Web Speech API Hindi TTS helper mirroring Android HindiTtsManager.kt

export interface BrowserHindiVoice {
  voiceURI: string;
  name: string;
  lang: string;
  isLikelyFemale: boolean;
  localService: boolean;
}

const FEMALE_HINT_REGEX =
  /female|lekha|swara|neerja|heera|kalpana|priya|aditi|kavya|ananya|hia|hid|hie|google.*हिन्दी|google.*hindi/i;

export function isWebSpeechSupported(): boolean {
  return typeof window !== 'undefined' && 'speechSynthesis' in window;
}

export function getHindiVoices(): BrowserHindiVoice[] {
  if (!isWebSpeechSupported()) return [];
  const voices = window.speechSynthesis.getVoices();
  return voices
    .filter((v) => v.lang.toLowerCase().startsWith('hi') || /hindi|हिन्दी/i.test(v.name))
    .map((v) => ({
      voiceURI: v.voiceURI,
      name: v.name,
      lang: v.lang,
      isLikelyFemale: FEMALE_HINT_REGEX.test(v.name) && !/\bmale\b/i.test(v.name),
      localService: v.localService,
    }))
    .sort((a, b) => {
      if (a.isLikelyFemale !== b.isLikelyFemale) return a.isLikelyFemale ? -1 : 1;
      if (a.localService !== b.localService) return a.localService ? -1 : 1;
      return a.name.localeCompare(b.name);
    });
}

export function resolveBrowserHindiVoice(
  preferFemale: boolean,
  selectedVoiceURI: string | null
): SpeechSynthesisVoice | null {
  if (!isWebSpeechSupported()) return null;
  const all = window.speechSynthesis.getVoices();
  if (selectedVoiceURI) {
    const exact = all.find((v) => v.voiceURI === selectedVoiceURI);
    if (exact) return exact;
  }
  const hindi = all.filter(
    (v) => v.lang.toLowerCase().startsWith('hi') || /hindi|हिन्दी/i.test(v.name)
  );
  if (hindi.length === 0) return null;
  if (preferFemale) {
    const female = hindi.find(
      (v) => FEMALE_HINT_REGEX.test(v.name) && !/\bmale\b/i.test(v.name)
    );
    if (female) return female;
  }
  return hindi.find((v) => v.localService) ?? hindi[0];
}

export function speakHindi(
  text: string,
  options: {
    volume: number;
    rate: number;
    preferFemale: boolean;
    selectedVoiceURI: string | null;
    onStart?: () => void;
    onEnd?: () => void;
    onError?: (msg: string) => void;
  }
): void {
  if (!isWebSpeechSupported()) {
    options.onError?.('Web Speech API is unavailable in this browser. Hindi TTS works natively on Android.');
    return;
  }

  window.speechSynthesis.cancel();
  const utterance = new SpeechSynthesisUtterance(text);
  const voice = resolveBrowserHindiVoice(options.preferFemale, options.selectedVoiceURI);
  if (voice) {
    utterance.voice = voice;
    utterance.lang = voice.lang;
  } else {
    utterance.lang = 'hi-IN';
  }
  utterance.volume = Math.max(0.1, Math.min(1, options.volume));
  utterance.rate = Math.max(0.6, Math.min(1.5, options.rate));
  utterance.onstart = () => options.onStart?.();
  utterance.onend = () => options.onEnd?.();
  utterance.onerror = () => {
    options.onError?.('Browser could not play Hindi speech. Ensure audio is unmuted or test inside Android.');
    options.onEnd?.();
  };

  window.speechSynthesis.speak(utterance);
}

export function stopHindiSpeech(): void {
  if (isWebSpeechSupported()) {
    window.speechSynthesis.cancel();
  }
}
