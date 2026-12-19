import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { ArrowLeft, Paperclip, Send } from 'lucide-react';
import { categoryService } from '../../services/categoryService';
import { ticketService } from '../../services/ticketService';
import { useToast } from '../../context/ToastContext';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';

export default function CreateTicketPage() {
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [categories, setCategories] = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm({
    defaultValues: {
      title: '',
      description: '',
      categoryId: '',
      priority: 'MEDIUM',
    },
  });

  useEffect(() => {
    categoryService
      .listActive()
      .then((list) => {
        setCategories(list);
        if (list.length > 0) {
          setValue('categoryId', String(list[0].id));
          setValue('priority', list[0].defaultPriority);
        }
      })
      .catch(() => {
        showToast({ type: 'error', title: 'Failed to load categories' });
      });
  }, [setValue, showToast]);

  const handleCategoryChange = (e) => {
    const id = Number(e.target.value);
    const match = categories.find((c) => c.id === id);
    if (match) {
      setValue('priority', match.defaultPriority);
    }
  };

  const onSubmit = async (values) => {
    try {
      const created = await ticketService.createTicket({
        title: values.title,
        description: values.description,
        categoryId: Number(values.categoryId),
        priority: values.priority,
      });

      if (selectedFile) {
        try {
          await ticketService.uploadAttachment(created.id, selectedFile);
        } catch {
          showToast({
            type: 'warning',
            title: 'Ticket created without attachment',
            message: 'Ticket was raised, but attachment upload failed.',
          });
        }
      }

      showToast({
        type: 'success',
        title: `Ticket ${created.ticketNumber} created`,
        message: created.assignedAgentName
          ? `Assigned automatically to ${created.assignedAgentName}`
          : 'Placed in unassigned queue for agent triage',
      });
      navigate(`/employee/tickets/${created.id}`);
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Unable to submit ticket',
        message: err.response?.data?.message || 'Please check your form entries',
      });
    }
  };

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="sm" onClick={() => navigate(-1)}>
          <ArrowLeft className="h-4 w-4" />
          Back
        </Button>
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Raise IT Support Ticket</h1>
          <p className="text-sm text-slate-500">Describe your issue clearly so OpsPilot can route it immediately.</p>
        </div>
      </div>

      <Card>
        <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
          <div>
            <label htmlFor="ticket-title" className="block text-xs font-semibold text-slate-700 mb-1.5">
              Issue Summary
            </label>
            <input
              id="ticket-title"
              type="text"
              placeholder="e.g., Unable to connect to corporate VPN on macOS"
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20"
              {...register('title', {
                required: 'Issue summary is required',
                minLength: { value: 4, message: 'Summary must be at least 4 characters' },
              })}
            />
            {errors.title && <p className="mt-1 text-xs text-red-600">{errors.title.message}</p>}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="ticket-category" className="block text-xs font-semibold text-slate-700 mb-1.5">
                Category
              </label>
              <select
                id="ticket-category"
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm focus:border-blue-500 focus:outline-none"
                {...register('categoryId', {
                  required: 'Category is required',
                  onChange: handleCategoryChange,
                })}
              >
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="ticket-priority" className="block text-xs font-semibold text-slate-700 mb-1.5">
                Urgency / Priority
              </label>
              <select
                id="ticket-priority"
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm focus:border-blue-500 focus:outline-none"
                {...register('priority', { required: true })}
              >
                <option value="LOW">LOW (Standard Request)</option>
                <option value="MEDIUM">MEDIUM (Normal Impact)</option>
                <option value="HIGH">HIGH (Degraded Work)</option>
                <option value="CRITICAL">CRITICAL (Outage / Blocked)</option>
              </select>
            </div>
          </div>

          <div>
            <label htmlFor="ticket-description" className="block text-xs font-semibold text-slate-700 mb-1.5">
              Detailed Description
            </label>
            <textarea
              id="ticket-description"
              rows={5}
              placeholder="Include error messages, affected system/software, and steps to reproduce..."
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20"
              {...register('description', {
                required: 'Description is required',
                minLength: { value: 10, message: 'Please provide at least 10 characters of detail' },
              })}
            />
            {errors.description && <p className="mt-1 text-xs text-red-600">{errors.description.message}</p>}
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1.5">
              Attachment (Optional, max 10 MB)
            </label>
            <label className="flex items-center gap-3 rounded-lg border border-dashed border-slate-300 bg-slate-50/70 px-4 py-3 text-sm text-slate-600 hover:bg-slate-100 cursor-pointer">
              <Paperclip className="h-4 w-4 text-slate-400 shrink-0" />
              <span className="truncate">
                {selectedFile ? `${selectedFile.name} (${Math.round(selectedFile.size / 1024)} KB)` : 'Attach screenshot, log file, or PDF'}
              </span>
              <input
                type="file"
                className="hidden"
                onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
              />
            </label>
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button variant="secondary" onClick={() => navigate('/employee/tickets')}>
              Cancel
            </Button>
            <Button type="submit" loading={isSubmitting}>
              <Send className="h-4 w-4" />
              Submit Ticket
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
