import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Download,
  Lock,
  MessageSquare,
  Paperclip,
  Send,
  Sparkles,
  Upload,
  UserCheck,
} from 'lucide-react';
import { ticketService } from '../../services/ticketService';
import { assignmentService } from '../../services/assignmentService';
import { adminService } from '../../services/adminService';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { ROLES } from '../../constants/roles';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import Modal from '../../components/ui/Modal';
import ErrorState from '../../components/ui/ErrorState';
import { Skeleton } from '../../components/ui/Skeleton';
import { PriorityBadge, StatusBadge } from '../../components/tickets/TicketBadges';
import SlaCountdownCard from '../../components/tickets/SlaCountdownCard';

export default function TicketDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { showToast } = useToast();

  const [ticket, setTicket] = useState(null);
  const [comments, setComments] = useState([]);
  const [attachments, setAttachments] = useState([]);
  const [history, setHistory] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [agents, setAgents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [commentBody, setCommentBody] = useState('');
  const [internalNote, setInternalNote] = useState(false);
  const [postingComment, setPostingComment] = useState(false);
  const [uploading, setUploading] = useState(false);

  const [resolveOpen, setResolveOpen] = useState(false);
  const [resolutionSummary, setResolutionSummary] = useState('');
  const [assignAgentId, setAssignAgentId] = useState('');
  const [statusBusy, setStatusBusy] = useState(false);
  const [activeTab, setActiveTab] = useState('conversation');

  const isStaff = user?.role === ROLES.AGENT || user?.role === ROLES.ADMIN;
  const isAdmin = user?.role === ROLES.ADMIN;

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [t, c, a, h] = await Promise.all([
        ticketService.getTicket(id),
        ticketService.listComments(id),
        ticketService.listAttachments(id),
        ticketService.getStatusHistory(id),
      ]);
      setTicket(t);
      setComments(c);
      setAttachments(a);
      setHistory(h);

      if (isStaff) {
        const assignHist = await assignmentService.getHistory(id);
        setAssignments(assignHist);
      }
      if (isAdmin) {
        const agentList = await adminService.listAgents();
        setAgents(agentList);
        if (agentList.length > 0) {
          setAssignAgentId(String(t.assignedAgentId || agentList[0].id));
        }
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to load ticket details');
    } finally {
      setLoading(false);
    }
  }, [id, isStaff, isAdmin]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleStatusChange = async (targetStatus, extra = {}) => {
    setStatusBusy(true);
    try {
      const updated = await ticketService.transitionStatus(id, {
        status: targetStatus,
        reason: extra.reason || `Transitioned to ${targetStatus}`,
        resolutionSummary: extra.resolutionSummary,
      });
      setTicket(updated);
      showToast({ type: 'success', title: `Status updated to ${targetStatus}` });
      setResolveOpen(false);
      setResolutionSummary('');
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Status update failed', message: err.response?.data?.message || 'Invalid transition' });
    } finally {
      setStatusBusy(false);
    }
  };

  const handlePostComment = async (e) => {
    e.preventDefault();
    if (!commentBody.trim()) return;
    setPostingComment(true);
    try {
      const created = await ticketService.addComment(id, {
        body: commentBody.trim(),
        internalNote: isStaff ? internalNote : false,
      });
      setComments((prev) => [...prev, created]);
      setCommentBody('');
      setInternalNote(false);
      showToast({
        type: 'success',
        title: created.internalNote ? 'Internal note added' : 'Reply posted',
      });
    } catch (err) {
      showToast({ type: 'error', title: 'Failed to post comment', message: err.response?.data?.message || 'Error' });
    } finally {
      setPostingComment(false);
    }
  };

  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const uploaded = await ticketService.uploadAttachment(id, file);
      setAttachments((prev) => [...prev, uploaded]);
      showToast({ type: 'success', title: 'Attachment uploaded', message: uploaded.originalFilename });
    } catch (err) {
      showToast({ type: 'error', title: 'Upload failed', message: err.response?.data?.message || 'Unsupported file' });
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleManualAssign = async () => {
    if (!assignAgentId) return;
    setStatusBusy(true);
    try {
      const updated = await assignmentService.manualAssign(id, {
        agentId: Number(assignAgentId),
        reason: 'Assigned by administrator from ticket workspace',
      });
      setTicket(updated);
      showToast({ type: 'success', title: 'Ticket assigned', message: `Assigned to ${updated.assignedAgentName}` });
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Assignment failed', message: err.response?.data?.message || 'Could not assign' });
    } finally {
      setStatusBusy(false);
    }
  };

  const handleAutoAssign = async () => {
    setStatusBusy(true);
    try {
      const updated = await assignmentService.autoAssign(id);
      setTicket(updated);
      showToast({ type: 'success', title: 'Auto-assigned', message: `Routed to ${updated.assignedAgentName}` });
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Auto-assign unavailable', message: err.response?.data?.message || 'No eligible agents' });
    } finally {
      setStatusBusy(false);
    }
  };

  const handleClaim = async () => {
    setStatusBusy(true);
    try {
      const updated = await assignmentService.claimTicket(id);
      setTicket(updated);
      showToast({ type: 'success', title: 'Ticket claimed' });
      loadAll();
    } catch (err) {
      showToast({ type: 'error', title: 'Claim failed', message: err.response?.data?.message });
    } finally {
      setStatusBusy(false);
    }
  };

  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-8 w-64" />
        <Skeleton className="h-48 w-full" />
      </div>
    );
  }

  if (error || !ticket) {
    return <ErrorState message={error || 'Ticket not found'} onRetry={loadAll} />;
  }

  const canAgentWork =
    user?.role === ROLES.AGENT && ticket.assignedAgentId === user.id;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Button variant="ghost" size="sm" onClick={() => navigate(-1)}>
            <ArrowLeft className="h-4 w-4" />
            Back
          </Button>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="font-mono text-sm font-bold text-blue-600">{ticket.ticketNumber}</span>
              <StatusBadge status={ticket.status} />
              <PriorityBadge priority={ticket.priority} />
            </div>
            <h1 className="text-xl font-bold text-slate-900 mt-1">{ticket.title}</h1>
          </div>
        </div>

        {/* Role-scoped action bar */}
        <div className="flex flex-wrap items-center gap-2">
          {user?.role === ROLES.AGENT && !ticket.assignedAgentId && ['OPEN', 'REOPENED'].includes(ticket.status) && (
            <Button onClick={handleClaim} loading={statusBusy}>
              <UserCheck className="h-4 w-4" />
              Claim Ticket
            </Button>
          )}

          {(canAgentWork || isAdmin) && ['ASSIGNED', 'REOPENED', 'PENDING'].includes(ticket.status) && (
            <Button onClick={() => handleStatusChange('IN_PROGRESS')} loading={statusBusy}>
              Start Work
            </Button>
          )}

          {(canAgentWork || isAdmin) && ticket.status === 'IN_PROGRESS' && (
            <Button variant="secondary" onClick={() => handleStatusChange('PENDING')} loading={statusBusy}>
              Mark Pending
            </Button>
          )}

          {(canAgentWork || isAdmin) && ['ASSIGNED', 'IN_PROGRESS', 'PENDING', 'REOPENED'].includes(ticket.status) && (
            <Button onClick={() => setResolveOpen(true)} loading={statusBusy}>
              Resolve Ticket
            </Button>
          )}

          {(user?.role === ROLES.EMPLOYEE || isAdmin) && ticket.status === 'RESOLVED' && (
            <>
              <Button onClick={() => handleStatusChange('CLOSED')} loading={statusBusy}>
                Confirm &amp; Close
              </Button>
              <Button variant="secondary" onClick={() => handleStatusChange('REOPENED', { reason: 'Requester reopened ticket' })} loading={statusBusy}>
                Reopen
              </Button>
            </>
          )}

          {user?.role === ROLES.EMPLOYEE && ['OPEN', 'ASSIGNED', 'PENDING'].includes(ticket.status) && (
            <Button variant="danger" size="sm" onClick={() => handleStatusChange('CANCELLED', { reason: 'Cancelled by requester' })} loading={statusBusy}>
              Cancel Ticket
            </Button>
          )}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Main Column */}
        <div className="lg:col-span-2 space-y-6">
          <Card title="Incident Details">
            <p className="text-sm text-slate-700 whitespace-pre-wrap leading-relaxed">{ticket.description}</p>
            {ticket.resolutionSummary && (
              <div className="mt-5 rounded-lg border border-emerald-200 bg-emerald-50/70 p-4">
                <p className="text-xs font-semibold uppercase tracking-wider text-emerald-800">
                  Resolution Summary
                </p>
                <p className="text-sm text-emerald-950 mt-1">{ticket.resolutionSummary}</p>
              </div>
            )}
          </Card>

          <Card padding={false}>
            <div className="border-b border-slate-100 px-6 flex items-center gap-6">
              {[
                { key: 'conversation', label: `Conversation (${comments.length})` },
                { key: 'attachments', label: `Attachments (${attachments.length})` },
                { key: 'history', label: `Status History (${history.length})` },
                ...(isStaff ? [{ key: 'assignments', label: `Assignments (${assignments.length})` }] : []),
              ].map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => setActiveTab(tab.key)}
                  className={`py-3.5 text-sm font-medium border-b-2 transition-colors cursor-pointer ${
                    activeTab === tab.key
                      ? 'border-blue-600 text-blue-600'
                      : 'border-transparent text-slate-500 hover:text-slate-800'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="p-6">
              {activeTab === 'conversation' && (
                <div className="space-y-5">
                  <div className="space-y-3">
                    {comments.length === 0 ? (
                      <p className="text-sm text-slate-500">No comments yet.</p>
                    ) : (
                      comments.map((c) => (
                        <div
                          key={c.id}
                          className={`rounded-xl border p-4 ${
                            c.internalNote
                              ? 'border-amber-200 bg-amber-50/70'
                              : 'border-slate-200 bg-slate-50/60'
                          }`}
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-semibold text-slate-900">{c.authorName}</span>
                              <Badge tone="neutral">{c.authorRole}</Badge>
                              {c.internalNote && (
                                <Badge tone="amber">
                                  <Lock className="h-3 w-3" />
                                  Internal Note (Private)
                                </Badge>
                              )}
                            </div>
                            <span className="text-[11px] text-slate-500">
                              {new Date(c.createdAt).toLocaleString()}
                            </span>
                          </div>
                          <p className="text-sm text-slate-700 whitespace-pre-wrap">{c.body}</p>
                        </div>
                      ))
                    )}
                  </div>

                  {(!isStaff || ticket.assignedAgentId || isAdmin) && ticket.status !== 'CANCELLED' && (
                    <form onSubmit={handlePostComment} className="space-y-3 pt-3 border-t border-slate-100">
                      <textarea
                        rows={3}
                        value={commentBody}
                        onChange={(e) => setCommentBody(e.target.value)}
                        placeholder={
                          internalNote
                            ? 'Write a private internal note (never visible to employees)...'
                            : 'Write a public reply...'
                        }
                        className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-blue-500 focus:outline-none"
                      />
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        {isStaff ? (
                          <label className="inline-flex items-center gap-2 text-xs font-medium text-amber-800 cursor-pointer">
                            <input
                              type="checkbox"
                              checked={internalNote}
                              onChange={(e) => setInternalNote(e.target.checked)}
                            />
                            <Lock className="h-3.5 w-3.5" />
                            Post as Private Internal Note
                          </label>
                        ) : (
                          <span className="text-xs text-slate-400 flex items-center gap-1">
                            <MessageSquare className="h-3.5 w-3.5" />
                            Visible to assigned support staff
                          </span>
                        )}
                        <Button type="submit" loading={postingComment} disabled={!commentBody.trim()}>
                          <Send className="h-4 w-4" />
                          {internalNote ? 'Save Internal Note' : 'Send Reply'}
                        </Button>
                      </div>
                    </form>
                  )}
                </div>
              )}

              {activeTab === 'attachments' && (
                <div className="space-y-4">
                  <div className="flex items-center justify-between">
                    <p className="text-xs text-slate-500">Allowed: PNG, JPG, PDF, TXT, LOG, CSV, DOCX, XLSX, ZIP (max 10 MB)</p>
                    <label className="inline-flex items-center gap-2 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer">
                      <Upload className="h-3.5 w-3.5" />
                      {uploading ? 'Uploading...' : 'Upload File'}
                      <input type="file" className="hidden" onChange={handleFileUpload} disabled={uploading} />
                    </label>
                  </div>

                  {attachments.length === 0 ? (
                    <p className="text-sm text-slate-500">No attachments uploaded.</p>
                  ) : (
                    <ul className="divide-y divide-slate-100 border border-slate-200 rounded-lg">
                      {attachments.map((att) => (
                        <li key={att.id} className="px-4 py-3 flex items-center justify-between gap-4">
                          <div className="flex items-center gap-3 min-w-0">
                            <Paperclip className="h-4 w-4 text-slate-400 shrink-0" />
                            <div className="min-w-0">
                              <p className="text-sm font-medium text-slate-900 truncate">{att.originalFilename}</p>
                              <p className="text-xs text-slate-500">
                                {Math.max(1, Math.round(att.fileSize / 1024))} KB &bull; Uploaded by {att.uploadedByName}
                              </p>
                            </div>
                          </div>
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => ticketService.downloadAttachment(id, att.id, att.originalFilename)}
                          >
                            <Download className="h-3.5 w-3.5" />
                            Download
                          </Button>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              )}

              {activeTab === 'history' && (
                <ol className="space-y-3">
                  {history.map((item) => (
                    <li key={item.id} className="flex items-start justify-between gap-4 text-xs border-l-2 border-blue-200 pl-3 py-1">
                      <div>
                        <p className="font-semibold text-slate-800">
                          {item.fromStatus ? `${item.fromStatus} -> ${item.toStatus}` : `Created (${item.toStatus})`}
                        </p>
                        <p className="text-slate-600 mt-0.5">{item.reason}</p>
                        <p className="text-slate-400 mt-0.5">By {item.changedByName}</p>
                      </div>
                      <span className="text-slate-400 shrink-0">{new Date(item.changedAt).toLocaleString()}</span>
                    </li>
                  ))}
                </ol>
              )}

              {activeTab === 'assignments' && isStaff && (
                <ol className="space-y-3">
                  {assignments.length === 0 ? (
                    <p className="text-sm text-slate-500">No assignments recorded yet.</p>
                  ) : (
                    assignments.map((a) => (
                      <li key={a.id} className="rounded-lg border border-slate-200 p-3 text-xs flex items-start justify-between gap-4">
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="font-semibold text-slate-900">{a.agentName}</span>
                            <Badge tone={a.active ? 'green' : 'neutral'}>{a.assignmentType}</Badge>
                            {a.score != null && <Badge tone="blue">Score {a.score}</Badge>}
                          </div>
                          <p className="text-slate-600 mt-1">{a.reason}</p>
                          <p className="text-slate-400 mt-0.5">By {a.assignedByName}</p>
                        </div>
                        <span className="text-slate-400 shrink-0">{new Date(a.assignedAt).toLocaleString()}</span>
                      </li>
                    ))
                  )}
                </ol>
              )}
            </div>
          </Card>
        </div>

        {/* Metadata & Admin Assignment Sidebar */}
        <div className="space-y-6">
          <SlaCountdownCard ticketId={ticket.id} escalationLevel={ticket.escalationLevel} />
          <Card title="Ticket Metadata">
            <dl className="space-y-3 text-sm">
              <div className="flex justify-between gap-2">
                <dt className="text-slate-500">Category</dt>
                <dd className="font-medium text-slate-900 text-right">{ticket.categoryName}</dd>
              </div>
              <div className="flex justify-between gap-2">
                <dt className="text-slate-500">Requester</dt>
                <dd className="font-medium text-slate-900 text-right">{ticket.requesterName}</dd>
              </div>
              <div className="flex justify-between gap-2">
                <dt className="text-slate-500">Assigned Agent</dt>
                <dd className="font-medium text-slate-900 text-right">
                  {ticket.assignedAgentName || 'Unassigned'}
                </dd>
              </div>
              <div className="flex justify-between gap-2">
                <dt className="text-slate-500">Created</dt>
                <dd className="text-slate-700 text-xs">{new Date(ticket.createdAt).toLocaleString()}</dd>
              </div>
              {ticket.resolvedAt && (
                <div className="flex justify-between gap-2">
                  <dt className="text-slate-500">Resolved</dt>
                  <dd className="text-slate-700 text-xs">{new Date(ticket.resolvedAt).toLocaleString()}</dd>
                </div>
              )}
            </dl>
          </Card>

          {isAdmin && !['RESOLVED', 'CLOSED', 'CANCELLED'].includes(ticket.status) && (
            <Card title="Admin Assignment" subtitle="Reassign manually or trigger smart routing">
              <div className="space-y-3">
                <select
                  value={assignAgentId}
                  onChange={(e) => setAssignAgentId(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                >
                  {agents.map((ag) => (
                    <option key={ag.id} value={ag.id}>
                      {ag.fullName} ({ag.agentAvailable ? 'Available' : 'Offline'})
                    </option>
                  ))}
                </select>
                <Button className="w-full" onClick={handleManualAssign} loading={statusBusy}>
                  Assign / Reassign Agent
                </Button>
                <Button variant="secondary" className="w-full" onClick={handleAutoAssign} loading={statusBusy}>
                  <Sparkles className="h-4 w-4 text-blue-600" />
                  Run Smart Auto-Assign
                </Button>
              </div>
            </Card>
          )}
        </div>
      </div>

      <Modal
        open={resolveOpen}
        onClose={() => setResolveOpen(false)}
        title="Resolve Ticket"
        subtitle="Provide a clear resolution summary for the requester"
      >
        <div className="space-y-4">
          <textarea
            rows={4}
            value={resolutionSummary}
            onChange={(e) => setResolutionSummary(e.target.value)}
            placeholder="Describe root cause and fix applied..."
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
          />
          <div className="flex justify-end gap-3">
            <Button variant="secondary" onClick={() => setResolveOpen(false)}>
              Cancel
            </Button>
            <Button
              disabled={!resolutionSummary.trim()}
              loading={statusBusy}
              onClick={() =>
                handleStatusChange('RESOLVED', {
                  reason: 'Resolved by support',
                  resolutionSummary,
                })
              }
            >
              Confirm Resolution
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
