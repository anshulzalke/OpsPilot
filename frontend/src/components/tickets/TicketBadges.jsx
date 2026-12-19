import Badge from '../ui/Badge';

const PRIORITY_TONES = {
  CRITICAL: 'red',
  HIGH: 'amber',
  MEDIUM: 'blue',
  LOW: 'neutral',
};

const STATUS_TONES = {
  OPEN: 'blue',
  ASSIGNED: 'purple',
  IN_PROGRESS: 'amber',
  PENDING: 'neutral',
  RESOLVED: 'green',
  CLOSED: 'neutral',
  REOPENED: 'red',
  CANCELLED: 'neutral',
};

export function PriorityBadge({ priority }) {
  return <Badge tone={PRIORITY_TONES[priority] || 'neutral'}>{priority}</Badge>;
}

export function StatusBadge({ status }) {
  return <Badge tone={STATUS_TONES[status] || 'neutral'}>{status?.replace('_', ' ')}</Badge>;
}
