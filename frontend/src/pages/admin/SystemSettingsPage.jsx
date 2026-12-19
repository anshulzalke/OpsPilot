import { useCallback, useEffect, useState } from 'react';
import { Save } from 'lucide-react';
import { adminService } from '../../services/adminService';
import { useToast } from '../../context/ToastContext';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import ErrorState from '../../components/ui/ErrorState';

export default function SystemSettingsPage() {
  const { showToast } = useToast();
  const [settings, setSettings] = useState([]);
  const [draft, setDraft] = useState({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const loadSettings = useCallback(async () => {
    setError('');
    try {
      const list = await adminService.listSettings();
      setSettings(list);
      const map = {};
      list.forEach((s) => {
        map[s.key] = s.value;
      });
      setDraft(map);
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load system settings');
    }
  }, []);

  useEffect(() => {
    loadSettings();
  }, [loadSettings]);

  const handleSave = async () => {
    setSaving(true);
    try {
      const updated = await adminService.updateSettings(draft);
      setSettings(updated);
      showToast({ type: 'success', title: 'System settings saved' });
    } catch (err) {
      showToast({ type: 'error', title: 'Save failed', message: err.response?.data?.message });
    } finally {
      setSaving(false);
    }
  };

  if (error) {
    return <ErrorState message={error} onRetry={loadSettings} />;
  }

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">System Settings</h1>
        <p className="text-sm text-slate-500 mt-1">
          Configure global operational toggles persisted in MySQL.
        </p>
      </div>

      <Card title="Operational Configuration">
        <div className="space-y-5">
          {settings.map((setting) => {
            const val = draft[setting.key] ?? '';
            const isBoolean = val === 'true' || val === 'false';
            return (
              <div
                key={setting.key}
                className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-4 last:border-0 last:pb-0"
              >
                <div className="max-w-md">
                  <p className="font-mono text-xs font-semibold text-slate-900">{setting.key}</p>
                  <p className="text-xs text-slate-500 mt-0.5">{setting.description}</p>
                </div>
                {isBoolean ? (
                  <select
                    value={val}
                    onChange={(e) =>
                      setDraft((prev) => ({ ...prev, [setting.key]: e.target.value }))
                    }
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm"
                  >
                    <option value="true">Enabled (true)</option>
                    <option value="false">Disabled (false)</option>
                  </select>
                ) : (
                  <input
                    type="text"
                    value={val}
                    onChange={(e) =>
                      setDraft((prev) => ({ ...prev, [setting.key]: e.target.value }))
                    }
                    className="w-36 rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                  />
                )}
              </div>
            );
          })}

          <div className="pt-2 flex justify-end">
            <Button onClick={handleSave} loading={saving}>
              <Save className="h-4 w-4" />
              Save Settings
            </Button>
          </div>
        </div>
      </Card>
    </div>
  );
}
