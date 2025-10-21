import { useState, useEffect, useCallback, useContext, createContext, ReactNode } from 'react';
import { useRouter } from 'next/navigation';
import { User, AuthResponse, UserError } from '@/types/user';
import { authService, userService, authManager } from '@/services/userService';

// 认证上下文类型
interface AuthContextType {
  user: User | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  error: UserError | null;
  login: (email: string, password: string, rememberMe?: boolean) => Promise<void>;
  smsLogin: (phone: string, code: string) => Promise<void>;
  register: (data: {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
    phone: string;
  }) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  clearError: () => void;
}

// 创建认证上下文
const AuthContext = createContext<AuthContextType | undefined>(undefined);

// 认证Provider组件
interface AuthProviderProps {
  children: ReactNode;
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<UserError | null>(null);
  const router = useRouter();

  // 检查认证状态
  const checkAuthStatus = useCallback(async () => {
    try {
      if (authManager.isAuthenticated()) {
        const currentUser = authManager.getCurrentUser();
        if (currentUser) {
          setUser(currentUser);
        } else {
          // 如果本地存储中没有用户信息，从服务器获取
          const freshUser = await userService.getCurrentUser();
          setUser(freshUser);
          localStorage.setItem('user_info', JSON.stringify(freshUser));
        }
      }
    } catch (error) {
      console.error('Auth check failed:', error);
      authManager.clearAuth();
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  // 登录函数
  const login = useCallback(async (email: string, password: string, rememberMe = false) => {
    setIsLoading(true);
    setError(null);

    try {
      const authResponse = await authService.login({ email, password, rememberMe });
      authManager.setAuth(authResponse);
      setUser(authResponse.user);
      
      // 重定向到目标页面或默认页面
      const redirectUrl = sessionStorage.getItem('redirect_url') || '/dashboard';
      sessionStorage.removeItem('redirect_url');
      router.push(redirectUrl);
    } catch (error) {
      const userError = error as UserError;
      setError(userError);
      throw userError;
    } finally {
      setIsLoading(false);
    }
  }, [router]);

  // 短信登录函数
  const smsLogin = useCallback(async (phone: string, code: string) => {
    setIsLoading(true);
    setError(null);

    try {
      const authResponse = await authService.smsLogin({ phone, code });
      authManager.setAuth(authResponse);
      setUser(authResponse.user);
      
      const redirectUrl = sessionStorage.getItem('redirect_url') || '/dashboard';
      sessionStorage.removeItem('redirect_url');
      router.push(redirectUrl);
    } catch (error) {
      const userError = error as UserError;
      setError(userError);
      throw userError;
    } finally {
      setIsLoading(false);
    }
  }, [router]);

  // 注册函数
  const register = useCallback(async (data: {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
    phone: string;
  }) => {
    setIsLoading(true);
    setError(null);

    try {
      const authResponse = await authService.register(data);
      authManager.setAuth(authResponse);
      setUser(authResponse.user);
      
      // 新用户注册后重定向到欢迎页面
      router.push('/welcome');
    } catch (error) {
      const userError = error as UserError;
      setError(userError);
      throw userError;
    } finally {
      setIsLoading(false);
    }
  }, [router]);

  // 退出登录函数
  const logout = useCallback(async () => {
    setIsLoading(true);
    setError(null);

    try {
      await authService.logout();
    } catch (error) {
      console.error('Logout error:', error);
    } finally {
      authManager.clearAuth();
      setUser(null);
      setIsLoading(false);
      router.push('/auth/login');
    }
  }, [router]);

  // 刷新用户信息
  const refreshUser = useCallback(async () => {
    if (!authManager.isAuthenticated()) {
      return;
    }

    try {
      const freshUser = await userService.getCurrentUser();
      setUser(freshUser);
      localStorage.setItem('user_info', JSON.stringify(freshUser));
    } catch (error) {
      console.error('Refresh user failed:', error);
      // 如果刷新失败，可能token已过期，清除认证信息
      authManager.clearAuth();
      setUser(null);
    }
  }, []);

  // 清除错误
  const clearError = useCallback(() => {
    setError(null);
  }, []);

  // 初始化时检查认证状态
  useEffect(() => {
    checkAuthStatus();
  }, [checkAuthStatus]);

  const value: AuthContextType = {
    user,
    isLoading,
    isAuthenticated: !!user,
    error,
    login,
    smsLogin,
    register,
    logout,
    refreshUser,
    clearError,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// 认证Hook
export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}

// 受保护路由Hook
export function useRequireAuth() {
  const auth = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!auth.isLoading && !auth.isAuthenticated) {
      // 保存当前URL以便登录后重定向
      sessionStorage.setItem('redirect_url', window.location.pathname);
      router.push('/auth/login');
    }
  }, [auth.isLoading, auth.isAuthenticated, router]);

  return auth;
}

export default AuthContext;