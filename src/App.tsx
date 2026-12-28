import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Download, Volume2 } from 'lucide-react';
import { AndroidPhonePreview } from './components/AndroidPhonePreview';
import { SafetyParserTester } from './components/SafetyParserTester';
import { SourceExplorer } from './components/SourceExplorer';
import { ANDROID_PROJECT_META } from './data/generatedAndroidProject';
import {
  BrowserHindiVoice,
  getHindiVoices,
  isWebSpeechSupported,
  speakHindi,
  stopHindiSpeech,
} from './lib/hindiSpeech';
import {
  AnnouncerSettings,
  DEFAULT_SETTINGS,
  HINDI_TEST_ANNOUNCEMENT,
  PaymentAlert,
} from './lib/upiEngine';

const SETTINGS_KEY = 'nova_announcer_preview_settings_v1';
const ALERTS_KEY = 'nova_announcer_preview_alerts_v1';

export default function App() {
  const [settings, setSettings] = useState<AnnouncerSettings>(() => {
    try {
      const saved = localStorage.getItem(SETTINGS_KEY);
      return saved ? { ...DEFAULT_SETTINGS, ...JSON.parse(saved) } : DEFAULT_SETTINGS;
    } catch {
      return DEFAULT_SETTINGS;
    }
  });

  const [alerts, setAlerts] = useState<PaymentAlert[]>(() => {
    try {
      const saved = localStorage.getItem(ALERTS_KEY);
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });

  const [voices, setVoices] = useState<BrowserHindiVoice[]>([]);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [ttsMessage, setTtsMessage] = useState<string | null>(null);
  const recentFingerprintsRef = useRef<Map<string, number>>(new Map());

  useEffect(() => {
    try {
      localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
    } catch {
      // Ignore storage quota errors
    }
  }, [settings]);

  useEffect(() => {
    try {
      localStorage.setItem(ALERTS_KEY, JSON.stringify(alerts.slice(0, 100)));
    } catch {
      // Ignore storage quota errors
    }
  }, [alerts]);

  useEffect(() => {
    if (!isWebSpeechSupported()) {
      setTtsMessage(
        'Browser speech synthesis is unavailable here; native Android TTS runs on device.'
      );
      return;
    }
    const loadVoices = () => setVoices(getHindiVoices());
    loadVoices();
    window.speechSynthesis.addEventListener('voiceschanged', loadVoices);
    return () => window.speechSynthesis.removeEventListener('voiceschanged', loadVoices);
  }, []);

  const activeVoiceLabel = useMemo(() => {
    if (voices.length === 0) return 'hi-IN (Browser default fallback)';
    if (settings.selectedVoiceURI) {
      const chosen = voices.find((v) => v.voiceURI === settings.selectedVoiceURI);
      if (chosen) {
        return `${chosen.name} · ${chosen.isLikelyFemale ? 'Female' : 'Standard'}`;
      }
    }
    const preferred =
      (settings.preferFemaleVoice && voices.find((v) => v.isLikelyFemale)) || voices[0];
    return `${preferred.name} · ${preferred.isLikelyFemale ? 'Female' : 'Standard'}`;
  }, [voices, settings.preferFemaleVoice, settings.selectedVoiceURI]);

  const handleUpdateSettings = useCallback((patch: Partial<AnnouncerSettings>) => {
    setSettings((prev) => ({ ...prev, ...patch }));
  }, []);

  const playHindi = useCallback(
    (text: string) => {
      setTtsMessage(null);
      speakHindi(text, {
        volume: settings.volume,
        rate: settings.speechRate,
        preferFemale: settings.preferFemaleVoice,
        selectedVoiceURI: settings.selectedVoiceURI,
        onStart: () => setIsSpeaking(true),
        onEnd: () => setIsSpeaking(false),
        onError: (msg) => setTtsMessage(msg),
      });
    },
    [
      settings.volume,
      settings.speechRate,
      settings.preferFemaleVoice,
      settings.selectedVoiceURI,
    ]
  );

  const handleTestSound = useCallback(() => {
    playHindi(HINDI_TEST_ANNOUNCEMENT);
  }, [playHindi]);

  const handleStopSound = useCallback(() => {
    stopHindiSpeech();
    setIsSpeaking(false);
  }, []);

  const handleIncomingAlert = useCallback(
    (alert: PaymentAlert, speakNow: boolean) => {
      recentFingerprintsRef.current.set(alert.fingerprint, alert.timestampMillis);
      setAlerts((prev) => [alert, ...prev].slice(0, 100));
      if (speakNow) {
        playHindi(alert.spokenText);
      }
    },
    [playHindi]
  );

  const zipSizeKb = (ANDROID_PROJECT_META.archiveSizeBytes / 1024).toFixed(1);

  return (
    <div className="min-h-screen bg-white text-slate-900">
      {/* Top Bar Contract: 3 zones */}
      <header className="sticky top-0 z-30 border-b border-slate-100 bg-white/95 backdrop-blur-md">
        <div className="max-w-6xl mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            className="text-[16px] font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0"
          >
            NOVA Payment Announcer
          </a>

          <nav
            aria-label="Primary"
            className="hidden md:flex items-center gap-6 text-[14px] font-medium text-slate-600"
          >
            <a href="#preview" className="hover:text-[#2563EB] transition-colors whitespace-nowrap shrink-0">
              Preview
            </a>
            <a href="#tester" className="hover:text-[#2563EB] transition-colors whitespace-nowrap shrink-0">
              Safety Tester
            </a>
            <a href="#source" className="hover:text-[#2563EB] transition-colors whitespace-nowrap shrink-0">
              Source Files
            </a>
            <a href="#build-apk" className="hover:text-[#2563EB] transition-colors whitespace-nowrap shrink-0">
              Build APK
            </a>
          </nav>

          <a
            href={ANDROID_PROJECT_META.archiveUrl}
            download={ANDROID_PROJECT_META.archiveName}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-[#2563EB] text-white text-[13px] font-semibold hover:bg-[#1D4ED8] transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="w-4 h-4" />
            Download ZIP
          </a>
        </div>
      </header>

      <main id="top">
        {/* Hero + Interactive Compose Phone Preview */}
        <section id="preview" className="py-12 lg:py-16">
          <div className="max-w-6xl mx-auto px-6 grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            <div className="lg:col-span-7 space-y-6">
              <p className="text-[13px] font-medium text-[#2563EB]">
                Native Android · Kotlin &amp; Jetpack Compose · Android 8.0+
              </p>

              <h1 className="text-4xl sm:text-5xl font-bold tracking-tight text-slate-900 leading-[1.1] [text-wrap:balance]">
                Free Hindi UPI payment alerts, built for locked Android screens.
              </h1>

              <p className="text-[16px] text-slate-600 leading-relaxed max-w-xl">
                Download the complete, ready-to-build Gradle project featuring Hindi female voice
                selection, safe incoming-only UPI detection, duplicate suppression, local SQLite
                history, a foreground service, and a Boot Receiver — with zero paid APIs or
                subscriptions.
              </p>

              <div className="flex flex-wrap items-center gap-3 pt-1">
                <a
                  href={ANDROID_PROJECT_META.archiveUrl}
                  download={ANDROID_PROJECT_META.archiveName}
                  className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-[#2563EB] text-white text-[14px] font-semibold hover:bg-[#1D4ED8] transition-colors whitespace-nowrap"
                >
                  <Download className="w-4 h-4" />
                  Download Android Project ZIP
                </a>
                <button
                  type="button"
                  onClick={handleTestSound}
                  className="inline-flex items-center gap-2 px-5 py-3 rounded-xl border border-[#BFDBFE] bg-[#EFF6FF] text-[#2563EB] text-[14px] font-semibold hover:bg-blue-100/70 transition-colors whitespace-nowrap"
                >
                  <Volume2 className="w-4 h-4" />
                  Test Hindi Voice
                </button>
              </div>

              <div className="pt-4 border-t border-slate-100 grid grid-cols-2 sm:grid-cols-3 gap-6 text-[13px]">
                <div>
                  <p className="text-slate-500">Project archive</p>
                  <p className="font-semibold text-slate-900 tabular-nums mt-0.5">
                    {ANDROID_PROJECT_META.fileCount} files · {zipSizeKb} KB
                  </p>
                </div>
                <div>
                  <p className="text-slate-500">Target range</p>
                  <p className="font-semibold text-slate-900 tabular-nums mt-0.5">
                    API {ANDROID_PROJECT_META.minSdk}–{ANDROID_PROJECT_META.targetSdk}
                  </p>
                </div>
                <div>
                  <p className="text-slate-500">Debug APK status</p>
                  <p className="font-semibold text-slate-900 mt-0.5">
                    Build via Android Studio
                  </p>
                </div>
              </div>

              <p className="text-[12px] text-slate-500 leading-relaxed max-w-xl">
                This sandbox does not include JDK or Android SDK tooling, so an APK cannot be
                compiled here. The ZIP contains the full Gradle project plus a ready-to-run GitHub
                Actions workflow to compile{' '}
                <span className="font-mono text-slate-700">app-debug.apk</span> automatically.
              </p>
            </div>

            <div className="lg:col-span-5">
              <AndroidPhonePreview
                settings={settings}
                alerts={alerts}
                voices={voices}
                activeVoiceLabel={activeVoiceLabel}
                isSpeaking={isSpeaking}
                ttsMessage={ttsMessage}
                onUpdateSettings={handleUpdateSettings}
                onTestSound={handleTestSound}
                onStopSound={handleStopSound}
                onClearHistory={() => {
                  setAlerts([]);
                  recentFingerprintsRef.current.clear();
                }}
              />
            </div>
          </div>
        </section>

        {/* Interactive Safety Parser Tester */}
        <SafetyParserTester
          settings={settings}
          recentFingerprints={recentFingerprintsRef.current}
          onIncomingAlert={handleIncomingAlert}
        />

        {/* Source Code Explorer */}
        <SourceExplorer />

        {/* APK Build Guide */}
        <section id="build-apk" className="py-16 border-t border-slate-100 bg-slate-50/50">
          <div className="max-w-6xl mx-auto px-6">
            <div className="max-w-2xl mb-8">
              <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900">
                How to compile your installable debug APK
              </h2>
              <p className="mt-2 text-[15px] text-slate-600">
                Extract <span className="font-mono text-[13px]">{ANDROID_PROJECT_META.archiveName}</span>{' '}
                and pick either Android Studio locally or GitHub Actions in the cloud.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-2.5">
                <p className="text-[12px] font-medium text-[#2563EB]">Option 1 · Android Studio</p>
                <h3 className="text-[16px] font-semibold text-slate-900">
                  Open &amp; Run
                </h3>
                <p className="text-[14px] text-slate-600 leading-relaxed">
                  Open the extracted <span className="font-mono text-[12px]">NovaPaymentAnnouncer</span>{' '}
                  folder in Android Studio Ladybug+, let Gradle sync, and click{' '}
                  <strong>Build → Build APK(s)</strong>.
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-2.5">
                <p className="text-[12px] font-medium text-[#2563EB]">Option 2 · Command Line</p>
                <h3 className="text-[16px] font-semibold text-slate-900">
                  Test &amp; Assemble
                </h3>
                <pre className="rounded-xl bg-slate-50 border border-slate-200 p-3 text-[12px] font-mono text-slate-800 overflow-x-auto">
{`gradle testDebugUnitTest
gradle assembleDebug`}
                </pre>
                <p className="text-[12px] text-slate-500">
                  Output: <span className="font-mono">app/build/outputs/apk/debug/app-debug.apk</span>
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-2.5">
                <p className="text-[12px] font-medium text-[#2563EB]">Option 3 · Zero Local Setup</p>
                <h3 className="text-[16px] font-semibold text-slate-900">
                  GitHub Actions APK
                </h3>
                <p className="text-[14px] text-slate-600 leading-relaxed">
                  Push the extracted folder to a GitHub repository. The included workflow{' '}
                  <span className="font-mono text-[12px]">android-debug-apk.yml</span> runs unit
                  tests and uploads the installable debug APK artifact.
                </p>
              </div>
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-100 py-8 bg-white">
        <div className="max-w-6xl mx-auto px-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 text-[13px] text-slate-500">
          <p>NOVA Payment Announcer · Notifications are alerts, never bank verification.</p>
          <a
            href={ANDROID_PROJECT_META.archiveUrl}
            download={ANDROID_PROJECT_META.archiveName}
            className="font-medium text-[#2563EB] hover:underline whitespace-nowrap"
          >
            Download {ANDROID_PROJECT_META.archiveName}
          </a>
        </div>
      </footer>
    </div>
  );
}
