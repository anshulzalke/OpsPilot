import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { Eye, EyeOff, Lock, Mail, ShieldCheck, Clock, Layers, AlertCircle } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getDefaultDashboardPath } from '../../constants/roles';
import Button from '../../components/ui/Button';

export default function LoginPage() {
  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [showPassword, setShowPassword] = useState(false);
  const [apiError, setApiError] = useState('');

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    defaultValues: {
      email: '',
      password: '',
      rememberMe: false,
    },
  });

  const onSubmit = async (values) => {
    setApiError('');
    try {
      const user = await login(values);
      showToast({
        type: 'success',
        title: `Welcome back, ${user.fullName}`,
        message: `Signed in as ${user.role}`,
      });
      const target = location.state?.from?.pathname || getDefaultDashboardPath(user.role);
      navigate(target, { replace: true });
    } catch (err) {
      setApiError(err.response?.data?.message || 'Unable to sign in. Please verify your credentials.');
    }
  };

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Left Enterprise Brand Panel */}
      <div className="hidden lg:flex lg:w-1/2 bg-slate-900 text-white p-12 flex-col justify-between relative overflow-hidden">
        <div className="relative z-10 flex items-center gap-3">
          <div className="h-10 w-10 rounded-xl bg-blue-600 flex items-center justify-center font-bold text-lg shadow-sm">
            OP
          </div>
          <div>
            <span className="text-xl font-semibold tracking-tight block">OpsPilot</span>
            <span className="text-xs text-slate-400">Enterprise IT Service Management</span>
          </div>
        </div>

        <div className="relative z-10 max-w-lg space-y-6">
          <h1 className="text-4xl font-bold tracking-tight leading-tight">
            Resolve IT incidents faster with SLA intelligence.
          </h1>
          <p className="text-slate-300 text-base leading-relaxed">
            Centralize employee incident reporting, deterministic agent routing, real-time SLA tracking, and automated escalations in one unified service desk.
          </p>

          <div className="grid grid-cols-1 gap-4 pt-2">
            <div className="flex items-start gap-3 rounded-xl bg-slate-800/60 border border-slate-700/60 p-4">
              <Layers className="h-5 w-5 text-blue-400 shrink-0 mt-0.5" />
              <div>
                <p className="text-sm font-semibold">Smart Assignment Engine</p>
                <p className="text-xs text-slate-400 mt-0.5">
                  Routes tickets deterministically by agent skill match, availability, and active workload.
                </p>
              </div>
            </div>
            <div className="flex items-start gap-3 rounded-xl bg-slate-800/60 border border-slate-700/60 p-4">
              <Clock className="h-5 w-5 text-blue-400 shrink-0 mt-0.5" />
              <div>
                <p className="text-sm font-semibold">Live SLA &amp; Multi-Level Escalations</p>
                <p className="text-xs text-slate-400 mt-0.5">
                  Continuous deadline monitoring with real-time alerts before service breaches occur.
                </p>
              </div>
            </div>
            <div className="flex items-start gap-3 rounded-xl bg-slate-800/60 border border-slate-700/60 p-4">
              <ShieldCheck className="h-5 w-5 text-blue-400 shrink-0 mt-0.5" />
              <div>
                <p className="text-sm font-semibold">Role-Based Governance &amp; Audit</p>
                <p className="text-xs text-slate-400 mt-0.5">
                  Strict access isolation across Employee, Agent, and Administrator workspaces.
                </p>
              </div>
            </div>
          </div>
        </div>

        <p className="relative z-10 text-xs text-slate-500">
          OpsPilot ITSM Platform &bull; Secure Enterprise Portal
        </p>
      </div>

      {/* Right Login Form Panel */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-10">
        <div className="w-full max-w-md bg-white rounded-2xl border border-slate-200 shadow-sm p-8">
          <div className="lg:hidden flex items-center gap-2.5 mb-6">
            <div className="h-9 w-9 rounded-lg bg-blue-600 text-white font-bold flex items-center justify-center">
              OP
            </div>
            <span className="text-lg font-semibold text-slate-900">OpsPilot</span>
          </div>

          <div className="mb-6">
            <h2 className="text-2xl font-bold text-slate-900 tracking-tight">Sign in to OpsPilot</h2>
            <p className="text-sm text-slate-500 mt-1">
              Enter your corporate credentials to access your service portal.
            </p>
          </div>

          {apiError && (
            <div
              role="alert"
              className="mb-5 flex items-start gap-2.5 rounded-lg border border-red-200 bg-red-50 p-3.5 text-sm text-red-800"
            >
              <AlertCircle className="h-4 w-4 text-red-600 shrink-0 mt-0.5" />
              <span>{apiError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
            <div>
              <label htmlFor="email" className="block text-xs font-semibold text-slate-700 mb-1.5">
                Work Email
              </label>
              <div className="relative">
                <Mail className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  id="email"
                  type="email"
                  autoComplete="email"
                  placeholder="name@company.com"
                  className="w-full rounded-lg border border-slate-300 pl-9 pr-3 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20"
                  {...register('email', {
                    required: 'Email address is required',
                    pattern: {
                      value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
                      message: 'Enter a valid email address',
                    },
                  })}
                />
              </div>
              {errors.email && (
                <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="password" className="block text-xs font-semibold text-slate-700 mb-1.5">
                Password
              </label>
              <div className="relative">
                <Lock className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  placeholder="Enter your password"
                  className="w-full rounded-lg border border-slate-300 pl-9 pr-10 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20"
                  {...register('password', {
                    required: 'Password is required',
                  })}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((prev) => !prev)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 cursor-pointer"
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {errors.password && (
                <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>
              )}
            </div>

            <div className="flex items-center justify-between pt-1">
              <label className="inline-flex items-center gap-2 text-xs text-slate-600 cursor-pointer">
                <input
                  type="checkbox"
                  className="rounded border-slate-300 text-blue-600 focus:ring-blue-500"
                  {...register('rememberMe')}
                />
                Remember me for 30 days
              </label>
            </div>

            <Button type="submit" loading={isSubmitting} className="w-full mt-2" size="lg">
              Sign In
            </Button>
          </form>

          <p className="mt-6 text-center text-xs text-slate-500">
            New employee?{' '}
            <Link to="/register" className="font-semibold text-blue-600 hover:text-blue-700">
              Create an employee account
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
