import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { ShieldCheck, KeyRound, Headphones } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { userService } from '../../services/userService';
import { ROLES } from '../../constants/roles';
import Card from '../../components/ui/Card';
import Button from '../../components/ui/Button';
import Badge from '../../components/ui/Badge';

export default function ProfileSettingsPage() {
  const { user, updateCurrentUser } = useAuth();
  const { showToast } = useToast();
  const [availabilityLoading, setAvailabilityLoading] = useState(false);

  const profileForm = useForm({
    values: {
      fullName: user?.fullName || '',
      department: user?.department || '',
      jobTitle: user?.jobTitle || '',
      phone: user?.phone || '',
    },
  });

  const passwordForm = useForm({
    defaultValues: {
      currentPassword: '',
      newPassword: '',
    },
  });

  const handleProfileSave = async (values) => {
    try {
      const updated = await userService.updateProfile(values);
      updateCurrentUser(updated);
      showToast({ type: 'success', title: 'Profile updated', message: 'Your profile details have been saved.' });
    } catch (err) {
      showToast({ type: 'error', title: 'Update failed', message: err.response?.data?.message || 'Could not save profile' });
    }
  };

  const handlePasswordChange = async (values) => {
    try {
      await userService.changePassword(values);
      passwordForm.reset();
      showToast({ type: 'success', title: 'Password updated', message: 'Your password has been changed.' });
    } catch (err) {
      showToast({ type: 'error', title: 'Password change failed', message: err.response?.data?.message || 'Check current password' });
    }
  };

  const handleAvailabilityToggle = async () => {
    setAvailabilityLoading(true);
    try {
      const updated = await userService.updateAvailability(!user.agentAvailable);
      updateCurrentUser(updated);
      showToast({
        type: 'success',
        title: updated.agentAvailable ? 'You are now Available' : 'You are now Unavailable',
        message: updated.agentAvailable
          ? 'Smart assignment can now route eligible tickets to you.'
          : 'You will not receive new auto-assigned tickets.',
      });
    } catch (err) {
      showToast({ type: 'error', title: 'Update failed', message: err.response?.data?.message || 'Could not update availability' });
    } finally {
      setAvailabilityLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Profile &amp; Security Settings</h1>
          <p className="text-sm text-slate-500 mt-1">Manage your account information and credentials.</p>
        </div>
        <Badge tone="blue">
          <ShieldCheck className="h-3.5 w-3.5" />
          Role: {user?.role}
        </Badge>
      </div>

      {user?.role === ROLES.AGENT && (
        <Card
          title="Agent Queue Availability"
          subtitle="Control whether the smart assignment engine routes new tickets to your queue"
        >
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className={`h-10 w-10 rounded-lg flex items-center justify-center ${user.agentAvailable ? 'bg-emerald-50 text-emerald-600' : 'bg-slate-100 text-slate-500'}`}>
                <Headphones className="h-5 w-5" />
              </div>
              <div>
                <p className="text-sm font-semibold text-slate-900">
                  Status: {user.agentAvailable ? 'Available for Assignment' : 'Offline / Unavailable'}
                </p>
                <p className="text-xs text-slate-500">Max active ticket capacity: {user.maxActiveTickets}</p>
              </div>
            </div>
            <Button
              variant={user.agentAvailable ? 'secondary' : 'primary'}
              onClick={handleAvailabilityToggle}
              loading={availabilityLoading}
            >
              {user.agentAvailable ? 'Set Unavailable' : 'Set Available'}
            </Button>
          </div>
        </Card>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card title="Personal Information" subtitle={user?.email}>
          <form onSubmit={profileForm.handleSubmit(handleProfileSave)} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Full Name</label>
              <input
                type="text"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                {...profileForm.register('fullName', { required: 'Full name is required' })}
              />
              {profileForm.formState.errors.fullName && (
                <p className="mt-1 text-xs text-red-600">{profileForm.formState.errors.fullName.message}</p>
              )}
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Department</label>
              <input
                type="text"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                {...profileForm.register('department')}
              />
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1.5">Job Title</label>
                <input
                  type="text"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  {...profileForm.register('jobTitle')}
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1.5">Phone</label>
                <input
                  type="text"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                  {...profileForm.register('phone')}
                />
              </div>
            </div>
            <Button type="submit" loading={profileForm.formState.isSubmitting}>
              Save Profile
            </Button>
          </form>
        </Card>

        <Card title="Change Password" subtitle="Updating your password revokes other active sessions">
          <form onSubmit={passwordForm.handleSubmit(handlePasswordChange)} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">Current Password</label>
              <input
                type="password"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                {...passwordForm.register('currentPassword', { required: 'Current password is required' })}
              />
              {passwordForm.formState.errors.currentPassword && (
                <p className="mt-1 text-xs text-red-600">{passwordForm.formState.errors.currentPassword.message}</p>
              )}
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">New Password</label>
              <input
                type="password"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-blue-500 focus:outline-none"
                {...passwordForm.register('newPassword', {
                  required: 'New password is required',
                  minLength: { value: 8, message: 'Minimum 8 characters' },
                })}
              />
              {passwordForm.formState.errors.newPassword && (
                <p className="mt-1 text-xs text-red-600">{passwordForm.formState.errors.newPassword.message}</p>
              )}
            </div>
            <Button type="submit" variant="secondary" loading={passwordForm.formState.isSubmitting}>
              <KeyRound className="h-4 w-4" />
              Update Password
            </Button>
          </form>
        </Card>
      </div>
    </div>
  );
}
