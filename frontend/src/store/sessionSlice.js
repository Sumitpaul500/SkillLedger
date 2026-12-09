import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import api from '../services/api';
import { fetchCreditBalance } from './creditSlice';

const errMsg = (err, fallback) =>
  err.response?.data?.error?.message || err.response?.data?.message || fallback;

export const fetchMySessions = createAsyncThunk('session/fetchMy', async (_, { rejectWithValue }) => {
  try {
    const res = await api.get('/sessions/my');
    return res.data.data;
  } catch (err) {
    return rejectWithValue(errMsg(err, 'Failed to fetch sessions'));
  }
});

export const fetchIncomingRequests = createAsyncThunk('session/fetchIncoming', async (_, { rejectWithValue }) => {
  try {
    const res = await api.get('/sessions/incoming');
    return res.data.data;
  } catch (err) {
    return rejectWithValue(errMsg(err, 'Failed to fetch incoming requests'));
  }
});

export const sendSessionRequest = createAsyncThunk('session/sendRequest', async (bookingData, { rejectWithValue }) => {
  try {
    const res = await api.post('/sessions/request', bookingData);
    return res.data.data;
  } catch (err) {
    return rejectWithValue(errMsg(err, 'Session request failed'));
  }
});

export const acceptSessionRequest = createAsyncThunk('session/acceptRequest', async ({ sessionId, responseNotes }, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/accept`, { responseNotes });
    dispatch(fetchCreditBalance());
    dispatch(fetchIncomingRequests());
    dispatch(fetchMySessions());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Acceptance failed');
  }
});

export const rejectSessionRequest = createAsyncThunk('session/rejectRequest', async ({ sessionId, responseNotes }, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/reject`, { responseNotes });
    dispatch(fetchIncomingRequests());
    dispatch(fetchMySessions());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Rejection failed');
  }
});

export const cancelSession = createAsyncThunk('session/cancel', async (sessionId, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/cancel`);
    dispatch(fetchCreditBalance());
    dispatch(fetchMySessions());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Cancellation failed');
  }
});

export const completeSession = createAsyncThunk('session/complete', async (sessionId, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/complete`);
    dispatch(fetchCreditBalance());
    dispatch(fetchMySessions());
    return res.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Completion failed');
  }
});

export const requestReschedule = createAsyncThunk('session/requestReschedule', async ({ sessionId, startTime, endTime, reason }, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/reschedule`, { startTime, endTime, reason });
    dispatch(fetchMySessions());
    dispatch(fetchIncomingRequests());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Reschedule request failed');
  }
});

export const acceptReschedule = createAsyncThunk('session/acceptReschedule', async (sessionId, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/reschedule/accept`);
    dispatch(fetchCreditBalance());
    dispatch(fetchMySessions());
    dispatch(fetchIncomingRequests());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Accepting reschedule failed');
  }
});

export const declineReschedule = createAsyncThunk('session/declineReschedule', async (sessionId, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.post(`/sessions/${sessionId}/reschedule/decline`);
    dispatch(fetchMySessions());
    dispatch(fetchIncomingRequests());
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Declining reschedule failed');
  }
});

const sessionSlice = createSlice({
  name: 'session',
  initialState: {
    sessions: [],
    incomingRequests: [],
    requestResult: null,
    loading: false,
    requestLoading: false,
    actionLoading: false,
    error: null,
  },
  reducers: {
    clearRequestResult: (state) => {
      state.requestResult = null;
      state.error = null;
    }
  },
  extraReducers: (builder) => {
    builder
      // Fetch My Sessions (only show skeleton on initial empty load, not background polls)
      .addCase(fetchMySessions.pending, (state) => {
        if (state.sessions.length === 0) {
          state.loading = true;
        }
      })
      .addCase(fetchMySessions.fulfilled, (state, action) => {
        state.loading = false;
        state.sessions = action.payload;
      })
      .addCase(fetchMySessions.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload;
      })
      // Fetch Incoming
      .addCase(fetchIncomingRequests.fulfilled, (state, action) => {
        state.incomingRequests = action.payload;
      })
      // Send Request
      .addCase(sendSessionRequest.pending, (state) => {
        state.requestLoading = true;
        state.error = null;
      })
      .addCase(sendSessionRequest.fulfilled, (state, action) => {
        state.requestLoading = false;
        state.requestResult = action.payload;
        state.sessions.unshift(action.payload);
      })
      .addCase(sendSessionRequest.rejected, (state, action) => {
        state.requestLoading = false;
        state.error = action.payload;
      })
      // Accept Request
      .addCase(acceptSessionRequest.pending, (state) => {
        state.actionLoading = true;
      })
      .addCase(acceptSessionRequest.fulfilled, (state) => {
        state.actionLoading = false;
      })
      .addCase(acceptSessionRequest.rejected, (state, action) => {
        state.actionLoading = false;
        state.error = action.payload;
      })
      // Cancel
      .addCase(cancelSession.fulfilled, (state, action) => {
        const idx = state.sessions.findIndex(s => s.id === action.payload.id);
        if (idx !== -1) {
          state.sessions[idx] = action.payload;
        }
      });
  },
});

export const { clearRequestResult } = sessionSlice.actions;
export default sessionSlice.reducer;
