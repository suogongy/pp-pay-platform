'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';

interface SMSLoginFormData {
  phone: string;
  code: string;
}

export default function SMSLoginPage() {
  const router = useRouter();
  const [step, setStep] = useState<'phone' | 'code'>('phone');
  const [formData, setFormData] = useState<SMSLoginFormData>({
    phone: '',
    code: ''
  });
  const [errors, setErrors] = useState<Partial<SMSLoginFormData>>({});
  const [isLoading, setIsLoading] = useState(false);
  const [timeLeft, setTimeLeft] = useState(0);
  const [canResend, setCanResend] = useState(false);

  // 验证手机号
  const validatePhone = (phone: string): boolean => {
    const phoneRegex = /^1[3-9]\d{9}$/;
    return phoneRegex.test(phone);
  };

  // 验证验证码
  const validateCode = (code: string): boolean => {
    return /^\d{6}$/.test(code);
  };

  // 发送短信验证码
  const sendSMSCode = async (phone: string) => {
    setIsLoading(true);
    try {
      const response = await fetch('/api/auth/send-sms-code', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ phone }),
      });

      const data = await response.json();

      if (response.ok) {
        setStep('code');
        startCountdown();
        setErrors({});
      } else {
        setErrors({ phone: data.message || '发送验证码失败' });
      }
    } catch (error) {
      setErrors({ phone: '网络错误，请稍后重试' });
    } finally {
      setIsLoading(false);
    }
  };

  // 开始倒计时
  const startCountdown = () => {
    setTimeLeft(60);
    setCanResend(false);
  };

  // 倒计时效果
  useState(() => {
    if (timeLeft > 0) {
      const timer = setTimeout(() => {
        setTimeLeft(timeLeft - 1);
      }, 1000);
      return () => clearTimeout(timer);
    } else {
      setCanResend(true);
    }
  });

  // 处理手机号提交
  const handlePhoneSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    
    if (!formData.phone) {
      setErrors({ phone: '手机号码不能为空' });
      return;
    }

    if (!validatePhone(formData.phone)) {
      setErrors({ phone: '请输入有效的手机号码' });
      return;
    }

    sendSMSCode(formData.phone);
  };

  // 处理验证码提交
  const handleCodeSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    
    if (!formData.code) {
      setErrors({ code: '验证码不能为空' });
      return;
    }

    if (!validateCode(formData.code)) {
      setErrors({ code: '请输入6位数字验证码' });
      return;
    }

    setIsLoading(true);
    try {
      const response = await fetch('/api/auth/sms-login', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          phone: formData.phone,
          code: formData.code
        }),
      });

      const data = await response.json();

      if (response.ok) {
        // 保存token和用户信息
        if (data.token) {
          localStorage.setItem('auth_token', data.token);
        }
        if (data.user) {
          localStorage.setItem('user_info', JSON.stringify(data.user));
        }
        
        // 重定向到仪表板
        router.push('/dashboard');
      } else {
        setErrors({ code: data.message || '登录失败' });
      }
    } catch (error) {
      setErrors({ code: '网络错误，请稍后重试' });
    } finally {
      setIsLoading(false);
    }
  };

  // 重新发送验证码
  const handleResendCode = () => {
    if (canResend) {
      sendSMSCode(formData.phone);
    }
  };

  // 返回上一步
  const handleBack = () => {
    setStep('phone');
    setFormData({ phone: '', code: '' });
    setErrors({});
    setTimeLeft(0);
    setCanResend(false);
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs.toString().padStart(2, '0')}`;
  };

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <div className="flex justify-center">
          <div className="w-12 h-12 bg-blue-600 rounded-full flex items-center justify-center">
            <svg className="w-8 h-8 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z" />
            </svg>
          </div>
        </div>
        <h2 className="mt-6 text-center text-3xl font-extrabold text-gray-900">
          短信验证码登录
        </h2>
        <p className="mt-2 text-center text-sm text-gray-600">
          {step === 'phone' ? '输入手机号获取验证码' : '输入短信验证码登录'}
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="bg-white py-8 px-4 shadow sm:rounded-lg sm:px-10">
          {step === 'phone' ? (
            <form className="space-y-6" onSubmit={handlePhoneSubmit}>
              <div>
                <label htmlFor="phone" className="block text-sm font-medium text-gray-700">
                  手机号码
                </label>
                <div className="mt-1 relative">
                  <input
                    id="phone"
                    name="phone"
                    type="tel"
                    autoComplete="tel"
                    required
                    value={formData.phone}
                    onChange={(e) => {
                      setFormData({ ...formData, phone: e.target.value });
                      if (errors.phone) {
                        setErrors({ ...errors, phone: undefined });
                      }
                    }}
                    className={`appearance-none block w-full px-3 py-2 border rounded-md placeholder-gray-400 focus:outline-none focus:ring-blue-500 focus:border-blue-500 sm:text-sm ${
                      errors.phone ? 'border-red-500' : 'border-gray-300'
                    }`}
                    placeholder="请输入手机号码"
                  />
                </div>
                {errors.phone && (
                  <p className="mt-2 text-sm text-red-600">{errors.phone}</p>
                )}
              </div>

              <div>
                <button
                  type="submit"
                  disabled={isLoading}
                  className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  {isLoading ? '发送中...' : '获取验证码'}
                </button>
              </div>
            </form>
          ) : (
            <form className="space-y-6" onSubmit={handleCodeSubmit}>
              <div>
                <div className="mb-4">
                  <p className="text-sm text-gray-600">
                    验证码已发送至 <span className="font-medium">{formData.phone}</span>
                  </p>
                  <button
                    type="button"
                    onClick={handleBack}
                    className="text-sm text-blue-600 hover:text-blue-500 mt-1"
                  >
                    更换手机号
                  </button>
                </div>

                <label htmlFor="code" className="block text-sm font-medium text-gray-700">
                  验证码
                </label>
                <div className="mt-1">
                  <input
                    id="code"
                    name="code"
                    type="text"
                    inputMode="numeric"
                    pattern="[0-9]*"
                    maxLength={6}
                    required
                    value={formData.code}
                    onChange={(e) => {
                      const value = e.target.value.replace(/\D/g, '').slice(0, 6);
                      setFormData({ ...formData, code: value });
                      if (errors.code) {
                        setErrors({ ...errors, code: undefined });
                      }
                    }}
                    className={`appearance-none block w-full px-3 py-2 border rounded-md placeholder-gray-400 focus:outline-none focus:ring-blue-500 focus:border-blue-500 sm:text-sm text-center text-lg font-mono ${
                      errors.code ? 'border-red-500' : 'border-gray-300'
                    }`}
                    placeholder="请输入6位验证码"
                  />
                </div>
                {errors.code && (
                  <p className="mt-2 text-sm text-red-600">{errors.code}</p>
                )}
              </div>

              <div className="text-center">
                <button
                  type="button"
                  onClick={handleResendCode}
                  disabled={!canResend}
                  className={`text-sm ${canResend ? 'text-blue-600 hover:text-blue-500' : 'text-gray-400'} disabled:cursor-not-allowed`}
                >
                  {canResend ? '重新发送验证码' : `重新发送 (${formatTime(timeLeft)})`}
                </button>
              </div>

              <div>
                <button
                  type="submit"
                  disabled={isLoading || formData.code.length !== 6}
                  className="w-full flex justify-center py-2 px-4 border border-transparent rounded-md shadow-sm text-sm font-medium text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  {isLoading ? '登录中...' : '登录'}
                </button>
              </div>
            </form>
          )}

          <div className="mt-6">
            <div className="relative">
              <div className="absolute inset-0 flex items-center">
                <div className="w-full border-t border-gray-300" />
              </div>
              <div className="relative flex justify-center text-sm">
                <span className="px-2 bg-gray-50 text-gray-500">或者</span>
              </div>
            </div>

            <div className="mt-6">
              <button
                onClick={() => router.push('/auth/login')}
                className="w-full flex justify-center py-2 px-4 border border-gray-300 rounded-md shadow-sm text-sm font-medium text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
              >
                密码登录
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}