import { configureStore } from '@reduxjs/toolkit';
import authReducer from './authSlice';
import creditReducer from './creditSlice';
import sessionReducer from './sessionSlice';

export const store = configureStore({
  reducer: {
    auth: authReducer,
    credit: creditReducer,
    session: sessionReducer,
  },
});
