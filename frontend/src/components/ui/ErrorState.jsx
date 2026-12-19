import { AlertTriangle } from 'lucide-react';
import Button from './Button';

export default function ErrorState({ title = 'Unable to load data', message, onRetry }) {
  return (
    <div className="rounded-xl border border-red-200 bg-red-50/70 p-6 flex flex-col items-center text-center">
      <AlertTriangle className="h-7 w-7 text-red-600 mb-2" />
      <h4 className="text-sm font-semibold text-red-900">{title}</h4>
      {message && <p className="text-xs text-red-700 mt-1 max-w-md">{message}</p>}
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry} className="mt-4">
          Retry
        </Button>
      )}
    </div>
  );
}
