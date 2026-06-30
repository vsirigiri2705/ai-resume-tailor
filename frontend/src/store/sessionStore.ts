import { create } from 'zustand';
import type { OptimizationResult, Session } from '../types';

interface SessionStore {
  sessions: Session[];
  activeSession: Session | null;
  optimizationResult: OptimizationResult | null;
  isOptimizing: boolean;

  setSessions: (sessions: Session[]) => void;
  setActiveSession: (session: Session | null) => void;
  setOptimizationResult: (result: OptimizationResult | null) => void;
  setIsOptimizing: (value: boolean) => void;
  addSession: (session: Session) => void;
  removeSession: (sessionId: string) => void;
}

export const useSessionStore = create<SessionStore>((set) => ({
  sessions: [],
  activeSession: null,
  optimizationResult: null,
  isOptimizing: false,

  setSessions: (sessions) => set({ sessions }),
  setActiveSession: (session) => set({ activeSession: session, optimizationResult: null }),
  setOptimizationResult: (result) => set({ optimizationResult: result }),
  setIsOptimizing: (value) => set({ isOptimizing: value }),
  addSession: (session) => set((state) => ({ sessions: [session, ...state.sessions] })),
  removeSession: (sessionId) =>
    set((state) => ({
      sessions: state.sessions.filter((s) => s.id !== sessionId),
      activeSession: state.activeSession?.id === sessionId ? null : state.activeSession,
    })),
}));
