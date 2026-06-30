export type ProcessingStatus =
  | 'PENDING'
  | 'PARSING'
  | 'ANALYZING'
  | 'MATCHING'
  | 'REWRITING'
  | 'SCORING'
  | 'COMPLETED'
  | 'FAILED';

export interface VersionSummary {
  id: string;
  versionNumber: number;
  atsScore: number | null;
  matchScore: number | null;
  createdAt: string;
}

export interface Session {
  id: string;
  sessionName: string;
  originalFilename: string;
  fileType: string;
  jobTitle: string | null;
  companyName: string | null;
  jobDescription: string;
  status: ProcessingStatus;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
  versions: VersionSummary[];
}

export interface JobAnalysis {
  jobTitle: string;
  company: string;
  seniorityLevel: string;
  requiredSkills: string[];
  preferredSkills: string[];
  keyResponsibilities: string[];
  requiredExperience: string[];
  industryDomain: string;
}

export interface OptimizationResult {
  sessionId: string;
  versionId: string;
  versionNumber: number;
  optimizedContent: string;
  atsScore: number | null;
  matchScore: number | null;
  reasoning: string | null;
  missingSkills: string[];
  improvementSuggestions: string[];
  keywordsAdded: string[];
  jobAnalysis: JobAnalysis | null;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string | null;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface CreateSessionFormData {
  file: File;
  jobDescription: string;
  jobTitle: string;
  companyName: string;
  customPrompt: string;
  sessionName: string;
}
