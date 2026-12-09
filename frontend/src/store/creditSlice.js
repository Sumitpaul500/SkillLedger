import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import api from '../services/api';
import { updateUserCredits } from './authSlice';

export const fetchCreditBalance = createAsyncThunk('credit/fetchBalance', async (_, { dispatch, rejectWithValue }) => {
  try {
    const res = await api.get('/credits/balance');
    const data = res.data.data;
    dispatch(updateUserCredits(data.availableCredits));
    return data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Failed to fetch credit balance');
  }
});

export const fetchCreditLedger = createAsyncThunk('credit/fetchLedger', async (_, { rejectWithValue }) => {
  try {
    const res = await api.get('/credits/ledger');
    return res.data.data;
  } catch (err) {
    return rejectWithValue(err.response?.data?.message || 'Failed to fetch credit ledger');
  }
});

const creditSlice = createSlice({
  name: 'credit',
  initialState: {
    balance: { availableCredits: 0, reservedCredits: 0, totalCredits: 0 },
    ledger: [],
    loading: false,
    error: null,
  },
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(fetchCreditBalance.fulfilled, (state, action) => {
        state.balance = action.payload;
      })
      .addCase(fetchCreditLedger.pending, (state) => {
        state.loading = true;
      })
      .addCase(fetchCreditLedger.fulfilled, (state, action) => {
        state.loading = false;
        state.ledger = action.payload;
      })
      .addCase(fetchCreditLedger.rejected, (state, action) => {
        state.loading = false;
        state.error = action.payload;
      });
  },
});

export default creditSlice.reducer;
