import { useMemo, useState } from 'react';
import { Check, Copy, FileCode2, Search } from 'lucide-react';
import { ANDROID_PROJECT_FILES, ANDROID_PROJECT_META } from '../data/generatedAndroidProject';

export function SourceExplorer() {
  const [search, setSearch] = useState('');
  const [selectedPath, setSelectedPath] = useState(
    'app/src/main/java/com/nova/paymentannouncer/tts/HindiTtsManager.kt'
  );
  const [copied, setCopied] = useState(false);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return ANDROID_PROJECT_FILES;
    return ANDROID_PROJECT_FILES.filter((f) => f.path.toLowerCase().includes(q));
  }, [search]);

  const activeFile = useMemo(
    () => ANDROID_PROJECT_FILES.find((f) => f.path === selectedPath) ?? ANDROID_PROJECT_FILES[0],
    [selectedPath]
  );

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // Clipboard may be blocked in restricted iframes
    }
  };

  return (
    <section id="source" className="py-16 border-t border-slate-100">
      <div className="max-w-6xl mx-auto px-6">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-8">
          <div className="max-w-2xl">
            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900">
              Native Android project source
            </h2>
            <p className="mt-2 text-[15px] text-slate-600 tabular-nums">
              {ANDROID_PROJECT_META.fileCount} files · Kotlin {ANDROID_PROJECT_META.kotlinVersion} ·
              AGP {ANDROID_PROJECT_META.agpVersion} · minSdk {ANDROID_PROJECT_META.minSdk} (Android
              8.0+) · targetSdk {ANDROID_PROJECT_META.targetSdk}
            </p>
          </div>
          <div className="relative w-full sm:w-64 shrink-0">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Filter files…"
              aria-label="Filter Android source files"
              className="w-full h-10 pl-9 pr-3 rounded-lg border border-slate-200 bg-white text-[13px] text-slate-900 focus:outline-none focus:ring-2 focus:ring-[#2563EB]"
            />
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 rounded-2xl border border-slate-200 overflow-hidden bg-white">
          <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 bg-slate-50/70 max-h-[500px] overflow-y-auto divide-y divide-slate-100">
            {filtered.map((file) => {
              const active = file.path === activeFile.path;
              const name = file.path.split('/').pop() ?? file.path;
              const dir = file.path.includes('/')
                ? file.path.slice(0, file.path.lastIndexOf('/'))
                : 'root';
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full text-left px-4 py-2.5 flex items-start gap-2.5 transition-colors ${
                    active ? 'bg-[#EFF6FF]' : 'hover:bg-white'
                  }`}
                >
                  <FileCode2
                    className={`w-4 h-4 shrink-0 mt-0.5 ${
                      active ? 'text-[#2563EB]' : 'text-slate-400'
                    }`}
                  />
                  <div className="min-w-0 flex-1">
                    <p
                      className={`text-[13px] font-medium truncate ${
                        active ? 'text-[#2563EB]' : 'text-slate-800'
                      }`}
                    >
                      {name}
                    </p>
                    <p className="text-[11px] font-mono text-slate-400 truncate">{dir}</p>
                  </div>
                  <span className="text-[11px] text-slate-400 tabular-nums shrink-0 mt-0.5">
                    {file.lines}
                  </span>
                </button>
              );
            })}
            {filtered.length === 0 && (
              <p className="px-4 py-8 text-[13px] text-slate-500 text-center">
                No files match &ldquo;{search}&rdquo;.
              </p>
            )}
          </div>

          <div className="lg:col-span-8 flex flex-col min-w-0">
            <div className="flex items-center justify-between gap-3 px-4 py-3 border-b border-slate-200 bg-white">
              <div className="min-w-0">
                <p className="text-[12px] font-mono font-medium text-slate-800 truncate">
                  {activeFile.path}
                </p>
                <p className="text-[11px] text-slate-500 tabular-nums">
                  {activeFile.lines} lines · {(activeFile.size / 1024).toFixed(1)} KB
                </p>
              </div>
              <button
                type="button"
                onClick={handleCopy}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 text-[12px] font-medium text-slate-700 hover:border-[#2563EB] hover:text-[#2563EB] transition-colors whitespace-nowrap shrink-0"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-green-700" /> : <Copy className="w-3.5 h-3.5" />}
                {copied ? 'Copied' : 'Copy file'}
              </button>
            </div>
            <pre className="p-4 text-[12px] leading-relaxed font-mono text-slate-800 bg-slate-50/40 overflow-auto max-h-[450px]">
              <code>{activeFile.content}</code>
            </pre>
          </div>
        </div>
      </div>
    </section>
  );
}
