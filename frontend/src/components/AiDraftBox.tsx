import { useState } from 'react';
import { api, ApiError } from '../lib/api';
import type { ParsedRequestResponse } from '../types';

interface AiDraftBoxProps {
  onParsed: (result: ParsedRequestResponse) => void;
}

export function AiDraftBox({ onParsed }: AiDraftBoxProps) {
  const [prompt, setPrompt] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  async function handleParse() {
    if (!prompt.trim()) return;
    setLoading(true);
    setError(null);
    setNotice(null);

    try {
      const data = await api.post<ParsedRequestResponse>('/api/ai/parse-request', { prompt });
      onParsed(data);
      setNotice(
        data.items.length > 0
          ? `Auto-filled ${data.items.length} catalogue item(s). Review before submitting.`
          : 'No exact catalogue items matched—justification filled, please select items manually.'
      );
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'AI parsing failed. Please fill the form manually.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="rounded-xl border border-emerald-200 bg-emerald-50/60 p-4">
      <div className="flex items-center justify-between">
        <h2 className="text-sm font-semibold text-emerald-900">AI Quick-Draft</h2>
        <span className="text-xs text-emerald-700">Matches active INR catalogue only</span>
      </div>

      <textarea
        rows={2}
        value={prompt}
        onChange={(e) => setPrompt(e.target.value)}
        placeholder="e.g. Need 5 boxes of nitrile gloves and 2 vials of Taq polymerase by next Friday for fermentation run #12"
        className="mt-2 w-full rounded-md border border-emerald-200 bg-white px-3 py-2 text-sm focus:border-emerald-600 focus:outline-none"
      />

      <div className="mt-2 flex flex-wrap items-center justify-between gap-2">
        <div className="text-xs">
          {error && <span className="text-red-600">{error}</span>}
          {notice && <span className="text-emerald-800">{notice}</span>}
        </div>

        <button
          type="button"
          onClick={handleParse}
          disabled={loading || !prompt.trim()}
          className="rounded-md bg-emerald-700 px-3.5 py-1.5 text-sm font-medium text-white hover:bg-emerald-800 disabled:opacity-50"
        >
          {loading ? 'Parsing...' : 'Auto-Fill Form'}
        </button>
      </div>
    </div>
  );
}
