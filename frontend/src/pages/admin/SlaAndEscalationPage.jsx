import { useCallback, useEffect, useState } from 'react';
import { Save } from 'lucide-react';
import { slaService } from '../../services/slaService';
import { useToast } from '../../context/ToastContext';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import DataTable from '../../components/ui/DataTable';
import { PriorityBadge } from '../../components/tickets/TicketBadges';

export default function SlaAndEscalationPage() {
  const { showToast } = useToast();
  const [policies, setPolicies] = useState([]);
  const [rules, setRules] = useState([]);
  const [events, setEvents] = useState([]);
  const [summary, setSummary] = useState(null);
  const [savingPriority, setSavingPriority] = useState('');
  const [savingLevel, setSavingLevel] = useState(null);

  const loadAll = useCallback(async () => {
    try {
      const [pol, r, ev, sum] = await Promise.all([
        slaService.listPolicies(),
        slaService.listEscalationRules(),
        slaService.listEscalations({ page: 0, size: 15 }),
        slaService.getSummary(),
      ]);
      setPolicies(pol);
      setRules(r);
      setEvents(ev.content || []);
      setSummary(sum);
    } catch {
      showToast({ type: 'error', title: 'Failed to load SLA & escalation configuration' });
    }
  }, [showToast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const updatePolicyField = (priority, field, value) => {
    setPolicies((prev) =>
      prev.map((p) => (p.priority === priority ? { ...p, [field]: value } : p))
    );
  };

  const handleSavePolicy = async (policy) => {
    setSavingPriority(policy.priority);
    try {
      await slaService.updatePolicy(policy.priority, {
        responseTargetMinutes: Number(policy.responseTargetMinutes),
        resolutionTargetMinutes: Number(policy.resolutionTargetMinutes),
        warningThresholdPercent: Number(policy.warningThresholdPercent),
        businessHoursOnly: policy.businessHoursOnly,
        active: policy.active,
      });
      showToast({ type: 'success', title: `${policy.priority} SLA policy saved` });
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Save failed', message: err.response?.data?.message });
    } finally {
      setSavingPriority('');
    }
  };

  const updateRuleField = (level, field, value) => {
    setRules((prev) =>
      prev.map((r) => (r.escalationLevel === level ? { ...r, [field]: value } : r))
    );
  };

  const handleSaveRule = async (rule) => {
    setSavingLevel(rule.escalationLevel);
    try {
      await slaService.updateEscalationRule(rule.escalationLevel, {
        name: rule.name,
        triggerCondition: rule.triggerCondition,
        delayMinutesAfterTrigger: Number(rule.delayMinutesAfterTrigger),
        notifyAssignedAgent: rule.notifyAssignedAgent,
        notifyAdmins: rule.notifyAdmins,
        markCriticallyEscalated: rule.markCriticallyEscalated,
        active: rule.active,
      });
      showToast({ type: 'success', title: `Escalation Level ${rule.escalationLevel} saved` });
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Save failed', message: err.response?.data?.message });
    } finally {
      setSavingLevel(null);
    }
  };

  const eventColumns = [
    {
      key: 'escalatedAt',
      header: 'Escalated At',
      render: (row) => <span className="text-xs text-slate-600">{new Date(row.escalatedAt).toLocaleString()}</span>,
    },
    {
      key: 'ticketNumber',
      header: 'Ticket',
      render: (row) => <span className="font-mono text-xs font-semibold text-blue-600">{row.ticketNumber}</span>,
    },
    {
      key: 'escalationLevel',
      header: 'Level',
      render: (row) => <Badge tone="red">Level {row.escalationLevel}</Badge>,
    },
    {
      key: 'escalationReason',
      header: 'Reason',
      render: (row) => <span className="text-xs text-slate-700">{row.escalationReason}</span>,
    },
    {
      key: 'notificationResult',
      header: 'Notification',
      render: (row) => <Badge tone="green">{row.notificationResult}</Badge>,
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">SLA Policies &amp; Escalations</h1>
          <p className="text-sm text-slate-500 mt-1">
            Configure response/resolution targets and automated multi-level escalation rules.
          </p>
        </div>
        {summary && (
          <Badge tone="blue">
            SLA Compliance: {summary.compliancePercentage}% ({summary.breached} breached / {summary.totalTracked} tracked)
          </Badge>
        )}
      </div>

      <Card title="SLA Target Policies (Minutes, UTC)" subtitle="Applied automatically on ticket creation">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <th className="py-2.5 pr-4">Priority</th>
                <th className="py-2.5 pr-4">Response (min)</th>
                <th className="py-2.5 pr-4">Resolution (min)</th>
                <th className="py-2.5 pr-4">Warning (%)</th>
                <th className="py-2.5">Save</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {policies.map((p) => (
                <tr key={p.priority}>
                  <td className="py-3 pr-4">
                    <PriorityBadge priority={p.priority} />
                  </td>
                  <td className="py-3 pr-4">
                    <input
                      type="number"
                      min={1}
                      value={p.responseTargetMinutes}
                      onChange={(e) => updatePolicyField(p.priority, 'responseTargetMinutes', e.target.value)}
                      className="w-24 rounded border border-slate-300 px-2.5 py-1.5 text-sm"
                    />
                  </td>
                  <td className="py-3 pr-4">
                    <input
                      type="number"
                      min={1}
                      value={p.resolutionTargetMinutes}
                      onChange={(e) => updatePolicyField(p.priority, 'resolutionTargetMinutes', e.target.value)}
                      className="w-24 rounded border border-slate-300 px-2.5 py-1.5 text-sm"
                    />
                  </td>
                  <td className="py-3 pr-4">
                    <input
                      type="number"
                      min={10}
                      max={99}
                      value={p.warningThresholdPercent}
                      onChange={(e) => updatePolicyField(p.priority, 'warningThresholdPercent', e.target.value)}
                      className="w-20 rounded border border-slate-300 px-2.5 py-1.5 text-sm"
                    />
                  </td>
                  <td className="py-3">
                    <Button
                      size="sm"
                      loading={savingPriority === p.priority}
                      onClick={() => handleSavePolicy(p)}
                    >
                      <Save className="h-3.5 w-3.5" />
                      Save
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <Card title="Configurable Escalation Rules" subtitle="Evaluated by the distributed background scheduler">
        <div className="space-y-3">
          {rules.map((r) => (
            <div key={r.escalationLevel} className="rounded-xl border border-slate-200 p-4 flex flex-wrap items-center justify-between gap-4">
              <div className="flex flex-wrap items-center gap-3 flex-1 min-w-[260px]">
                <Badge tone="purple">Level {r.escalationLevel}</Badge>
                <input
                  type="text"
                  value={r.name}
                  onChange={(e) => updateRuleField(r.escalationLevel, 'name', e.target.value)}
                  className="rounded border border-slate-300 px-2.5 py-1.5 text-sm font-medium min-w-[200px]"
                />
                <select
                  value={r.triggerCondition}
                  onChange={(e) => updateRuleField(r.escalationLevel, 'triggerCondition', e.target.value)}
                  className="rounded border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                >
                  <option value="RESPONSE_BREACH">RESPONSE_BREACH</option>
                  <option value="RESOLUTION_WARNING">RESOLUTION_WARNING</option>
                  <option value="RESOLUTION_BREACH">RESOLUTION_BREACH</option>
                </select>
                <label className="text-xs text-slate-600 flex items-center gap-1.5">
                  Delay (m)
                  <input
                    type="number"
                    min={0}
                    value={r.delayMinutesAfterTrigger}
                    onChange={(e) => updateRuleField(r.escalationLevel, 'delayMinutesAfterTrigger', e.target.value)}
                    className="w-16 rounded border border-slate-300 px-2 py-1 text-xs"
                  />
                </label>
                <label className="text-xs text-slate-600 flex items-center gap-1.5">
                  <input
                    type="checkbox"
                    checked={r.notifyAssignedAgent}
                    onChange={(e) => updateRuleField(r.escalationLevel, 'notifyAssignedAgent', e.target.checked)}
                  />
                  Agent
                </label>
                <label className="text-xs text-slate-600 flex items-center gap-1.5">
                  <input
                    type="checkbox"
                    checked={r.notifyAdmins}
                    onChange={(e) => updateRuleField(r.escalationLevel, 'notifyAdmins', e.target.checked)}
                  />
                  Admins
                </label>
              </div>
              <Button
                size="sm"
                variant="secondary"
                loading={savingLevel === r.escalationLevel}
                onClick={() => handleSaveRule(r)}
              >
                <Save className="h-3.5 w-3.5" />
                Save Rule
              </Button>
            </div>
          ))}
        </div>
      </Card>

      <Card title="Recent Escalation Events" padding={false}>
        <DataTable
          columns={eventColumns}
          rows={events}
          emptyTitle="No escalations triggered"
          emptyDescription="Tickets breaching SLA rules will appear here."
        />
      </Card>
    </div>
  );
}
