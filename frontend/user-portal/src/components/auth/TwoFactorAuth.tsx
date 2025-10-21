'use client';

import { useState, useRef, useEffect } from 'react';

interface TwoFactorAuthProps {
  onSuccess: (code: string) => void;
  onError: (error: string) => void;
  onResend?: () => void;
  loading?: boolean;
}

export default function TwoFactorAuth({ onSuccess, onError, onResend, loading = false }: TwoFactorAuthProps) {
  const [code, setCode] = useState(['', '', '', '', '', '']);
  const inputRefs = useRef<(HTMLInputElement | null)[]>([]);
  const [timeLeft, setTimeLeft] = useState(60);
  const [canResend, setCanResend] = useState(false);

  useEffect(() => {
    // 聚焦第一个输入框
    if (inputRefs.current[0]) {
      inputRefs.current[0].focus();
    }
  }, []);

  useEffect(() => {
    const timer = timeLeft > 0 ? setInterval(() => {
      setTimeLeft(time => time - 1);
    }, 1000) : null;

    if (timeLeft === 0) {
      setCanResend(true);
    }

    return () => {
      if (timer) clearInterval(timer);
    };
  }, [timeLeft]);

  const handleInputChange = (index: number, value: string) => {
    // 只允许数字
    const numericValue = value.replace(/\D/g, '');
    
    const newCode = [...code];
    newCode[index] = numericValue.slice(0, 1);
    setCode(newCode);

    // 自动聚焦到下一个输入框
    if (numericValue && index < 5) {
      inputRefs.current[index + 1]?.focus();
    }

    // 如果所有输入框都已填写，自动提交
    if (newCode.every(digit => digit !== '')) {
      const fullCode = newCode.join('');
      onSuccess(fullCode);
    }
  };

  const handleKeyDown = (index: number, e: React.KeyboardEvent<HTMLInputElement>) => {
    // 处理退格键
    if (e.key === 'Backspace' && !code[index] && index > 0) {
      inputRefs.current[index - 1]?.focus();
    }
    
    // 处理粘贴
    if (e.key === 'v' && (e.ctrlKey || e.metaKey)) {
      e.preventDefault();
      navigator.clipboard.readText().then(text => {
        const numericText = text.replace(/\D/g, '').slice(0, 6);
        const newCode = numericText.split('').concat(Array(6 - numericText.length).fill(''));
        setCode(newCode);
        
        // 聚焦到下一个空输入框或最后一个
        const nextEmptyIndex = newCode.findIndex(digit => digit === '');
        const focusIndex = nextEmptyIndex === -1 ? 5 : nextEmptyIndex;
        inputRefs.current[focusIndex]?.focus();
        
        // 如果已填写完整，自动提交
        if (newCode.every(digit => digit !== '')) {
          onSuccess(newCode.join(''));
        }
      }).catch(() => {
        // 粘贴失败，不做处理
      });
    }
  };

  const handleResend = () => {
    if (canResend && onResend) {
      onResend();
      // 重置计时器
      setTimeLeft(60);
      setCanResend(false);
      // 清空输入框
      setCode(['', '', '', '', '', '']);
      inputRefs.current[0]?.focus();
    }
  };

  const handlePaste = (e: React.ClipboardEvent<HTMLInputElement>) => {
    e.preventDefault();
    const text = e.clipboardData.getData('text');
    const numericText = text.replace(/\D/g, '').slice(0, 6);
    const newCode = numericText.split('').concat(Array(6 - numericText.length).fill(''));
    setCode(newCode);
    
    // 聚焦到下一个空输入框或最后一个
    const nextEmptyIndex = newCode.findIndex(digit => digit === '');
    const focusIndex = nextEmptyIndex === -1 ? 5 : nextEmptyIndex;
    inputRefs.current[focusIndex]?.focus();
    
    // 如果已填写完整，自动提交
    if (newCode.every(digit => digit !== '')) {
      onSuccess(newCode.join(''));
    }
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs.toString().padStart(2, '0')}`;
  };

  return (
    <div className="max-w-md w-full mx-auto">
      <div className="text-center">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">
          二次验证
        </h2>
        <p className="text-gray-600 mb-6">
          请输入发送到您手机的6位验证码
        </p>
      </div>

      <div className="flex justify-center space-x-2 mb-6">
        {code.map((digit, index) => (
          <input
            key={index}
            ref={(el) => (inputRefs.current[index] = el)}
            type="text"
            inputMode="numeric"
            pattern="[0-9]"
            maxLength={1}
            value={digit}
            onChange={(e) => handleInputChange(index, e.target.value)}
            onKeyDown={(e) => handleKeyDown(index, e)}
            onPaste={handlePaste}
            disabled={loading}
            className="w-12 h-12 text-center text-lg font-semibold border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-blue-500 disabled:opacity-50 disabled:cursor-not-allowed"
            aria-label={`验证码第${index + 1}位`}
          />
        ))}
      </div>

      <div className="text-center">
        <button
          type="button"
          onClick={handleResend}
          disabled={!canResend || loading}
          className="text-sm text-blue-600 hover:text-blue-500 disabled:text-gray-400 disabled:cursor-not-allowed"
        >
          {canResend ? '重新发送验证码' : `重新发送 (${formatTime(timeLeft)})`}
        </button>
      </div>

      <div className="mt-6 text-center">
        <p className="text-sm text-gray-500">
          没有收到验证码？请检查手机号是否正确，或尝试重新发送
        </p>
      </div>
    </div>
  );
}