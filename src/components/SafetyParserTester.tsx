import { useState } from 'react';
import { ShieldAlert, ShieldCheck, Volume2 } from 'lucide-react';
import {
  AnnouncerSettings,
  PaymentAlert,
  ParseDecision,
  SUPPORTED_UPI_APPS,
  buildHindiAnnouncement,
  formatDisplayAmount,
  parseUpiNotification,
} from '../lib/upiEngine';

interface PresetSample {
  id: string;
  label: string;
  packageName: string;
  title: string;
  text: string;
}

const PRESET_SAMPLES: PresetSample[] = [
  {
    id: 'phonepe-in',
    label: 'PhonePe Received',
    packageName: 'com.phonepe.app',
    title: 'Money Received',
    text: 'Received ₹500 from Rahul Sharma via UPI',
  },
  {
    id: 'gpay-in',
    label: 'Google Pay Paid You',
    packageName: 'com.google.android.apps.nbu.paisa.user',
    title: 'Ananya Verma paid you ₹1,250.50',
    text: 'Credited to your linked bank account',
  },
  {
    id: 'paytm-out',
    label: 'Paytm Outgoing',
    packageName: 'net.one97.paytm',
    title: 'Payment Successful',
    text: 'You paid ₹750 to Metro Grocery Store',
  },
  {
    id: 'otp-block',
    label: 'OTP / UPI PIN',
    packageName: 'com.phonepe.app',
    title: 'Security Alert',
    text: 'Your OTP is 482193. Do not share UPI PIN for ₹500 request.',
  },
  {
    id: 'collect',
    label: 'Collect Request',
    packageName: 'com.google.android.apps.nbu.paisa.user',
    title: 'Payment Request',
    text: 'Vikram requested ₹300 from you. Approve to pay.',
  },
  {
    id: 'ambiguous',
    label: 'Ambiguous Amounts',
    packageName: 'com.phonepe.app',
    title: 'Received payment',
    text: 'Received ₹200 or ₹350 adjustment confirmed',
  },
];

interface SafetyParserTesterProps {
  settings: AnnouncerSettings;
  recentFingerprints: Map<string, number>;
  onIncomingAlert: (alert: PaymentAlert, speakNow: boolean) => void;
}

export function SafetyParserTester({
  settings,
  recentFingerprints,
  onIncomingAlert,
}: SafetyParserTesterProps) {
  const [pkg, setPkg] = useState(PRESET_SAMPLES[0].packageName);
  const [title, setTitle] = useState(PRESET_SAMPLES[0].title);
  const [text, setText] = useState(PRESET_SAMPLES[0].text);
  const [lastResult, setLastResult] = useState<{
    decision: ParseDecision;
    spokenText?: string;
    duplicateBlocked?: boolean;
  } | null>(null);

  const runSimulation = (samplePkg: string, sampleTitle: string, sampleText: string) => {
    const decision = parseUpiNotification(
      samplePkg,
      sampleTitle,
      sampleText,
      settings.enabledAppPackages
    );

    if (decision.kind === 'ignored') {
      setLastResult({ decision });
      return;
    }

    const now = Date.now();
    const prevAt = recentFingerprints.get(decision.fingerprint);
    if (prevAt && now - prevAt < settings.duplicateWindowSeconds * 1000) {
      setLastResult({
        decision: { kind: 'ignored', reason: 'Duplicate alert suppressed' },
        duplicateBlocked: true,
      });
      return;
    }

    const spokenText = buildHindiAnnouncement(
      decision.amount,
      decision.app.displayName,
      decision.senderName,
      settings.includeAppName,
      settings.includeSenderName
    );

    setLastResult({ decision, spokenText });
    onIncomingAlert(
      {
        id: `${now}-${decision.fingerprint}`,
        appPackage: decision.app.packageName,
        appName: decision.app.displayName,
        shortCode: decision.app.shortCode,
        amount: decision.amount,
        senderName: decision.senderName,
        spokenText,
        rawSummary: `${sampleTitle} — ${sampleText}`.slice(0, 140),
        fingerprint: decision.fingerprint,
        timestampMillis: now,
      },
      settings.announcementsEnabled
    );
  };

  return (
    <section id="tester" className="py-16 border-t border-slate-100">
      <div className="max-w-6xl mx-auto px-6">
        <div className="max-w-2xl mb-8">
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900">
            Payment safety parser tester
          </h2>
          <p className="mt-2 text-[15px] text-slate-600 leading-relaxed">
            This runs the exact incoming-only rules packaged inside{' '}
            <span className="font-mono text-[13px] text-slate-800">UpiNotificationParser.kt</span>.
            Outgoing payments, OTP messages, collect requests, and ambiguous amounts are rejected.
          </p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          <div className="lg:col-span-7 space-y-5">
            <div className="flex flex-wrap gap-2">
              {PRESET_SAMPLES.map((preset) => (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => {
                    setPkg(preset.packageName);
                    setTitle(preset.title);
                    setText(preset.text);
                    runSimulation(preset.packageName, preset.title, preset.text);
                  }}
                  className="px-3 py-1.5 rounded-lg border border-slate-200 bg-white text-[13px] font-medium text-slate-700 hover:border-[#2563EB] hover:text-[#2563EB] transition-colors whitespace-nowrap"
                >
                  {preset.label}
                </button>
              ))}
            </div>

            <div className="rounded-2xl border border-slate-200 bg-slate-50/60 p-5 space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <label className="block space-y-1.5">
                  <span className="text-[12px] font-medium text-slate-700">Source app package</span>
                  <select
                    value={pkg}
                    onChange={(e) => setPkg(e.target.value)}
                    className="w-full h-10 rounded-lg border border-slate-200 bg-white px-3 text-[13px] text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#2563EB]"
                  >
                    {SUPPORTED_UPI_APPS.map((a) => (
                      <option key={a.packageName} value={a.packageName}>
                        {a.displayName} ({a.packageName})
                      </option>
                    ))}
                    <option value="com.unknown.app">Unknown App (com.unknown.app)</option>
                  </select>
                </label>
                <label className="block space-y-1.5">
                  <span className="text-[12px] font-medium text-slate-700">Notification title</span>
                  <input
                    type="text"
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    className="w-full h-10 rounded-lg border border-slate-200 bg-white px-3 text-[13px] text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#2563EB]"
                  />
                </label>
              </div>

              <label className="block space-y-1.5">
                <span className="text-[12px] font-medium text-slate-700">Notification text</span>
                <input
                  type="text"
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  className="w-full h-10 rounded-lg border border-slate-200 bg-white px-3 text-[13px] text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#2563EB]"
                />
              </label>

              <button
                type="button"
                onClick={() => runSimulation(pkg, title, text)}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-[#2563EB] text-white text-[14px] font-semibold hover:bg-[#1D4ED8] transition-colors"
              >
                <Volume2 className="w-4 h-4" />
                Run Safety Check &amp; Announce
              </button>
            </div>
          </div>

          <div className="lg:col-span-5">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 space-y-4">
              <p className="text-[13px] font-semibold text-slate-900">Parser Decision</p>

              {!lastResult ? (
                <p className="text-[14px] text-slate-500 leading-relaxed">
                  Select a preset scenario or type any notification text to inspect whether NOVA
                  announces it or safely blocks it.
                </p>
              ) : lastResult.decision.kind === 'incoming' ? (
                <div className="space-y-3">
                  <div className="flex items-start gap-2.5 text-[#2563EB]">
                    <ShieldCheck className="w-5 h-5 shrink-0 mt-0.5" />
                    <div>
                      <p className="text-[15px] font-semibold text-slate-900">
                        Incoming payment alert accepted
                      </p>
                      <p className="text-[13px] text-slate-600 tabular-nums mt-0.5">
                        {lastResult.decision.app.displayName} ·{' '}
                        {formatDisplayAmount(lastResult.decision.amount)}
                        {lastResult.decision.senderName
                          ? ` · ${lastResult.decision.senderName}`
                          : ''}
                      </p>
                    </div>
                  </div>
                  <div className="rounded-xl bg-[#EFF6FF] border border-[#BFDBFE] p-3.5 space-y-1">
                    <p className="text-[11px] font-medium text-[#2563EB]">Spoken Hindi output</p>
                    <p className="text-[14px] text-slate-900 leading-relaxed">
                      {lastResult.spokenText}
                    </p>
                  </div>
                  <p className="text-[12px] text-slate-500">
                    Re-running the same alert within {settings.duplicateWindowSeconds}s triggers
                    duplicate suppression.
                  </p>
                </div>
              ) : (
                <div className="space-y-3">
                  <div className="flex items-start gap-2.5 text-amber-700">
                    <ShieldAlert className="w-5 h-5 shrink-0 mt-0.5" />
                    <div>
                      <p className="text-[15px] font-semibold text-slate-900">
                        Safely ignored — not announced
                      </p>
                      <p className="text-[13px] text-slate-600 mt-0.5">
                        {lastResult.decision.reason}
                      </p>
                    </div>
                  </div>
                  <p className="text-[12px] text-slate-500 leading-relaxed">
                    No audio played and no fake history row added. Notification safety rules run
                    before amount extraction.
                  </p>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
