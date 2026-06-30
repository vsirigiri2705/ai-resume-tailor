import React from 'react';
import {
  Box,
  Card,
  CardActionArea,
  CardContent,
  Chip,
  IconButton,
  Tooltip,
  Typography,
} from '@mui/material';
import { Delete, Work } from '@mui/icons-material';
import type { Session } from '../../types';

const statusColor: Record<string, 'default' | 'info' | 'warning' | 'success' | 'error'> = {
  PENDING: 'default',
  PARSING: 'info',
  ANALYZING: 'info',
  MATCHING: 'info',
  REWRITING: 'warning',
  SCORING: 'warning',
  COMPLETED: 'success',
  FAILED: 'error',
};

interface Props {
  session: Session;
  active: boolean;
  onSelect: () => void;
  onDelete: () => void;
}

export const SessionCard: React.FC<Props> = ({ session, active, onSelect, onDelete }) => {
  const latestVersion = session.versions?.[0];

  return (
    <Card
      sx={{
        mb: 1,
        position: 'relative',
        border: active ? '1px solid' : '1px solid rgba(148,163,184,0.1)',
        borderColor: active ? 'primary.main' : 'transparent',
        transition: 'all 0.15s',
      }}
    >
      <CardActionArea onClick={onSelect}>
        <CardContent sx={{ pb: '12px !important' }}>
          <Box sx={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between' }}>
            <Box sx={{ flex: 1, minWidth: 0, pr: 1 }}>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 0.5 }}>
                <Work sx={{ fontSize: 16, color: 'primary.main' }} />
                <Typography variant="body2" sx={{ fontWeight: 600 }} noWrap>
                  {session.sessionName || session.jobTitle || 'Untitled Session'}
                </Typography>
              </Box>
              <Typography variant="caption" color="text.secondary" noWrap>
                {session.companyName || session.originalFilename}
              </Typography>
            </Box>
            <Chip
              label={session.status}
              size="small"
              color={statusColor[session.status] ?? 'default'}
              sx={{ fontSize: '0.65rem', height: 20 }}
            />
          </Box>

          {latestVersion && (
            <Box sx={{ display: 'flex', gap: 2, mt: 1 }}>
              {latestVersion.atsScore != null && (
                <Typography variant="caption" color="success.main">
                  ATS: {latestVersion.atsScore}
                </Typography>
              )}
              {latestVersion.matchScore != null && (
                <Typography variant="caption" color="primary.light">
                  Match: {latestVersion.matchScore}
                </Typography>
              )}
              <Typography variant="caption" color="text.secondary" sx={{ ml: 'auto' }}>
                {new Date(session.createdAt).toLocaleDateString()}
              </Typography>
            </Box>
          )}
        </CardContent>
      </CardActionArea>
      <Tooltip title="Delete session">
        <IconButton
          size="small"
          onClick={(e) => { e.stopPropagation(); onDelete(); }}
          sx={{ position: 'absolute', top: 8, right: 8, opacity: 0.4, '&:hover': { opacity: 1 } }}
        >
          <Delete fontSize="small" />
        </IconButton>
      </Tooltip>
    </Card>
  );
};
