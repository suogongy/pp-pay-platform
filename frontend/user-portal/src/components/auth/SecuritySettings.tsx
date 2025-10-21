'use client';

import { useState, useEffect } from 'react';

interface SecuritySettingsProps {
  userId: string;
  onSettingsUpdate?: (settings: SecuritySettingsData) => void;
}

interface SecuritySettingsData {
  twoFactorEnabled: boolean;
  smsEnabled: boolean;
  emailEnabled: boolean;
  loginNotifications: boolean;
  ipWhitelist: string[];
  trustedDevices: TrustedDevice[];
}

interface TrustedDevice {
  id: string;
  name: string;
  deviceType: string;
  lastUsed: string;
  trusted: boolean;
}

export default function SecuritySettings({ userId, onSettingsUpdate }: SecuritySettingsProps) {
  const [settings, setSettings] = useState<SecuritySettingsData>({
    twoFactorEnabled: false,
    smsEnabled: true,
    emailEnabled: true,
    loginNotifications: true,
    ipWhitelist: [],
    trustedDevices: []
  });
  
  const [isLoading, setIsLoading] = useState(false);
  const [newIpAddress, setNewIpAddress] = useState('');
  const [showAddIpModal, setShowAddIpModal] = useState(false);
  const [showRemoveDeviceModal, setShowRemoveDeviceModal] = useState(false);
  const [deviceToRemove, setDeviceToRemove] = useState<TrustedDevice | null>(null);

  useEffect(() => {
    fetchSecuritySettings();
  }, [userId]);

  const fetchSecuritySettings = async () => {
    try {
      const response = await fetch(`/api/auth/security-settings/${userId}`);
      if (response.ok) {
        const data = await response.json();
        setSettings(data);
      }
    } catch (error) {
      console.error('Failed to fetch security settings:', error);
    }
  };

  const handleToggleSetting = async (setting: keyof SecuritySettingsData) => {
    setIsLoading(true);
    try {
      const updatedSettings = {
        ...settings,
        [setting]: !settings[setting]
      };
      
      const response = await fetch(`/api/auth/security-settings/${userId}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify(updatedSettings),
      });

      if (response.ok) {
        setSettings(updatedSettings);
        onSettingsUpdate?.(updatedSettings);
      }
    } catch (error) {
      console.error('Failed to update security settings:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const handleAddIpAddress = async () => {
    if (!newIpAddress) return;

    setIsLoading(true);
    try {
      const response = await fetch(`/api/auth/security-settings/${userId}/whitelist`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ ipAddress: newIpAddress }),
      });

      if (response.ok) {
        const updatedSettings = {
          ...settings,
          ipWhitelist: [...settings.ipWhitelist, newIpAddress]
        };
        setSettings(updatedSettings);
        setNewIpAddress('');
        setShowAddIpModal(false);
        onSettingsUpdate?.(updatedSettings);
      }
    } catch (error) {
      console.error('Failed to add IP address:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const handleRemoveIpAddress = async (ipAddress: string) => {
    setIsLoading(true);
    try {
      const response = await fetch(`/api/auth/security-settings/${userId}/whitelist/${ipAddress}`, {
        method: 'DELETE',
      });

      if (response.ok) {
        const updatedSettings = {
          ...settings,
          ipWhitelist: settings.ipWhitelist.filter(ip => ip !== ipAddress)
        };
        setSettings(updatedSettings);
        onSettingsUpdate?.(updatedSettings);
      }
    } catch (error) {
      console.error('Failed to remove IP address:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const handleToggleTrustedDevice = async (deviceId: string, trusted: boolean) => {
    setIsLoading(true);
    try {
      const response = await fetch(`/api/auth/security-settings/${userId}/trusted-devices/${deviceId}`, {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ trusted }),
      });

      if (response.ok) {
        const updatedSettings = {
          ...settings,
          trustedDevices: settings.trustedDevices.map(device =>
            device.id === deviceId ? { ...device, trusted } : device
          )
        };
        setSettings(updatedSettings);
        onSettingsUpdate?.(updatedSettings);
      }
    } catch (error) {
      console.error('Failed to update trusted device:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const handleRemoveTrustedDevice = async () => {
    if (!deviceToRemove) return;

    setIsLoading(true);
    try {
      const response = await fetch(`/api/auth/security-settings/${userId}/trusted-devices/${deviceToRemove.id}`, {
        method: 'DELETE',
      });

      if (response.ok) {
        const updatedSettings = {
          ...settings,
          trustedDevices: settings.trustedDevices.filter(device => device.id !== deviceToRemove.id)
        };
        setSettings(updatedSettings);
        setShowRemoveDeviceModal(false);
        setDeviceToRemove(null);
        onSettingsUpdate?.(updatedSettings);
      }
    } catch (error) {
      console.error('Failed to remove trusted device:', error);
    } finally {
      setIsLoading(false);
    }
  };

  const validateIpAddress = (ip: string): boolean => {
    const ipv4Regex = /^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$/;
    return ipv4Regex.test(ip);
  };

  return (
    <div className="max-w-4xl mx-auto p-6 bg-white rounded-lg shadow-md">
      <h2 className="text-2xl font-bold text-gray-900 mb-6">安全设置</h2>
      
      {/* 认证设置 */}
      <div className="space-y-6">
        <div className="border-b pb-6">
          <h3 className="text-lg font-semibold text-gray-900 mb-4">认证设置</h3>
          
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <label className="text-sm font-medium text-gray-700">二次验证 (2FA)</label>
                <p className="text-sm text-gray-500">启用后登录时需要额外的验证步骤</p>
              </div>
              <button
                onClick={() => handleToggleSetting('twoFactorEnabled')}
                disabled={isLoading}
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                  settings.twoFactorEnabled ? 'bg-blue-600' : 'bg-gray-200'
                } disabled:opacity-50`}
              >
                <span
                  className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                    settings.twoFactorEnabled ? 'translate-x-6' : 'translate-x-1'
                  }`}
                />
              </button>
            </div>

            <div className="flex items-center justify-between">
              <div>
                <label className="text-sm font-medium text-gray-700">短信验证</label>
                <p className="text-sm text-gray-500">通过短信接收验证码</p>
              </div>
              <button
                onClick={() => handleToggleSetting('smsEnabled')}
                disabled={isLoading || !settings.twoFactorEnabled}
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                  settings.smsEnabled && settings.twoFactorEnabled ? 'bg-blue-600' : 'bg-gray-200'
                } disabled:opacity-50`}
              >
                <span
                  className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                    settings.smsEnabled && settings.twoFactorEnabled ? 'translate-x-6' : 'translate-x-1'
                  }`}
                />
              </button>
            </div>

            <div className="flex items-center justify-between">
              <div>
                <label className="text-sm font-medium text-gray-700">邮件验证</label>
                <p className="text-sm text-gray-500">通过邮件接收验证码</p>
              </div>
              <button
                onClick={() => handleToggleSetting('emailEnabled')}
                disabled={isLoading || !settings.twoFactorEnabled}
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                  settings.emailEnabled && settings.twoFactorEnabled ? 'bg-blue-600' : 'bg-gray-200'
                } disabled:opacity-50`}
              >
                <span
                  className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                    settings.emailEnabled && settings.twoFactorEnabled ? 'translate-x-6' : 'translate-x-1'
                  }`}
                />
              </button>
            </div>

            <div className="flex items-center justify-between">
              <div>
                <label className="text-sm font-medium text-gray-700">登录通知</label>
                <p className="text-sm text-gray-500">在新设备登录时接收通知</p>
              </div>
              <button
                onClick={() => handleToggleSetting('loginNotifications')}
                disabled={isLoading}
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                  settings.loginNotifications ? 'bg-blue-600' : 'bg-gray-200'
                } disabled:opacity-50`}
              >
                <span
                  className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
                    settings.loginNotifications ? 'translate-x-6' : 'translate-x-1'
                  }`}
                />
              </button>
            </div>
          </div>
        </div>

        {/* IP白名单 */}
        <div className="border-b pb-6">
          <div className="flex justify-between items-center mb-4">
            <h3 className="text-lg font-semibold text-gray-900">IP白名单</h3>
            <button
              onClick={() => setShowAddIpModal(true)}
              className="px-4 py-2 bg-blue-600 text-white text-sm font-medium rounded-md hover:bg-blue-700"
            >
              添加IP
            </button>
          </div>
          
          {settings.ipWhitelist.length === 0 ? (
            <p className="text-gray-500">暂无IP白名单，任何IP地址都可以访问</p>
          ) : (
            <div className="space-y-2">
              {settings.ipWhitelist.map((ip, index) => (
                <div key={index} className="flex items-center justify-between p-3 bg-gray-50 rounded-md">
                  <span className="text-sm font-mono">{ip}</span>
                  <button
                    onClick={() => handleRemoveIpAddress(ip)}
                    disabled={isLoading}
                    className="text-red-600 hover:text-red-700 text-sm disabled:opacity-50"
                  >
                    移除
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* 信任设备 */}
        <div>
          <h3 className="text-lg font-semibold text-gray-900 mb-4">信任设备</h3>
          
          {settings.trustedDevices.length === 0 ? (
            <p className="text-gray-500">暂无信任设备</p>
          ) : (
            <div className="space-y-3">
              {settings.trustedDevices.map((device) => (
                <div key={device.id} className="flex items-center justify-between p-4 border rounded-md">
                  <div className="flex items-center space-x-3">
                    <div className="flex-shrink-0">
                      <div className="w-10 h-10 bg-gray-200 rounded-full flex items-center justify-center">
                        <svg className="w-6 h-6 text-gray-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z" />
                        </svg>
                      </div>
                    </div>
                    <div>
                      <p className="text-sm font-medium text-gray-900">{device.name}</p>
                      <p className="text-sm text-gray-500">{device.deviceType} • 最后使用: {device.lastUsed}</p>
                    </div>
                  </div>
                  <div className="flex items-center space-x-2">
                    <button
                      onClick={() => handleToggleTrustedDevice(device.id, !device.trusted)}
                      disabled={isLoading}
                      className={`px-3 py-1 text-xs font-medium rounded ${
                        device.trusted
                          ? 'bg-green-100 text-green-800'
                          : 'bg-gray-100 text-gray-800'
                      } disabled:opacity-50`}
                    >
                      {device.trusted ? '已信任' : '未信任'}
                    </button>
                    <button
                      onClick={() => {
                        setDeviceToRemove(device);
                        setShowRemoveDeviceModal(true);
                      }}
                      disabled={isLoading}
                      className="text-red-600 hover:text-red-700 text-sm disabled:opacity-50"
                    >
                      移除
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* 添加IP模态框 */}
      {showAddIpModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg p-6 w-96">
            <h3 className="text-lg font-semibold mb-4">添加IP地址</h3>
            <input
              type="text"
              value={newIpAddress}
              onChange={(e) => setNewIpAddress(e.target.value)}
              placeholder="例如: 192.168.1.1"
              className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            <div className="flex justify-end space-x-2 mt-4">
              <button
                onClick={() => {
                  setShowAddIpModal(false);
                  setNewIpAddress('');
                }}
                className="px-4 py-2 text-gray-600 hover:text-gray-800"
              >
                取消
              </button>
              <button
                onClick={handleAddIpAddress}
                disabled={isLoading || !validateIpAddress(newIpAddress)}
                className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 disabled:opacity-50"
              >
                添加
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 移除设备模态框 */}
      {showRemoveDeviceModal && deviceToRemove && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-lg p-6 w-96">
            <h3 className="text-lg font-semibold mb-4">移除设备</h3>
            <p className="text-gray-600 mb-4">
              确定要移除设备 "{deviceToRemove.name}" 吗？移除后该设备需要重新验证。
            </p>
            <div className="flex justify-end space-x-2">
              <button
                onClick={() => {
                  setShowRemoveDeviceModal(false);
                  setDeviceToRemove(null);
                }}
                className="px-4 py-2 text-gray-600 hover:text-gray-800"
              >
                取消
              </button>
              <button
                onClick={handleRemoveTrustedDevice}
                disabled={isLoading}
                className="px-4 py-2 bg-red-600 text-white rounded-md hover:bg-red-700 disabled:opacity-50"
              >
                移除
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}