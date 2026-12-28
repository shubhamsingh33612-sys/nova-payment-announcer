import { useMemo, useState } from 'react';
import {
  CheckCircle2,
  Circle,
  History,
  Home,
  Info,
  ListChecks,
  Settings,
  ShieldCheck,
  Square,
  Volume2,
  Waves,
} from 'lucide-react';
import {
  AnnouncerSettings,
  PaymentAlert,
  SUPPORTED_UPI_APPS,
  formatDisplayAmount,
} from '../lib/upiEngine';
import { BrowserHindiVoice } from '../lib/hindiSpeech';

type PhoneTab = 'home' | 'history' | 'setup' | 'settings';

interface AndroidPhonePreviewProps {
  settings: AnnouncerSettings;
  alerts: PaymentAlert[];
  voices: BrowserHindiVoice[];
  activeVoiceLabel: string;
  isSpeaking: boolean;
  ttsMessage: string | null;
  onUpdateSettings: (patch: Partial<AnnouncerSettings>) => void;
  onTestSound: () => void;
  onStopSound: () => void;
  onClearHistory: () => void;
}

export function AndroidPhonePreview({
  settings,
  alerts,
  voices,
  activeVoiceLabel,
  isSpeaking,
  ttsMessage,
  onUpdateSettings,
  onTestSound,
  onStopSound,
  onClearHistory,
}: AndroidPhonePreviewProps) {
  const [tab, setTab] = useState<PhoneTab>('home');
  const [confirmClear, setConfirmClear] = useState(false);

  const todayStats = useMemo(() => {
    const start = new Date();
    start.setHours(0, 0, 0, 0);
    const todays = alerts.filter((a) => a.timestampMillis >= start.getTime());
    const total = todays.reduce((sum, item) => sum + item.amount, 0);
    return { count: todays.length, total };
  }, [alerts]);

  return (
    <div className="mx-auto w-full max-w-[360px]">
      <div className="rounded-[40px] border-[8px] border-slate-900 bg-white shadow-[0_24px_60px_-20px_rgba(37,99,235,0.22)] overflow-hidden">
        {/* Android Status Bar */}
        <div className="flex items-center justify-between px-6 pt-3 pb-2 bg-white text-[11px] font-medium text-slate-700 tabular-nums">
          <span>9:41</span>
          <div className="w-16 h-4 rounded-full bg-slate-900" aria-hidden="true" />
          <span>5G · 94%</span>
        </div>

        {/* Compose Viewport */}
        <div className="h-[540px] overflow-y-auto px-4 pt-2 pb-4 bg-white">
          {tab === 'home' && (
            <div className="space-y-3.5">
              <div>
                <h3 className="text-[17px] font-bold tracking-tight text-slate-900">
                  NOVA Payment Announcer
                </h3>
                <p className="text-[11px] text-slate-500">
                  Hindi UPI voice alerts · Free &amp; on-device
                </p>
              </div>

              {/* Aura Fusion Card */}
              <div className="rounded-[22px] bg-gradient-to-br from-[#2563EB] to-[#60A5FA] p-4 text-white space-y-3.5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <p className="text-[17px] font-bold leading-snug">
                      {settings.announcementsEnabled
                        ? 'Announcements Active'
                        : 'Announcements Paused'}
                    </p>
                    <p className="text-[12px] text-white/90 leading-snug mt-0.5">
                      {settings.announcementsEnabled
                        ? 'Hindi TTS ready for supported incoming UPI alerts'
                        : 'Voice playback is turned off'}
                    </p>
                  </div>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={settings.announcementsEnabled}
                    aria-label="Toggle announcements"
                    onClick={() =>
                      onUpdateSettings({ announcementsEnabled: !settings.announcementsEnabled })
                    }
                    className={`relative shrink-0 w-11 h-6 rounded-full transition-colors ${
                      settings.announcementsEnabled ? 'bg-white' : 'bg-white/35'
                    }`}
                  >
                    <span
                      className={`block w-4.5 h-4.5 rounded-full transition-transform ${
                        settings.announcementsEnabled
                          ? 'translate-x-[22px] bg-[#2563EB]'
                          : 'translate-x-1 bg-white'
                      }`}
                    />
                  </button>
                </div>

                <button
                  type="button"
                  onClick={isSpeaking ? onStopSound : onTestSound}
                  className="w-full min-h-[42px] rounded-xl bg-white text-[#2563EB] text-[13px] font-semibold flex items-center justify-center gap-2 hover:bg-blue-50 active:scale-[0.98] transition"
                >
                  {isSpeaking ? <Square className="w-4 h-4 fill-current" /> : <Volume2 className="w-4 h-4" />}
                  {isSpeaking ? 'Stop Audio' : 'Test Sound'}
                </button>

                <p className="text-[11px] text-white/90 truncate">
                  Voice: {activeVoiceLabel}
                </p>
              </div>

              {ttsMessage && (
                <div className="rounded-xl bg-amber-50 border border-amber-200 px-3 py-2 text-[11px] text-amber-800 leading-snug">
                  {ttsMessage}
                </div>
              )}

              {/* Metrics */}
              <div className="grid grid-cols-2 gap-2.5">
                <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3">
                  <p className="text-[11px] text-slate-500">Today&apos;s alerts</p>
                  <p className="text-[20px] font-bold text-slate-900 tabular-nums mt-0.5">
                    {todayStats.count}
                  </p>
                  <p className="text-[10px] text-slate-400">Notification alerts only</p>
                </div>
                <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3">
                  <p className="text-[11px] text-slate-500">Total alerted</p>
                  <p className="text-[20px] font-bold text-slate-900 tabular-nums mt-0.5 truncate">
                    {formatDisplayAmount(todayStats.total)}
                  </p>
                  <p className="text-[10px] text-slate-400">Verify in UPI app</p>
                </div>
              </div>

              {/* Setup Prompt */}
              <div className="rounded-2xl bg-[#EFF6FF] border border-[#BFDBFE] p-3 flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-full bg-white flex items-center justify-center shrink-0">
                  <NotificationsActiveFallback />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-[12px] font-semibold text-slate-900">
                    Background setup guide
                  </p>
                  <p className="text-[11px] text-slate-600 leading-tight">
                    Review Notification Access &amp; Battery tips
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setTab('setup')}
                  className="px-2.5 py-1.5 rounded-lg border border-[#2563EB] text-[#2563EB] text-[11px] font-semibold whitespace-nowrap shrink-0"
                >
                  Setup
                </button>
              </div>

              {/* Safety Notice */}
              <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3 flex gap-2.5 items-start">
                <ShieldCheck className="w-4 h-4 text-[#2563EB] shrink-0 mt-0.5" />
                <p className="text-[11px] text-slate-600 leading-snug">
                  Notifications are alerts, not bank verification. Always confirm credited balance
                  in your official UPI or bank app.
                </p>
              </div>

              {/* Recent Alerts */}
              <div className="pt-1">
                <div className="flex items-center justify-between mb-1.5">
                  <h4 className="text-[13px] font-semibold text-slate-900">
                    Recent Payment Alerts
                  </h4>
                  {alerts.length > 0 && (
                    <button
                      type="button"
                      onClick={() => setTab('history')}
                      className="text-[11px] font-medium text-[#2563EB]"
                    >
                      View all
                    </button>
                  )}
                </div>

                {alerts.length === 0 ? (
                  <div className="rounded-2xl bg-slate-50 border border-slate-200 p-5 text-center space-y-1">
                    <Waves className="w-5 h-5 text-[#60A5FA] mx-auto" />
                    <p className="text-[12px] font-semibold text-slate-900">
                      No alerts announced yet
                    </p>
                    <p className="text-[11px] text-slate-500">
                      Tap Test Sound above or simulate an incoming payment below.
                    </p>
                  </div>
                ) : (
                  <div className="divide-y divide-slate-100">
                    {alerts.slice(0, 3).map((alert) => (
                      <PhoneAlertRow key={alert.id} alert={alert} />
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {tab === 'history' && (
            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <div>
                  <h3 className="text-[17px] font-bold text-slate-900">Alert History</h3>
                  <p className="text-[11px] text-slate-500">
                    Stored strictly on-device · Max 500 alerts
                  </p>
                </div>
                {alerts.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setConfirmClear(true)}
                    className="text-[12px] font-medium text-red-700"
                  >
                    Clear all
                  </button>
                )}
              </div>

              {confirmClear && (
                <div className="rounded-xl bg-red-50 border border-red-200 p-3 flex items-center justify-between gap-2">
                  <span className="text-[11px] text-red-800">Remove all saved alerts?</span>
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      type="button"
                      onClick={() => setConfirmClear(false)}
                      className="text-[11px] font-medium text-slate-600"
                    >
                      Cancel
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        onClearHistory();
                        setConfirmClear(false);
                      }}
                      className="text-[11px] font-semibold text-red-700"
                    >
                      Clear
                    </button>
                  </div>
                </div>
              )}

              <div className="rounded-xl bg-[#EFF6FF] border border-[#BFDBFE] px-3 py-2 text-[11px] text-[#2563EB]">
                These entries reflect incoming app notifications only — not bank statement verification.
              </div>

              {alerts.length === 0 ? (
                <div className="rounded-2xl bg-slate-50 border border-slate-200 p-6 text-center space-y-1">
                  <p className="text-[13px] font-semibold text-slate-900">History is empty</p>
                  <p className="text-[11px] text-slate-500">
                    Simulate a payment in the Safety Tester to populate local history.
                  </p>
                </div>
              ) : (
                <div className="divide-y divide-slate-100">
                  {alerts.map((alert) => (
                    <PhoneAlertRow key={alert.id} alert={alert} />
                  ))}
                </div>
              )}
            </div>
          )}

          {tab === 'setup' && (
            <div className="space-y-3">
              <div>
                <h3 className="text-[17px] font-bold text-slate-900">Setup Guide</h3>
                <p className="text-[11px] text-slate-500">
                  Permissions needed for locked-screen announcements.
                </p>
              </div>
              <SetupRow
                step="Step 1 · Required"
                title="Notification Access"
                body="Android Settings → Notification Access → Enable NOVA Payment Announcer."
                ready
              />
              <SetupRow
                step="Step 2 · Android 13+"
                title="Foreground Service Notification"
                body="Allows the quiet persistent notification required for background speech."
                ready
              />
              <SetupRow
                step="Step 3 · Reliability"
                title="Unrestricted Battery Mode"
                body="Disable battery optimization so Doze mode does not pause alerts."
                ready={false}
              />
              <SetupRow
                step="Step 4 · Voice Engine"
                title="Hindi (India) Voice Pack"
                body="Install Speech Services by Google offline Hindi voice for instant playback."
                ready={voices.length > 0}
              />
              <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3 space-y-1">
                <div className="flex items-center gap-1.5 text-[12px] font-semibold text-slate-900">
                  <Info className="w-3.5 h-3.5 text-[#2563EB]" />
                  OEM &amp; Force-Stop Limit
                </div>
                <p className="text-[11px] text-slate-600 leading-relaxed">
                  Android prevents Boot Receivers from running after a manual Force Stop until you reopen the app.
                </p>
              </div>
            </div>
          )}

          {tab === 'settings' && (
            <div className="space-y-3">
              <div>
                <h3 className="text-[17px] font-bold text-slate-900">Settings</h3>
                <p className="text-[11px] text-slate-500">
                  Hindi voice, volume, speech speed &amp; UPI apps
                </p>
              </div>

              <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3.5 space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <p className="text-[12px] font-semibold text-slate-900">
                      Prefer Hindi female voice
                    </p>
                    <p className="text-[10px] text-slate-500">
                      Auto-selects female hi-IN when available
                    </p>
                  </div>
                  <MiniToggle
                    checked={settings.preferFemaleVoice}
                    onChange={(v) =>
                      onUpdateSettings({ preferFemaleVoice: v, selectedVoiceURI: null })
                    }
                  />
                </div>

                <div className="border-t border-slate-200 pt-2.5">
                  <div className="flex justify-between text-[12px] mb-1">
                    <span className="font-medium text-slate-800">Volume</span>
                    <span className="font-semibold text-[#2563EB] tabular-nums">
                      {Math.round(settings.volume * 100)}%
                    </span>
                  </div>
                  <input
                    type="range"
                    min={0.2}
                    max={1}
                    step={0.05}
                    value={settings.volume}
                    onChange={(e) => onUpdateSettings({ volume: Number(e.target.value) })}
                    className="w-full accent-[#2563EB]"
                  />
                </div>

                <div>
                  <div className="flex justify-between text-[12px] mb-1">
                    <span className="font-medium text-slate-800">Speech rate</span>
                    <span className="font-semibold text-[#2563EB] tabular-nums">
                      {settings.speechRate.toFixed(2)}x
                    </span>
                  </div>
                  <input
                    type="range"
                    min={0.6}
                    max={1.5}
                    step={0.05}
                    value={settings.speechRate}
                    onChange={(e) => onUpdateSettings({ speechRate: Number(e.target.value) })}
                    className="w-full accent-[#2563EB]"
                  />
                </div>

                <button
                  type="button"
                  onClick={onTestSound}
                  className="w-full py-2 rounded-xl bg-[#2563EB] text-white text-[12px] font-semibold hover:bg-[#1D4ED8] transition-colors"
                >
                  Test Sound in Hindi
                </button>
              </div>

              <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3.5 space-y-2.5">
                <p className="text-[12px] font-semibold text-slate-900">Announcement options</p>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[11px] text-slate-700">Foreground service mode</span>
                  <MiniToggle
                    checked={settings.foregroundServiceEnabled}
                    onChange={(v) => onUpdateSettings({ foregroundServiceEnabled: v })}
                  />
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[11px] text-slate-700">Speak app name</span>
                  <MiniToggle
                    checked={settings.includeAppName}
                    onChange={(v) => onUpdateSettings({ includeAppName: v })}
                  />
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[11px] text-slate-700">Speak sender name</span>
                  <MiniToggle
                    checked={settings.includeSenderName}
                    onChange={(v) => onUpdateSettings({ includeSenderName: v })}
                  />
                </div>
              </div>

              <div className="rounded-2xl bg-slate-50 border border-slate-200 p-3.5 space-y-2">
                <p className="text-[12px] font-semibold text-slate-900">
                  UPI Apps ({settings.enabledAppPackages.length}/{SUPPORTED_UPI_APPS.length})
                </p>
                <div className="space-y-1.5 max-h-40 overflow-y-auto pr-1">
                  {SUPPORTED_UPI_APPS.slice(0, 7).map((app) => {
                    const checked = settings.enabledAppPackages.includes(app.packageName);
                    return (
                      <div
                        key={app.packageName}
                        className="flex items-center justify-between text-[11px] py-0.5"
                      >
                        <div className="min-w-0 pr-2">
                          <p className="font-medium text-slate-800 truncate">{app.displayName}</p>
                          <p className="text-[9px] font-mono text-slate-400 truncate">
                            {app.packageName}
                          </p>
                        </div>
                        <MiniToggle
                          checked={checked}
                          onChange={(next) => {
                            const nextList = next
                              ? [...settings.enabledAppPackages, app.packageName]
                              : settings.enabledAppPackages.filter((p) => p !== app.packageName);
                            onUpdateSettings({ enabledAppPackages: nextList });
                          }}
                        />
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Compose Bottom NavigationBar */}
        <nav
          aria-label="Preview navigation"
          className="grid grid-cols-4 border-t border-slate-100 bg-white px-2 pt-2 pb-3"
        >
          {(
            [
              { id: 'home', label: 'Home', Icon: Home },
              { id: 'history', label: 'History', Icon: History },
              { id: 'setup', label: 'Setup', Icon: ListChecks },
              { id: 'settings', label: 'Settings', Icon: Settings },
            ] as const
          ).map(({ id, label, Icon }) => {
            const active = tab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setTab(id)}
                className="flex flex-col items-center gap-0.5 min-h-[44px] justify-center"
              >
                <span
                  className={`px-3.5 py-1 rounded-full transition-colors ${
                    active ? 'bg-[#EFF6FF] text-[#2563EB]' : 'text-slate-500'
                  }`}
                >
                  <Icon className="w-4 h-4" />
                </span>
                <span
                  className={`text-[10px] font-medium ${
                    active ? 'text-[#2563EB]' : 'text-slate-500'
                  }`}
                >
                  {label}
                </span>
              </button>
            );
          })}
        </nav>

        {/* Gesture Handle */}
        <div className="flex justify-center pb-2 bg-white">
          <div className="w-24 h-1 rounded-full bg-slate-900/20" />
        </div>
      </div>
    </div>
  );
}

function NotificationsActiveFallback() {
  return <Volume2 className="w-4 h-4 text-[#2563EB]" />;
}

function PhoneAlertRow({ alert }: { alert: PaymentAlert }) {
  const timeStr = new Date(alert.timestampMillis).toLocaleTimeString('en-IN', {
    hour: '2-digit',
    minute: '2-digit',
  });
  return (
    <div className="flex items-center justify-between gap-2 py-2.5">
      <div className="flex items-center gap-2.5 min-w-0">
        <div className="w-8 h-8 rounded-lg bg-[#EFF6FF] text-[#2563EB] text-[10px] font-bold flex items-center justify-center shrink-0">
          {alert.shortCode}
        </div>
        <div className="min-w-0">
          <p className="text-[12px] font-semibold text-slate-900 truncate">
            {alert.appName}
            {alert.senderName ? ` · ${alert.senderName}` : ''}
          </p>
          <p className="text-[10px] text-slate-500 tabular-nums">
            {timeStr} · Alert only
          </p>
        </div>
      </div>
      <span className="text-[12px] font-bold text-[#2563EB] tabular-nums shrink-0">
        +{formatDisplayAmount(alert.amount)}
      </span>
    </div>
  );
}

function SetupRow({
  step,
  title,
  body,
  ready,
}: {
  step: string;
  title: string;
  body: string;
  ready: boolean;
}) {
  return (
    <div
      className={`rounded-2xl border p-3 space-y-1 ${
        ready ? 'bg-green-50/70 border-green-200' : 'bg-white border-slate-200'
      }`}
    >
      <div className="flex items-center justify-between">
        <span
          className={`text-[10px] font-medium ${ready ? 'text-green-700' : 'text-[#2563EB]'}`}
        >
          {step}
        </span>
        {ready ? (
          <CheckCircle2 className="w-4 h-4 text-green-700" />
        ) : (
          <Circle className="w-4 h-4 text-[#60A5FA]" />
        )}
      </div>
      <p className="text-[12px] font-semibold text-slate-900">{title}</p>
      <p className="text-[11px] text-slate-600 leading-snug">{body}</p>
    </div>
  );
}

function MiniToggle({
  checked,
  onChange,
}: {
  checked: boolean;
  onChange: (next: boolean) => void;
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={() => onChange(!checked)}
      className={`relative shrink-0 w-9 h-5 rounded-full transition-colors ${
        checked ? 'bg-[#2563EB]' : 'bg-slate-300'
      }`}
    >
      <span
        className={`block w-3.5 h-3.5 rounded-full bg-white transition-transform ${
          checked ? 'translate-x-[18px]' : 'translate-x-[3px]'
        }`}
      />
    </button>
  );
}
