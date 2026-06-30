import React from 'react';
import { Box, Breadcrumbs, Link, Typography } from '@mui/material';
import { AutoAwesome } from '@mui/icons-material';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { ResumeUploadForm } from '../components/upload/ResumeUploadForm';
import { useSessionStore } from '../store/sessionStore';

export const NewSession: React.FC = () => {
  const navigate = useNavigate();
  const { optimizationResult } = useSessionStore();

  const handleComplete = () => {
    if (optimizationResult) {
      navigate(`/session/${optimizationResult.sessionId}`);
    }
  };

  return (
    <Box sx={{ p: { xs: 2, md: 4 }, maxWidth: 900, mx: 'auto' }}>
      <motion.div initial={{ opacity: 0, y: -10 }} animate={{ opacity: 1, y: 0 }}>
        <Breadcrumbs sx={{ mb: 3 }}>
          <Link
            component="button"
            variant="body2"
            onClick={() => navigate('/')}
            sx={{ display: 'flex', alignItems: 'center', gap: 0.5, color: 'text.secondary', textDecoration: 'none' }}
          >
            Dashboard
          </Link>
          <Typography variant="body2" color="text.primary">New Session</Typography>
        </Breadcrumbs>

        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 4 }}>
          <AutoAwesome sx={{ color: 'primary.main', fontSize: 36 }} />
          <Box>
            <Typography variant="h4" sx={{ fontWeight: 700 }}>New Optimization Session</Typography>
            <Typography variant="body2" color="text.secondary">
              Upload your resume and paste a job description — our AI agents will do the rest
            </Typography>
          </Box>
        </Box>
      </motion.div>

      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.1 }}>
        <Box
          sx={{
            bgcolor: 'background.paper',
            borderRadius: 3,
            border: '1px solid rgba(148,163,184,0.1)',
            p: { xs: 2, md: 4 },
          }}
        >
          <ResumeUploadForm onComplete={handleComplete} />
        </Box>
      </motion.div>
    </Box>
  );
};
