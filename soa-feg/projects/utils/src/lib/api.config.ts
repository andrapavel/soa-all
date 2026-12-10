// Single place for backend URLs shared by the shell and the remote micro frontends.
// The gateway is reached through the nginx load balancer published on localhost:8765.
export const API_BASE_URL = 'http://localhost:8765/api';

// computeSum Firebase Cloud Function running in the Firebase emulator (docker compose "faas" service)
export const FAAS_COMPUTE_SUM_URL = 'http://localhost:5001/demo-soa/us-central1/computeSum';
