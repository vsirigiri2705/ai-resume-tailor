import React, { useState } from 'react';
import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  Divider,
  Grid,
  List,
  ListItem,
  ListItemIcon,
  ListItemText,
  Tab,
  Tabs,
  Typography,
} from '@mui/material';
import {
  CheckCircle,
  EmojiEvents,
  KeyboardArrowRight,
  Lightbulb,
  Psychology,
  Star,
  TrendingUp,
  Warning,
} from '@mui/icons-material';
import { motion } from 'framer-motion';
import Editor from '@monaco-editor/react';
import type { OptimizationResult } from '../../types';

interface Props {
  result: OptimizationResult;
}

const ScoreRing: React.FC<{ score: number | null; label: string; color: string }> = ({ score, label, color }) => (
  <Box sx={{ textAlign: 'center' }}>
    <Box sx={{ position: 'relative', display: 'inline-flex' }}>
      <CircularProgress
        variant="determinate"
        value={score ?? 0}
        size={80}
        thickness={5}
        sx={{ color }}
      />
      <Box sx={{ position: 'absolute', inset: 0, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Typography variant="h6" sx={{ fontWeight: 700, color }}>
          {score ?? '—'}
        </Typography>
      </Box>
    </Box>
    <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 0.5 }}>
      {label}
    </Typography>
  </Box>
);

export const OptimizationResultPanel: React.FC<Props> = ({ result }) => {
  const [tab, setTab] = useState(0);

  const atsColor = (result.atsScore ?? 0) >= 80 ? '#10b981' : (result.atsScore ?? 0) >= 60 ? '#f59e0b' : '#ef4444';
  const matchColor = (result.matchScore ?? 0) >= 80 ? '#10b981' : (result.matchScore ?? 0) >= 60 ? '#f59e0b' : '#ef4444';

  return (
    <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ duration: 0.4 }}>
      <Box>
        {/* Score Cards */}
        <Grid container spacing={2} sx={{ mb: 3 }}>
          <Grid size={{ xs: 12, md: 4 }}>
            <Card sx={{ height: '100%' }}>
              <CardContent sx={{ textAlign: 'center', py: 3 }}>
                <EmojiEvents sx={{ color: 'warning.main', fontSize: 32, mb: 1 }} />
                <Typography variant="h6" sx={{ fontWeight: 600, mb: 2 }}>Optimization Scores</Typography>
                <Box sx={{ display: 'flex', justifyContent: 'center', gap: 4 }}>
                  <ScoreRing score={result.atsScore} label="ATS Score" color={atsColor} />
                  <ScoreRing score={result.matchScore} label="Job Match" color={matchColor} />
                </Box>
              </CardContent>
            </Card>
          </Grid>

          <Grid size={{ xs: 12, md: 4 }}>
            <Card sx={{ height: '100%' }}>
              <CardContent sx={{ py: 3 }}>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 2 }}>
                  <Warning color="warning" />
                  <Typography variant="h6" sx={{ fontWeight: 600 }}>Missing Skills</Typography>
                </Box>
                {result.missingSkills.length === 0 ? (
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                    <CheckCircle color="success" fontSize="small" />
                    <Typography variant="body2" color="success.main">No critical skills missing!</Typography>
                  </Box>
                ) : (
                  <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                    {result.missingSkills.slice(0, 8).map((skill) => (
                      <Chip key={skill} label={skill} size="small" color="warning" variant="outlined" />
                    ))}
                  </Box>
                )}
              </CardContent>
            </Card>
          </Grid>

          <Grid size={{ xs: 12, md: 4 }}>
            <Card sx={{ height: '100%' }}>
              <CardContent sx={{ py: 3 }}>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mb: 2 }}>
                  <Star color="primary" />
                  <Typography variant="h6" sx={{ fontWeight: 600 }}>Keywords Added</Typography>
                </Box>
                <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                  {result.keywordsAdded.slice(0, 8).map((kw) => (
                    <Chip key={kw} label={kw} size="small" color="primary" variant="outlined" />
                  ))}
                  {result.keywordsAdded.length === 0 && (
                    <Typography variant="body2" color="text.secondary">Analysis complete</Typography>
                  )}
                </Box>
              </CardContent>
            </Card>
          </Grid>
        </Grid>

        {/* Tabbed Content */}
        <Card>
          <Tabs
            value={tab}
            onChange={(_, v) => setTab(v)}
            sx={{ borderBottom: '1px solid rgba(148,163,184,0.1)', px: 2 }}
          >
            <Tab label="Optimized Resume" icon={<TrendingUp />} iconPosition="start" />
            <Tab label="AI Reasoning" icon={<Psychology />} iconPosition="start" />
            <Tab label="Suggestions" icon={<Lightbulb />} iconPosition="start" />
            {result.jobAnalysis && <Tab label="Job Analysis" icon={<CheckCircle />} iconPosition="start" />}
          </Tabs>

          <CardContent sx={{ p: 0 }}>
            {tab === 0 && (
              <Box>
                <Box sx={{ px: 3, py: 1.5, display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid rgba(148,163,184,0.1)' }}>
                  <Typography variant="caption" color="text.secondary">
                    Version {result.versionNumber} — ATS-optimized plain text
                  </Typography>
                  <Button
                    size="small"
                    onClick={() => {
                      const blob = new Blob([result.optimizedContent], { type: 'text/plain' });
                      const url = URL.createObjectURL(blob);
                      const a = document.createElement('a');
                      a.href = url;
                      a.download = `optimized-resume-v${result.versionNumber}.txt`;
                      a.click();
                    }}
                  >
                    Download
                  </Button>
                </Box>
                <Editor
                  height="500px"
                  defaultLanguage="plaintext"
                  value={result.optimizedContent}
                  theme="vs-dark"
                  options={{
                    readOnly: false,
                    wordWrap: 'on',
                    minimap: { enabled: false },
                    fontSize: 13,
                    lineNumbers: 'off',
                    scrollBeyondLastLine: false,
                    padding: { top: 16, bottom: 16 },
                  }}
                />
              </Box>
            )}

            {tab === 1 && (
              <Box sx={{ p: 3 }}>
                <Typography variant="body1" sx={{ whiteSpace: 'pre-wrap', lineHeight: 1.8 }}>
                  {result.reasoning || 'No detailed reasoning available.'}
                </Typography>
              </Box>
            )}

            {tab === 2 && (
              <Box sx={{ p: 3 }}>
                {result.improvementSuggestions.length === 0 ? (
                  <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                    <CheckCircle color="success" />
                    <Typography>Your resume looks great! No major improvements suggested.</Typography>
                  </Box>
                ) : (
                  <List disablePadding>
                    {result.improvementSuggestions.map((suggestion, i) => (
                      <React.Fragment key={i}>
                        <ListItem disablePadding sx={{ py: 1 }}>
                          <ListItemIcon sx={{ minWidth: 36 }}>
                            <KeyboardArrowRight color="primary" />
                          </ListItemIcon>
                          <ListItemText primary={suggestion} />
                        </ListItem>
                        {i < result.improvementSuggestions.length - 1 && <Divider />}
                      </React.Fragment>
                    ))}
                  </List>
                )}
              </Box>
            )}

            {tab === 3 && result.jobAnalysis && (
              <Box sx={{ p: 3 }}>
                <Grid container spacing={3}>
                  <Grid size={{ xs: 12, md: 6 }}>
                    <Typography variant="subtitle2" color="text.secondary" gutterBottom>ROLE DETAILS</Typography>
                    <Typography><strong>Title:</strong> {result.jobAnalysis.jobTitle}</Typography>
                    <Typography><strong>Company:</strong> {result.jobAnalysis.company}</Typography>
                    <Typography><strong>Seniority:</strong> {result.jobAnalysis.seniorityLevel}</Typography>
                    <Typography><strong>Domain:</strong> {result.jobAnalysis.industryDomain}</Typography>
                  </Grid>
                  <Grid size={{ xs: 12, md: 6 }}>
                    <Typography variant="subtitle2" color="text.secondary" gutterBottom>REQUIRED SKILLS</Typography>
                    <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                      {result.jobAnalysis.requiredSkills.map((s) => (
                        <Chip key={s} label={s} size="small" color="primary" />
                      ))}
                    </Box>
                  </Grid>
                  <Grid size={{ xs: 12, md: 6 }}>
                    <Typography variant="subtitle2" color="text.secondary" gutterBottom>PREFERRED SKILLS</Typography>
                    <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                      {result.jobAnalysis.preferredSkills.map((s) => (
                        <Chip key={s} label={s} size="small" variant="outlined" />
                      ))}
                    </Box>
                  </Grid>
                  <Grid size={{ xs: 12, md: 6 }}>
                    <Typography variant="subtitle2" color="text.secondary" gutterBottom>KEY RESPONSIBILITIES</Typography>
                    <List dense disablePadding>
                      {result.jobAnalysis.keyResponsibilities.slice(0, 5).map((r, i) => (
                        <ListItem key={i} disablePadding sx={{ py: 0.25 }}>
                          <ListItemIcon sx={{ minWidth: 28 }}>
                            <KeyboardArrowRight fontSize="small" color="primary" />
                          </ListItemIcon>
                          <ListItemText primary={r} slotProps={{ primary: { style: { fontSize: '0.875rem' } } }} />
                        </ListItem>
                      ))}
                    </List>
                  </Grid>
                </Grid>
              </Box>
            )}
          </CardContent>
        </Card>
      </Box>
    </motion.div>
  );
};
