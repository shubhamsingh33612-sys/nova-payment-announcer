// TypeScript mirror of Android Kotlin engine:
// SupportedUpiApps.kt, UpiNotificationParser.kt, HindiAmountFormatter.kt, DuplicateGuard.kt

export interface SupportedUpiApp {
  packageName: string;
  displayName: string;
  shortCode: string;
}

export const SUPPORTED_UPI_APPS: SupportedUpiApp[] = [
  { packageName: 'com.phonepe.app', displayName: 'PhonePe', shortCode: 'PE' },
  { packageName: 'com.phonepe.app.business', displayName: 'PhonePe', shortCode: 'PB' },
  { packageName: 'com.google.android.apps.nbu.paisa.user', displayName: 'Google Pay', shortCode: 'GP' },
  { packageName: 'net.one97.paytm', displayName: 'Paytm', shortCode: 'PM' },
  { packageName: 'com.paytm.business', displayName: 'Paytm', shortCode: 'PB' },
  { packageName: 'in.org.npci.upiapp', displayName: 'BHIM', shortCode: 'BH' },
  { packageName: 'in.amazon.mShop.android.shopping', displayName: 'Amazon Pay', shortCode: 'AP' },
  { packageName: 'com.bharatpe.app', displayName: 'BharatPe', shortCode: 'BP' },
  { packageName: 'com.dreamplug.androidapp', displayName: 'CRED', shortCode: 'CR' },
  { packageName: 'com.naviapp', displayName: 'Navi', shortCode: 'NV' },
  { packageName: 'money.super.payments', displayName: 'super.money', shortCode: 'SM' },
  { packageName: 'com.whatsapp', displayName: 'WhatsApp', shortCode: 'WA' },
  { packageName: 'com.mobikwik_new', displayName: 'MobiKwik', shortCode: 'MK' },
];

export type IgnoreReason =
  | 'Unsupported app'
  | 'Empty notification'
  | 'OTP / PIN / security message blocked'
  | 'Promotional or reward message ignored'
  | 'Outgoing / debit notification ignored'
  | 'Request / pending notification ignored'
  | 'No confirmed incoming payment phrase'
  | 'Amount missing or ambiguous — not guessed'
  | 'Duplicate alert suppressed';

export type ParseDecision =
  | {
      kind: 'incoming';
      app: SupportedUpiApp;
      amount: number;
      senderName: string | null;
      rawTitle: string;
      rawText: string;
      fingerprint: string;
    }
  | {
      kind: 'ignored';
      reason: IgnoreReason;
    };

export interface PaymentAlert {
  id: string;
  appPackage: string;
  appName: string;
  shortCode: string;
  amount: number;
  senderName: string | null;
  spokenText: string;
  rawSummary: string;
  fingerprint: string;
  timestampMillis: number;
}

export interface AnnouncerSettings {
  announcementsEnabled: boolean;
  foregroundServiceEnabled: boolean;
  preferFemaleVoice: boolean;
  selectedVoiceURI: string | null;
  volume: number;
  speechRate: number;
  includeAppName: boolean;
  includeSenderName: boolean;
  duplicateWindowSeconds: number;
  enabledAppPackages: string[];
}

export const DEFAULT_SETTINGS: AnnouncerSettings = {
  announcementsEnabled: true,
  foregroundServiceEnabled: true,
  preferFemaleVoice: true,
  selectedVoiceURI: null,
  volume: 0.9,
  speechRate: 0.95,
  includeAppName: true,
  includeSenderName: false,
  duplicateWindowSeconds: 45,
  enabledAppPackages: SUPPORTED_UPI_APPS.map((a) => a.packageName),
};

const MAX_REASONABLE_AMOUNT = 1_000_000;

const SENSITIVE_PATTERNS = [
  /\botp\b/i,
  /\bone[\s-]?time[\s-]?password\b/i,
  /\bupi\s*pin\b/i,
  /\bmpin\b/i,
  /\bcvv\b/i,
  /\bpassword\b/i,
  /\bverification\s*code\b/i,
  /\bdo\s*not\s*share\b/i,
  /\blogin\s*(code|alert|attempt)\b/i,
];

const PROMO_PATTERNS = [
  /\bcashback\b/i,
  /\bscratch\s*card\b/i,
  /\breward(s)?\b/i,
  /\bcoupon\b/i,
  /\bvoucher\b/i,
  /\bdiscount\b/i,
  /\boffer\b/i,
  /\bwin\s+(up\s*to|rs|₹)\b/i,
  /\bearn\s+(up\s*to|rs|₹)\b/i,
  /\bget\s+up\s*to\b/i,
  /\bflat\s+(rs\.?|inr|₹)\b/i,
  /\bbill\s+(reminder|due)\b/i,
];

const OUTGOING_PATTERNS = [
  /\bpaid\s+(to|rs|inr|₹|\d)/i,
  /\byou\s+paid\b/i,
  /\bsent\s+(to|rs|inr|₹|\d)/i,
  /\byou\s+sent\b/i,
  /\bdebited\b/i,
  /\bwithdrawn\b/i,
  /\bpayment\s+successful\s+to\b/i,
  /\btransfer(red)?\s+to\b/i,
  /\bdeducted\b/i,
  /\bpurchase(d)?\b/i,
  /\bautopay\s+debited\b/i,
  /भुकतान\s*किया|भुगतान\s*किया|भेजे|काटे\s*गए|डेबिट/i,
];

const REQUEST_OR_PENDING_PATTERNS = [
  /\brequested\b/i,
  /\bpayment\s+request\b/i,
  /\bcollect\s+request\b/i,
  /\bhas\s+sent\s+a\s+request\b/i,
  /\bapprove\s+to\s+pay\b/i,
  /\bpending\b/i,
  /\bfailed\b/i,
  /\bdeclined\b/i,
  /\bcancelled\b/i,
  /\bexpired\b/i,
  /\bwill\s+be\s+credited\b/i,
  /\brefund\s+initiated\b/i,
  /अनुरोध|लंबित|विफल/i,
];

const INCOMING_PATTERNS = [
  /\breceived\b/i,
  /\bcredited\b/i,
  /\bhas\s+paid\s+you\b/i,
  /\bpaid\s+you\b/i,
  /\bsent\s+you\b/i,
  /\bdeposited\b/i,
  /\bmoney\s+received\b/i,
  /\bpayment\s+received\b/i,
  /प्राप्त\s*हुए|प्राप्त\s*हुआ|जमा\s*हुए|जमा\s*किए|क्रेडिट\s*हुए/i,
];

const CURRENCY_AMOUNT_REGEX =
  /(?:₹|rs\.?|inr)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)/gi;

const SENDER_PATTERNS = [
  /^(.*?)\s+(?:paid|sent)\s+you\b/i,
  /\bfrom\s+([A-Za-z][A-Za-z0-9\s.&]{1,36}?)(?:\s+(?:via|on|to|in|upi|ref|utr)\b|[.,!]|$)/i,
  /\breceived\s+(?:₹|rs\.?|inr)?\s*[0-9,.]+\s+from\s+([A-Za-z][A-Za-z0-9\s.&]{1,36})/i,
];

function extractUnambiguousAmount(combined: string): number | null {
  const cleaned = combined.replace(
    /(?:avl\.?|available|updated|total)\s*bal(?:ance)?\s*(?:is|:)?\s*(?:₹|rs\.?|inr)?\s*[0-9,]+(?:\.[0-9]{1,2})?/gi,
    ' '
  );
  const distinct = new Set<string>();
  const matches = cleaned.matchAll(CURRENCY_AMOUNT_REGEX);
  for (const m of matches) {
    const num = Number(m[1].replace(/,/g, ''));
    if (Number.isFinite(num) && num > 0 && num <= MAX_REASONABLE_AMOUNT) {
      distinct.add(num.toFixed(2));
    }
  }
  if (distinct.size !== 1) return null;
  return Number(Array.from(distinct)[0]);
}

function extractSender(title: string, text: string): string | null {
  for (const source of [title, text]) {
    if (!source.trim()) continue;
    for (const pattern of SENDER_PATTERNS) {
      const m = source.match(pattern);
      const found = m?.[1]?.trim();
      if (found) {
        const sanitized = found
          .replace(/^(?:rs\.?|inr|₹|money|payment|you)\s*/i, '')
          .trim();
        if (sanitized.length >= 2 && sanitized.length <= 36 && sanitized.toLowerCase() !== 'bank') {
          return sanitized;
        }
      }
    }
  }
  return null;
}

function simpleHash(input: string): string {
  let h1 = 0xdeadbeef ^ input.length;
  let h2 = 0x41c6ce57 ^ input.length;
  for (let i = 0; i < input.length; i++) {
    const ch = input.charCodeAt(i);
    h1 = Math.imul(h1 ^ ch, 2654435761);
    h2 = Math.imul(h2 ^ ch, 1597334677);
  }
  h1 = Math.imul(h1 ^ (h1 >>> 16), 2246822507) ^ Math.imul(h2 ^ (h2 >>> 13), 3266489909);
  h2 = Math.imul(h2 ^ (h2 >>> 16), 2246822507) ^ Math.imul(h1 ^ (h1 >>> 13), 3266489909);
  return (4294967296 * (2097151 & h2) + (h1 >>> 0)).toString(16).slice(0, 14);
}

export function parseUpiNotification(
  packageName: string,
  title: string,
  text: string,
  enabledPackages: string[]
): ParseDecision {
  const app = SUPPORTED_UPI_APPS.find((a) => a.packageName === packageName);
  if (!app || !enabledPackages.includes(packageName)) {
    return { kind: 'ignored', reason: 'Unsupported app' };
  }

  const cleanTitle = title.trim();
  const cleanText = text.trim();
  const combined = [cleanTitle, cleanText].filter(Boolean).join(' ').replace(/\s+/g, ' ').trim();
  if (!combined) {
    return { kind: 'ignored', reason: 'Empty notification' };
  }

  if (SENSITIVE_PATTERNS.some((r) => r.test(combined))) {
    return { kind: 'ignored', reason: 'OTP / PIN / security message blocked' };
  }
  if (PROMO_PATTERNS.some((r) => r.test(combined))) {
    return { kind: 'ignored', reason: 'Promotional or reward message ignored' };
  }
  if (REQUEST_OR_PENDING_PATTERNS.some((r) => r.test(combined))) {
    return { kind: 'ignored', reason: 'Request / pending notification ignored' };
  }

  const hasDirectPaidYou = /\b(paid|sent)\s+you\b/i.test(combined);
  if (!hasDirectPaidYou && OUTGOING_PATTERNS.some((r) => r.test(combined))) {
    return { kind: 'ignored', reason: 'Outgoing / debit notification ignored' };
  }

  if (!INCOMING_PATTERNS.some((r) => r.test(combined))) {
    return { kind: 'ignored', reason: 'No confirmed incoming payment phrase' };
  }

  const amount = extractUnambiguousAmount(combined);
  if (amount === null) {
    return { kind: 'ignored', reason: 'Amount missing or ambiguous — not guessed' };
  }

  const senderName = extractSender(cleanTitle, cleanText);
  const fingerprint = simpleHash(
    [packageName, amount.toFixed(2), senderName?.toLowerCase() ?? '', combined.toLowerCase().slice(0, 120)].join('|')
  );

  return {
    kind: 'incoming',
    app,
    amount,
    senderName,
    rawTitle: cleanTitle,
    rawText: cleanText,
    fingerprint,
  };
}

export function formatDisplayAmount(amount: number): string {
  const hasPaise = Math.round(amount * 100) % 100 !== 0;
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: hasPaise ? 2 : 0,
    maximumFractionDigits: 2,
  }).format(amount);
}

function appNameInHindi(appName: string): string {
  switch (appName.toLowerCase()) {
    case 'phonepe':
      return 'फ़ोनपे';
    case 'google pay':
    case 'gpay':
      return 'गूगल पे';
    case 'paytm':
      return 'पेटीएम';
    case 'bhim':
      return 'भीम यूपीआई';
    case 'amazon pay':
      return 'अमेज़न पे';
    case 'bharatpe':
      return 'भारतपे';
    case 'cred':
      return 'क्रेड';
    case 'navi':
      return 'नवी';
    case 'super.money':
      return 'सुपरमनी';
    case 'whatsapp':
      return 'व्हाट्सएप';
    case 'mobikwik':
      return 'मोबिक्विक';
    default:
      return appName;
  }
}

export function buildHindiAnnouncement(
  amount: number,
  appName: string,
  senderName: string | null,
  includeAppName: boolean,
  includeSenderName: boolean
): string {
  const totalPaise = Math.round(amount * 100);
  const rupees = Math.floor(totalPaise / 100);
  const paise = totalPaise % 100;
  const amountSpeech = paise > 0 ? `${rupees} रुपये ${paise} पैसे` : `${rupees} रुपये`;

  const parts: string[] = [];
  if (includeAppName && appName.trim()) {
    parts.push(`${appNameInHindi(appName)} पर`);
  }
  if (includeSenderName && senderName?.trim()) {
    parts.push(`${senderName.trim()} से`);
  }
  parts.push(`${amountSpeech} प्राप्त हुए। कृपया ऐप में पुष्टि करें।`);
  return parts.join(' ');
}

export const HINDI_TEST_ANNOUNCEMENT =
  'नोवा पेमेंट अनाउंसर तैयार है। उदाहरण: फ़ोनपे पर पांच सौ रुपये प्राप्त हुए। यह केवल सूचना है, बैंक सत्यापन नहीं।';
