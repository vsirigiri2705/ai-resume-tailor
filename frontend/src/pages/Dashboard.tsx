import React, { useEffect } from 'react';
import {
  Box,
  Button,
  Card,
  CardContent,
  CircularProgress,
  Grid,
  Typography,
} from '@mui/material';
import { AutoAwesome, History, TrendingUp } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { motion } from 'framer-motion';
import { listSessions, deleteSession } from '../api/sessions';
import { useSessionStore } from '../store/sessionStore';
import { SessionCard } from '../components/sessions/SessionCard';

export const Dashboard: React.FC = () => {
  const navigate = useNavigate();
  const { sessions, setSessions, setActiveSession, activeSession, optimizationResult } = useSessionStore();

  const { data, isLoading } = useQuery({
    queryKey: ['sessions'],
    queryFn: () => listSessions(0, 20),
  });

  useEffect(() => {
    if (data?.content) setSessions(data.content);
  }, [data, setSessions]);

  const handleDelete = async (sessionId: string) => {
    await deleteSession(sessionId);
    setSessions(sessions.filter((s) => s.id !== sessionId));
  };

  const completedSessions = sessions.filter((s) => s.status === 'COMPLETED');
  const avgAts = completedSessions.reduce((acc, s) => {
    const v = s.versions?.[0];
    return v?.atsScore ? acc + v.atsScore : acc;
  }, 0) / (completedSessions.length || 1);

  const stats = [
    { label: 'Total Sessions', value: data?.totalElements ?? 0, icon: <History />, color: 'primary.main' },
    { label: 'Completed', value: completedSessions.length, icon: <TrendingUp />, color: 'success.main' },
    { label: 'Avg ATS Score', value: completedSessions.length ? Math.round(avgAts) : '—', icon: <AutoAwesome />, color: 'warning.main' },
  ];

  return (
    <Box sx={{ p: { xs: 2, md: 4 } }}>
      <motion.div initial={{ opacity: 0, y: -20 }} animate={{ opacity: 1, y: 0 }}>
        <Box sx={{ mb: 4 }}>
          <Typography variant="h4" sx={{ fontWeight: 700 }} gutterBottom>Dashboard</Typography>
          <Typography variant="body1" color="text.secondary">
            Your AI-powered resume optimization workspace
          </Typography>
        </Box>
      </motion.div>

      <Grid container spacing={2} sx={{ mb: 4 }}>
        {stats.map((stat) => (
          <Grid size={{ xs: 12, sm: 4 }} key={stat.label}>
            <motion.div initial={{ opacity: 0, scale: 0.95 }} animate={{ opacity: 1, scale: 1 }}>
              <Card>
                <CardContent sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
                  <Box sx={{ color: stat.color, fontSize: 36 }}>{stat.icon}</Box>
                  <Box>
                    <Typography variant="h4" sx={{ fontWeight: 700 }}>{stat.value}</Typography>
                    <Typography variant="body2" color="text.secondary">{stat.label}</Typography>
                  </Box>
                </CardContent>
              </Card>
            </motion.div>
          </Grid>
        ))}
      </Grid>

      <Grid container spacing={3}>
        <Grid size={{ xs: 12, md: 4 }}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
            <Typography variant="h6" sx={{ fontWeight: 600 }}>Recent Sessions</Typography>
            <Button variant="contained" size="small" startIcon={<AutoAwesome />} onClick={() => navigate('/new')}>
              New
            </Button>
          </Box>
          {isLoading ? (
            <Box sx={{ textAlign: 'center', py: 4 }}><CircularProgress /></Box>
          ) : sessions.length === 0 ? (
            <Card>
              <CardContent sx={{ textAlign: 'center', py: 4 }}>
                <AutoAwesome sx={{ fontSize: 48, color: 'text.secondary', mb: 2 }} />
                <Typography variant="body1" sx={{ fontWeight: 600 }} gutterBottom>No sessions yet</Typography>
                <Typography variant="body2" color="text.secondary" gutterBottom>
                  Upload your resume and a job description to get started
                </Typography>
                <Button variant="contained" sx={{ mt: 2 }} onClick={() => navigate('/new')}>
                  Start Optimizing
                </Button>
              </CardContent>
            </Card>
          ) : (
            sessions.map((session) => (
              <SessionCard
                key={session.id}
                session={session}
                active={activeSession?.id === session.id}
                onSelect={() => setActiveSession(session)}
                onDelete={() => handleDelete(session.id)}
              />
            ))
          )}
        </Grid>

        <Grid size={{ xs: 12, md: 8 }}>
          {optimizationResult ? (
            <Box>
              <Typography variant="h6" sx={{ fontWeight: 600 }} gutterBottom>
                Latest Optimization — Version {optimizationResult.versionNumber}
              </Typography>
              <Box sx={{ bgcolor: 'background.paper', borderRadius: 3, p: 3 }}>
                <Grid container spacing={2}>
                  <Grid size={{ xs: 6 }}>
                    <Typography variant="body2" color="text.secondary">ATS Score</Typography>
                    <Typography variant="h4" sx={{ fontWeight: 700, color: 'success.main' }}>
                      {optimizationResult.atsScore ?? '—'}
                    </Typography>
                  </Grid>
                  <Grid size={{ xs: 6 }}>
                    <Typography variant="body2" color="text.secondary">Job Match</Typography>
                    <Typography variant="h4" sx={{ fontWeight: 700, color: 'primary.main' }}>
                      {optimizationResult.matchScore ?? '—'}
                    </Typography>
                  </Grid>
                </Grid>
                <Button
                  variant="contained"
                  sx={{ mt: 3 }}
                  onClick={() => navigate(`/session/${optimizationResult.sessionId}`)}
                >
                  View Full Results
                </Button>
              </Box>
            </Box>
          ) : (
            <Card sx={{ height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              <CardContent sx={{ textAlign: 'center', py: 6 }}>
                <AutoAwesome sx={{ fontSize: 64, color: 'rgba(99,102,241,0.3)', mb: 2 }} />
                <Typography variant="h6" color="text.secondary" sx={{ fontWeight: 500 }}>
                  Select a session or run a new optimization
                </Typography>
                <Typography variant="body2" color="text.secondary" sx={{ mt: 1, maxWidth: 340, mx: 'auto' }}>
                  Your optimized resume, ATS score, missing skills, and AI reasoning will appear here
                </Typography>
              </CardContent>
            </Card>
          )}
        </Grid>
      </Grid>
    </Box>
  );
};
