// 星际空间相关类型定义

export interface Galaxy {
  planets: Planet[];
  connections?: PlanetConnection[];
}

export interface Planet {
  id: number;
  name: string;
  description?: string;
  leaderId: number;
  leaderName: string;
  leaderAvatar?: string;
  leaderTitle?: string;
  memberCount: number;
  color?: string;
  size?: number;
  position?: {
    x: number;
    y: number;
    z?: number;
  };
}

export interface PlanetConnection {
  from: number;
  to: number;
  type?: string;
}

export interface PlanetDetail extends Planet {
  members: PlanetMember[];
  publications?: number;
  documents?: number;
}

export interface PlanetMember {
  id: number;
  userId: number;
  userName: string;
  userAvatar?: string;
  nickname?: string;
  role: string;
  title?: string;
  joinedAt: string;
}

export interface UserProfile {
  id: number;
  username: string;
  nickname?: string;
  avatar?: string;
  bio?: string;
  email?: string;
  groupId?: number;
  groupName?: string;
  role: string;
  title?: string;
  researchInterests?: string[];
  socialLinks?: {
    github?: string;
    linkedin?: string;
    website?: string;
    googleScholar?: string;
  };
  createdAt: string;
}

export interface UserQuote {
  id: number;
  userId: number;
  content: string;
  source?: string;
  createdAt: string;
  commentCount?: number;
}

export interface QuoteComment {
  id: number;
  quoteId: number;
  content: string;
  userId?: number;
  userName?: string;
  userAvatar?: string;
  isAnonymous: boolean;
  anonymousName?: string;
  createdAt: string;
}

export interface TimelineEvent {
  id: number;
  userId: number;
  title: string;
  description?: string;
  date: string;
  type: 'education' | 'work' | 'award' | 'publication' | 'other';
  icon?: string;
  createdAt: string;
}

export interface AddQuoteData {
  content: string;
  source?: string;
}

export interface AddQuoteCommentData {
  content: string;
  isAnonymous?: boolean;
  anonymousToken?: string;
}

export interface AddTimelineData {
  title: string;
  description?: string;
  date: string;
  type: string;
}
