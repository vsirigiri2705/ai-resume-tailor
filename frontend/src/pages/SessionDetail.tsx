import React from 'react';
import {
  Alert,
  Box,
  Breadcrumbs,
  Button,
  CircularProgress,
  Link,
  Tab,
  Tabs,
  Typography,
} from '@mui/material';
import { ArrowBack, Refresh } from '@mui/icons-material';
import { useNavigate, useParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { getSession, getVersionHistory, runOptimization } from '../api/sessions';
import { OptimizationResultPanel } from '../components/results/OptimizationResultPanel';
import { useSessionStore } from '../store/sessionStore';
import type { VersionSummary } from '../types';

export const SessionDetail: React.FC = () => {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { setOptimizationResult, optimizationResult } = useSessionStore();
  const [activeVersionTab, setActiveVersionTab] = React.useState(0);

  const { data: session, isLoading: sessionLoading } = useQuery({
    queryKey: ['session', sessionId],
    queryFn: () => getSession(sessionId!),
    enabled: !!sessionId,
    refetchInterval: (query) => {
      const s = query.state.data;
      return s && !['COMPLETED', 'FAILED'].includes(s.status) ? 3000 : false;
    },
  });

  const { data: versions } = useQuery({
    queryKey: ['versions', sessionId],
    queryFn: () => getVersionHistory(sessionId!),
    enabled: !!sessionId,
  });

  const reoptimizeMutation = useMutation({
    mutationFn: () => runOptimization(sessionId!),
    onSuccess: (result) => {
      setOptimizationResult(result);
      queryClient.invalidateQueries({ queryKey: ['session', sessionId] });
      queryClient.invalidateQueries({ queryKey: ['versions', sessionId] });
    },
  });

  if (sessionLoading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '60vh' }}>
        <CircularProgress />
      </Box>
    );
  }

  if (!session) {
    return <Alert severity="error">Session not found.</Alert>;
  }

  const isProcessing = !['COMPLETED', 'FAILED', 'PENDING'].includes(session.status);

  return (
    <Box sx={{ p: { xs: 2, md: 4 } }}>
      <Breadcrumbs sx={{ mb: 3 }}>
        <Link
          component="button"
          variant="body2"
          onClick={() => navigate('/')}
          sx={{ color: 'text.secondary', textDecoration: 'none' }}
        >
          Dashboard
        </Link>
        <Typography variant="body2" color="text.primary" noWrap sx={{ maxWidth: 200 }}>
          {session.sessionName}
        </Typography>
      </Breadcrumbs>

      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', mb: 3 }}>
        <Box>
          <Typography variant="h5" sx={{ fontWeight: 700 }}>{session.sessionName}</Typography>
          <Typography variant="body2" color="text.secondary">
            {session.jobTitle} {session.companyName ? `@ ${session.companyName}` : ''} — {session.originalFilename}
          </Typography>
        </Box>
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button startIcon={<ArrowBack />} onClick={() => navigate('/')}>Back</Button>
          <Button
            variant="contained"
            startIcon={reoptimizeMutation.isPending ? <CircularProgress size={16} color="inherit" /> : <Refresh />}
            disabled={isProcessing || reoptimizeMutation.isPending}
            onClick={() => reoptimizeMutation.mutate()}
          >
            Re-Optimize
          </Button>
        </Box>
      </Box>

      {isProcessing && (
        <Alert severity="info" icon={<CircularProgress size={20} />} sx={{ mb: 3 }}>
          Processing: {session.status.toLowerCase()}...
        </Alert>
      )}

      {session.status === 'FAILED' && (
        <Alert severity="error" sx={{ mb: 3 }}>{session.errorMessage || 'Processing failed.'}</Alert>
      )}

      {versions && versions.length > 0 && (
        <Tabs
          value={activeVersionTab}
          onChange={(_, v) => setActiveVersionTab(v)}
          sx={{ mb: 3, borderBottom: '1px solid rgba(148,163,184,0.1)' }}
        >
          {versions.map((v: VersionSummary, i: number) => (
            <Tab
              key={v.id}
              label={`v${v.versionNumber}${v.atsScore != null ? ` — ATS: ${v.atsScore}` : ''}`}
              value={i}
            />
          ))}
        </Tabs>
      )}

      {optimizationResult ? (
        <OptimizationResultPanel result={optimizationResult} />
      ) : (
        <Alert severity="info">
          Run an optimization to see your tailored resume, ATS score, and AI insights.
        </Alert>
      )}
    </Box>
  );
};
