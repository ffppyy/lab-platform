// 认证相关类型定义

export interface LoginData {
  username: string;
  password: string;
}

export interface RegisterData {
  username: string;
  password: string;
  nickname?: string;
  email?: string;
  inviteCode?: string;
}

export interface UserInfo {
  id: number;
  username: string;
  nickname?: string;
  email?: string;
  avatar?: string;
  bio?: string;
  birthday?: string;
  role: string;
  groupId?: number;
  groupName?: string;
  createdAt: string;
  updatedAt: string;
}

export interface LoginResponse {
  token: string;
  user: UserInfo;
}

export interface ChangePasswordData {
  oldPassword: string;
  newPassword: string;
}
