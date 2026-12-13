import { getAccessToken } from './axios';

export const getWsUrl = () => import.meta.env.VITE_WS_BASE_URL || 'http://localhost:8080/ws';

export const beforeConnect = (client) => {
  client.connectHeaders = { Authorization: `Bearer ${getAccessToken()}` };
};
