import { useCallback, useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Plus, Save } from 'lucide-react';
import { categoryService } from '../../services/categoryService';
import { adminService } from '../../services/adminService';
import { assignmentService } from '../../services/assignmentService';
import { useToast } from '../../context/ToastContext';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';
import Modal from '../../components/ui/Modal';
import { PriorityBadge } from '../../components/tickets/TicketBadges';

export default function CategoryAndSkillManagementPage() {
  const { showToast } = useToast();
  const [categories, setCategories] = useState([]);
  const [agents, setAgents] = useState([]);
  const [skills, setSkills] = useState([]);
  const [selectedAgentId, setSelectedAgentId] = useState('');
  const [skillDraft, setSkillDraft] = useState({});
  const [modalOpen, setModalOpen] = useState(false);

  const catForm = useForm({
    defaultValues: { name: '', description: '', defaultPriority: 'MEDIUM', active: true },
  });

  const loadData = useCallback(async () => {
    try {
      const [catList, agentList, skillList] = await Promise.all([
        categoryService.listAll(),
        adminService.listAgents(),
        assignmentService.listAgentSkills(),
      ]);
      setCategories(catList);
      setAgents(agentList);
      setSkills(skillList);
      if (agentList.length > 0 && !selectedAgentId) {
        setSelectedAgentId(String(agentList[0].id));
      }
    } catch {
      showToast({ type: 'error', title: 'Failed to load category and skill data' });
    }
  }, [selectedAgentId, showToast]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  useEffect(() => {
    if (!selectedAgentId) return;
    const map = {};
    skills
      .filter((s) => String(s.agentId) === String(selectedAgentId))
      .forEach((s) => {
        map[s.categoryId] = s.proficiencyLevel;
      });
    setSkillDraft(map);
  }, [selectedAgentId, skills]);

  const handleCreateCategory = async (values) => {
    try {
      await categoryService.create(values);
      showToast({ type: 'success', title: 'Category created' });
      setModalOpen(false);
      catForm.reset();
      loadData();
    } catch (err) {
      showToast({ type: 'error', title: 'Failed to create category', message: err.response?.data?.message });
    }
  };

  const handleSaveSkills = async () => {
    const entries = Object.entries(skillDraft)
      .filter(([, level]) => Number(level) > 0)
      .map(([categoryId, level]) => ({
        categoryId: Number(categoryId),
        proficiencyLevel: Number(level),
      }));
    try {
      await assignmentService.updateAgentSkills(Number(selectedAgentId), entries);
      showToast({ type: 'success', title: 'Agent skills saved' });
      loadData();
    } catch (err) {
      showToast({ type: 'error', title: 'Failed to save skills', message: err.response?.data?.message });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Categories &amp; Agent Skills</h1>
          <p className="text-sm text-slate-500 mt-1">
            Configure IT service categories and agent expertise weights for smart assignment.
          </p>
        </div>
        <Button onClick={() => setModalOpen(true)}>
          <Plus className="h-4 w-4" />
          New Category
        </Button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card title="Service Categories" subtitle="Used for ticket classification and default priority">
          <ul className="divide-y divide-slate-100">
            {categories.map((cat) => (
              <li key={cat.id} className="py-3 flex items-center justify-between gap-3">
                <div>
                  <p className="text-sm font-semibold text-slate-900">{cat.name}</p>
                  <p className="text-xs text-slate-500">{cat.description || cat.slug}</p>
                </div>
                <div className="flex items-center gap-2">
                  <PriorityBadge priority={cat.defaultPriority} />
                  <Badge tone={cat.active ? 'green' : 'neutral'}>{cat.active ? 'Active' : 'Inactive'}</Badge>
                </div>
              </li>
            ))}
          </ul>
        </Card>

        <Card
          title="Agent Skill Matrix"
          subtitle="Set proficiency (1-5) per category to drive deterministic routing scores"
        >
          <div className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Select Support Agent</label>
              <select
                value={selectedAgentId}
                onChange={(e) => setSelectedAgentId(e.target.value)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                {agents.map((ag) => (
                  <option key={ag.id} value={ag.id}>
                    {ag.fullName} ({ag.email})
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-2.5">
              {categories.map((cat) => (
                <div key={cat.id} className="flex items-center justify-between gap-3 rounded-lg border border-slate-200 px-3 py-2">
                  <span className="text-sm text-slate-800">{cat.name}</span>
                  <select
                    value={skillDraft[cat.id] || 0}
                    onChange={(e) =>
                      setSkillDraft((prev) => ({ ...prev, [cat.id]: Number(e.target.value) }))
                    }
                    className="rounded border border-slate-300 bg-white px-2 py-1 text-xs"
                  >
                    <option value={0}>No Skill (0)</option>
                    <option value={1}>Level 1 (Basic)</option>
                    <option value={2}>Level 2</option>
                    <option value={3}>Level 3 (Standard)</option>
                    <option value={4}>Level 4 (Advanced)</option>
                    <option value={5}>Level 5 (Specialist)</option>
                  </select>
                </div>
              ))}
            </div>

            <Button onClick={handleSaveSkills} disabled={!selectedAgentId}>
              <Save className="h-4 w-4" />
              Save Agent Skills
            </Button>
          </div>
        </Card>
      </div>

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Add Service Category">
        <form onSubmit={catForm.handleSubmit(handleCreateCategory)} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Category Name</label>
            <input
              type="text"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              {...catForm.register('name', { required: true })}
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Description</label>
            <textarea
              rows={3}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              {...catForm.register('description')}
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Default Priority</label>
            <select
              className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              {...catForm.register('defaultPriority')}
            >
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
              <option value="CRITICAL">CRITICAL</option>
            </select>
          </div>
          <div className="flex justify-end gap-3">
            <Button variant="secondary" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={catForm.formState.isSubmitting}>
              Create Category
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
