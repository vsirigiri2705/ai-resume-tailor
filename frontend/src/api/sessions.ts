import apiClient from './client';
import type {
  ApiResponse,
  CreateSessionFormData,
  OptimizationResult,
  PageResponse,
  Session,
  VersionSummary,
} from '../types';

export const createSession = async (formData: CreateSessionFormData): Promise<Session> => {
  const data = new FormData();
  data.append('file', formData.file);

  const requestBlob = new Blob(
    [
      JSON.stringify({
        jobDescription: formData.jobDescription,
        jobTitle: formData.jobTitle || undefined,
        companyName: formData.companyName || undefined,
        customPrompt: formData.customPrompt || undefined,
        sessionName: formData.sessionName || undefined,
      }),
    ],
    { type: 'application/json' }
  );
  data.append('request', requestBlob);

  const res = await apiClient.post<ApiResponse<Session>>('/sessions', data, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return res.data.data;
};

export const runOptimization = async (sessionId: string): Promise<OptimizationResult> => {
  const res = await apiClient.post<ApiResponse<OptimizationResult>>(`/sessions/${sessionId}/optimize`);
  return res.data.data;
};

export const getSession = async (sessionId: string): Promise<Session> => {
  const res = await apiClient.get<ApiResponse<Session>>(`/sessions/${sessionId}`);
  return res.data.data;
};

export const listSessions = async (page = 0, size = 10): Promise<PageResponse<Session>> => {
  const res = await apiClient.get<ApiResponse<PageResponse<Session>>>('/sessions', {
    params: { page, size },
  });
  return res.data.data;
};

export const getVersionHistory = async (sessionId: string): Promise<VersionSummary[]> => {
  const res = await apiClient.get<ApiResponse<VersionSummary[]>>(`/sessions/${sessionId}/versions`);
  return res.data.data;
};

export const deleteSession = async (sessionId: string): Promise<void> => {
  await apiClient.delete(`/sessions/${sessionId}`);
};
