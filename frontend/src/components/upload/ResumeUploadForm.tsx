import React, { useCallback, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Grid,
  LinearProgress,
  TextField,
  Typography,
} from '@mui/material';
import { CloudUpload, Description, CheckCircle } from '@mui/icons-material';
import { useForm, Controller } from 'react-hook-form';
import { motion } from 'framer-motion';
import { createSession, runOptimization } from '../../api/sessions';
import { useSessionStore } from '../../store/sessionStore';
import type { CreateSessionFormData } from '../../types';

interface UploadFormProps {
  onComplete?: () => void;
}

export const ResumeUploadForm: React.FC<UploadFormProps> = ({ onComplete }) => {
  const [file, setFile] = useState<File | null>(null);
  const [dragOver, setDragOver] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingStep, setLoadingStep] = useState('');
  const [error, setError] = useState<string | null>(null);

  const { addSession, setActiveSession, setOptimizationResult, setIsOptimizing } = useSessionStore();

  const { control, handleSubmit, formState: { errors } } = useForm<Omit<CreateSessionFormData, 'file'>>({
    defaultValues: {
      jobDescription: '',
      jobTitle: '',
      companyName: '',
      customPrompt: '',
      sessionName: '',
    },
  });

  const handleFileDrop = useCallback((e: React.DragEvent) => {
    e.preventDefault();
    setDragOver(false);
    const dropped = e.dataTransfer.files[0];
    if (dropped && (dropped.name.endsWith('.pdf') || dropped.name.endsWith('.docx'))) {
      setFile(dropped);
    } else {
      setError('Only PDF and DOCX files are supported.');
    }
  }, []);

  const handleFileInput = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = e.target.files?.[0];
    if (selected) setFile(selected);
  };

  const onSubmit = async (formData: Omit<CreateSessionFormData, 'file'>) => {
    if (!file) {
      setError('Please upload your resume file.');
      return;
    }
    setError(null);
    setLoading(true);

    try {
      setLoadingStep('Uploading and parsing resume...');
      const session = await createSession({ ...formData, file });
      addSession(session);
      setActiveSession(session);

      setLoadingStep('Running AI optimization pipeline...');
      setIsOptimizing(true);
      const result = await runOptimization(session.id);
      setOptimizationResult(result);
      setIsOptimizing(false);

      onComplete?.();
    } catch (err: any) {
      setError(err.message || 'Something went wrong. Please try again.');
      setIsOptimizing(false);
    } finally {
      setLoading(false);
      setLoadingStep('');
    }
  };

  return (
    <Box component="form" onSubmit={handleSubmit(onSubmit)}>
      <Grid container spacing={3}>
        {/* File Upload Zone */}
        <Grid size={{ xs: 12 }}>
          <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }}>
            <Box
              onDragOver={(e) => { e.preventDefault(); setDragOver(true); }}
              onDragLeave={() => setDragOver(false)}
              onDrop={handleFileDrop}
              sx={{
                border: `2px dashed`,
                borderColor: dragOver ? 'primary.main' : file ? 'success.main' : 'rgba(148,163,184,0.3)',
                borderRadius: 3,
                p: 4,
                textAlign: 'center',
                cursor: 'pointer',
                transition: 'all 0.2s',
                bgcolor: dragOver ? 'rgba(99,102,241,0.05)' : 'transparent',
                '&:hover': { borderColor: 'primary.main', bgcolor: 'rgba(99,102,241,0.05)' },
              }}
              onClick={() => document.getElementById('resume-file-input')?.click()}
            >
              <input
                id="resume-file-input"
                type="file"
                accept=".pdf,.docx"
                style={{ display: 'none' }}
                onChange={handleFileInput}
              />
              {file ? (
                <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 2 }}>
                  <CheckCircle color="success" sx={{ fontSize: 40 }} />
                  <Box sx={{ textAlign: 'left' }}>
                    <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>{file.name}</Typography>
                    <Typography variant="body2" color="text.secondary">
                      {(file.size / 1024).toFixed(0)} KB — Click to change
                    </Typography>
                  </Box>
                  <Chip label={file.name.split('.').pop()?.toUpperCase()} color="success" size="small" />
                </Box>
              ) : (
                <>
                  <CloudUpload sx={{ fontSize: 48, color: 'text.secondary', mb: 1 }} />
                  <Typography variant="h6" sx={{ fontWeight: 600 }} gutterBottom>
                    Drop your resume here
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    Supports PDF and DOCX — up to 10MB
                  </Typography>
                </>
              )}
            </Box>
          </motion.div>
        </Grid>

        <Grid size={{ xs: 12, md: 6 }}>
          <Controller
            name="jobTitle"
            control={control}
            render={({ field }) => (
              <TextField
                {...field}
                label="Job Title"
                fullWidth
                placeholder="e.g., Senior Software Engineer"
                error={!!errors.jobTitle}
                helperText={errors.jobTitle?.message}
              />
            )}
          />
        </Grid>
        <Grid size={{ xs: 12, md: 6 }}>
          <Controller
            name="companyName"
            control={control}
            render={({ field }) => (
              <TextField
                {...field}
                label="Company Name"
                fullWidth
                placeholder="e.g., Google"
              />
            )}
          />
        </Grid>

        <Grid size={{ xs: 12 }}>
          <Controller
            name="jobDescription"
            control={control}
            rules={{ required: 'Job description is required', minLength: { value: 50, message: 'Must be at least 50 characters' } }}
            render={({ field }) => (
              <TextField
                {...field}
                label="Job Description *"
                fullWidth
                multiline
                rows={8}
                placeholder="Paste the full job description here..."
                error={!!errors.jobDescription}
                helperText={errors.jobDescription?.message}
              />
            )}
          />
        </Grid>

        <Grid size={{ xs: 12 }}>
          <Controller
            name="customPrompt"
            control={control}
            render={({ field }) => (
              <TextField
                {...field}
                label="Custom Instructions (Optional)"
                fullWidth
                multiline
                rows={3}
                placeholder="e.g., Emphasize my leadership experience, target senior roles, highlight cloud certifications..."
                helperText="Tell the AI what to emphasize or how to tailor your resume"
              />
            )}
          />
        </Grid>

        <Grid size={{ xs: 12, md: 6 }}>
          <Controller
            name="sessionName"
            control={control}
            render={({ field }) => (
              <TextField
                {...field}
                label="Session Name (Optional)"
                fullWidth
                placeholder="Auto-generated if left blank"
              />
            )}
          />
        </Grid>

        {error && (
          <Grid size={{ xs: 12 }}>
            <Alert severity="error" onClose={() => setError(null)}>{error}</Alert>
          </Grid>
        )}

        {loading && (
          <Grid size={{ xs: 12 }}>
            <Card variant="outlined" sx={{ bgcolor: 'rgba(99,102,241,0.05)' }}>
              <CardContent>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 2 }}>
                  <CircularProgress size={20} />
                  <Typography variant="body2" sx={{ fontWeight: 600 }}>{loadingStep}</Typography>
                </Box>
                <LinearProgress sx={{ borderRadius: 1 }} />
                <Typography variant="caption" color="text.secondary" sx={{ mt: 1, display: 'block' }}>
                  This may take 30–60 seconds. Our AI agents are analyzing and rewriting your resume...
                </Typography>
              </CardContent>
            </Card>
          </Grid>
        )}

        <Grid size={{ xs: 12 }}>
          <Button
            type="submit"
            variant="contained"
            size="large"
            fullWidth
            disabled={loading}
            startIcon={loading ? <CircularProgress size={20} color="inherit" /> : <Description />}
            sx={{ py: 1.5, fontSize: '1rem' }}
          >
            {loading ? 'Optimizing...' : 'Optimize My Resume'}
          </Button>
        </Grid>
      </Grid>
    </Box>
  );
};
