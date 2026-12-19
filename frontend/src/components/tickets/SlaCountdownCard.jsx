import { useEffect, useState } from 'react';
import { Clock, AlertTriangle, CheckCircle2, PauseCircle } from 'lucide-react';
import { slaService } from '../../services/slaService';
import Card from '../ui/Card';
import Badge from '../ui/Badge';

const SLA_TONE = {
  ON_TRACK: 'green',
  AT_RISK: 'amber',
  BREACHED: 'red',
  MET: 'green',
  PAUSED: 'neutral',
};

function formatCountdown(targetIso, nowMs, completedAt, breached) {
  if (completedAt) {
    return breached ? 'Completed (Breached)' : 'Completed on time';
  }
  const diffMs = new Date(targetIso).getTime() - nowMs;
  const overdue = diffMs < 0;
  const absSeconds = Math.floor(Math.abs(diffMs) / 1000);
  const hours = Math.floor(absSeconds / 3600);
  const mins = Math.floor((absSeconds % 3600) / 60);
  const secs = absSeconds % 60;
  const formatted = `${hours > 0 ? `${hours}h ` : ''}${String(mins).padStart(2, '0')}m ${String(secs).padStart(2, '0')}s`;
  return overdue ? `Overdue by ${formatted}` : `${formatted} remaining`;
}

export default function SlaCountdownCard({ ticketId, escalationLevel = 0 }) {
  const [sla, setSla] = useState(null);
  const [nowMs, setNowMs] = useState(Date.now());

  useEffect(() => {
    slaService.getTicketSla(ticketId).then(setSla).catch(() => setSla(null));
  }, [ticketId]);

  useEffect(() => {
    const timer = setInterval(() => setNowMs(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);

  if (!sla) return null;

  const StatusIcon =
    sla.slaStatus === 'BREACHED'
      ? AlertTriangle
      : sla.slaStatus === 'PAUSED'
      ? PauseCircle
      : sla.slaStatus === 'MET'
      ? CheckCircle2
      : Clock;

  return (
    <Card title="SLA Tracking" subtitle="UTC elapsed-time service commitments">
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <Badge tone={SLA_TONE[sla.slaStatus] || 'neutral'}>
            <StatusIcon className="h-3.5 w-3.5" />
            {sla.slaStatus.replace('_', ' ')}
          </Badge>
          {escalationLevel > 0 && (
            <Badge tone="red">Escalation Level {escalationLevel}</Badge>
          )}
        </div>

        <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-3 space-y-1">
          <div className="flex items-center justify-between text-xs">
            <span className="font-medium text-slate-500">First Response Target</span>
            <span className="text-slate-700">{sla.responseTargetMinutes}m</span>
          </div>
          <p className={`text-sm font-semibold ${sla.responseBreached ? 'text-red-600' : 'text-slate-900'}`}>
            {sla.slaStatus === 'PAUSED' && !sla.firstResponseAt
              ? 'Paused'
              : formatCountdown(sla.responseDueAt, nowMs, sla.firstResponseAt, sla.responseBreached)}
          </p>
        </div>

        <div className="rounded-lg border border-slate-200 bg-slate-50/70 p-3 space-y-1">
          <div className="flex items-center justify-between text-xs">
            <span className="font-medium text-slate-500">Resolution Target</span>
            <span className="text-slate-700">{sla.resolutionTargetMinutes}m</span>
          </div>
          <p className={`text-sm font-semibold ${sla.resolutionBreached ? 'text-red-600' : 'text-slate-900'}`}>
            {sla.slaStatus === 'PAUSED' && !sla.resolvedAt
              ? 'Paused'
              : formatCountdown(sla.resolutionDueAt, nowMs, sla.resolvedAt, sla.resolutionBreached)}
          </p>
        </div>
      </div>
    </Card>
  );
}
