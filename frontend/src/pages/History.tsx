import React from 'react';
import {
  Box,
  Chip,
  CircularProgress,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { listSessions } from '../api/sessions';
import type { Session } from '../types';

export const History: React.FC = () => {
  const navigate = useNavigate();

  const { data, isLoading } = useQuery({
    queryKey: ['sessions-history'],
    queryFn: () => listSessions(0, 50),
  });

  if (isLoading) return <Box sx={{ display: 'flex', justifyContent: 'center', p: 8 }}><CircularProgress /></Box>;

  return (
    <Box sx={{ p: { xs: 2, md: 4 } }}>
      <Typography variant="h4" sx={{ fontWeight: 700 }} gutterBottom>Session History</Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        All your resume optimization sessions
      </Typography>

      <TableContainer component={Paper} sx={{ border: '1px solid rgba(148,163,184,0.1)' }}>
        <Table>
          <TableHead>
            <TableRow>
              <TableCell>Session</TableCell>
              <TableCell>Job / Company</TableCell>
              <TableCell>Status</TableCell>
              <TableCell>ATS Score</TableCell>
              <TableCell>Match Score</TableCell>
              <TableCell>Versions</TableCell>
              <TableCell>Created</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {data?.content.map((session: Session) => {
              const latest = session.versions?.[0];
              return (
                <TableRow
                  key={session.id}
                  hover
                  sx={{ cursor: 'pointer' }}
                  onClick={() => navigate(`/session/${session.id}`)}
                >
                  <TableCell>
                    <Typography variant="body2" sx={{ fontWeight: 600 }}>{session.sessionName}</Typography>
                    <Typography variant="caption" color="text.secondary">{session.originalFilename}</Typography>
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2">{session.jobTitle || '—'}</Typography>
                    <Typography variant="caption" color="text.secondary">{session.companyName || ''}</Typography>
                  </TableCell>
                  <TableCell>
                    <Chip
                      label={session.status}
                      size="small"
                      color={session.status === 'COMPLETED' ? 'success' : session.status === 'FAILED' ? 'error' : 'default'}
                    />
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" color={latest?.atsScore ? 'success.main' : 'text.secondary'}>
                      {latest?.atsScore ?? '—'}
                    </Typography>
                  </TableCell>
                  <TableCell>
                    <Typography variant="body2" color={latest?.matchScore ? 'primary.light' : 'text.secondary'}>
                      {latest?.matchScore ?? '—'}
                    </Typography>
                  </TableCell>
                  <TableCell>{session.versions?.length ?? 0}</TableCell>
                  <TableCell>
                    <Typography variant="caption" color="text.secondary">
                      {new Date(session.createdAt).toLocaleDateString()}
                    </Typography>
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
};
