import { 
  RegisterFormData, 
  LoginFormData, 
  SMSLoginFormData, 
  ForgotPasswordFormData,
  ResetPasswordFormData,
  ChangePasswordFormData,
  UpdateProfileFormData,
  SecuritySettingsFormData,
  FormErrors,
  USER_VALIDATION_RULES
} from '@/types/user';

// 通用验证函数
export const validateRequired = (value: string, fieldName: string): string | null => {
  if (!value || value.trim().length === 0) {
    return `${fieldName}不能为空`;
  }
  return null;
};

export const validateEmail = (email: string): string | null => {
  if (!email) {
    return '邮箱地址不能为空';
  }
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailRegex.test(email)) {
    return '请输入有效的邮箱地址';
  }
  return null;
};

export const validatePhone = (phone: string): string | null => {
  if (!phone) {
    return '手机号码不能为空';
  }
  const phoneRegex = /^1[3-9]\d{9}$/;
  if (!phoneRegex.test(phone)) {
    return '请输入有效的手机号码';
  }
  return null;
};

export const validatePassword = (password: string): string | null => {
  if (!password) {
    return '密码不能为空';
  }
  if (password.length < 8) {
    return '密码长度至少8位';
  }
  if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)/.test(password)) {
    return '密码必须包含大小写字母和数字';
  }
  return null;
};

export const validateConfirmPassword = (password: string, confirmPassword: string): string | null => {
  if (!confirmPassword) {
    return '请确认密码';
  }
  if (password !== confirmPassword) {
    return '两次输入的密码不一致';
  }
  return null;
};

export const validateName = (name: string, fieldName: string, minLength = 1, maxLength = 50): string | null => {
  if (!name || name.trim().length === 0) {
    return `${fieldName}不能为空`;
  }
  if (name.trim().length < minLength) {
    return `${fieldName}长度至少${minLength}个字符`;
  }
  if (name.trim().length > maxLength) {
    return `${fieldName}长度不能超过${maxLength}个字符`;
  }
  return null;
};

export const validateSMSCode = (code: string): string | null => {
  if (!code) {
    return '验证码不能为空';
  }
  if (!/^\d{6}$/.test(code)) {
    return '请输入6位数字验证码';
  }
  return null;
};

// 表单验证函数
export const validateRegisterForm = (formData: RegisterFormData): FormErrors<RegisterFormData> => {
  const errors: FormErrors<RegisterFormData> = {};

  const emailError = validateEmail(formData.email);
  if (emailError) errors.email = emailError;

  const passwordError = validatePassword(formData.password);
  if (passwordError) errors.password = passwordError;

  const confirmPasswordError = validateConfirmPassword(formData.password, formData.confirmPassword);
  if (confirmPasswordError) errors.confirmPassword = confirmPasswordError;

  const firstNameError = validateName(formData.firstName, '姓氏');
  if (firstNameError) errors.firstName = firstNameError;

  const lastNameError = validateName(formData.lastName, '名字');
  if (lastNameError) errors.lastName = lastNameError;

  const phoneError = validatePhone(formData.phone);
  if (phoneError) errors.phone = phoneError;

  if (!formData.agreeTerms) {
    errors.agreeTerms = '请同意服务条款和隐私政策';
  }

  return errors;
};

export const validateLoginForm = (formData: LoginFormData): FormErrors<LoginFormData> => {
  const errors: FormErrors<LoginFormData> = {};

  const emailError = validateEmail(formData.email);
  if (emailError) errors.email = emailError;

  if (!formData.password) {
    errors.password = '密码不能为空';
  }

  return errors;
};

export const validateSMSLoginForm = (formData: SMSLoginFormData): FormErrors<SMSLoginFormData> => {
  const errors: FormErrors<SMSLoginFormData> = {};

  const phoneError = validatePhone(formData.phone);
  if (phoneError) errors.phone = phoneError;

  const codeError = validateSMSCode(formData.code);
  if (codeError) errors.code = codeError;

  return errors;
};

export const validateForgotPasswordForm = (formData: ForgotPasswordFormData): FormErrors<ForgotPasswordFormData> => {
  const errors: FormErrors<ForgotPasswordFormData> = {};

  const emailError = validateEmail(formData.email);
  if (emailError) errors.email = emailError;

  return errors;
};