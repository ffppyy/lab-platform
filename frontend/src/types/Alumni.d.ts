// 名人堂（校友去向）相关类型定义

export interface Alumni {
  id: number;
  name: string;
  avatar?: string;
  gender?: 'male' | 'female';
  graduationYear: number;
  highestDegree: 'bachelor' | 'master' | 'phd' | 'postdoc';
  // 兼容旧字段
  degree?: 'bachelor' | 'master' | 'phd' | 'postdoc';
  major?: string;

  // 去向类型
  destinationType?: 'industry' | 'academia' | 'startup' | 'overseas' | 'other';

  // 就业信息
  companyId?: number;
  companyName?: string;
  company?: Company;
  position?: string;
  department?: string;
  workLocation?: string;
  joinYear?: number;

  // 兼容旧字段
  currentCompany?: string;
  currentPosition?: string;
  currentCity?: string;
  currentProvince?: string;

  // 学历背景
  undergraduateSchool?: string;
  undergraduateMajor?: string;
  undergraduateYear?: number;
  masterSchool?: string;
  masterMajor?: string;
  masterYear?: number;
  phdSchool?: string;
  phdMajor?: string;
  phdYear?: number;

  // 所属团队
  groupId?: number;
  groupName?: string;

  // 个人信息
  bio?: string;
  achievements?: string | string[];
  story?: string;

  // 联系方式
  contactEmail?: string;
  linkedin?: string;
  personalWebsite?: string;

  // 状态
  isFeatured: boolean;
  claimedUserId?: number;
  claimedUserName?: string;

  createdAt: string;
  updatedAt: string;
}

export interface Company {
  id: number;
  name: string;
  shortName?: string;
  logo?: string;
  industry?: string;
  type: 'tech' | 'finance' | 'academia' | 'government' | 'startup' | 'other';
  city?: string;
  province?: string;
  isFamous: boolean;
  alumniCount?: number;
}

export interface AlumniStatistics {
  totalCount: number;
  byYear: { year: number; count: number }[];
  byDegree: { degree: string; count: number }[];
  byIndustry: { industry: string; count: number }[];
  byCity: { city: string; count: number }[];
  byProvince: { province: string; count: number }[];
  byCompany?: { company: string; count: number }[];
}

export interface LocationStatistics {
  province: string;
  city?: string;
  count: number;
  percentage: number;
}

export interface AlumniQueryParams {
  page?: number;
  size?: number;
  year?: number;
  degree?: string;
  highestDegree?: string;
  destinationType?: string;
  province?: string;
  city?: string;
  companyId?: number;
  keyword?: string;
  sortBy?: 'name' | 'year' | 'company';
}

export interface CreateAlumniData {
  name: string;
  graduationYear: number;
  highestDegree: string;
  major?: string;
  destinationType?: string;
  companyName?: string;
  position?: string;
  department?: string;
  workLocation?: string;
  companyId?: number;
  bio?: string;
}

export interface ClaimStatus {
  claimed: boolean;
  claimedByMe: boolean;
  claimedUserId?: number;
}
